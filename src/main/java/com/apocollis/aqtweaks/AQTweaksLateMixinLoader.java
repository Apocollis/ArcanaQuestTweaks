package com.apocollis.aqtweaks;

import net.minecraftforge.fml.common.Loader;
import zone.rong.mixinbooter.ILateMixinLoader;

import java.util.Arrays;
import java.util.List;

public class AQTweaksLateMixinLoader implements ILateMixinLoader {
    @Override
    public List<String> getMixinConfigs() {
        return Arrays.asList(
                "mixins.aqtweaks.json",
                "mixins.aqtweaks.vanilla.json",
                "mixins.aqtweaks.grapple.json",
                "mixins.aqtweaks.dss.json",
                "mixins.aqtweaks.elenaidodge.json",
                "mixins.aqtweaks.baubles.json",
                "mixins.aqtweaks.toughnessbar.json",
                "mixins.aqtweaks.astral.json",
                "mixins.aqtweaks.bewitchment.json",
                "mixins.aqtweaks.mysticalworld.json",
                "mixins.aqtweaks.biomesoplenty.json",
                "mixins.aqtweaks.da.json",
                "mixins.aqtweaks.depthsupdate.json",
                "mixins.aqtweaks.gaia.json",
                "mixins.aqtweaks.effortlessbuilding.json",
                "mixins.aqtweaks.thaumcraft.json",
                "mixins.aqtweaks.simpledifficulty.json",
                "mixins.aqtweaks.rustic.json",
                "mixins.aqtweaks.animania.json",
                "mixins.aqtweaks.somnia.json",
                "mixins.aqtweaks.incontrol.json",
                "mixins.aqtweaks.bettermineshafts.json",
                "mixins.aqtweaks.randomportals.json",
                "mixins.aqtweaks.chisel.json",
                "mixins.aqtweaks.recipestages.json",
                "mixins.aqtweaks.qualitytools.json",
                "mixins.aqtweaks.botania.json",
                "mixins.aqtweaks.embers.json",
                "mixins.aqtweaks.playerrevive.json",
                "mixins.aqtweaks.prospectus.json",
                "mixins.aqtweaks.simpletomb.json",
                "mixins.aqtweaks.treechopper.json",
                "mixins.aqtweaks.sereneseasons.json",
                "mixins.aqtweaks.libraryex.json",
                "mixins.aqtweaks.geographicraft.json",
                "mixins.aqtweaks.atum.json",
                "mixins.aqtweaks.aurorian.json",
                "mixins.aqtweaks.dsurround.json",
                "mixins.aqtweaks.mdecore.json",
                "mixins.aqtweaks.solcarrot.json",
                "mixins.aqtweaks.travelerstitles.json",
                "mixins.aqtweaks.spartanweaponry.json",
                "mixins.aqtweaks.smarthud.json",
                "mixins.aqtweaks.reskillable.json",
                "mixins.aqtweaks.lycanitesmobs.json");
    }

    @Override
    public boolean shouldMixinConfigQueue(String mixinConfig) {
        if ("mixins.aqtweaks.geographicraft.json".equals(mixinConfig)) {
            return Loader.isModLoaded("geographicraft");
        }
        if ("mixins.aqtweaks.atum.json".equals(mixinConfig)) {
            return Loader.isModLoaded("atum");
        }
        if ("mixins.aqtweaks.aurorian.json".equals(mixinConfig)) {
            return Loader.isModLoaded("theaurorian");
        }
        if ("mixins.aqtweaks.dsurround.json".equals(mixinConfig)) {
            return Loader.isModLoaded("dsurround");
        }
        if ("mixins.aqtweaks.mdecore.json".equals(mixinConfig)) {
            return Loader.isModLoaded("mdecore");
        }
        if ("mixins.aqtweaks.solcarrot.json".equals(mixinConfig)) {
            return Loader.isModLoaded("solcarrot");
        }
        if ("mixins.aqtweaks.travelerstitles.json".equals(mixinConfig)) {
            return Loader.isModLoaded("travelerstitles");
        }
        if ("mixins.aqtweaks.spartanweaponry.json".equals(mixinConfig)) {
            return Loader.isModLoaded("spartanweaponry");
        }
        if ("mixins.aqtweaks.smarthud.json".equals(mixinConfig)) {
            return Loader.isModLoaded("smarthud");
        }
        if ("mixins.aqtweaks.reskillable.json".equals(mixinConfig)) {
            return Loader.isModLoaded("reskillable");
        }
        if ("mixins.aqtweaks.lycanitesmobs.json".equals(mixinConfig)) {
            return Loader.isModLoaded("lycanitesmobs");
        }
        return true;
    }
}
