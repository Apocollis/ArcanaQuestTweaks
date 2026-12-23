package com.apocollis.aqtweaks.combat;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.CritConfig;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DssWeaponConfig;
import com.apocollis.aqtweaks.reskillable.PerkAccess;
import com.apocollis.aqtweaks.reskillable.ReskillableBonuses;
import com.apocollis.aqtweaks.stamina.StaminaModule;
import com.apocollis.aqtweaks.stamina.StaminaModule.WeaponType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Melee crits by chance instead of by jumping (plan 20261222-1900). Runs at LOW so other mods may still force a crit.
 * A hit rolls the category chance (plus Keen Edge); on success the result is ALLOW with the category multiplier, and a
 * vanilla jump crit that does not win the roll is DENY (unless Allow Vanilla Jump Crit). During a dual wield swing the
 * offhand weapon is the main-slot weapon, so it rolls its own category.
 */
public final class CritHandler {

    /** Extra crit chance for this hit (Slip Strike); set by the DSS module when it is present, else null. */
    public static volatile java.util.function.ToDoubleBiFunction<EntityPlayer, net.minecraft.entity.Entity> slipStrikeCritBonus;

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onCrit(CriticalHitEvent event) {
        if (!CritConfig.enableCritRework) return;
        EntityPlayer player = event.getEntityPlayer();
        if (player == null || player.world.isRemote || player instanceof FakePlayer) return;
        if (!(event.getTarget() instanceof EntityLivingBase)) return;

        boolean vanilla = event.isVanillaCritical();
        boolean mayCrit = !(CritConfig.blockedWhileSprinting && player.isSprinting())
                && !(CritConfig.needsFullCooldown
                        && player.getCooledAttackStrength(0.5F) <= (float) DssWeaponConfig.attackReadyThreshold);
        if (!mayCrit) {
            if (vanilla) event.setResult(Event.Result.DENY);
            return;
        }

        ItemStack held = player.getHeldItemMainhand();
        WeaponType type = held.isEmpty() ? WeaponType.NONE : StaminaModule.getWeaponType(held);
        double base;
        double mult;
        switch (type) {
            case LIGHT:
                base = CritConfig.chanceLight;
                mult = CritConfig.multiplierLight;
                break;
            case MEDIUM:
                base = CritConfig.chanceMedium;
                mult = CritConfig.multiplierMedium;
                break;
            case HEAVY:
                base = CritConfig.chanceHeavy;
                mult = CritConfig.multiplierHeavy;
                break;
            default:
                base = CritConfig.chanceUnarmed;
                mult = CritConfig.multiplierUnarmed;
                break;
        }
        boolean keen = PerkAccess.has(player, "aqtweaks:keen_edge");
        int attackLevel = keen ? ReskillableBonuses.skillLevel(player, "attack") : 0;
        java.util.function.ToDoubleBiFunction<EntityPlayer, net.minecraft.entity.Entity> slip = slipStrikeCritBonus;
        if (slip != null) base += slip.applyAsDouble(player, event.getTarget());
        double chance = CritMath.chance(base, keen, attackLevel, CritConfig.keenEdgePerAttackLevel,
                CritConfig.chanceCap);
        if (CritMath.rolls(chance, player.getRNG().nextDouble())) {
            event.setResult(Event.Result.ALLOW);
            event.setDamageModifier((float) CritMath.multiplier(mult, keen, CritConfig.keenEdgeBonusMultiplier));
        } else if (vanilla && !CritConfig.allowVanillaJumpCrit) {
            event.setResult(Event.Result.DENY);
        }
    }
}
