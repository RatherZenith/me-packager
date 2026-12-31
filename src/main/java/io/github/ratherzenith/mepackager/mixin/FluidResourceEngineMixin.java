package io.github.ratherzenith.mepackager.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

import io.github.ratherzenith.mepackager.bridge.FluidBridge;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge;

@Pseudo
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.packageResource.ResourcePackagerEngine", remap = false)
public abstract class FluidResourceEngineMixin {
    // Never let a button or redstone pulse select the first fluid in the entire ME grid.
    @Inject(method = "attemptManualPackage", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mePackager$manual(@Coerce Object resource, CallbackInfo ci) {
        if (resource instanceof FluidBridge.Marker && resource instanceof PackagerBlockEntity owner
            && MePackagerBridge.resolve(owner) != null)
            ci.cancel();
    }
}
