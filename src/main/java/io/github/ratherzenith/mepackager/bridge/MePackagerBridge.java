package io.github.ratherzenith.mepackager.bridge;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;

import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import appeng.capabilities.Capabilities;
import appeng.helpers.InterfaceLogic;
import appeng.helpers.InterfaceLogicHost;
import io.github.ratherzenith.mepackager.mixin.InterfaceLogicAccessor;
import io.github.ratherzenith.mepackager.mixin.PackagerBlockEntityInvoker;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.LevelAccessor;

/**
 * Detects packagers that are eligible to expose an ME network to a Create
 * logistics network, and keeps their per-grid mirror subscriptions in sync.
 */
public final class MePackagerBridge {

    private static final Map<IGrid, GridMirror> MIRRORS = new WeakHashMap<>();
    private static final Map<PackagerBlockEntity, ActiveTarget> STATES = new WeakHashMap<>();

    private MePackagerBridge() {
    }

    private record ActiveTarget(GridMirror mirror, IGrid grid, UUID freqId, BlockPos interfacePos) {
    }

    private record Resolved(IManagedGridNode node, IGrid grid, MEStorage storage, UUID freqId,
        BlockPos interfacePos) {
    }

    public static GridMirror getMirror(IGrid grid) {
        return MIRRORS.get(grid);
    }

    public static void putMirror(IGrid grid, GridMirror mirror) {
        MIRRORS.put(grid, mirror);
    }

    public static void removeMirror(IGrid grid) {
        MIRRORS.remove(grid);
    }

    @Nullable
    public static ActiveTarget sync(PackagerBlockEntity packager) {
        if (packager.getLevel() == null || packager.getLevel().isClientSide())
            return null;

        Resolved resolved = resolve(packager);
        ActiveTarget previous = STATES.get(packager);

        if (resolved == null) {
            if (previous != null)
                previous.mirror().unbind(previous.interfacePos(), previous.freqId());
            STATES.remove(packager);
            return null;
        }

        GridMirror mirror = getOrCreateMirror(resolved.grid());
        if (previous != null
            && previous.mirror() == mirror
            && previous.grid() == resolved.grid()
            && previous.freqId().equals(resolved.freqId())
            && previous.interfacePos().equals(resolved.interfacePos())) {
            return previous;
        }

        if (previous != null)
            previous.mirror().unbind(previous.interfacePos(), previous.freqId());

        mirror.bind(resolved.interfacePos(), resolved.freqId(), resolved.storage());
        ActiveTarget next = new ActiveTarget(mirror, resolved.grid(), resolved.freqId(), resolved.interfacePos());
        STATES.put(packager, next);
        return next;
    }

    @Nullable
    public static GridMirror getActiveMirror(PackagerBlockEntity packager) {
        ActiveTarget state = sync(packager);
        return state == null ? null : state.mirror();
    }

    @Nullable
    public static AEGridIdentifier getActiveIdentifier(PackagerBlockEntity packager) {
        ActiveTarget state = sync(packager);
        return state == null ? null : state.mirror().identifier();
    }

    @Nullable
    public static InventorySummary getActiveSummary(PackagerBlockEntity packager) {
        ActiveTarget state = sync(packager);
        return state == null ? null : state.mirror().getSummary();
    }

    /**
     * Builds a view limited to the item types requested by the current order.
     */
    @Nullable
    public static AEVirtualHandler createVirtualHandler(PackagerBlockEntity packager,
        List<PackagingRequest> requests) {
        ActiveTarget state = sync(packager);
        if (state == null || requests == null || requests.isEmpty())
            return null;

        GridMirror mirror = state.mirror();
        LinkedHashSet<AEItemKey> keys = new LinkedHashSet<>();
        for (PackagingRequest request : requests) {
            AEItemKey key = AEItemKey.of(request.item());
            if (key != null && mirror.amountOf(key) > 0)
                keys.add(key);
        }
        return new AEVirtualHandler(mirror, mirror.storage(), new ArrayList<>(keys));
    }

    public static void onPackagerInvalidated(PackagerBlockEntity packager) {
        ActiveTarget previous = STATES.remove(packager);
        if (previous != null)
            previous.mirror().unbind(previous.interfacePos(), previous.freqId());
    }

    public static void onChunkUnload(LevelAccessor level, ChunkPos chunkPos) {
        for (var iterator = STATES.entrySet().iterator(); iterator.hasNext();) {
            var entry = iterator.next();
            PackagerBlockEntity packager = entry.getKey();
            if (packager.getLevel() != level
                || !chunkPos.equals(new ChunkPos(packager.getBlockPos())))
                continue;
            ActiveTarget state = entry.getValue();
            state.mirror().unbind(state.interfacePos(), state.freqId());
            iterator.remove();
        }
    }

    @Nullable
    private static Resolved resolve(PackagerBlockEntity packager) {
        if (packager.targetInventory == null)
            return null;

        // A valid Stock Link connection is required: the adjacent Stock Link must point
        // at this packager, be powered on, and resolve back to this packager.
        BlockPos linkPos = ((PackagerBlockEntityInvoker) (Object) packager).mePackager$getLinkPos();
        if (linkPos == null)
            return null;
        if (!(packager.getLevel().getBlockEntity(linkPos) instanceof PackagerLinkBlockEntity link))
            return null;
        if (link.behaviour.freqId == null || link.behaviour.redstonePower == 15 || link.getPackager() != packager)
            return null;

        BlockFace targetFace = packager.targetInventory.getTarget().getOpposite();
        BlockPos interfacePos = targetFace.getPos();
        Direction face = targetFace.getFace();
        BlockEntity target = packager.getLevel().getBlockEntity(interfacePos);
        if (!(target instanceof InterfaceLogicHost host))
            return null;

        InterfaceLogic logic = host.getInterfaceLogic();
        if (logic == null || !logic.getConfig().isEmpty())
            return null;

        IManagedGridNode node = ((InterfaceLogicAccessor) (Object) logic).mePackager$getMainNode();
        if (node == null || !node.isActive() || node.getGrid() == null)
            return null;

        MEStorage storage = target.getCapability(Capabilities.STORAGE, face).orElse(null);
        if (storage == null)
            return null;

        return new Resolved(node, node.getGrid(), storage, link.behaviour.freqId, interfacePos);
    }

    private static GridMirror getOrCreateMirror(IGrid grid) {
        GridMirror mirror = MIRRORS.get(grid);
        if (mirror == null) {
            // The watcher is normally installed by InterfaceLogicMixin; create a mirror
            // without a watcher as a fallback for grids where no node has reported one yet.
            mirror = new GridMirror(grid, null);
            MIRRORS.put(grid, mirror);
        }
        return mirror;
    }
}
