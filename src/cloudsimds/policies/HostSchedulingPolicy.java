package cloudsimds.policies;

import cloudsimds.core.*;
import java.util.List;
import org.cloudbus.cloudsim.Vm;

/**
 * Based on CloudSim 3.0.3.
 * Distributed VM scheduling and migration extensions by Shaden M. Alismail.
 */
public interface HostSchedulingPolicy {
    /** Called after local resource checks. A policy may decline a feasible VM. */
    default boolean admit(DistributedHost host, Vm vm) { return true; }

    CentralizedSystemRegistry beginCycle(List<DistributedHost> hosts, int residentVms);

    /** Request and reserve migrations without changing live VM ownership. */
    void schedule(DistributedHost host, CentralizedSystemRegistry registry);

    Vm selectVm(DistributedHost source, CentralizedSystemRegistry registry, ResourceCapacity free);
}
