package com.apocollis.aqtweaks.mixin.lycanitesmobs;

import com.apocollis.aqtweaks.spawning.LycanitesAttributeHooks;
import com.lycanitesmobs.core.entity.BaseCreatureEntity;
import net.minecraft.entity.EntityLiving;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BaseCreatureEntity.class, remap = false)
public abstract class MixinBaseCreatureEntity {

    /** Lycanites resets every attribute here; put the spawn-rule stat modifiers back on top. */
    @Inject(method = "applyDynamicAttributes", at = @At("RETURN"), remap = false)
    private void aqtweaks$reapplySpawnRuleStats(CallbackInfo ci) {
        LycanitesAttributeHooks.reapply((EntityLiving) (Object) this);
    }
}
