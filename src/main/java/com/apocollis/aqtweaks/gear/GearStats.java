package com.apocollis.aqtweaks.gear;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.harvest.ToolTierOverrides;
import com.apocollis.aqtweaks.mixin.gear.AccessorItemTool;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.util.ResourceLocation;

/**
 * Pack gear stat overrides (docs/gear-stats.md): durability, tool efficiency, attack damage and speed, armor and
 * toughness for items whose mod has no stat config. Looked up per item by registry id first, then by tool or armor
 * material name (as printed by {@code /aqharvest dump}). Called from {@code MixinItemStackGearStats}.
 */
public final class GearStats {
    private static final double NAN = Double.NaN;
    private static final UUID[] ARMOR_IDS = ids("a1");
    private static final UUID[] TOUGHNESS_IDS = ids("b2");
    private static final UUID DAMAGE_ID = UUID.fromString("6f5c8a10-3c7e-4d36-9a41-0a1b2c3d4ea1");
    private static final UUID SPEED_ID = UUID.fromString("6f5c8a10-3c7e-4d36-9a41-0a1b2c3d4ea2");
    private static final EntityEquipmentSlot[] SLOTS = {
        EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };

    /** The numbers that apply to one item; NaN means "keep the item's own value". */
    private static final class Resolved {
        double durability = NAN, efficiency = NAN, damage = NAN, speed = NAN;
        double setArmor = NAN, setToughness = NAN, chestDurability = NAN, pieceArmor = NAN, pieceToughness = NAN;
        boolean any;
    }

    private static final Resolved NONE = new Resolved();
    private static final Map<Item, Resolved> CACHE = new ConcurrentHashMap<>();

    /** The parsed tables and the config arrays they came from, swapped as one (read from the client and server threads). */
    private static final class Tables {
        final String[] toolSource, armorSource, itemSource;
        final Map<String, double[]> tools, armors, items;

        Tables(String[] toolSource, String[] armorSource, String[] itemSource) {
            this.toolSource = toolSource;
            this.armorSource = armorSource;
            this.itemSource = itemSource;
            this.tools = toolSource == null ? java.util.Collections.emptyMap() : GearStatMap.parse(toolSource, 4);
            this.armors = armorSource == null ? java.util.Collections.emptyMap() : GearStatMap.parse(armorSource, 3);
            this.items = itemSource == null ? java.util.Collections.emptyMap() : GearStatMap.parse(itemSource, 6);
        }

        boolean matches(ArcanaQuestTweaksConfig.GearStatsGeneral cfg) {
            return cfg.toolMaterials == toolSource && cfg.armorMaterials == armorSource && cfg.items == itemSource;
        }
    }

    private static volatile Tables tables = new Tables(null, null, null);

    private GearStats() {}

    private static UUID[] ids(String tag) {
        UUID[] out = new UUID[4];
        for (int i = 0; i < 4; i++) {
            out[i] = UUID.fromString("6f5c8a10-3c7e-4d36-9a41-0a1b2c3d4e" + tag.charAt(0) + i);
        }
        return out;
    }

    // ---- entry points called by the mixin --------------------------------------------------------------------

    /** {@code ItemStack.getMaxDamage}: the overridden maximum durability, or {@code current}. */
    public static int maxDamage(ItemStack stack, int current) {
        if (current <= 0) return current;
        Item item = stack.getItem();
        Resolved r = resolve(item);
        if (!r.any) return current;
        if (!Double.isNaN(r.durability)) return Math.max(1, (int) Math.round(r.durability));
        if (item instanceof ItemArmor && !Double.isNaN(r.chestDurability)) {
            int slot = slotIndex(((ItemArmor) item).getEquipmentSlot());
            if (slot >= 0) return Math.max(1, GearMath.pieceDurability((int) Math.round(r.chestDurability), slot));
        }
        return current;
    }

    /** {@code ItemStack.getDestroySpeed}: scales an effective speed by target over the tool's own efficiency. */
    public static float destroySpeed(ItemStack stack, float current) {
        if (current <= 1.0F) return current;
        Item item = stack.getItem();
        if (!(item instanceof ItemTool)) return current;
        Resolved r = resolve(item);
        if (!r.any || Double.isNaN(r.efficiency)) return current;
        float own = ((AccessorItemTool) item).aqtweaks$efficiency();
        return (float) (current * GearMath.factor(r.efficiency, own));
    }

    /** {@code ItemStack.getAttributeModifiers}: attack damage, attack speed, armor and toughness. */
    public static Multimap<String, AttributeModifier> attributes(ItemStack stack, EntityEquipmentSlot slot,
                                                                 Multimap<String, AttributeModifier> original) {
        Item item = stack.getItem();
        Resolved r = resolve(item);
        if (!r.any) return original;
        if (item instanceof ItemArmor) {
            ItemArmor armor = (ItemArmor) item;
            if (slot != armor.getEquipmentSlot()) return original;
            int idx = slotIndex(slot);
            if (idx < 0) return original;
            double armorValue = r.pieceArmor;
            if (Double.isNaN(armorValue) && !Double.isNaN(r.setArmor)) {
                ItemArmor.ArmorMaterial m = armor.getArmorMaterial();
                int[] weights = new int[4];
                for (int i = 0; i < 4; i++) weights[i] = m.getDamageReductionAmount(SLOTS[i]);
                armorValue = GearMath.split((int) Math.round(r.setArmor), weights)[idx];
            }
            double toughness = r.pieceToughness;
            if (Double.isNaN(toughness) && !Double.isNaN(r.setToughness)) toughness = r.setToughness / 4.0;
            if (Double.isNaN(armorValue) && Double.isNaN(toughness)) return original;
            Multimap<String, AttributeModifier> out = original;
            if (!Double.isNaN(armorValue)) {
                out = setFlat(out, SharedMonsterAttributes.ARMOR.getName(), armorValue, ARMOR_IDS[idx], "aqtweaks.gear.armor");
            }
            if (!Double.isNaN(toughness)) {
                out = setFlat(out, SharedMonsterAttributes.ARMOR_TOUGHNESS.getName(), toughness, TOUGHNESS_IDS[idx],
                    "aqtweaks.gear.toughness");
            }
            return out;
        }
        if (slot != EntityEquipmentSlot.MAINHAND) return original;
        Multimap<String, AttributeModifier> out = original;
        if (!Double.isNaN(r.damage)) {
            out = setFlat(out, SharedMonsterAttributes.ATTACK_DAMAGE.getName(), GearMath.targetSum(r.damage, 1.0), DAMAGE_ID,
                "aqtweaks.gear.damage");
        }
        if (!Double.isNaN(r.speed)) {
            out = setFlat(out, SharedMonsterAttributes.ATTACK_SPEED.getName(), GearMath.targetSum(r.speed, 4.0), SPEED_ID,
                "aqtweaks.gear.speed");
        }
        return out;
    }

