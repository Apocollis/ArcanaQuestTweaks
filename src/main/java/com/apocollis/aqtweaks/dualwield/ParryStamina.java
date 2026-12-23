package com.apocollis.aqtweaks.dualwield;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DualWieldConfig;
import com.apocollis.aqtweaks.stamina.StaminaFeathers;
import com.elenai.elenaidodge2.api.FeathersHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Parry stamina (plan 20261222-1700): a parrying dagger parry is free to hold and costs a flat amount for every attack
 * it parries. Runs before Spartan's own handler (NORMAL): when the guard cannot be paid it is dropped, so Spartan's
 * handler (which needs an active hand) lets the hit land and none of its side effects happen.
 */
public final class ParryStamina {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttack(LivingAttackEvent event) {
        if (!DualWieldConfig.enableParryCost) return;
        EntityLivingBase victim = event.getEntityLiving();
        if (!(victim instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) victim;
        if (player instanceof FakePlayer || player.capabilities.isCreativeMode || player.isSpectator()) return;
        if (!player.isHandActive()) return;
        ItemStack active = player.getActiveItemStack();
        if (active.isEmpty() || !SpartanBlocking.parries(active.getItem())) return;
        if (!qualifies(event.getSource())) return;
        if (player.hurtResistantTime > player.maxHurtResistantTime / 2) return; // would not register as a hit
        int cost = DualWieldConfig.parryHitCost;
        if (cost <= 0 || StaminaFeathers.hasEnoughStamina(player, cost)) {
            if (cost > 0) StaminaFeathers.decreaseFeathers(player, cost);
            return;
        }
        if (DualWieldConfig.parryDrainsRemaining) {
            int usable = (FeathersHelper.getFeatherLevel(player) - StaminaFeathers.getWeight(player))
                    + StaminaFeathers.getAbsorptionFeathers(player);
            if (usable > 0) StaminaFeathers.decreaseFeathers(player, usable);
        }
        player.resetActiveHand();
    }

    /** Mirrors Spartan's test for a parried melee hit: an attacker, and not an explosion, fire, magic, projectile or unblockable. */
    static boolean qualifies(DamageSource source) {
        return source != null && source.getTrueSource() != null && !source.isExplosion() && !source.isFireDamage()
                && !source.isMagicDamage() && !source.isProjectile() && !source.isUnblockable();
    }
}
