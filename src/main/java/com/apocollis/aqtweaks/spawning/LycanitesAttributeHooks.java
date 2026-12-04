package com.apocollis.aqtweaks.spawning;

import java.util.Map;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Keeps the spawn-rule stat modifiers on a Lycanites creature. Lycanites rebuilds every attribute from its own
 * {@code creatureStats} in {@code applyDynamicAttributes} (on first spawn, on level/variant changes and when a chunk
 * loads), which wipes what {@link SpawnRuleApplier} set at spawn. {@link SpawnRuleApplier} records the
 * {@code [multiply, add]} pair of each changed stat in the mob's persistent entity data, and this hook applies them
 * again each time Lycanites has finished its reset. {@code applyDynamicAttributes} always starts from absolute
 * values, so applying once per call never stacks.
 */
public final class LycanitesAttributeHooks {
    /** Key of the compound in the mob's entity data: {@code {stat: {m: multiply, a: add}}}. */
    public static final String STAT_MODS_TAG = "aqtweaks:statmods";

    private LycanitesAttributeHooks() {
    }

    /**
     * Applies the recorded modifiers to the mob's current base values. Health is not filled here:
     * {@code refreshAttributes} heals the creature after {@code applyDynamicAttributes}.
     */
    public static void reapply(EntityLiving mob) {
        NBTTagCompound data = mob.getEntityData();
        if (!data.hasKey(STAT_MODS_TAG, 10)) {
            return;
        }
        NBTTagCompound statMods = data.getCompoundTag(STAT_MODS_TAG);
        for (Map.Entry<String, IAttribute> entry : SpawnRuleApplier.ATTRIBUTES.entrySet()) {
            if (!statMods.hasKey(entry.getKey(), 10)) {
                continue;
            }
            IAttributeInstance attribute = mob.getEntityAttribute(entry.getValue());
            if (attribute == null) {
                continue;
            }
            NBTTagCompound pair = statMods.getCompoundTag(entry.getKey());
            attribute.setBaseValue(attribute.getBaseValue() * pair.getDouble("m") + pair.getDouble("a"));
        }
    }
}
