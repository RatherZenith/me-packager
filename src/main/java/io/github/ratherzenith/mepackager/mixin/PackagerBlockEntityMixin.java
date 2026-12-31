package io.github.ratherzenith.mepackager.mixin;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;

import io.github.ratherzenith.mepackager.bridge.AEGridIdentifier;
import io.github.ratherzenith.mepackager.bridge.AEVirtualHandler;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

@Mixin(PackagerBlockEntity.class)
public class PackagerBlockEntityMixin {
    @WrapOperation(method = "attemptToSend", remap = false,
        at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/inventory/InvManipulationBehaviour;getInventory()Ljava/lang/Object;"))
    private Object mePackager$inventory(InvManipulationBehaviour behaviour, Operation<Object> original,
        List<PackagingRequest> requests) {
        if (requests != null && !requests.isEmpty()) {
            var endpoint = MePackagerBridge.resolve((PackagerBlockEntity) (Object) this);
            if (endpoint != null)
                return new AEVirtualHandler(endpoint, requests);
        }
        return original.call(behaviour);
    }

    // Create normally inserts a simulated stack and ignores the actual debit result.
    // For ME only, preflight capacity, hand Create the real stack, then skip its second debit.
    @WrapOperation(method = "attemptToSend", remap = false, require = 2, allow = 2,
        at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/items/IItemHandler;extractItem(IIZ)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack mePackager$transfer(IItemHandler inventory, int slot, int amount, boolean simulate,
        Operation<ItemStack> original, @Local ItemStackHandler box) {
        if (inventory instanceof AEVirtualHandler me)
            return simulate ? me.takeForBox(slot, amount, box) : ItemStack.EMPTY;
        return original.call(inventory, slot, amount, simulate);
    }

    @Inject(method = "isTargetingSameInventory", at = @At("HEAD"), cancellable = true, remap = false)
    private void mePackager$isTargetingSameInventory(@Nullable IdentifiedInventory inventory,
        CallbackInfoReturnable<Boolean> cir) {
        if (inventory == null || !(inventory.identifier() instanceof AEGridIdentifier other))
            return;
        AEGridIdentifier ours = MePackagerBridge.getActiveIdentifier((PackagerBlockEntity) (Object) this);
        if (ours != null)
            cir.setReturnValue(ours.equals(other));
    }
}
