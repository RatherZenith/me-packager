package io.github.ratherzenith.mepackager.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;

import io.github.ratherzenith.mepackager.bridge.BridgeContext;

/**
 * Marks summary reads and order allocation from a Stock Link as logistics
 * operations, with try/finally scoping provided by {@link BridgeContext}.
 */
@Mixin(PackagerLinkBlockEntity.class)
public class PackagerLinkBlockEntityMixin {

    @Redirect(
        method = "fetchSummaryFromPackager",
        remap = false,
        at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/packager/PackagerBlockEntity;getAvailableItems()Lcom/simibubi/create/content/logistics/packager/InventorySummary;")
    )
    private InventorySummary mePackager$fetchSummary(PackagerBlockEntity packager) {
        return BridgeContext.inLogistics(packager::getAvailableItems);
    }

    @Redirect(
        method = "processRequest",
        remap = false,
        at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/packager/PackagerBlockEntity;getAvailableItems()Lcom/simibubi/create/content/logistics/packager/InventorySummary;")
    )
    private InventorySummary mePackager$getSummaryForRequest(PackagerBlockEntity packager) {
        return BridgeContext.inLogistics(packager::getAvailableItems);
    }
}
