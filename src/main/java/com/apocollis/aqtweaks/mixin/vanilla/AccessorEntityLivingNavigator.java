package com.apocollis.aqtweaks.mixin.vanilla;

import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathNavigate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets {@code CultistMovement} swap a cultist's navigator for the guarded one (vanilla field, no Thaumcraft import). */
@Mixin(EntityLiving.class)
public interface AccessorEntityLivingNavigator {

    @Accessor("navigator")
    void aqtweaks$setNavigator(PathNavigate navigator);
}
