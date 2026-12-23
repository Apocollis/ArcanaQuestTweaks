package com.apocollis.aqtweaks.mixin;

import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes the swing cooldown counter (dual wield swaps it around the offhand attack, plan 20261222-1700). */
@Mixin(EntityLivingBase.class)
public interface AccessorEntityLivingBaseSwing {

    @Accessor("ticksSinceLastSwing")
    int aqtweaks$getTicksSinceLastSwing();

    @Accessor("ticksSinceLastSwing")
    void aqtweaks$setTicksSinceLastSwing(int ticks);
}
