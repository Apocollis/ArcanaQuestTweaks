package com.apocollis.aqtweaks.thaumcraft.praetor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.PraetorConfig;
import com.apocollis.aqtweaks.potion.Stun;
import com.apocollis.aqtweaks.thaumcraft.battlemage.AiTuning;
import com.apocollis.aqtweaks.thaumcraft.battlemage.BattlemageBlink;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The Praetor's ability layer. It owns no movement (mutex 0): the stock melee task keeps walking and hitting, and this
 * task only blinks, heals and fires foci on top of it, so a shot never replaces a swing.
 */
final class AIPraetorCombat extends EntityAIBase {

    private static final int CHECK_INTERVAL = 5;
    private static final double MELEE_REACH = 3.5D;

    private final EntityLiving e;
    private final PraetorState s;
    private final AiTuning ai;
    private final List<String> foci = new ArrayList<>();

    AIPraetorCombat(EntityLiving e, PraetorState s, AiTuning ai) {
        this.e = e;
        this.s = s;
        this.ai = ai;
        for (String id : PraetorConfig.rangedFoci) {
            if (id != null && !id.trim().isEmpty() && PraetorCasting.usable(id.trim())) {
                foci.add(id.trim());
            }
        }
        setMutexBits(0);
    }

    boolean hasFoci() {
        return !foci.isEmpty();
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase t = e.getAttackTarget();
        return PraetorConfig.enabled && t != null && t.isEntityAlive();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return shouldExecute();
    }

    @Override
    public void updateTask() {
        if (e.world.isRemote || e.ticksExisted % CHECK_INTERVAL != 0) {
            return;
        }
        EntityLivingBase target = e.getAttackTarget();
        if (target == null) {
            return;
        }
        s.heal.tick(e.ticksExisted);

        PraetorPlanner.Input in = new PraetorPlanner.Input();
        in.dist = e.getDistance(target);
        in.los = e.getEntitySenses().canSee(target);
        in.healthFraction = e.getMaxHealth() > 0.0F ? e.getHealth() / e.getMaxHealth() : 1.0D;
        in.shieldUp = PraetorShield.active() && e.getAbsorptionAmount() > 0.0F;
        in.blinkReady = s.blinkReady();
        in.repositionDue = e.ticksExisted - s.lastBlinkTick >= PraetorConfig.repositionIntervalTicks;
        in.healCharges = PraetorCasting.usable("heal_self") ? s.heal.charges() : 0;
        in.stunned = Stun.isStunned(e);
        in.roll = e.getRNG().nextDouble();

        EntityLivingBase shot = pickShotTarget(target);
        String focus = nextFocus();
        if (shot != null && focus != null) {
            in.castDist = e.getDistance(shot);
            in.castLos = e.getEntitySenses().canSee(shot);
            in.castReady = e.ticksExisted >= s.nextCastTick && e.ticksExisted >= s.focusReadyAt.getOrDefault(focus, 0L);
        }

        PraetorPlanner.Tuning t = new PraetorPlanner.Tuning();
        t.castMin = PraetorConfig.castMinRange;
        t.castMax = Math.max(PraetorConfig.castMinRange + 1.0D, PraetorConfig.castMaxRange);
        t.meleeReach = MELEE_REACH;
        t.healFraction = PraetorConfig.healHealthFraction;
        t.escapeFraction = PraetorConfig.escapeHealthFraction;
        t.strikeChance = PraetorConfig.strikeBlinkChance;
        PraetorPlanner.Plan plan = PraetorPlanner.decide(in, t);

        switch (plan.move) {
            case HEAL:
                if (PraetorCasting.cast(e, "heal_self", e, ai, PraetorCasting.power()) >= 0) {
                    s.heal.spend(e.ticksExisted);
                }
                break;
            case ESCAPE_BLINK:
                BattlemageBlink.blinkAway(s, target, ai);
                break;
            case STRIKE_BLINK:
                BattlemageBlink.blinkToRange(s, target, ai, 1.2D, 2.0D);
                break;
            case REPOSITION_BLINK:
                BattlemageBlink.blinkToRange(s, target, ai, t.castMin + 2.0D, Math.max(t.castMin + 3.0D, t.castMax - 4.0D));
                break;
            default:
                break;
        }
        if (plan.cast && shot != null && focus != null) {
            int cd = PraetorCasting.cast(e, focus, shot, ai, PraetorCasting.power());
            if (cd >= 0) {
                s.focusReadyAt.put(focus, (long) e.ticksExisted + cd);
                s.nextCastTick = e.ticksExisted + PraetorConfig.castGapTicks;
                s.nextFocus = (s.nextFocus + 1) % foci.size();
            }
        }
    }

    private String nextFocus() {
        return foci.isEmpty() ? null : foci.get(s.nextFocus % foci.size());
    }

    /** The attack target when it is in the cast band, otherwise the nearest other player in the band that it can see. */
    private EntityLivingBase pickShotTarget(EntityLivingBase target) {
        double min = PraetorConfig.castMinRange;
        double max = Math.max(min + 1.0D, PraetorConfig.castMaxRange);
        double d = e.getDistance(target);
        if (d >= min && d <= max) {
            return target;
        }
        EntityPlayer best = null;
        double bestD = Double.MAX_VALUE;
        for (EntityPlayer p : e.world.playerEntities) {
            if (p == target || p.isCreative() || p.isSpectator() || !p.isEntityAlive()) {
                continue;
            }
            double pd = e.getDistance(p);
            if (pd >= min && pd <= max && pd < bestD && e.getEntitySenses().canSee(p)) {
                best = p;
                bestD = pd;
            }
        }
        return best != null ? best : target;
    }
}
