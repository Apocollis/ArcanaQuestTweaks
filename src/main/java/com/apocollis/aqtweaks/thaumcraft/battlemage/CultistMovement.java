package com.apocollis.aqtweaks.thaumcraft.battlemage;

import com.apocollis.aqtweaks.mixin.vanilla.AccessorEntityLivingNavigator;
import net.minecraft.entity.EntityLiving;

/** One call gives a cultist the guarded movement layer: {@code CultistMovement.install(entity, guard)}. */
public final class CultistMovement {

    private CultistMovement() {}

    /** Swaps the entity's ground navigator for a {@link GuardedNavigator}. Tasks fetch the navigator per call, so it takes effect at once. */
    public static void install(EntityLiving entity, GuardedNavigator.Guard guard) {
        if (entity.getNavigator() instanceof GuardedNavigator) {
            return;
        }
        ((AccessorEntityLivingNavigator) entity).aqtweaks$setNavigator(new GuardedNavigator(entity, entity.world, guard));
    }
}
