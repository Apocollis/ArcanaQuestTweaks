package com.apocollis.aqtweaks;

import com.apocollis.aqtweaks.stamina.PacketSyncClimbingInput;

import com.apocollis.aqtweaks.thaumcraft.BewitchmentRegistryHandler;

import com.apocollis.aqtweaks.stamina.PacketLedgeClimb;

import com.apocollis.aqtweaks.stamina.PacketSyncGrappleInput;

import com.apocollis.aqtweaks.thaumcraft.DeepCrystalGenerator;
import com.apocollis.aqtweaks.thaumcraft.ThaumcraftModule;

import com.apocollis.aqtweaks.stamina.StaminaModule;

import com.apocollis.aqtweaks.comfort.ComfortConfigLoader;

import com.apocollis.aqtweaks.gaia.GaiaDamageConfig;
import com.apocollis.aqtweaks.gaia.GaiaDamageHandler;

import com.apocollis.aqtweaks.comfort.ComfortSystemHandler;
import com.apocollis.aqtweaks.comfort.RestedBonuses;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;

public class CommonProxy {
    public void preInit(FMLPreInitializationEvent event) {
        // Forge has already read the cfg files by now; pin the keys that are not tunable.
        com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.normalizePinned();
        com.apocollis.aqtweaks.rarity.RarityModule.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.apocollis.aqtweaks.recipe.FurnaceRecipeRepair.class);
        ArcanaQuestTweaks.NETWORK.registerMessage(PacketSyncClimbingInput.Handler.class, PacketSyncClimbingInput.class, 0, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(PacketLedgeClimb.Handler.class, PacketLedgeClimb.class, 1, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(PacketSyncGrappleInput.Handler.class, PacketSyncGrappleInput.class, 2, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.reskillable.client.PacketProspectorMarks.Handler.class,
                com.apocollis.aqtweaks.reskillable.client.PacketProspectorMarks.class, 3, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.simpledifficulty.PacketTemperatureMax.Handler.class,
                com.apocollis.aqtweaks.simpledifficulty.PacketTemperatureMax.class, 4, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.comfort.PacketComfortStatus.Handler.class,
                com.apocollis.aqtweaks.comfort.PacketComfortStatus.class, 5, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.comfort.PacketComfortCatalog.Handler.class,
                com.apocollis.aqtweaks.comfort.PacketComfortCatalog.class, 6, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.comfort.PacketComfortPlaced.Handler.class,
                com.apocollis.aqtweaks.comfort.PacketComfortPlaced.class, 7, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketMoonfrostState.Handler.class,
                com.apocollis.aqtweaks.network.PacketMoonfrostState.class, 8, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketHazardEvent.Handler.class,
                com.apocollis.aqtweaks.network.PacketHazardEvent.class, 9, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketSpoutTelegraph.Handler.class,
                com.apocollis.aqtweaks.network.PacketSpoutTelegraph.class, 10, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketAshCloud.Handler.class,
                com.apocollis.aqtweaks.network.PacketAshCloud.class, 11, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketAetherBoltTelegraph.Handler.class,
                com.apocollis.aqtweaks.network.PacketAetherBoltTelegraph.class, 12, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketLeyExposure.Handler.class,
                com.apocollis.aqtweaks.network.PacketLeyExposure.class, 13, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketSplashTelegraph.Handler.class,
                com.apocollis.aqtweaks.network.PacketSplashTelegraph.class, 14, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketAegisShield.Handler.class,
                com.apocollis.aqtweaks.network.PacketAegisShield.class, 15, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketStructureTitle.Handler.class,
                com.apocollis.aqtweaks.network.PacketStructureTitle.class, 16, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketOpenStarterClassGui.Handler.class,
                com.apocollis.aqtweaks.network.PacketOpenStarterClassGui.class, 17, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketSelectStarterClass.Handler.class,
                com.apocollis.aqtweaks.network.PacketSelectStarterClass.class, 18, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketStarterClassResult.Handler.class,
                com.apocollis.aqtweaks.network.PacketStarterClassResult.class, 19, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketStarterRevealDone.Handler.class,
                com.apocollis.aqtweaks.network.PacketStarterRevealDone.class, 20, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketTogglePerk.Handler.class,
                com.apocollis.aqtweaks.network.PacketTogglePerk.class, 21, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketSyncPerkToggles.Handler.class,
                com.apocollis.aqtweaks.network.PacketSyncPerkToggles.class, 22, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketOffhandAttack.Handler.class,
                com.apocollis.aqtweaks.network.PacketOffhandAttack.class, 23, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketOffhandUse.Handler.class,
                com.apocollis.aqtweaks.network.PacketOffhandUse.class, 24, Side.SERVER);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketOffhandSwing.Handler.class,
                com.apocollis.aqtweaks.network.PacketOffhandSwing.class, 25, Side.CLIENT);
        ArcanaQuestTweaks.NETWORK.registerMessage(
                com.apocollis.aqtweaks.network.PacketVeinRhythm.Handler.class,
                com.apocollis.aqtweaks.network.PacketVeinRhythm.class, 26, Side.CLIENT);
        com.apocollis.aqtweaks.additions.AdditionsConfigMigration.migrateLegacyWeaponConfig(event.getModConfigurationDirectory());
        ComfortConfigLoader.load(event.getModConfigurationDirectory());
        GaiaDamageConfig.load(event.getModConfigurationDirectory());
        com.apocollis.aqtweaks.spawning.SpawnTypeLists.load(event.getModConfigurationDirectory());
        com.apocollis.aqtweaks.spawning.SpawnStructureLists.load(event.getModConfigurationDirectory());
        com.apocollis.aqtweaks.spawning.SpawnParties.load(event.getModConfigurationDirectory());
        com.apocollis.aqtweaks.spawning.SpawnGroupCounts.load(event.getModConfigurationDirectory());
        com.apocollis.aqtweaks.spawning.PotentialSpawnTable.load(event.getModConfigurationDirectory());
        com.apocollis.aqtweaks.spawning.ConditionShadow.reload();
        com.apocollis.aqtweaks.portal.PortalModule.preInit();
        com.apocollis.aqtweaks.paragon.ParagonModule.preInit();
        if (net.minecraftforge.fml.common.Loader.isModLoaded("ftblib")) {
            // Runs before FTB Library's own pre-init ("before:ftblib"), so its registry event reaches this module.
            com.apocollis.aqtweaks.ftb.TeamsModule.preInit();
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("reskillable")) {
            com.apocollis.aqtweaks.reskillable.ReskillablePerkRegistry.preInit();
        }
        net.minecraft.world.gen.structure.MapGenStructureIO.registerStructureComponent(
                com.apocollis.aqtweaks.rtg.VillagePieceVillagePlate.class, "AQTVillagePlate");
    }

