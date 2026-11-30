package com.apocollis.aqtweaks.thaumcraft.battlemage;

import net.minecraft.entity.EntityLiving;

/** What {@link BattlemageBlink} needs from an entity that blinks: the body and the shared blink cooldown. */
public interface BlinkHost {

    /** The entity that teleports (the host itself). */
    EntityLiving blinkEntity();

    boolean blinkReady();

    void setBlinkReadyAt(long tick);

    /** Cooldown to apply after a blink, in ticks (a phase may shorten it). */
    int effectiveBlinkCooldown(AiTuning ai);

    /** Called after a successful blink (phase, strike bookkeeping). */
    void noteBlink();
}
