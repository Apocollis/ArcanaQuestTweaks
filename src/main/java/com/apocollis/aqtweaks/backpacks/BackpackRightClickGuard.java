package com.apocollis.aqtweaks.backpacks;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.BackpacksModuleConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Stops Baubles' right-click-to-equip from putting a Wearable Backpacks backpack straight into the bauble slot. That
 * path never creates the backpack's inventory data, so opening it crashes. Placing on a block (RightClickBlock) and the
 * mod's own sneak-break equip are untouched. Matched by registry name; no parent types.
 */
public final class BackpackRightClickGuard {

    private static final ResourceLocation BACKPACK = new ResourceLocation("wearablebackpacks", "backpack");

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!BackpacksModuleConfig.blockRightClickEquip) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!stack.isEmpty() && BACKPACK.equals(stack.getItem().getRegistryName())) {
            event.setCanceled(true);
        }
    }
}
