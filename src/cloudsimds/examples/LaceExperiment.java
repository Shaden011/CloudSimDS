package cloudsimds.examples;

import cloudsimds.core.*;
import cloudsimds.policies.DistributedVmAllocationPolicy;
import cloudsimds.algorithms.lace.LaceSchedulingPolicy;
import cloudsimds.workloads.*;
import cloudsimds.metrics.SimulationMetrics;
import java.nio.file.Path;
import java.util.*;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.power.PowerVm;
import cloudsimds.algorithms.lace.LaceConstants.Threshold;

/**
 * Reproducible experiment harness for Shaden M. Alismail's LACE.
 *
 * @author Shaden M. Alismail
 */
public final class LaceExperiment {
    public record Result(int requested, int admitted, int started, int completed, int peakActive,
                  double meanPeakPercent, double energyKWh, double archiveSlaPercent, double seconds) {
        void print() {
            System.out.println("\nrequested,admitted,rejected,migrations_started,migrations_completed,"
                    + "peak_active,mean_peak_cpu_pct,cloudsim_kwh,archive_sla_pct,seconds");
            System.out.printf(Locale.ROOT, "%d,%d,%d,%d,%d,%d,%.6f,%.9f,%.9f,%.2f%n",
                    requested, admitted, requested - admitted, started, completed, peakActive,
                    meanPeakPercent, energyKWh, archiveSlaPercent, seconds);
        }
    }

    public static Result run(List<DistributedHost> hosts, List<WorkloadGenerator.Type> types,
                      List<UtilizationModel> traces, Threshold threshold, int seconds) throws Exception {
        Log.setDisabled(true);
        CloudSim.init(1, Calendar.getInstance(), false);
        var policy = new DistributedVmAllocationPolicy(hosts, new LaceSchedulingPolicy(threshold));
        var dc = new DistributedDatacenter(hosts, policy, seconds, PlanetLabWorkload.INTERVAL);
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Allow later requests to run after a rejected VM creation.
        var broker = new DatacenterBroker("LACE-broker");
        List<PowerVm> vms = new ArrayList<>();
        List<Cloudlet> tasks = new ArrayList<>();
        for (int i = 0; i < types.size(); i++) {
            PowerVm vm = WorkloadGenerator.vm(i, broker.getId(), types.get(i));
            vms.add(vm);
            tasks.add(WorkloadGenerator.task(vm, traces.get(i)));
        }
        broker.submitVmList(vms);
        broker.submitCloudletList(tasks);
        CloudSim.terminateSimulation(seconds);
        double clock = CloudSim.startSimulation();
        CloudSim.stopSimulation();

        Set<Vm> owners = new HashSet<>();
        for (var h : hosts) {
            for (Vm vm : h.getVmList()) {
                if (h.getVmsMigratingIn().contains(vm)) continue;
                if (!owners.add(vm) || h != vm.getHost()) {
                    throw new IllegalStateException("Conflicting ownership for " + vm.getUid());
                }
            }
        }
        if (owners.size() != dc.getVmList().size() || owners.size() != policy.getVmTable().size()) {
            throw new IllegalStateException("Inconsistent host and datacenter inventories");
        }
        for (Vm vm : dc.getVmList()) {
            if (vm.getHost() == null || policy.getHost(vm) != vm.getHost()
                    || !vm.getHost().getVmList().contains(vm)) {
                throw new IllegalStateException("Lost VM " + vm.getUid());
            }
        }
        if (policy.admitted() != dc.getVmList().size() + broker.getCloudletReceivedList().size()) {
            throw new IllegalStateException("VM accounting mismatch");
        }
        double meanPeak = hosts.stream().filter(h -> h.peakUtilization() > 0)
                .mapToDouble(h -> h.peakUtilization()).average().orElse(0);
        return new Result(types.size(), policy.admitted(), dc.getMigrationCount(), dc.completedMoves(),
                policy.peakActive(), 100 * meanPeak, dc.getPower() / 3_600_000,
                SimulationMetrics.archiveSlaPercent(hosts, vms), clock);
    }

    public static Result demo(Threshold threshold) throws Exception {
        var hosts = List.of(WorkloadGenerator.host(0, WorkloadGenerator.cores(400, 400)),
                WorkloadGenerator.host(1, WorkloadGenerator.cores(1000, 1000)));
        var types = List.of(new WorkloadGenerator.Type(400, 613), new WorkloadGenerator.Type(800, 870),
                new WorkloadGenerator.Type(3000, 870));
        Result result = run(hosts, types, List.of(t -> 0.1, t -> 1, t -> 1), threshold, 900);
        if (hosts.get(0).active() || hosts.get(1).getVmList().size() != 2) {
            throw new IllegalStateException("Expected both admitted VMs on the HELP server");
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("demo")) {
            demo(Threshold.valueOf(args[1])).print();
            return;
        }
        if (args.length != 7 || !args[0].equals("planetlab")) {
            throw new IllegalArgumentException("python run.py demo FIXED|DYNAMIC or "
                    + "python run.py planetlab FIXED|DYNAMIC HOSTS VMS SEED YYYYMMDD[,YYYYMMDD...]");
        }
        Threshold mode = Threshold.valueOf(args[2]);
        int n = Integer.parseInt(args[3]);
        int count = Integer.parseInt(args[4]);
        long seed = Long.parseLong(args[5]);
        var files = PlanetLabWorkload.select(Path.of(args[1]), args[6], count);
        Random random = new Random(seed);
        List<DistributedHost> hosts = new ArrayList<>();
        for (int i = 0; i < n; i++) hosts.add(WorkloadGenerator.host(i, WorkloadGenerator.randomCores(random)));
        List<WorkloadGenerator.Type> types = new ArrayList<>();
        List<UtilizationModel> cpu = new ArrayList<>();
        for (Path file : files) {
            types.add(WorkloadGenerator.TYPES.get(random.nextInt(WorkloadGenerator.TYPES.size())));
            cpu.add(PlanetLabWorkload.read(file));
        }
        System.out.printf("CT=%s hosts=%d VMs=%d seed=%d days=%s%n", mode, n, count, seed, args[6]);
        run(hosts, types, cpu, mode, PlanetLabWorkload.DAY).print();
    }
}
