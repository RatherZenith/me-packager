package io.github.ratherzenith.mepackager;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import io.github.ratherzenith.mepackager.bridge.MEInventoryView;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lets a Create logistics network read and withdraw items from an ME network
 * through a packager facing an unconfigured ME Interface.
 */
@Mod(MePackager.MOD_ID)
public class MePackager {

    public static final String MOD_ID = "mepackager";

    private static final Logger LOGGER = LogUtils.getLogger();

    public MePackager() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END)
                MEInventoryView.clear();
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> MEInventoryView.clear());
        LOGGER.info("{} loaded", MOD_ID);
    }
}
