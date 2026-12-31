package io.github.ratherzenith.mepackager.bridge;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;

import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.storage.MEStorage;
import appeng.capabilities.Capabilities;
import appeng.helpers.InterfaceLogic;
import appeng.helpers.InterfaceLogicHost;
import io.github.ratherzenith.mepackager.mixin.InterfaceLogicAccessor;
import io.github.ratherzenith.mepackager.mixin.PackagerBlockEntityInvoker;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Resolve against the live block entities, never a previously bound interface. */
public final class MePackagerBridge {
    private MePackagerBridge() {}

    public record Endpoint(IGrid grid, MEStorage storage, UUID frequency, BlockPos position) {}

    @Nullable
    public static AEGridIdentifier getActiveIdentifier(PackagerBlockEntity packager) {
        Endpoint endpoint = resolve(packager);
        return endpoint == null ? null : new AEGridIdentifier(endpoint.grid(), endpoint.position(),
            packager instanceof FluidBridge.Marker);
    }

    @Nullable
    public static Endpoint resolve(PackagerBlockEntity packager) {
        if (packager.getLevel() == null || packager.getLevel().isClientSide() || packager.isRemoved())
            return null;
        if (packager.targetInventory == null)
            return null;

        // A valid Stock Link connection is required: the adjacent Stock Link must point
        // at this packager, be powered on, and resolve back to this packager.
        BlockPos linkPos = ((PackagerBlockEntityInvoker) (Object) packager).mePackager$getLinkPos();
        if (linkPos == null || !packager.getLevel().hasChunkAt(linkPos))
            return null;
        if (!(packager.getLevel().getBlockEntity(linkPos) instanceof PackagerLinkBlockEntity link))
            return null;
        if (link.behaviour.freqId == null || link.behaviour.redstonePower == 15 || link.getPackager() != packager)
            return null;

        BlockFace targetFace = packager.targetInventory.getTarget().getOpposite();
        BlockPos interfacePos = targetFace.getPos();
        if (!packager.getLevel().hasChunkAt(interfacePos))
            return null;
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

        return new Endpoint(node.getGrid(), storage, link.behaviour.freqId, interfacePos);
    }
}
