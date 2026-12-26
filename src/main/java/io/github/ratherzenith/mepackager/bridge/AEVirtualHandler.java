package io.github.ratherzenith.mepackager.bridge;

import java.util.List;

import com.google.common.primitives.Ints;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * Read-only {@link IItemHandler} view of an ME network for Create's
 * {@code PackagerBlockEntity.attemptToSend(List<PackagingRequest>)}.
 *
 * <p>Slots are restricted to the item types appearing in the current order so
 * the packager's slot loop stays proportional to the order size, not to the
 * number of distinct items in the ME network.
 */
public final class AEVirtualHandler implements IItemHandler {

    private final GridMirror mirror;
    private final MEStorage storage;
    private final List<AEItemKey> keys;

    public AEVirtualHandler(GridMirror mirror, MEStorage storage, List<AEItemKey> keys) {
        this.mirror = mirror;
        this.storage = storage;
        this.keys = List.copyOf(keys);
    }

    @Override
    public int getSlots() {
        return keys.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        AEItemKey key = keys.get(slot);
        return key.toStack(Ints.saturatedCast(Math.min(mirror.amountOf(key), 64)));
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0)
            return ItemStack.EMPTY;
        AEItemKey key = keys.get(slot);
        long extracted = storage.extract(key, Math.min(amount, 64),
            Actionable.ofSimulate(simulate), IActionSource.empty());
        return key.toStack(Ints.saturatedCast(extracted));
    }
}
