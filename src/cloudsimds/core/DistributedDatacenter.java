package cloudsimds.core;

import cloudsimds.policies.DistributedVmAllocationPolicy;
import java.util.List;
import org.cloudbus.cloudsim.DatacenterCharacteristics;
import org.cloudbus.cloudsim.core.SimEvent;
import org.cloudbus.cloudsim.power.PowerDatacenter;

/**
 * Event and measurement adapter for Shaden M. Alismail's CloudSimDS.
 *
 * @author Shaden M. Alismail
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
        // Force a measurement at the horizon even if the next tick is at 86400.1.
        schedule(getId(), end, END_WINDOW);
    }

    @Override
    public void shutdownEntity() {
        // Bug fixed by Shaden M. Alismail (2026-12-22).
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
