package io.github.ratherzenith.mepackager.bridge;

import java.util.List;

import com.simibubi.create.content.logistics.packager.PackagingRequest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge.Endpoint;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/** Create consumes the queue head and restarts the slot loop for each new request. */
public final class AEVirtualHandler implements IItemHandler {
    private final Endpoint endpoint;
    private final List<PackagingRequest> requests;

    public AEVirtualHandler(Endpoint endpoint, List<PackagingRequest> requests) {
        this.endpoint = endpoint;
        this.requests = requests;
    }

    @Override public int getSlots() { return requests.isEmpty() ? 0 : 1; }
    @Override public int getSlotLimit(int slot) { return 64; }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
    @Override public ItemStack getStackInSlot(int slot) { return extractItem(slot, 64, true); }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != 0 || amount <= 0 || requests.isEmpty())
            return ItemStack.EMPTY;
        ItemStack wanted = requests.get(0).item();
        AEItemKey key = AEItemKey.of(wanted);
        if (key == null)
            return ItemStack.EMPTY;
        int limit = Math.min(amount, wanted.getMaxStackSize());
        long actual = endpoint.storage().extract(key, limit, Actionable.ofSimulate(simulate), IActionSource.empty());
        if (actual <= 0)
            return ItemStack.EMPTY;
        if (!simulate)
            MEInventoryView.withdrawn(endpoint);
        return key.toStack((int) actual);
    }

    /** Mirror Create 6.0.8's acceptance checks before debiting; the destination is a
     * fresh local ItemStackHandler, not an external inventory that can change underneath us. */
    public ItemStack takeForBox(int slot, int amount, ItemStackHandler box) {
        ItemStack candidate = extractItem(slot, amount, true);
        if (candidate.isEmpty() || !ItemHandlerHelper.canItemStacksStack(candidate, requests.get(0).item()))
            return ItemStack.EMPTY;
        if (!candidate.getItem().canFitInsideContainerItems()) {
            for (int i = 0; i < box.getSlots(); i++)
                if (!box.getStackInSlot(i).isEmpty())
                    return ItemStack.EMPTY;
        }
        int capacity = candidate.getCount() - ItemHandlerHelper.insertItemStacked(box, candidate.copy(), true).getCount();
        return extractItem(slot, capacity, false);
    }
}
