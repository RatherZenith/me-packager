package io.github.ratherzenith.mepackager.bridge;

import java.util.IdentityHashMap;
import java.util.Map;

import com.google.common.primitives.Ints;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;

import appeng.api.networking.IGrid;
import appeng.api.stacks.AEItemKey;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge.Endpoint;

/** Server thread only. Never retain AE2's mutable KeyCounter or an interface capability. */
public final class MEInventoryView {
    private static final Map<IGrid, InventorySummary> SUMMARIES = new IdentityHashMap<>();

    private MEInventoryView() {}

    public static InventorySummary summary(IGrid grid) {
        InventorySummary cached = SUMMARIES.get(grid);
        if (cached != null)
            return cached;
        InventorySummary result = new InventorySummary();
        for (var entry : grid.getStorageService().getCachedInventory()) {
            if (entry.getKey() instanceof AEItemKey item && entry.getLongValue() > 0)
                result.add(item.toStack(1), Ints.saturatedCast(entry.getLongValue()));
        }
        SUMMARIES.put(grid, result);
        return result;
    }

    public static void withdrawn(Endpoint endpoint) {
        FluidBridge.invalidate(endpoint.grid());
        SUMMARIES.remove(endpoint.grid());
        endpoint.grid().getStorageService().invalidateCache();
        LogisticsManager.SUMMARIES.invalidate(endpoint.frequency());
        LogisticsManager.ACCURATE_SUMMARIES.invalidate(endpoint.frequency());
    }

    public static void clear() {
        FluidBridge.clear();
        SUMMARIES.clear();
    }
}
