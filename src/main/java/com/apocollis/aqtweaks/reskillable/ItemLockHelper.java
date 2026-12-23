package com.apocollis.aqtweaks.reskillable;

import codersafterdark.reskillable.api.data.PlayerData;
import codersafterdark.reskillable.api.data.PlayerDataHandler;
import codersafterdark.reskillable.api.data.RequirementHolder;
import codersafterdark.reskillable.base.LevelLockHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Reskillable item lock test (compile-hard); only loaded when Reskillable is present. */
public final class ItemLockHelper {
    private ItemLockHelper() {}

    /** True when the stack has no Reskillable lock or the player meets it. */
    public static boolean canUse(EntityPlayer player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty()) return true;
        RequirementHolder lock = LevelLockHandler.getSkillLock(stack);
        if (lock == null || lock.getRestrictionLength() == 0) return true;
        PlayerData data = PlayerDataHandler.get(player);
        return data == null || data.matchStats(lock);
    }
}
