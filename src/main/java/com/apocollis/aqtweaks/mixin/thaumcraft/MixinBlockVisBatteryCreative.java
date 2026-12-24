package com.apocollis.aqtweaks.mixin.thaumcraft;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.thaumcraft.VisBatteryCharge;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thaumcraft.common.blocks.devices.BlockVisBattery;

/**
 * Creative tab: a fully charged Vis Battery next to the empty one. Thaumcraft marks {@code getSubBlocks}
 * {@code @SideOnly(CLIENT)}, so a dedicated server strips it before Mixin runs; this mixin is in the json
 * {@code client} list (the drop-charge half stays common in {@link MixinBlockVisBattery}).
 */
@Mixin(value = BlockVisBattery.class, remap = false)
public abstract class MixinBlockVisBatteryCreative {

    @Inject(method = "func_149666_a", at = @At("RETURN"))
    private void aqtweaks$creativeCharged(CreativeTabs tab, NonNullList<ItemStack> items, CallbackInfo ci) {
        if (!ArcanaQuestTweaksConfig.ThaumcraftConfig.creativeChargedBatteries || items.isEmpty()) return;
        Item item = Item.getItemFromBlock((Block) (Object) this);
        for (ItemStack stack : items) {
            if (stack.getItem() == item && stack.getMetadata() == VisBatteryCharge.MAX) return;
        }
        for (ItemStack stack : items) {
            if (stack.getItem() == item) {
                items.add(new ItemStack(item, 1, VisBatteryCharge.MAX));
                return;
            }
        }
    }
}
