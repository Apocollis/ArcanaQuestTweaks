package com.apocollis.aqtweaks.armor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.concurrent.TimeUnit;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

/** Minecraft-side helpers for the armor module: gear armor, hit context, armor degradation. */
public final class ArmorGear {
    private static final EntityEquipmentSlot[] ARMOR_SLOTS = {
        EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };
    private static final String ARMOR_KEY = SharedMonsterAttributes.ARMOR.getName();

    private static final Cache<ItemStack, ImmutableMultimap<String, AttributeModifier>> DEGRADE_CACHE =
        CacheBuilder.newBuilder().weakKeys().expireAfterAccess(1, TimeUnit.SECONDS).build();

    private ArmorGear() {}

    /** Sum of the worn armor pieces' flat (operation 0) armor, after degradation. Skill, potions and buffs are not read. */
    public static double gearArmor(EntityLivingBase entity) {
        double sum = 0;
        for (EntityEquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getItemStackFromSlot(slot);
            if (stack.isEmpty()) continue;
            for (AttributeModifier mod : stack.getAttributeModifiers(slot).get(ARMOR_KEY)) {
                if (mod.getOperation() == 0) sum += mod.getAmount();
            }
        }
        return sum;
    }

    /** Called at the head of applyArmorCalculations. */
    public static void beginArmorStep(EntityLivingBase entity, DamageSource source) {
        ArmorContext.clear();
        if (!ArcanaQuestTweaksConfig.ArmorModuleConfig.enable || source.isUnblockable()) return;
        if (!ArcanaQuestTweaksConfig.ArmorModuleConfig.applyToMobs && !(entity instanceof EntityPlayer)) return;
        int points = EnchantmentHelper.getEnchantmentModifierDamage(entity.getArmorInventoryList(), source);
        if (points <= 0) return;
        ArmorContext.get().bonusArmor = ArmorMath.enchantBonus(
            points, gearArmor(entity), ArcanaQuestTweaksConfig.ArmorModuleConfig.enchantBonusPerPointAt25Armor);
    }

    /** Called at the head of applyPotionDamageCalculations: decides what the enchant step does. */
    public static void beginEnchantStep(EntityLivingBase entity, DamageSource source) {
        ArmorContext.State s = ArmorContext.get();
        s.bonusArmor = 0;
        if (!ArcanaQuestTweaksConfig.ArmorModuleConfig.enable) {
            s.enchantMode = ArmorContext.NONE;
            return;
        }
        boolean mob = !(entity instanceof EntityPlayer);
        if (mob && !ArcanaQuestTweaksConfig.ArmorModuleConfig.applyToMobs) {
            s.enchantMode = ArmorContext.VANILLA;
        } else {
            s.enchantMode = source.isUnblockable() ? ArmorContext.BYPASS : ArmorContext.ARMOR_SCALED;
        }
    }

    /** Armor degradation (Universal Tweaks formula [5]): scales every attribute modifier of damageable worn gear by remaining/max. */
    public static ImmutableMultimap<String, AttributeModifier> degraded(
            ItemStack stack, EntityEquipmentSlot slot, Multimap<String, AttributeModifier> original) {
        ImmutableMultimap<String, AttributeModifier> cached = DEGRADE_CACHE.getIfPresent(stack);
        if (cached != null) return cached;
        int max = stack.getMaxDamage();
        double factor = ArmorMath.degrade(1.0, max - stack.getItemDamage(), max);
        ImmutableMultimap.Builder<String, AttributeModifier> b = ImmutableMultimap.builder();
        for (String key : original.keySet()) {
            for (AttributeModifier m : original.get(key)) {
                b.put(key, new AttributeModifier(m.getID(), m.getName(), m.getAmount() * factor, m.getOperation()));
            }
        }
        ImmutableMultimap<String, AttributeModifier> built = b.build();
        DEGRADE_CACHE.put(stack, built);
        return built;
    }
}
