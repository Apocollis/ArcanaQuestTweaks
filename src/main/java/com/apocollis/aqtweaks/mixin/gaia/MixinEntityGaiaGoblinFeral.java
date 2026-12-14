package com.apocollis.aqtweaks.mixin.gaia;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import gaia.entity.monster.EntityGaiaGoblinFeral;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The bomber Feral Goblin explodes on any kill in Gaia (unlike a creeper); this keeps the fuse explosion only. */
@Mixin(value = EntityGaiaGoblinFeral.class, remap = false)
public abstract class MixinEntityGaiaGoblinFeral {

    @Shadow
    private void explode() {
    }

    @Redirect(
            method = "func_70645_a",
            at = @At(value = "INVOKE", target = "Lgaia/entity/monster/EntityGaiaGoblinFeral;explode()V", remap = false),
            remap = false)
    private void aqtweaks$noBlastOnDeath(EntityGaiaGoblinFeral self) {
        if (ArcanaQuestTweaksConfig.GrimoireOfGaiaConfig.feralGoblinExplodesOnDeath) {
            this.explode();
        }
    }
}
