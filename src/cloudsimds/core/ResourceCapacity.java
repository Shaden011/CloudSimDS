package cloudsimds.core;

import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;

/**
 * LACE by Shaden M. Alismail, MSc thesis, equations 3.10-3.12.
 * Immutable snapshots keep speculative requests out of CloudSim's live VM tables.
 * Storage is a placement constraint, outside the three-dimensional GMR.
 *
 * @author Shaden M. Alismail
 */
public record ResourceCapacity(double mips, long ram, long bandwidth, long storage) {
    public static final ResourceCapacity ZERO = new ResourceCapacity(0, 0, 0, 0);

    public static ResourceCapacity available(Host host) {
        return new ResourceCapacity(host.getAvailableMips(), host.getRamProvisioner().getAvailableRam(),
                host.getBwProvisioner().getAvailableBw(), host.getStorage());
    }

    public static ResourceCapacity demand(Vm vm, double cpu) {
        return new ResourceCapacity(cpu, vm.getRam(), vm.getBw(), vm.getSize());
    }

    public boolean covers(ResourceCapacity request) {
        return mips >= request.mips && ram >= request.ram && bandwidth >= request.bandwidth;
    }

    public boolean fits(ResourceCapacity request) {
        return covers(request) && storage >= request.storage;
    }

    public boolean positive() {
        return mips > 0 && ram > 0 && bandwidth > 0;
    }

    public ResourceCapacity plus(ResourceCapacity other) {
        return new ResourceCapacity(mips + other.mips, ram + other.ram,
                bandwidth + other.bandwidth, storage + other.storage);
    }

    public ResourceCapacity minus(ResourceCapacity other) {
        return new ResourceCapacity(mips - other.mips, ram - other.ram,
                bandwidth - other.bandwidth, storage - other.storage);
    }
}
