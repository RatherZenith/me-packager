package io.github.ratherzenith.mepackager.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

import io.github.ratherzenith.mepackager.bridge.FluidBridge;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge;
import net.minecraft.world.item.ItemStack;

@Pseudo
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.fluidPackager.FluidPackagerBlockEntity", remap = false)
public abstract class FluidPackagerMixin implements FluidBridge.Marker {
    @Inject(method = "scan", at = @At("HEAD"), cancellable = true, remap = false)
    private void mePackager$scan(CallbackInfoReturnable<Object> cir) throws Throwable {
        var endpoint = MePackagerBridge.resolve((PackagerBlockEntity) (Object) this);
        if (endpoint != null)
            cir.setReturnValue(FluidBridge.snapshot(endpoint.grid()));
    }

    @Inject(method = "extract(Lnet/minecraft/world/item/ItemStack;IZ)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void mePackager$extract(ItemStack key, int amount, boolean simulate,
        CallbackInfoReturnable<Integer> cir) throws Throwable {
        var endpoint = MePackagerBridge.resolve((PackagerBlockEntity) (Object) this);
        if (endpoint != null)
            cir.setReturnValue(FluidBridge.extract(endpoint, key, amount, simulate));
    }
}
