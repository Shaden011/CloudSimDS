package cloudsimds.algorithms.lace;

import cloudsimds.core.*;
import cloudsimds.policies.HostSchedulingPolicy;
import java.util.List;
import java.util.Objects;
import org.cloudbus.cloudsim.Vm;
import static cloudsimds.algorithms.lace.LaceConstants.*;

/**
 * Shaden M. Alismail's LACE rules, Algorithms 2-7. Use one instance per simulation.
 *
 * @author Shaden M. Alismail
 */
public final class LaceSchedulingPolicy implements HostSchedulingPolicy {
    private final Threshold threshold;
    private final LaceVmSelectionPolicy selection = new LaceVmSelectionPolicy();
    private double broadcast = Double.NaN;

    public LaceSchedulingPolicy(Threshold threshold) {
        this.threshold = Objects.requireNonNull(threshold);
    }

    public double publishedCt(int resident, int servers) {
        double next = threshold.mips(resident, servers);
        if (Double.isNaN(broadcast) || Math.abs(next - broadcast) >= BROADCAST_CHANGE * broadcast) {
            broadcast = next;
        }
        return broadcast;
    }

    public static boolean powerful(DistributedHost h) { return h.getTotalMips() >= PCT; }

    public static boolean light(DistributedHost h, double ct) {
        return h.active() && !h.busy() && h.getUtilizationMips() > 0 && h.getUtilizationMips() < ct;
    }

    public static boolean help(DistributedHost h, double ct) {
        return h.active() && !h.busy() && powerful(h) && h.getUtilizationMips() >= ct;
    }

    @Override
    public CentralizedSystemRegistry beginCycle(List<DistributedHost> hosts, int residentVms) {
        double ct = publishedCt(residentVms, hosts.size());
        return new CentralizedSystemRegistry(hosts, h -> help(h, ct), h -> light(h, ct));
    }

    @Override
    public void schedule(DistributedHost host, CentralizedSystemRegistry csr) {
        // Only eligible HELP hosts have a destination capacity in this snapshot.
        if (csr.free(host) == null) return;
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Continue while capacity remains and stop if no VM fits.
        while (csr.free(host).positive()) {
            DistributedHost source = csr.query();
            if (source == null) break;
            Vm vm = source.offer(this, csr, csr.free(host));
            if (vm == null) break;
            csr.reserve(host, source, vm);
        }
    }

    @Override
    public Vm selectVm(DistributedHost source, CentralizedSystemRegistry csr, ResourceCapacity free) {
        return selection.select(source, csr, free);
    }
}
