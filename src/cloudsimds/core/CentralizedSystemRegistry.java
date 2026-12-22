package cloudsimds.core;

import java.util.function.Predicate;
import java.util.*;
import org.cloudbus.cloudsim.Vm;

/**
 * Shaden M. Alismail's Centralized System Registry (CSR), equations 3.9-3.11.
 * A cycle reads a snapshot. Only CloudSim's migration events move live VMs.
 *
 * @author Shaden M. Alismail
 */
public final class CentralizedSystemRegistry {
    private final List<Map<String, Object>> events = new ArrayList<>();
    private final Map<DistributedHost, ResourceCapacity> capacity = new HashMap<>();
    private final Set<Vm> chosen = new HashSet<>();
    private final Queue<DistributedHost> light = new ArrayDeque<>();
    private ResourceCapacity total = ResourceCapacity.ZERO;
    private ResourceCapacity remaining;

    public CentralizedSystemRegistry(List<DistributedHost> hosts, Predicate<DistributedHost> destination,
                                     Predicate<DistributedHost> source) {
        for (DistributedHost h : hosts) {
            // Bug fixed by Shaden M. Alismail (2026-12-22).
            // Only eligible destinations contribute CPU, RAM and bandwidth to the global rule.
            if (destination.test(h)) {
                ResourceCapacity free = ResourceCapacity.available(h);
                capacity.put(h, free);
                total = total.plus(free);
            }
        }
        hosts.stream().filter(source)
                .sorted(Comparator.comparingDouble(DistributedHost::getUtilizationMips))
                .forEach(light::add);
    }

    public int reservationCount() { return events.size(); }
    public List<Map<String, Object>> migrationEvents() { return List.copyOf(events); }

    public static ResourceCapacity cost(Vm vm) {
        return ResourceCapacity.demand(vm, vm.getCurrentRequestedTotalMips());
    }

    public boolean selected(Vm vm) { return chosen.contains(vm); }
    public ResourceCapacity free(DistributedHost h) { return capacity.get(h); }

    public DistributedHost query() {
        DistributedHost source = light.peek();
        if (source == null) return null;
        if (remaining == null) {
            remaining = new ResourceCapacity(source.getUtilizationMips(),
                    source.getRamProvisioner().getUsedRam(),
                    source.getBwProvisioner().getUsedBw(), 0);
        }
        return total.covers(remaining) ? source : null;
    }

    public void reserve(DistributedHost target, DistributedHost source, Vm vm) {
        ResourceCapacity demand = cost(vm);
        // Bug fixed by Shaden M. Alismail (2026-12-22).
        // Reserve a VM once per cycle without destroying the live allocation.
        if (source != query() || target == source || vm.getHost() != source || !free(target).fits(demand) || !chosen.add(vm)) {
            throw new IllegalStateException("Invalid reservation for " + vm.getUid());
        }
        capacity.put(target, free(target).minus(demand));
        total = total.minus(demand);
        remaining = remaining.minus(ResourceCapacity.demand(vm, source.getTotalAllocatedMipsForVm(vm)));
        if (source.getVmList().stream().allMatch(chosen::contains)) {
            light.remove();
            remaining = null;
        }
        // Datacenter.processVmMigrate in 3.0.3 explicitly casts its payload to HashMap.
        var move = new HashMap<String, Object>();
        move.put("vm", vm);
        move.put("host", target);
        events.add(move);
    }
}
