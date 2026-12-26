package io.github.ratherzenith.mepackager.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;

import io.github.ratherzenith.mepackager.bridge.BridgeContext;

/**
 * Scopes request-driven package creation to the ME-backed inventory.
 * Redstone/button-triggered {@code attemptToSend(null)} calls are not touched.
 */
@Mixin(LogisticsManager.class)
public class LogisticsManagerMixin {

    @Redirect(
        method = "performPackageRequests",
        remap = false,
        at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/packager/PackagerBlockEntity;attemptToSend(Ljava/util/List;)V")
    )
    private static void mePackager$performPackageRequests(PackagerBlockEntity packager,
        List<PackagingRequest> requests) {
        BridgeContext.runInLogistics(() ->
            BridgeContext.inAttempt(requests, () -> packager.attemptToSend(requests)));
    }
}
