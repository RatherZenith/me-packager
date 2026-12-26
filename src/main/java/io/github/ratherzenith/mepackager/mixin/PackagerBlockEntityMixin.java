package io.github.ratherzenith.mepackager.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;

import io.github.ratherzenith.mepackager.bridge.AEGridIdentifier;
import io.github.ratherzenith.mepackager.bridge.AEVirtualHandler;
import io.github.ratherzenith.mepackager.bridge.BridgeContext;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge;

/**
 * Injects the ME-backed inventory exclusively into Create's logistics-network
 * read and order-dispatch paths, leaving the packager's own target inventory
 * and capability untouched.
 */
@Mixin(PackagerBlockEntity.class)
public class PackagerBlockEntityMixin {

    /**
     * Stock Link summary / order allocation reads the cached AE mirror directly,
     * avoiding Create's per-slot simulated extraction and version tracking.
     */
    @Inject(
        method = "getAvailableItems(Z)Lcom/simibubi/create/content/logistics/packager/InventorySummary;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void mePackager$getAvailableItems(boolean scanInputSlots,
        CallbackInfoReturnable<InventorySummary> cir) {
        if (!BridgeContext.isLogistics() || scanInputSlots)
            return;
        InventorySummary summary = MePackagerBridge.getActiveSummary((PackagerBlockEntity) (Object) this);
        if (summary != null)
            cir.setReturnValue(summary);
    }

    /**
     * Replaces the packager's target inventory only for request-driven package
     * creation, scoped to the item types in the current order.
     */
    @Redirect(
        method = "attemptToSend",
        remap = false,
        at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/inventory/InvManipulationBehaviour;getInventory()Ljava/lang/Object;")
    )
    private Object mePackager$getTargetInventory(InvManipulationBehaviour behaviour) {
        if (BridgeContext.isLogistics() && BridgeContext.activeRequests() != null) {
            AEVirtualHandler virtual = MePackagerBridge.createVirtualHandler(
                (PackagerBlockEntity) (Object) this, BridgeContext.activeRequests());
            if (virtual != null)
                return virtual;
        }
        return behaviour.getInventory();
    }

    /**
     * Keeps ME items out of the packager's own {@code availableItems} NBT cache
     * and avoids a redundant scan of the real (empty) target inventory.
     */
    @Inject(method = "triggerStockCheck", at = @At("HEAD"), cancellable = true, remap = false)
    private void mePackager$triggerStockCheck(CallbackInfo ci) {
        if (MePackagerBridge.getActiveMirror((PackagerBlockEntity) (Object) this) != null)
            ci.cancel();
    }

    @Inject(method = "recheckIfLinksPresent", at = @At("TAIL"), remap = false)
    private void mePackager$syncBridge(CallbackInfo ci) {
        MePackagerBridge.sync((PackagerBlockEntity) (Object) this);
    }

    @Inject(method = "destroy", at = @At("HEAD"), remap = false)
    private void mePackager$onDestroy(CallbackInfo ci) {
        MePackagerBridge.onPackagerInvalidated((PackagerBlockEntity) (Object) this);
    }

    /**
     * Treats packagers on the same AE grid as one inventory for deduplication
     * and loop prevention.
     */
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
