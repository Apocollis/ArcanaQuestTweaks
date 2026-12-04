package com.apocollis.aqtweaks.thaumcraft.praetor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.PraetorConfig;
import com.apocollis.aqtweaks.thaumcraft.battlemage.BattlemageBlink;
import com.apocollis.aqtweaks.thaumcraft.battlemage.FocusLibrary;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import thaumcraft.common.entities.ai.combat.AILongRangeAttack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Holds the Thaumcraft-typed Praetor code so {@link PraetorEvents} loads safely without the parent. */
final class PraetorRouter {

    private static final Logger LOG = LogManager.getLogger("AQTweaks-Praetor");
    private static final Map<Entity, PraetorState> STATES = Collections.synchronizedMap(new WeakHashMap<>());

    private PraetorRouter() {}

    /** Server, once per Praetor instance: swap the stock orb attack for the foci and add the ability task and the shield. */
    static void attach(EntityLiving e) {
        if (!PraetorConfig.enabled || STATES.containsKey(e)) {
            return;
        }
        com.apocollis.aqtweaks.thaumcraft.battlemage.AiTuning ai = FocusLibrary.data().aiFor(1, null);
        PraetorState state = new PraetorState(e, ai);
        AIPraetorCombat brain = new AIPraetorCombat(e, state, ai);
        STATES.put(e, state);
        if (brain.hasFoci()) {
            removeStockOrb(e.tasks);
        } else {
            LOG.warn("No Praetor ranged focus resolved ({}); the stock orb attack is kept", java.util.Arrays.toString(PraetorConfig.rangedFoci));
        }
        e.tasks.addTask(2, brain);
        PraetorShield.initFull(e);
    }

    private static void removeStockOrb(EntityAITasks tasks) {
        List<EntityAIBase> drop = new ArrayList<>();
        for (EntityAITasks.EntityAITaskEntry entry : tasks.taskEntries) {
            if (entry.action instanceof AILongRangeAttack) {
                drop.add(entry.action);
            }
        }
        for (EntityAIBase a : drop) {
            tasks.removeTask(a);
        }
    }

    static void tick(EntityLivingBase living) {
        PraetorState s = STATES.get(living);
        if (s != null) {
            PraetorShield.tick(s);
            if (PraetorConfig.hazardEscape && living instanceof EntityLiving && living.ticksExisted % PraetorHazard.CHECK_INTERVAL == 0) {
                hazardEscape((EntityLiving) living, s);
            }
            if (PraetorConfig.bypassBlink && living instanceof EntityLiving) {
                bypass((EntityLiving) living, s);
            }
        }
    }

    /** Blink past a hazard, short wall, liquid stretch or gap on the way to the target instead of walking into it. */
    private static void bypass(EntityLiving e, PraetorState s) {
        EntityLivingBase target = e.getAttackTarget();
        if (!e.isEntityAlive()) {
            return;
        }
        boolean approaching = false;
        if (target != null) {
            double dist = e.getDistance(target);
            boolean los = e.getEntitySenses().canSee(target);
            approaching = !los || dist < PraetorConfig.castMinRange || dist > PraetorConfig.castMaxRange;
        }
        double hp = e.getMaxHealth() > 0.0F ? e.getHealth() / e.getMaxHealth() : 1.0D;
        s.bypass.tick(s, target, s.ai, approaching, hp, PraetorConfig.escapeHealthFraction);
    }

    /** In lava, fire, magma, cactus or with the head under a liquid: teleport to the nearest safe spot, ignoring the blink cooldown. */
    private static void hazardEscape(EntityLiving e, PraetorState s) {
        if (e.ticksExisted < s.hazardRetryAt || !e.isEntityAlive()) {
            return;
        }
        net.minecraft.world.World w = e.world;
        net.minecraft.util.math.BlockPos feet = new net.minecraft.util.math.BlockPos(e.posX, e.posY + 0.1D, e.posZ);
        net.minecraft.util.math.BlockPos head = new net.minecraft.util.math.BlockPos(e.posX, e.posY + e.getEyeHeight(), e.posZ);
        net.minecraft.block.Block at = w.getBlockState(feet).getBlock();
        net.minecraft.block.Block below = w.getBlockState(feet.down()).getBlock();
        boolean inFire = w.getBlockState(feet).getMaterial() == net.minecraft.block.material.Material.FIRE
                || w.getBlockState(head).getMaterial() == net.minecraft.block.material.Material.FIRE;
        boolean magmaCactus = at == net.minecraft.init.Blocks.CACTUS || at == net.minecraft.init.Blocks.MAGMA
                || below == net.minecraft.init.Blocks.MAGMA;
        boolean headInLiquid = w.getBlockState(head).getMaterial().isLiquid();
        boolean feetInBadFluid = badFluidOrTrap(w.getBlockState(feet), e.isImmuneToFire());
        if (!PraetorHazard.inHazard(e.isInLava(), inFire, magmaCactus, headInLiquid, feetInBadFluid, e.isImmuneToFire())) {
            return;
        }
        if (BattlemageBlink.unstick(e, PraetorConfig.hazardEscapeRadius)) {
            s.hazardRetryAt = 0;
            s.bypass.noteEscape(e.ticksExisted);
        } else {
            s.hazardRetryAt = e.ticksExisted + PraetorHazard.RETRY_TICKS;
            if (!s.hazardWarned) {
                s.hazardWarned = true;
                LOG.warn("Praetor at {} is in a hazard and found no safe spot within {} blocks", e.getPosition(), PraetorConfig.hazardEscapeRadius);
            }
        }
    }

    /**
     * A liquid other than plain water: lava (only if it can burn), Liquid Death and other modded fluids. Fluid blocks are
     * matched by type, not material, because Biomes O' Plenty's quicksand uses {@code Material.WATER}.
     */
    private static boolean badFluidOrTrap(net.minecraft.block.state.IBlockState state, boolean fireImmune) {
        net.minecraft.block.Block b = state.getBlock();
        if (b == net.minecraft.init.Blocks.WATER || b == net.minecraft.init.Blocks.FLOWING_WATER) {
            return false;
        }
        net.minecraft.block.material.Material m = state.getMaterial();
        if (m == net.minecraft.block.material.Material.LAVA) {
            return !fireImmune;
        }
        return m.isLiquid() || b instanceof net.minecraftforge.fluids.IFluidBlock;
    }

    static void hurt(EntityLivingBase living, LivingHurtEvent event) {
        PraetorShield.onHurt(living, event);
    }
}
