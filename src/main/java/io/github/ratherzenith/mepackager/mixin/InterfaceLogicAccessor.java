package io.github.ratherzenith.mepackager.mixin;

import appeng.api.networking.IManagedGridNode;
import appeng.helpers.InterfaceLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(InterfaceLogic.class)
public interface InterfaceLogicAccessor {

    @Accessor(value = "mainNode", remap = false)
    IManagedGridNode mePackager$getMainNode();
}
