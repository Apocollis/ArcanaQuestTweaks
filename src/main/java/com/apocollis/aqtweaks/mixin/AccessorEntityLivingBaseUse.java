package com.apocollis.aqtweaks.mixin;

import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes the use count of the active item (Live Spark's charge speed, plan 20261222-2300). */
@Mixin(EntityLivingBase.class)
public interface AccessorEntityLivingBaseUse {

    @Accessor("activeItemStackUseCount")
    int aqtweaks$getUseCount();

    @Accessor("activeItemStackUseCount")
    void aqtweaks$setUseCount(int count);
}