    // ---- helpers ---------------------------------------------------------------------------------------------

    /**
     * Returns a copy of {@code original} whose flat (operation 0) modifiers of {@code key} add up to {@code target}: existing
     * ones are scaled in proportion, and when there are none (or they add up to 0) one modifier is added.
     */
    private static Multimap<String, AttributeModifier> setFlat(Multimap<String, AttributeModifier> original, String key,
                                                               double target, UUID id, String name) {
        double sum = 0;
        Collection<AttributeModifier> existing = original.get(key);
        for (AttributeModifier m : existing) {
            if (m.getOperation() == 0) sum += m.getAmount();
        }
        if (Math.abs(sum - target) < 1e-6) return original;
        ImmutableMultimap.Builder<String, AttributeModifier> b = ImmutableMultimap.builder();
        for (String k : original.keySet()) {
            for (AttributeModifier m : original.get(k)) {
                if (k.equals(key) && m.getOperation() == 0 && Math.abs(sum) > 1e-9) {
                    b.put(k, new AttributeModifier(m.getID(), m.getName(), m.getAmount() * (target / sum), 0));
                } else {
                    b.put(k, m);
                }
            }
        }
        if (Math.abs(sum) <= 1e-9 && Math.abs(target) > 1e-9) {
            b.put(key, new AttributeModifier(id, name, target, 0));
        }
        return b.build();
    }

    private static int slotIndex(EntityEquipmentSlot slot) {
        for (int i = 0; i < 4; i++) {
            if (SLOTS[i] == slot) return i;
        }
        return -1;
    }

    private static Resolved resolve(Item item) {
        ArcanaQuestTweaksConfig.GearStatsGeneral cfg = ArcanaQuestTweaksConfig.GearStatsModuleConfig.general;
        if (!cfg.enable) return NONE;
        Tables t = tables(cfg);
        Resolved cached = CACHE.get(item);
        if (cached != null) return cached;
        Resolved r = build(item, t);
        if (tables == t) CACHE.put(item, r);
        return r;
    }

    /** Lock-free when the config arrays are unchanged; a config reload re-parses once and clears the cache. */
    private static Tables tables(ArcanaQuestTweaksConfig.GearStatsGeneral cfg) {
        Tables t = tables;
        if (t.matches(cfg)) return t;
        synchronized (GearStats.class) {
            t = tables;
            if (!t.matches(cfg)) {
                t = new Tables(cfg.toolMaterials, cfg.armorMaterials, cfg.items);
                tables = t;
                CACHE.clear();
            }
            return t;
        }
    }

    private static Resolved build(Item item, Tables t) {
        Resolved r = new Resolved();
        ResourceLocation id = item.getRegistryName();
        double[] byItem = id == null ? null : t.items.get(id.toString());
        if (byItem != null) {
            r.durability = byItem[0];
            r.efficiency = byItem[1];
            r.damage = byItem[2];
            r.speed = byItem[3];
            r.pieceArmor = byItem[4];
            r.pieceToughness = byItem[5];
        }
        if (item instanceof ItemArmor) {
            double[] byMaterial = t.armors.get(ArmorMaterialNames.of(((ItemArmor) item).getArmorMaterial()));
            if (byMaterial != null) {
                r.setArmor = byMaterial[0];
                r.setToughness = byMaterial[1];
                r.chestDurability = byMaterial[2];
            }
        } else {
            String material = ToolTierOverrides.materialName(item);
            double[] byMaterial = material == null ? null : t.tools.get(material);
            if (byMaterial != null) {
                if (Double.isNaN(r.durability)) r.durability = byMaterial[0];
                if (Double.isNaN(r.efficiency)) r.efficiency = byMaterial[1];
                // Attack damage and speed of a material entry are the sword's: axes, pickaxes and hoes keep their own.
                if (item instanceof ItemSword) {
                    if (Double.isNaN(r.damage)) r.damage = byMaterial[2];
                    if (Double.isNaN(r.speed)) r.speed = byMaterial[3];
                }
            }
        }
        r.any = !(Double.isNaN(r.durability) && Double.isNaN(r.efficiency) && Double.isNaN(r.damage) && Double.isNaN(r.speed)
            && Double.isNaN(r.setArmor) && Double.isNaN(r.setToughness) && Double.isNaN(r.chestDurability)
            && Double.isNaN(r.pieceArmor) && Double.isNaN(r.pieceToughness));
        return r;
    }
}
