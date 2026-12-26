package io.github.ratherzenith.mepackager.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;

import io.github.ratherzenith.mepackager.bridge.AEGridIdentifier;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge;

/**
 * Exposes the AE grid identity to Create's inventory deduplication for active
 * packager bridges. Non-bridged packagers keep vanilla behaviour.
 */
@Mixin(InvManipulationBehaviour.class)
public class InvManipulationBehaviourMixin {

    @Inject(method = "getIdentifiedInventory", at = @At("HEAD"), cancellable = true, remap = false)
    private void mePackager$getIdentifiedInventory(CallbackInfoReturnable<IdentifiedInventory> cir) {
        InvManipulationBehaviour self = (InvManipulationBehaviour) (Object) this;
        SmartBlockEntity owner = self.blockEntity;
        if (!(owner instanceof PackagerBlockEntity packager))
            return;
        AEGridIdentifier identifier = MePackagerBridge.getActiveIdentifier(packager);
        if (identifier != null)
            cir.setReturnValue(new IdentifiedInventory(identifier, self.getInventory()));
    }
}
