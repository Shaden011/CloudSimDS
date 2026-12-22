package cloudsimds.core;

import cloudsimds.policies.DistributedVmAllocationPolicy;
import cloudsimds.policies.HostSchedulingPolicy;
import org.cloudbus.cloudsim.power.models.PowerModel;
import java.util.*;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.power.PowerHostUtilizationHistory;
import org.cloudbus.cloudsim.provisioners.*;

/**
 * Shaden M. Alismail's CloudSimDS host for distributed scheduling.
 * CloudSim maintains VM ownership. A host sleeps when its last VM departs.
 *
 * @author Shaden M. Alismail
 */
public final class DistributedHost extends PowerHostUtilizationHistory {
    private final double sampleInterval;
    private double peak;

    public DistributedHost(int id, List<Pe> cores, PowerModel model, double sampleInterval) {
        super(id, new RamProvisionerSimple(2000 * cores.size()),
                new BwProvisionerSimple(1_000_000), 1_000_000, cores,
                new VmSchedulerTimeSharedOverSubscription(cores), model);
        if (!(sampleInterval > 0)) throw new IllegalArgumentException("Invalid sample interval");
        this.sampleInterval = sampleInterval;
    }

    public double peakUtilization() { return peak; }
    public boolean active() { return !getVmList().isEmpty(); }
    public boolean busy() { return getVmList().stream().anyMatch(Vm::isInMigration); }

    @Override
    public boolean isSuitableForVm(Vm vm) {
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Check all placement constraints before changing host state.
        return !isFailed() && !busy() && ResourceCapacity.available(this)
                .fits(ResourceCapacity.demand(vm, vm.getCurrentRequestedTotalMips()));
    }

    public boolean accept(Vm vm, DistributedVmAllocationPolicy adapter, HostSchedulingPolicy policy) {
        return isSuitableForVm(vm) && policy.admit(this, vm) && adapter.allocateHostForVm(vm, this);
    }

    public void schedule(HostSchedulingPolicy policy, CentralizedSystemRegistry registry) {
        if (active() && !busy()) policy.schedule(this, registry);
    }

    public Vm offer(HostSchedulingPolicy policy, CentralizedSystemRegistry registry, ResourceCapacity free) {
        return policy.selectVm(this, registry, free);
    }

    @Override
    public List<Vm> getCompletedVms() {
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // A zero CPU sample can occur while a cloudlet is still running.
        List<Vm> done = super.getCompletedVms();
        done.removeIf(vm -> vm.getCloudletScheduler().runningCloudlets() > 0);
        return done;
    }

    @Override
    public double updateVmsProcessing(double time) {
        double next = super.updateVmsProcessing(time);
        peak = Math.max(peak, getUtilizationOfCpu());
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Keep sampling when zero demand prevents a finite finish estimate.
        if (next == Double.MAX_VALUE && active()) return time + sampleInterval;
        return next;
    }
}
