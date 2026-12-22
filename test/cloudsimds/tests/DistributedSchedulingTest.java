package cloudsimds.tests;

import cloudsimds.core.*;
import cloudsimds.policies.HostSchedulingPolicy;
import cloudsimds.policies.DistributedVmAllocationPolicy;
import cloudsimds.algorithms.lace.LaceSchedulingPolicy;
import cloudsimds.workloads.*;
import cloudsimds.examples.LaceExperiment;
import static cloudsimds.algorithms.lace.LaceSchedulingPolicy.*;
import java.util.*;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.power.PowerVm;
import static cloudsimds.algorithms.lace.LaceConstants.Threshold.*;

/**
 * Based on CloudSim 3.0.3.
 * Distributed VM scheduling and migration extensions by Shaden M. Alismail.
 */

public final class DistributedSchedulingTest {
    private static int checked;

    private static void check(boolean test, String label) {
        if (!test) throw new AssertionError(label);
        checked++;
    }

    private static DistributedHost host(int id, int perCore) {
        return WorkloadGenerator.host(id, WorkloadGenerator.cores(perCore, perCore));
    }

    private static PowerVm vm(int id, int mips, int ram) {
        return WorkloadGenerator.vm(id, 7, new WorkloadGenerator.Type(mips, ram));
    }

    private static void mapping() {
        var strong = host(0, 1000);
        var weak = host(1, 300);
        var tiny = host(2, 100);
        var hosts = List.of(strong, weak, tiny);
        var rules = new LaceSchedulingPolicy(DYNAMIC);
        var p = new DistributedVmAllocationPolicy(hosts, rules);
        var a = vm(1, 300, 1000);
        check(p.allocateHostForVm(a) && a.getHost() == weak, "weakest suitable sleeper");
        check(!p.allocateHostForVm(a) && weak.getVmList().size() == 1, "duplicate allocation");
        check(weak.getStorage() == 997500, "storage debited once");
        var b = vm(2, 100, 1000);
        check(p.allocateHostForVm(b) && b.getHost() == weak, "active before sleeping");
        check(!p.allocateHostForVm(vm(3, 2001, 1)), "CPU bound");
        check(!p.allocateHostForVm(vm(4, 100, 4001)), "RAM bound");
        check(!strong.active() && !tiny.active(), "rejection leaves sleepers untouched");
        p.deallocateHostForVm(a);
        p.deallocateHostForVm(b);
        check(!weak.active() && weak.getStorage() == 1000000, "sleep and release");
        check(rules.publishedCt(30, hosts.size()) == 1000 && rules.publishedCt(35, hosts.size()) == 1000, "hold CT");
        check(rules.publishedCt(36, hosts.size()) == 1200 && rules.publishedCt(27, hosts.size()) == 900, "rebroadcast CT");
        check(FIXED.mips(1, 100) == 300 && DYNAMIC.mips(1, 4) == 25, "threshold units");
        check(powerful(host(3, 500)) && !powerful(host(4, 499)), "PCT boundary");
        var free = new ResourceCapacity(500, 400, 300, 200);
        check(!free.covers(new ResourceCapacity(1, 1, 301, 1)), "GMR bandwidth");
        check(!free.covers(new ResourceCapacity(1, 401, 1, 1)), "GMR RAM");
        check(!free.fits(new ResourceCapacity(1, 1, 1, 201)), "storage check");
        check(free.fits(free), "equality permits admission");
        check(p.optimizeAllocation(List.of()).isEmpty(), "empty datacenter");
    }

    private static void migration() {
        var source = host(0, 400);
        var target = host(1, 500);
        var p = new DistributedVmAllocationPolicy(List.of(target, source), new LaceSchedulingPolicy(FIXED));
        // Higher nominal MIPS, lower current demand.
        var small = new PowerVm(0, 7, 500, 1, 500, 100000, 2500, 1, "Xen",
                new CloudletSchedulerDynamicWorkload(500, 1), 300) {
            @Override public double getCurrentRequestedTotalMips() { return 50; }
        };
        var large = vm(1, 100, 500);
        var resident = vm(2, 300, 3000);
        check(p.allocateHostForVm(small, source) && p.allocateHostForVm(large, source)
                && p.allocateHostForVm(resident, target), "fixture ownership");
        source.updateVmsProcessing(1);
        target.updateVmsProcessing(1);
        check(help(target, 300) && !light(target, 300), "CT boundary");
        check(p.optimizeAllocation(List.of(small, large, resident)).isEmpty(), "no LIGHT host");
        p.deallocateHostForVm(small);
        small.setBeingInstantiated(false);
        // Allocate the current request on a synthetic source with no live cloudlet.
        check(p.allocateHostForVm(small, source), "restore test VM");
        source.updateVmsProcessing(2);
        check(light(source, 300), "weak LIGHT source");
        var plan = p.optimizeAllocation(List.of(small, large, resident));
        check(plan.size() == 2 && plan.get(0).get("vm") == large
                && plan.get(1).get("vm") == small, "largest current demand first");
        check(source.getVmList().size() == 2 && target.getVmList().size() == 1
                && p.getHost(large) == source, "planning is non-destructive");
        large.setInMigration(true);
        check(p.optimizeAllocation(List.of(small, large, resident)).isEmpty(), "in-flight exclusion");
        large.setInMigration(false);
        p.deallocateHostForVm(resident);
        check(p.allocateHostForVm(vm(3, 300, 3900), target), "RAM-constrained destination");
        target.updateVmsProcessing(3);
        check(new LaceSchedulingPolicy(FIXED).beginCycle(List.of(source, target), 3).query() == null, "HELP RAM is insufficient");
    }

