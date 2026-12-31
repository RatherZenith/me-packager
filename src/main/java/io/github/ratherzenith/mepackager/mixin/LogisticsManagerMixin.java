package io.github.ratherzenith.mepackager.mixin;

import java.util.HashSet;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;

import io.github.ratherzenith.mepackager.bridge.AEGridIdentifier;
import io.github.ratherzenith.mepackager.bridge.MePackagerBridge;

@Mixin(LogisticsManager.class)
public class LogisticsManagerMixin {
    // Unlike createSummaryOfNetwork, getStockOf does not group links by inventory.
    @WrapOperation(method = "getStockOf", remap = false,
        at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/packagerLink/LogisticallyLinkedBehaviour;getSummary(Lcom/simibubi/create/content/logistics/packager/IdentifiedInventory;)Lcom/simibubi/create/content/logistics/packager/InventorySummary;"))
    private static InventorySummary mePackager$countOnce(LogisticallyLinkedBehaviour link,
        IdentifiedInventory ignored, Operation<InventorySummary> original,
        @Share("mePackager$seen") LocalRef<Set<AEGridIdentifier>> seen) {
        InventorySummary result = original.call(link, ignored);
        if (result == InventorySummary.EMPTY || !(link.blockEntity instanceof PackagerLinkBlockEntity stockLink))
            return result;
        var packager = stockLink.getPackager();
        var id = packager == null ? null : MePackagerBridge.getActiveIdentifier(packager);
        if (id == null)
            return result;
        if (seen.get() == null)
            seen.set(new HashSet<>());
        return seen.get().add(id) ? result : InventorySummary.EMPTY;
    }
}
