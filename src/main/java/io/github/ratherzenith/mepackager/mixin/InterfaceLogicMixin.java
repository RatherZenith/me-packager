package io.github.ratherzenith.mepackager.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.storage.IStorageWatcherNode;
import appeng.helpers.InterfaceLogic;
import appeng.helpers.InterfaceLogicHost;
import io.github.ratherzenith.mepackager.bridge.GridStorageWatcher;
import net.minecraft.world.item.Item;

/**
 * Installs a passive storage watcher on each ME Interface grid node. The
 * watcher stays inactive ({@code setWatchAll(false)}) until a packager bridge
 * actually binds to that grid.
 */
@Mixin(InterfaceLogic.class)
public class InterfaceLogicMixin {

    @Inject(
        method = "<init>(Lappeng/api/networking/IManagedGridNode;Lappeng/helpers/InterfaceLogicHost;Lnet/minecraft/world/item/Item;I)V",
        at = @At("TAIL"),
        remap = false
    )
    private void mePackager$installWatcher(IManagedGridNode gridNode, InterfaceLogicHost host, Item is, int slots,
        CallbackInfo ci) {
        gridNode.addService(IStorageWatcherNode.class, new GridStorageWatcher(gridNode));
    }
}