    private static void splitCapacity() {
        var a = host(0, 500);
        var b = host(1, 500);
        var source = host(2, 400);
        var hosts = List.of(a, b, source);
        var p = new DistributedVmAllocationPolicy(hosts, new LaceSchedulingPolicy(FIXED));
        var big = vm(0, 150, 700);
        var small = vm(1, 50, 400);
        var left = vm(2, 300, 3600);
        var right = vm(3, 300, 3300);
        check(p.allocateHostForVm(left, a) && p.allocateHostForVm(right, b)
                && p.allocateHostForVm(big, source) && p.allocateHostForVm(small, source),
                "two HELP fixture");
        hosts.forEach(h -> h.updateVmsProcessing(1));
        var plan = p.optimizeAllocation(List.of(big, small, left, right));
        check(plan.size() == 2 && plan.get(0).get("vm") == small
                && plan.get(0).get("host") == a && plan.get(1).get("vm") == big
                && plan.get(1).get("host") == b, "largest fitting request across HELP hosts");
        p.deallocateHostForVm(left);
        p.deallocateHostForVm(right);
        var x = vm(4, 300, 3400);
        var y = vm(5, 300, 3400);
        check(p.allocateHostForVm(x, a) && p.allocateHostForVm(y, b), "fragmented fixture");
        hosts.forEach(h -> h.updateVmsProcessing(2));
        plan = p.optimizeAllocation(List.of(big, small, x, y));
        check(plan.size() == 1 && plan.get(0).get("vm") == small && p.getHost(big) == source,
                "fragmentation terminates without losing a VM");
    }

    private static void independentPolicy() {
        // Exercise the public host callbacks without constructing any LACE policy.
        var hosts = List.of(host(0, 400), host(1, 900));
        class LocalPolicy implements HostSchedulingPolicy {
            int visits;

            @Override
            public boolean admit(DistributedHost h, Vm vm) { return h.getId() == 1; }

            @Override
            public CentralizedSystemRegistry beginCycle(List<DistributedHost> all, int resident) {
                return new CentralizedSystemRegistry(all, h -> false, h -> false);
            }

            @Override
            public void schedule(DistributedHost h, CentralizedSystemRegistry registry) { visits++; }

            @Override
            public Vm selectVm(DistributedHost h, CentralizedSystemRegistry registry, ResourceCapacity free) {
                return null;
            }
        }
        var local = new LocalPolicy();
        var adapter = new DistributedVmAllocationPolicy(hosts, local);
        var request = vm(0, 100, 500);
        check(adapter.allocateHostForVm(request) && request.getHost() == hosts.get(1),
                "custom admission rule");
        check(adapter.optimizeAllocation(List.of(request)).isEmpty() && local.visits == 1,
                "independent host scheduling callback");
    }

    public static void main(String[] args) throws Exception {
        Log.setDisabled(true);
        CloudSim.init(1, Calendar.getInstance(), false);
        independentPolicy();
        mapping();
        migration();
        splitCapacity();
        for (var mode : List.of(FIXED, DYNAMIC)) {
            var result = LaceExperiment.demo(mode);
            check(result.started() == 1 && result.completed() == 1, "migration event " + mode);
            check(result.admitted() == 2 && result.peakActive() == 2, "admission " + mode);
            check(Double.isFinite(result.archiveSlaPercent()), "SLA denominator " + mode);
            check(result.seconds() == 900 && result.energyKWh() > 0, "energy " + mode);
        }
        var h = host(0, 500);
        LaceExperiment.run(List.of(h), List.of(new WorkloadGenerator.Type(300, 613)),
                List.of(t -> t < 400 ? 0 : 1), FIXED, 900);
        check(h.active() && h.peakUtilization() > 0, "zero sample is not completion");
        System.out.println("\nPASS " + checked + " checks");
    }
}
