package io.github.ratherzenith.mepackager.bridge;

import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.IStackWatcher;
import appeng.api.networking.storage.IStorageWatcherNode;
import appeng.api.stacks.AEKey;

/**
 * Attached to every ME Interface grid node so that AE inventory changes are
 * pushed into {@link GridMirror} instead of being polled by Create.
 */
public final class GridStorageWatcher implements IStorageWatcherNode {

    private final IManagedGridNode node;
    private GridMirror mirror;

    public GridStorageWatcher(IManagedGridNode node) {
        this.node = node;
    }

    @Override
    public void updateWatcher(IStackWatcher newWatcher) {
        IGrid grid = node.getGrid();
        if (grid == null) {
            mirror = null;
            return;
        }
        GridMirror existing = MePackagerBridge.getMirror(grid);
        if (existing != null) {
            existing.setWatcher(newWatcher);
            mirror = existing;
        } else {
            mirror = new GridMirror(grid, newWatcher);
            MePackagerBridge.putMirror(grid, mirror);
        }
        newWatcher.setWatchAll(mirror.hasBindings());
    }

    @Override
    public void onStackChange(AEKey what, long amount) {
        if (mirror != null)
            mirror.onStackChange(what, amount);
    }
}