    public void init(FMLInitializationEvent event) {
        // Furnace recipes keyed on an empty stack (Lycanites propolis and veswax) break CraftTweaker's furnace.all.
        com.apocollis.aqtweaks.recipe.FurnaceRecipeRepair.run();
        // Chunk Steward API v3: the village-plate preparer, registered once. Inert on a version 2 jar or without it.
        com.apocollis.aqtweaks.rtg.PipelineContext.registerPreparer();
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.hazard.Hazards.Handler());
        com.apocollis.aqtweaks.paragon.ParagonModule.init();
        MinecraftForge.EVENT_BUS.register(new StaminaModule());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.stamina.HeavyArmorBypass());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.combat.CritHandler());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.shield.PassiveShield());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.dualwield.OffhandAttack());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.dualwield.DualWieldSpeed());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.dualwield.DualUseGate());
        if (net.minecraftforge.fml.common.Loader.isModLoaded("spartanweaponry")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.dualwield.ParryStamina());
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("embers")
                && net.minecraftforge.fml.common.Loader.isModLoaded("reskillable")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.embers.LiveSparkCharge());
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("dynamicswordskills")) {
            // Slip Strike: the DSS Dodge skill as an Elenai dodge upgrade (plan 20261222-1500). Imports DSS types.
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.stamina.SlipStrike());
        }
        com.apocollis.aqtweaks.stamina.StaminaRegenPace.register();
        if (net.minecraftforge.fml.common.Loader.isModLoaded("dynamicstealth")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.dynamicstealth.StealthPerf.Events());
        }
        MinecraftForge.EVENT_BUS.register(new GaiaDamageHandler());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.potion.StunHandler());

        if (net.minecraftforge.fml.common.Loader.isModLoaded("thaumcraft")) {
            MinecraftForge.EVENT_BUS.register(new ThaumcraftModule());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.thaumcraft.VillagerKillWarp());
            ThaumcraftModule.enableVisBatterySubtypes();
            com.apocollis.aqtweaks.thaumcraft.studious.StudiousModule.init();
            if (net.minecraftforge.fml.common.Loader.isModLoaded("gamestages") && net.minecraftforge.fml.common.Loader.isModLoaded("incontrol")) {
                MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.thaumcraft.huntparty.HuntPartyHandler());
                if (net.minecraftforge.fml.common.Loader.isModLoaded("bewitchment")) {
                    // Home Watch: the cult takes a taglock and works a ritual (plan 20261223-0930). Imports Bewitchment types.
                    MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.thaumcraft.huntparty.HomeWatchHandler());
                }
            }
            MinecraftForge.EVENT_BUS.register(com.apocollis.aqtweaks.thaumcraft.ThaumcraftFocusHooks.class);
            com.apocollis.aqtweaks.thaumcraft.ThaumcraftFocusHooks.warnNerfedHealFocus();
            DeepCrystalGenerator.register();
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.thaumcraft.ThaumcraftTriggerTick());
            com.apocollis.aqtweaks.thaumadditions.ThaumAdditionsModule.init();
            if (net.minecraftforge.fml.common.Loader.isModLoaded("botania")) {
                com.apocollis.aqtweaks.thaumcraft.ManaRepairModule.init();
            }
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("traders")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.traders.TraderScheduler());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.traders.TraderLifetime());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.traders.TraderLeaving());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("bewitchment")) {
            MinecraftForge.EVENT_BUS.register(new BewitchmentRegistryHandler());
        }

        MinecraftForge.EVENT_BUS.register(new ComfortSystemHandler());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.comfort.home.HomeEvents());
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.titles.StructureTitleTracker());
        MinecraftForge.EVENT_BUS.register(RestedBonuses.class);
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.rtg.VillageLandHelper.Events());

        if (net.minecraftforge.fml.common.Loader.isModLoaded("astralsorcery")) {
            com.apocollis.aqtweaks.rtg.VillageAstralSmallShrineHandler.register();
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("simpledifficulty")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.simpledifficulty.SimpleDifficultyModule());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("animania")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.animania.AnimaniaModule());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("reskillable")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.reskillable.ReskillableModule());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.reskillable.RespiteHandler());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.reskillable.PerkToggleEvents());
            if (net.minecraftforge.fml.common.Loader.isModLoaded("customstartinggear")) {
                com.apocollis.aqtweaks.starter.StarterModule.register();
            }
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.reskillable.PerkWishlist());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.reskillable.StarterClassPerks());
            if (net.minecraftforge.fml.common.Loader.isModLoaded("dynamicstealth")) {
                MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.reskillable.PerkStealth());
            }
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("wearablebackpacks")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.backpacks.BackpackRightClickGuard());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("somnia")) {
            com.apocollis.aqtweaks.somnia.SomniaSleepHandler.init();
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("betterquesting")
                && net.minecraftforge.fml.common.Loader.isModLoaded("gamestages")) {
            com.apocollis.aqtweaks.questing.FactoryTaskGameStage.register();
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("stats_keeper")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.statskeeper.LifeElixirCapHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("randomportals")
                && net.minecraftforge.fml.common.Loader.isModLoaded("twilightforest")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.twilightforest.TfPortalLandingHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("twilightforest")
                && net.minecraftforge.fml.common.Loader.isModLoaded("thaumcraft")
                && net.minecraftforge.fml.common.Loader.isModLoaded("gamestages")
                && net.minecraftforge.fml.common.Loader.isModLoaded("thebetweenlands")
                && net.minecraftforge.fml.common.Loader.isModLoaded("contenttweaker")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.twilightforest.CarminiteReactorRitualHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("twilightforest")
                && net.minecraftforge.fml.common.Loader.isModLoaded("thaumcraft")
                && net.minecraftforge.fml.common.Loader.isModLoaded("thaumicaugmentation")
                && net.minecraftforge.fml.common.Loader.isModLoaded("gamestages")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.twilightforest.CarminiteReactorVoidBreachHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("twilightforest")
                && net.minecraftforge.fml.common.Loader.isModLoaded("thaumcraft")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.twilightforest.CarminiteReactorShellHintHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("gamestages")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.gamestages.DimensionVisitStages());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("gamestages")
                && net.minecraftforge.fml.common.Loader.isModLoaded("thaumcraft")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.gamestages.StageResearchBridge());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("gamestages")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.gamestages.ProgressionTriggerHandler());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.gamestages.StageAnnouncer());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.gamestages.StageHealthBonuses());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.gamestages.StageFeatherBonuses());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("gamestages")
                && net.minecraftforge.fml.common.Loader.isModLoaded("thaumcraft")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.gamestages.ResearchStageTriggers());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("randomportals")
                && net.minecraftforge.fml.common.Loader.isModLoaded("aether_legacy")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.aether.AetherPortalLandingHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("reccomplex")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.rtg.RcStructureVillageOverlapHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("rtg") && net.minecraftforge.fml.common.Loader.isModLoaded("reccomplex")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.rtg.spawnsite.SpawnSiteEvents());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("atum")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.atum.AtumStormGameplayHandler());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.atum.AtumWeatherSync());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.atum.AtumSandHandler());
        }

        // The Nether is vanilla, so its hazards register unconditionally.
        com.apocollis.aqtweaks.nether.NetherHazards.register();

        if (net.minecraftforge.fml.common.Loader.isModLoaded("aether_legacy")) {
            com.apocollis.aqtweaks.aether.AetherChannels.register();
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("twilightforest")) {
            com.apocollis.aqtweaks.twilightforest.LeyChannels.register();
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("theaurorian")) {
            com.apocollis.aqtweaks.hazard.HazardChannels.register(com.apocollis.aqtweaks.aurorian.MoonfrostState.CHANNEL);
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.aurorian.MoonfrostHandler());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.aurorian.MoonfrostSnowHandler());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("qualitytools")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.qualitytools.QualityToolsModule());
        }

        if (net.minecraftforge.fml.common.Loader.isModLoaded("simpletomb")) {
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.simpletomb.SimpleTombModule());
        }
    }

    public void postInit(FMLPostInitializationEvent event) {
        if (net.minecraftforge.fml.common.Loader.isModLoaded("effortlessbuilding")
                && ArcanaQuestTweaksConfig.ReskillableModuleConfig.building.disableReachUpgradeItems) {
            // Reach I/II/III replace the upgrade items. No creative tab means no creative listing and, since
            // Item.getSubItems adds nothing outside a tab, no JEI entry either.
            for (int i = 1; i <= 3; i++) {
                net.minecraft.item.Item item = net.minecraft.item.Item.REGISTRY.getObject(
                        new net.minecraft.util.ResourceLocation("effortlessbuilding", "reach_upgrade" + i));
                if (item != null) item.setCreativeTab(null);
            }
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("bewitchment")) {
            com.apocollis.aqtweaks.bewitchment.CanonSilver.register();
        }
        if (net.minecraftforge.fml.common.Loader.isModLoaded("qualitytools")) {
            com.apocollis.aqtweaks.qualitytools.QualityToolsModule.postInit();
        }
        // After InControl so PotentialSpawns last-per-class runs after it appends group-count rows.
        if (net.minecraftforge.fml.common.Loader.isModLoaded("incontrol")) {
            com.apocollis.aqtweaks.spawning.SpawnLayerFilter.enableStructureExemption();
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.spawning.ConditionShadow());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.spawning.RuleShadow());
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.spawning.SpawnRuleDecider());
            // After the decider (same priority, so registration order), so the trace shows what the decider left.
            MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.spawning.SpawnTraceHandler());
        }
        MinecraftForge.EVENT_BUS.register(new com.apocollis.aqtweaks.spawning.SpawnLayerFilter());
    }
}
