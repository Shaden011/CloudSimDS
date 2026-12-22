package cloudsimds.core;

import cloudsimds.policies.DistributedVmAllocationPolicy;
import java.util.List;
import org.cloudbus.cloudsim.DatacenterCharacteristics;
import org.cloudbus.cloudsim.core.SimEvent;
import org.cloudbus.cloudsim.power.PowerDatacenter;

/**
 * Based on CloudSim 3.0.3.
 * Distributed VM scheduling and migration extensions by Shaden M. Alismail.
 */

public final class DistributedDatacenter extends PowerDatacenter {
    private static final int END_WINDOW = 91001;
    private final double end;
    private int completedMoves;

    public int completedMoves() { return completedMoves; }

    public DistributedDatacenter(List<DistributedHost> hosts, DistributedVmAllocationPolicy policy, double end, double interval)
            throws Exception {
        super("CloudSimDS", new DatacenterCharacteristics("x86", "Linux", "Xen", hosts,
                0, 0, 0, 0, 0), policy, List.of(), interval);
        this.end = end;
    }

    @Override
    public void startEntity() {
        super.startEntity();
        schedule(getId(), end, END_WINDOW);
    }

    @Override
    public void shutdownEntity() {
       
        // Account for the final interval even if the last event is undelivered.
        updateCloudetProcessingWithoutSchedulingFutureEvents();
        super.shutdownEntity();
    }

    @Override
    protected void processVmMigrate(SimEvent event, boolean ack) {
        super.processVmMigrate(event, ack);
        completedMoves++;
    }
}
