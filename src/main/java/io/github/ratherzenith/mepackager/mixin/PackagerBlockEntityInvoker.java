package io.github.ratherzenith.mepackager.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

import net.minecraft.core.BlockPos;

@Mixin(PackagerBlockEntity.class)
public interface PackagerBlockEntityInvoker {

    @Invoker(value = "getLinkPos", remap = false)
    BlockPos mePackager$getLinkPos();
}
