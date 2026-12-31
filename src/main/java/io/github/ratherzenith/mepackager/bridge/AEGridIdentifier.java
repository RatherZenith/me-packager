package io.github.ratherzenith.mepackager.bridge;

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
    private final BlockPos position;
    private final boolean fluid;

    public AEGridIdentifier(IGrid grid, BlockPos position, boolean fluid) {
        this.fluid = fluid;
        this.grid = grid;
        this.position = position;
    }

    public IGrid grid() {
        return grid;
    }

    @Override
    public boolean contains(BlockFace face) {
        return position.equals(face.getPos());
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AEGridIdentifier other && this.grid == other.grid && fluid == other.fluid;
    }

    @Override
    public int hashCode() {
        return 31 * System.identityHashCode(grid) + Boolean.hashCode(fluid);
    }
}
