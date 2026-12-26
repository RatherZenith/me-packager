package io.github.ratherzenith.mepackager.bridge;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.common.primitives.Ints;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;

import appeng.api.networking.IGrid;
import appeng.api.networking.IStackWatcher;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import it.unimi.dsi.fastutil.objects.Object2LongMap.Entry;
import net.minecraft.core.BlockPos;

/**
 * Event-driven mirror of one AE grid's item amounts.
 *
 * <p>The mirror is only populated while at least one active packager bridge is
 * bound to the grid. AE2's {@link IStackWatcher} then pushes changes through
 * {@link #onStackChange(AEKey, long)}, so neither AE storage nor Create's
 * logistics summaries are polled at high frequency.
 */
public final class GridMirror {

    private final IGrid grid;
    private final Set<BlockPos> interfacePositions = new HashSet<>();
    private final Map<BlockPos, UUID> bindings = new HashMap<>();
    private final KeyCounter amounts = new KeyCounter();

    private IStackWatcher watcher;
    private MEStorage storage;
    private boolean watching;
    private InventorySummary summary;
    private AEGridIdentifier identifier;

    public GridMirror(IGrid grid, IStackWatcher watcher) {
        this.grid = grid;
        this.watcher = watcher;
    }

    public IGrid grid() {
        return grid;
    }

    public MEStorage storage() {
        return storage;
    }

    public AEGridIdentifier identifier() {
        return identifier;
    }

    public boolean hasBindings() {
        return !bindings.isEmpty();
    }

    public void setWatcher(IStackWatcher watcher) {
        this.watcher = watcher;
        if (watching && watcher != null)
            watcher.setWatchAll(true);
    }

    public void bind(BlockPos interfacePos, UUID freqId, MEStorage storage) {
        this.storage = storage;
        boolean first = bindings.isEmpty();
        bindings.put(interfacePos, freqId);
        interfacePositions.add(interfacePos);
        identifier = new AEGridIdentifier(grid, interfacePositions);

        if (first) {
            // One full read on activation; all subsequent updates arrive via the watcher.
            KeyCounter fresh = new KeyCounter();
            storage.getAvailableStacks(fresh);
            amounts.clear();
            for (Entry<AEKey> entry : fresh) {
                if (entry.getKey() instanceof AEItemKey itemKey)
                    amounts.set(itemKey, entry.getLongValue());
            }
            summary = null;
            watching = true;
            if (watcher != null)
                watcher.setWatchAll(true);
        }
        invalidateCreateCaches(freqId);
    }

    public void unbind(BlockPos interfacePos, UUID freqId) {
        if (freqId.equals(bindings.get(interfacePos))) {
            bindings.remove(interfacePos);
            interfacePositions.remove(interfacePos);
        }
        if (!bindings.isEmpty())
            return;

        watching = false;
        if (watcher != null)
            watcher.setWatchAll(false);
        amounts.clear();
        summary = null;
        storage = null;
        identifier = null;
        MePackagerBridge.removeMirror(grid);
    }

    public void onStackChange(AEKey what, long amount) {
        if (!(what instanceof AEItemKey itemKey))
            return;
        if (amount <= 0)
            amounts.remove(itemKey);
        else
            amounts.set(itemKey, amount);
        summary = null;

        for (UUID freqId : new HashSet<>(bindings.values()))
            invalidateCreateCaches(freqId);
    }

    public long amountOf(AEItemKey key) {
        return amounts.get(key);
    }

    public InventorySummary getSummary() {
        if (summary == null) {
            InventorySummary built = new InventorySummary();
            for (Entry<AEKey> entry : amounts) {
                if (entry.getKey() instanceof AEItemKey itemKey)
                    built.add(itemKey.toStack(1), Ints.saturatedCast(entry.getLongValue()));
            }
            summary = built;
        }
        return summary;
    }

    private static void invalidateCreateCaches(UUID freqId) {
        LogisticsManager.SUMMARIES.invalidate(freqId);
        LogisticsManager.ACCURATE_SUMMARIES.invalidate(freqId);
    }
}
