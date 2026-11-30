package com.apocollis.aqtweaks.thaumcraft.praetor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.PraetorConfig;
import com.apocollis.aqtweaks.qualitytools.QualityNbt;
import com.apocollis.aqtweaks.qualitytools.QualityStamp;
import com.apocollis.aqtweaks.thaumcraft.battlemage.BattlemageDrops;
import com.apocollis.aqtweaks.thaumcraft.battlemage.DropRules;
import com.apocollis.aqtweaks.thaumcraft.battlemage.FocusDef;
import com.apocollis.aqtweaks.thaumcraft.battlemage.FocusLibrary;
import com.apocollis.aqtweaks.thaumcraft.battlemage.TierDef;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashSet;
import java.util.Set;

/** The Praetor's extra drops on a player kill. The stock rare loot bag is Thaumcraft's own and is left alone. */
final class PraetorDrops {

    private static final Logger LOG = LogManager.getLogger("AQTweaks-Praetor");
    private static final String[] ARMOR = {
            "thaumcraft:crimson_praetor_helm", "thaumcraft:crimson_praetor_chest",
            "thaumcraft:crimson_praetor_legs", "thaumcraft:crimson_boots"};
    private static final String GRAIN = "thaumicwonders:primordial_grain";
    private static final String SEED = "thaumcraft:void_seed";
    private static final Set<String> MISSING_LOGGED = new HashSet<>();

    private PraetorDrops() {}

    static void onDrops(EntityLivingBase e, LivingDropsEvent event) {
        if (!event.isRecentlyHit()) {
            return;
        }
        PraetorDropRoller.Params p = params();
        PraetorDropRoller.Plan plan = PraetorDropRoller.roll(e.getRNG(), event.getLootingLevel(), p);
        for (PraetorDropRoller.Piece piece : plan.pieces) {
            Item item = item(ARMOR[piece.slot]);
            if (item == null || item == net.minecraft.init.Items.AIR) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            condition(stack, piece);
            add(e, event, stack);
        }
        stackOf(GRAIN, plan.grain, e, event);
        stackOf(SEED, plan.seeds, e, event);
        fociDrops(e, event);
        baubleDrop(e, event);
    }

    /** Two of the Praetor's equipped foci, picked at random (no Looting), cloned from the library like the mages' foci drops. */
    private static void fociDrops(EntityLivingBase e, LivingDropsEvent event) {
        java.util.List<FocusDef> defs = new java.util.ArrayList<>();
        for (String id : PraetorConfig.dropFoci) {
            FocusDef def = id == null ? null : FocusLibrary.data().focus(id.trim());
            if (def != null) {
                defs.add(def);
            }
        }
        for (int idx : PraetorDropRoller.pickDistinct(e.getRNG(), defs.size(), PraetorConfig.fociDropped)) {
            ItemStack stack = BattlemageDrops.focusStack(defs.get(idx));
            if (!stack.isEmpty()) {
                add(e, event, stack);
            }
        }
    }

    /** One runic shielding bauble from the Battlemage list (weighted), no Looting. */
    private static void baubleDrop(EntityLivingBase e, LivingDropsEvent event) {
        TierDef tier = FocusLibrary.data().tier(PraetorConfig.baubleListTier);
        if (tier == null || tier.baubleDrops.isEmpty() || e.getRNG().nextDouble() >= PraetorConfig.baubleDropChance) {
            return;
        }
        double[] w = new double[tier.baubleDrops.size()];
        for (int i = 0; i < w.length; i++) {
            w[i] = tier.baubleDrops.get(i).weight;
        }
        for (int idx : DropRules.pickDistinct(w, 1, e.getRNG())) {
            ItemStack stack = BattlemageDrops.build(tier.baubleDrops.get(idx));
            if (!stack.isEmpty()) {
                add(e, event, stack);
            }
        }
    }

    private static void stackOf(String id, int count, EntityLivingBase e, LivingDropsEvent event) {
        Item item = item(id);
        if (item != null && count > 0) {
            add(e, event, new ItemStack(item, count));
        }
    }

    private static void add(EntityLivingBase e, LivingDropsEvent event, ItemStack stack) {
        EntityItem drop = new EntityItem(e.world, e.posX, e.posY + 0.5D, e.posZ, stack);
        drop.setDefaultPickupDelay();
        event.getDrops().add(drop);
    }

    /** Broken: dark gray, a few points left. Worn: gray wear, low durability. Plain: no quality tag, about half durability. */
    private static void condition(ItemStack stack, PraetorDropRoller.Piece piece) {
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return;
        }
        boolean quality = QualityStamp.enabled();
        int remaining;
        switch (piece.condition) {
            case BROKEN:
                if (quality) {
                    QualityNbt.applyUniqueColor(stack, QualityNbt.COLOR_DARK_GRAY);
                }
                remaining = PraetorConfig.brokenRemainingPoints;
                break;
            case WORN:
                if (quality && QualityNbt.applyUniqueColor(stack, QualityNbt.COLOR_GRAY)) {
                    QualityNbt.setWearFlag(stack, true);
                }
                remaining = (int) Math.round(max * piece.wornFraction);
                break;
            default:
                remaining = (int) Math.round(max * (PraetorConfig.plainPercent / 100.0D));
                break;
        }
        remaining = Math.max(1, Math.min(max, remaining));
        stack.setItemDamage(max - remaining);
    }

    private static PraetorDropRoller.Params params() {
        PraetorDropRoller.Params p = new PraetorDropRoller.Params();
        p.pieces = ARMOR.length;
        p.pieceChance = PraetorConfig.pieceChance;
        p.lootingPieceBonus = PraetorConfig.lootingPieceBonus;
        p.brokenShare = PraetorConfig.brokenShare;
        p.wornShare = PraetorConfig.wornShare;
        p.wornMinPercent = PraetorConfig.wornMinPercent;
        p.wornMaxPercent = PraetorConfig.wornMaxPercent;
        p.seedMin = PraetorConfig.voidSeedMin;
        p.seedMax = Math.max(PraetorConfig.voidSeedMin, PraetorConfig.voidSeedMax);
        p.lootingSeedMaxBonus = PraetorConfig.lootingSeedMaxBonus;
        p.grainCount = PraetorConfig.grainCount;
        p.lootingGrainChance = PraetorConfig.lootingGrainChance;
        return p;
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == net.minecraft.init.Items.AIR) {
            if (MISSING_LOGGED.add(id)) {
                LOG.warn("Praetor drop item {} is not registered; skipped", id);
            }
            return null;
        }
        return item;
    }
}
