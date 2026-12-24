package com.apocollis.aqtweaks.dualwield;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DualWieldConfig;
import com.apocollis.aqtweaks.dualwield.OffhandRules.Cat;
import com.apocollis.aqtweaks.reskillable.PerkAccess;
import com.apocollis.aqtweaks.stamina.StaminaModule;
import com.apocollis.aqtweaks.stamina.StaminaModule.WeaponType;
import com.google.common.collect.Multimap;
import java.util.Collection;
import java.util.Locale;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;

/** Stack and player level dual wield rules shared by both sides (plan 20261222-1700). */
public final class DualWield {

    /** What a right-click on this offhand item normally starts: a throw charge or a parry. */
    public enum Kind {
        NONE, THROW, PARRY
    }

    private DualWield() {}

    private static boolean listed(String[] names, ItemStack stack) {
        if (names == null || names.length == 0 || stack.getItem().getRegistryName() == null) return false;
        String id = stack.getItem().getRegistryName().toString();
        for (String n : names) {
            if (id.equals(n)) return true;
        }
        return false;
    }

    private static boolean actionBlocked(String[] actions, ItemStack stack) {
        if (actions == null) return false;
        String name = stack.getItemUseAction().name().toUpperCase(Locale.ROOT);
        for (String a : actions) {
            if (a != null && a.trim().toUpperCase(Locale.ROOT).equals(name)) return true;
        }
        return false;
    }

    public static Kind kindOf(ItemStack stack) {
        if (stack.isEmpty()) return Kind.NONE;
        if (SpartanBlocking.parries(stack.getItem())) return Kind.PARRY;
        if (StaminaModule.isThrowingWeapon(stack)) return Kind.THROW;
        return Kind.NONE;
    }

    public static Cat catOf(ItemStack stack) {
        if (stack.isEmpty() || listed(DualWieldConfig.blockedItems, stack)) return Cat.NONE;
        WeaponType t = StaminaModule.getWeaponType(stack);
        switch (t) {
            case LIGHT:
                return Cat.LIGHT;
            case MEDIUM:
                return Cat.MEDIUM;
            case HEAVY:
                return Cat.HEAVY;
            default:
                return listed(DualWieldConfig.eligibleItems, stack) ? Cat.LIGHT : Cat.NONE;
        }
    }

    /** The offhand item may be used for the offhand attack: a weapon, not a shield, not a bow or food. */
    public static boolean offhandUsable(EntityPlayer player, ItemStack off) {
        if (off.isEmpty() || off.getItem().isShield(off, player)) return false;
        if (catOf(off) == Cat.NONE) return false;
        return kindOf(off) != Kind.NONE || !actionBlocked(DualWieldConfig.offhandBlockedUseActions, off);
    }

    /** The main hand holds a weapon whose own right-click does not need the offhand (throwables and parries do not count). */
    public static boolean mainUsable(ItemStack main) {
        if (catOf(main) == Cat.NONE) return false;
        return kindOf(main) != Kind.NONE || !actionBlocked(DualWieldConfig.mainHandBlockedUseActions, main);
    }

    public static boolean hasTwinBlades(EntityPlayer player) {
        return PerkAccess.has(player, "aqtweaks:twin_blades");
    }

    /** True when the player's two hands form a dual wield pair under the config and perks. */
    public static boolean eligiblePair(EntityPlayer player) {
        if (!DualWieldConfig.enable || player == null || player.isSpectator()) return false;
        ItemStack main = player.getHeldItemMainhand();
        ItemStack off = player.getHeldItemOffhand();
        if (!mainUsable(main) || !offhandUsable(player, off)) return false;
        Cat mainCat = catOf(main);
        Cat offCat = catOf(off);
        // The perk lookup only matters for a medium offhand weapon that needs it.
        boolean twin = offCat == Cat.MEDIUM && DualWieldConfig.mediumNeedsPerk && hasTwinBlades(player);
        return OffhandRules.pairAllowed(mainCat, offCat, twin, DualWieldConfig.mediumNeedsPerk,
                OffhandRules.parseCat(DualWieldConfig.maxMainHandCategory, Cat.MEDIUM));
    }

    /**
     * Why a right-click with a weapon in the offhand does not dual wield, for the action bar notice. NONE when the pair
     * is allowed or when this is not an attempt to dual wield (no weapon in either hand, a throwable or parrying
     * offhand whose own right-click applies, an offhand use action that is blocked such as a bow or food).
     */
    public static OffhandRules.Deny deniedReason(EntityPlayer player) {
        if (!DualWieldConfig.enable || player == null || player.isSpectator()) return OffhandRules.Deny.NONE;
        ItemStack main = player.getHeldItemMainhand();
        ItemStack off = player.getHeldItemOffhand();
        if (!mainUsable(main) || !offhandUsable(player, off) || kindOf(off) != Kind.NONE) return OffhandRules.Deny.NONE;
        Cat offCat = catOf(off);
        boolean twin = offCat == Cat.MEDIUM && DualWieldConfig.mediumNeedsPerk && hasTwinBlades(player);
        OffhandRules.Deny d = OffhandRules.denyReason(catOf(main), offCat, twin, DualWieldConfig.mediumNeedsPerk,
                OffhandRules.parseCat(DualWieldConfig.maxMainHandCategory, Cat.MEDIUM));
        return d == OffhandRules.Deny.NOT_A_PAIR ? OffhandRules.Deny.NONE : d;
    }

    public static OffhandRules.Speed pairSpeed(EntityPlayer player) {
        return OffhandRules.speed(catOf(player.getHeldItemMainhand()), catOf(player.getHeldItemOffhand()));
    }

    /** Attack speed of an item in the main hand (base 4 plus its modifiers). */
    public static double weaponAttackSpeed(ItemStack stack) {
        Multimap<String, AttributeModifier> mods = stack.getAttributeModifiers(EntityEquipmentSlot.MAINHAND);
        Collection<AttributeModifier> c = mods.get(SharedMonsterAttributes.ATTACK_SPEED.getName());
        double add = 0.0D;
        double mulBase = 0.0D;
        double mulTotal = 1.0D;
        for (AttributeModifier m : c) {
            switch (m.getOperation()) {
                case 0:
                    add += m.getAmount();
                    break;
                case 1:
                    mulBase += m.getAmount();
                    break;
                default:
                    mulTotal *= 1.0D + m.getAmount();
                    break;
            }
        }
        return OffhandRules.attackSpeed(add, mulBase, mulTotal);
    }

    public static int cooldownTicks(EntityPlayer player) {
        return OffhandRules.cooldownTicks(weaponAttackSpeed(player.getHeldItemOffhand()), pairSpeed(player).off,
                DualWieldConfig.cooldownFloorTicks);
    }
}
