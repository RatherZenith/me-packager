package io.github.ratherzenith.mepackager.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;

import io.github.ratherzenith.mepackager.bridge.FluidBridge;
import io.github.ratherzenith.mepackager.bridge.MEInventoryView;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge;

@Mixin(PackagerLinkBlockEntity.class)
public class PackagerLinkBlockEntityMixin {
    @WrapOperation(method = {"fetchSummaryFromPackager", "processRequest"}, remap = false, require = 2,
        at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/packager/PackagerBlockEntity;getAvailableItems()Lcom/simibubi/create/content/logistics/packager/InventorySummary;"))
    private InventorySummary mePackager$summary(PackagerBlockEntity packager, Operation<InventorySummary> original) {
        // Let Fluid Logistics maintain its own snapshots, promises and storage identity.
        if (packager instanceof FluidBridge.Marker)
            return original.call(packager);
        var endpoint = MePackagerBridge.resolve(packager);
        return endpoint == null ? original.call(packager) : MEInventoryView.summary(endpoint.grid());
    }
}
