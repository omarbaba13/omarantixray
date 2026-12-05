package com.omar.antixray;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.apache.logging.log4j.Logger;

@Mod(modid = OmarAntiXray.MODID, name = "Omar Anti-Xray", version = OmarAntiXray.VERSION,
     acceptedMinecraftVersions = "[1.12.2]", acceptableRemoteVersions = "*")
public class OmarAntiXray {
    public static final String MODID = "omarantixray";
    public static final String VERSION = "1.0-prototype";
    public static Logger LOGGER;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER = event.getModLog();
        AntiXrayConfig.load(event.getModConfigurationDirectory());
        MinecraftForge.EVENT_BUS.register(new AntiXrayHandler());
        LOGGER.info("Omar Anti-Xray {} loaded. Event-based chunk obfuscation is enabled: {}",
                VERSION, AntiXrayConfig.enabled);
    }
}
