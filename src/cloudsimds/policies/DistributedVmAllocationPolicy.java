package cloudsimds.policies;

import cloudsimds.core.DistributedHost;
import java.util.*;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.power.PowerVmAllocationPolicyAbstract;

/**
 * CloudSim adapter for Shaden M. Alismail's CloudSimDS. The host admits a VM and
 * requests consolidation. This adapter dispatches callbacks and records ownership.
 *
 * @author Shaden M. Alismail
 */
public final class DistributedVmAllocationPolicy extends PowerVmAllocationPolicyAbstract {
    private final List<DistributedHost> hosts;
    private final List<DistributedHost> wakeOrder;
    private final HostSchedulingPolicy policy;
    private int admitted;
    private int peakActive;

    public int admitted() { return admitted; }
    public int peakActive() { return peakActive; }

    public DistributedVmAllocationPolicy(List<DistributedHost> hosts, HostSchedulingPolicy policy) {
        super(hosts);
        if (hosts.isEmpty()) throw new IllegalArgumentException("Empty datacenter");
        this.hosts = List.copyOf(hosts);
        this.policy = Objects.requireNonNull(policy);
        wakeOrder = hosts.stream().sorted(Comparator.comparingInt(Host::getTotalMips)).toList();
    }

    @Override
    public boolean allocateHostForVm(Vm vm) {
        if (getHost(vm) != null) return false;
        for (DistributedHost h : hosts) {
            if (h.active() && h.accept(vm, this, policy)) {
                admitted++;
                return true;
            }
        }
        for (DistributedHost h : wakeOrder) {
            if (!h.active() && h.accept(vm, this, policy)) {
                admitted++;
                peakActive = Math.max(peakActive, (int) hosts.stream().filter(DistributedHost::active).count());
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean allocateHostForVm(Vm vm, Host host) {
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // The parent already calls vmCreate. Commit each VM only once.
        return getHost(vm) == null && super.allocateHostForVm(vm, host);
    }

    @Override
    public List<Map<String, Object>> optimizeAllocation(List<? extends Vm> vms) {
        var registry = policy.beginCycle(hosts, vms.size());
        int before;
        do {
            before = registry.reservationCount();
            for (DistributedHost host : hosts) host.schedule(policy, registry);
        } while (registry.reservationCount() > before);
        return registry.migrationEvents();
    }
}
