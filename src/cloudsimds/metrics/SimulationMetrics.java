package cloudsimds.metrics;

import cloudsimds.core.DistributedHost;
import java.util.List;
import org.cloudbus.cloudsim.*;

/**
 * Shaden M. Alismail's LACE experiments. Preserve the original SLA
 * weighting (CloudSim power example convention), identified separately from Eq. 4.4.
 *
 * @author Shaden M. Alismail
 */
public final class SimulationMetrics {
    public static double archiveSlaPercent(List<DistributedHost> hosts, List<? extends Vm> vms) {
        double active = 0, violation = 0, demand = 0, migrationLoss = 0;
        for (var h : hosts) {
            HostStateHistoryEntry prev = null;
            for (var sample : h.getStateHistory()) {
                if (prev != null && prev.isActive()) {
                    double dt = sample.getTime() - prev.getTime();
                    active += dt;
                    if (prev.getAllocatedMips() < prev.getRequestedMips()) violation += dt;
                }
                prev = sample;
            }
        }
        for (var vm : vms) {
            VmStateHistoryEntry prev = null;
            for (var sample : vm.getStateHistory()) {
                if (prev != null) {
                    double dt = sample.getTime() - prev.getTime();
                    demand += prev.getRequestedMips() * dt;
                    if (prev.isInMigration()) {
                        migrationLoss += Math.max(0, prev.getRequestedMips() - prev.getAllocatedMips()) * dt;
                    }
                }
                prev = sample;
            }
        }
        if (active == 0 || demand == 0) return Double.NaN;
        return 100 * (violation / active) * (migrationLoss / demand);
    }
}
