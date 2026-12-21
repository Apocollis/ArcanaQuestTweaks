package com.apocollis.aqtweaks;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

@Mod(modid = ArcanaQuestTweaks.MODID, name = ArcanaQuestTweaks.NAME, version = ArcanaQuestTweaks.VERSION, dependencies = "required-after:elenaidodge2;required-after:charm;after:incontrol;after:grimoireofgaia;after:thaumcraft;after:bewitchment;after:grapplemod;after:dynamicswordskills;after:baubles;after:embers;after:qualitytools;after:reskillable;after:effortlessbuilding;after:stats_keeper;after:randomportals;after:twilightforest;after:da;after:ee;after:aether_legacy;after:metallurgy;after:theaurorian;after:thebetweenlands;after:chisel;after:gamestages;after:recipestages;after:simpletomb;after:chunksteward;after:thaumicaugmentation;after:geckolib3;after:patchouli;before:ftblib")
public class ArcanaQuestTweaks {
    public static final String MODID = "aqtweaks";
    public static final String NAME = "Arcana Quest Tweaks";
    public static final String VERSION = "1.12";

    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);

    @Mod.Instance(MODID)
    public static ArcanaQuestTweaks instance;

    @SidedProxy(clientSide = "com.apocollis.aqtweaks.ClientProxy", serverSide = "com.apocollis.aqtweaks.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void loadComplete(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        // After every mod has registered its channels, so the logger covers elenaidodge2 and the rest.
        com.apocollis.aqtweaks.network.ChannelErrorLogger.installAll();
        com.apocollis.aqtweaks.weather.HazardGearAudit.run();
        com.apocollis.aqtweaks.recipe.FurnaceRecipeRepair.sweep("load complete");
    }

    @Mod.EventHandler
    public void serverAboutToStart(net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent event) {
        com.apocollis.aqtweaks.recipe.FurnaceRecipeRepair.sweep("server about to start");
    }

    @Mod.EventHandler
    public void serverStarted(net.minecraftforge.fml.common.event.FMLServerStartedEvent event) {
        if (Loader.isModLoaded("rtg") && Loader.isModLoaded("reccomplex")) {
            com.apocollis.aqtweaks.rtg.spawnsite.SpawnSitePaste.onServerStarted(net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
        }
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        com.apocollis.aqtweaks.world.PasteRelightQueue.flushAll();
        com.apocollis.aqtweaks.world.RtgLightFixQueue.flushAll();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new com.apocollis.aqtweaks.rtg.CommandAqVillage());
        event.registerServerCommand(new com.apocollis.aqtweaks.nether.CommandNetherHazard());
        if (Loader.isModLoaded("aether_legacy")) {
            event.registerServerCommand(new com.apocollis.aqtweaks.aether.CommandAetherSquall());
        }
        if (Loader.isModLoaded("twilightforest")) {
            event.registerServerCommand(new com.apocollis.aqtweaks.twilightforest.CommandLeyRupture());
        }
        event.registerServerCommand(new com.apocollis.aqtweaks.world.CommandAqLight());
        event.registerServerCommand(new com.apocollis.aqtweaks.harvest.CommandAqHarvest());
        event.registerServerCommand(new com.apocollis.aqtweaks.spawning.CommandAqSpawnTable());
        event.registerServerCommand(new com.apocollis.aqtweaks.comfort.CommandAqComfort());
        event.registerServerCommand(new com.apocollis.aqtweaks.comfort.home.CommandAqHome());
        if (Loader.isModLoaded("reskillable") && Loader.isModLoaded("customstartinggear")) {
            event.registerServerCommand(new com.apocollis.aqtweaks.starter.CommandAqClass());
        }
        if (Loader.isModLoaded("simpletomb")) {
            event.registerServerCommand(new com.apocollis.aqtweaks.simpletomb.CommandAqTomb());
        }
        if (Loader.isModLoaded("theaurorian")) {
            event.registerServerCommand(new com.apocollis.aqtweaks.aurorian.CommandAurorianWeather());
        }
    }
}
