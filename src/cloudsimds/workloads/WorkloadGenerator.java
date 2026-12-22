package cloudsimds.workloads;

import cloudsimds.core.DistributedHost;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.CloudletSchedulerDynamicWorkload;
import org.cloudbus.cloudsim.Pe;
import org.cloudbus.cloudsim.UtilizationModel;
import org.cloudbus.cloudsim.UtilizationModelFull;
import org.cloudbus.cloudsim.power.PowerVm;
import org.cloudbus.cloudsim.power.models.*;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;

/**
 * Shaden M. Alismail, LACE, Tables 4.1 and 4.2. Seeded reconstruction inputs.
 *
 * @author Shaden M. Alismail
 */
public final class WorkloadGenerator {
    // CloudSim 3.0.3 examples/power/Constants supplies the pairing of MIPS and RAM.
    public record Type(int mips, int ram) {}
    public static final List<Type> TYPES = List.of(new Type(2500, 870), new Type(2000, 1740),
            new Type(1000, 1740), new Type(500, 613));

    public static PowerVm vm(int id, int user, Type type) {
        return new PowerVm(id, user, type.mips(), 1, type.ram(), 100_000, 2500, 1, "Xen",
                new CloudletSchedulerDynamicWorkload(type.mips(), 1), PlanetLabWorkload.INTERVAL);
    }

    public static Cloudlet task(PowerVm vm, UtilizationModel cpu) {
        // Chapter 5 confirms that RAM and bandwidth demand stay static.
        Cloudlet task = new Cloudlet(vm.getId(), 2500L * PlanetLabWorkload.DAY, 1, 300, 300,
                cpu, new UtilizationModelFull(), new UtilizationModelFull());
        task.setUserId(vm.getUserId());
        task.setVmId(vm.getId());
        return task;
    }

    public static List<Pe> cores(int... capacities) {
        List<Pe> result = new ArrayList<>();
        for (int capacity : capacities) {
            result.add(new Pe(result.size(), new PeProvisionerSimple(capacity)));
        }
        return result;
    }

    public static DistributedHost host(int id, List<Pe> cores) {
        return new DistributedHost(id, cores, model(cores.size()), PlanetLabWorkload.INTERVAL);
    }

    public static PowerModel model(int cores) {
        return switch (cores) {
            case 2 -> new PowerModelSpecPowerHpProLiantMl110G4Xeon3040();
            case 4 -> new PowerModelSpecPowerIbmX3250XeonX3470();
            case 6 -> new PowerModelSpecPowerIbmX3550XeonX5670();
            default -> throw new IllegalArgumentException("Unknown server model");
        };
    }

    public static List<Pe> randomCores(Random generator) {
        int count = 2 * (1 + generator.nextInt(3));
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Keep every core within the inclusive 100 to 1000 MIPS range.
        return cores(generator.ints(count, 100, 1001).toArray());
    }
}
