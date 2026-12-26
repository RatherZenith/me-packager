package io.github.ratherzenith.mepackager.bridge;

import java.util.Set;

import com.simibubi.create.api.packager.InventoryIdentifier;

import appeng.api.networking.IGrid;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;

/**
 * Identifies every ME Interface belonging to the same AE grid as one Create
 * inventory, so multiple packagers attached to one ME network neither double
 * count stock nor dispatch duplicate orders.
 */
public final class AEGridIdentifier implements InventoryIdentifier {

    private final IGrid grid;
    private final Set<BlockPos> interfacePositions;

    public AEGridIdentifier(IGrid grid, Set<BlockPos> interfacePositions) {
        this.grid = grid;
        this.interfacePositions = interfacePositions;
    }

    public IGrid grid() {
        return grid;
    }

    @Override
    public boolean contains(BlockFace face) {
        return interfacePositions.contains(face.getPos());
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AEGridIdentifier other && this.grid == other.grid;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(grid);
    }
}
