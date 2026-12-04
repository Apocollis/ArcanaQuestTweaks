package com.apocollis.aqtweaks.thaumcraft.praetor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.PraetorConfig;
import com.apocollis.aqtweaks.thaumcraft.battlemage.AiTuning;
import com.apocollis.aqtweaks.thaumcraft.battlemage.BlinkHost;
import com.apocollis.aqtweaks.thaumcraft.battlemage.BypassController;
import com.apocollis.aqtweaks.thaumcraft.battlemage.HealBudget;
import com.apocollis.aqtweaks.thaumcraft.battlemage.ShieldModel;
import net.minecraft.entity.EntityLiving;

import java.util.HashMap;
import java.util.Map;

/** Everything one Praetor remembers between checks. Not saved: a reload starts it fresh (full heal charges, blink ready). */
final class PraetorState implements BlinkHost {

    final EntityLiving entity;
    final HealBudget heal;
    final ShieldModel shield;
    final Map<String, Long> focusReadyAt = new HashMap<>();
    final BypassController bypass = new BypassController();
    final AiTuning ai;
    long blinkReadyAt;
    long lastBlinkTick;
    long nextCastTick;
    int hazardRetryAt;
    boolean hazardWarned;
    int nextFocus;

    PraetorState(EntityLiving entity, AiTuning ai) {
        this.entity = entity;
        this.ai = ai;
        this.heal = new HealBudget(PraetorConfig.healCharges, PraetorConfig.healRegenTicks);
        this.shield = new ShieldModel(ai.shieldRechargeIntervalTicks, ai.shieldBreakWaitTicks, ai.shieldResumeFraction);
    }

    @Override
    public EntityLiving blinkEntity() {
        return entity;
    }

    @Override
    public boolean blinkReady() {
        return entity.ticksExisted >= blinkReadyAt;
    }

    @Override
    public void setBlinkReadyAt(long tick) {
        this.blinkReadyAt = tick;
    }

    @Override
    public int effectiveBlinkCooldown(AiTuning ai) {
        return PraetorConfig.blinkCooldownTicks;
    }

    @Override
    public void noteBlink() {
        this.lastBlinkTick = entity.ticksExisted;
    }
}
