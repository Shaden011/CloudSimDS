package cloudsimds.algorithms.lace;

import cloudsimds.core.*;
import java.util.Comparator;
import org.cloudbus.cloudsim.Vm;

/**
 * LACE source-side VM selection, Shaden M. Alismail, Algorithm 5.
 *
 * @author Shaden M. Alismail
 */
public final class LaceVmSelectionPolicy {
    public Vm select(DistributedHost source, CentralizedSystemRegistry csr, ResourceCapacity offered) {
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Filter candidates before ranking them by current CPU demand.
        return source.getVmList().stream().filter(vm -> !vm.isInMigration() && !csr.selected(vm))
                .filter(vm -> offered.fits(CentralizedSystemRegistry.cost(vm)))
                .max(Comparator.comparingDouble(Vm::getCurrentRequestedTotalMips)).orElse(null);
    }

}
