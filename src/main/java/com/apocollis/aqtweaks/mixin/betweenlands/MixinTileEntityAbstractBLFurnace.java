package com.apocollis.aqtweaks.mixin.betweenlands;

import com.apocollis.aqtweaks.betweenlands.BetweenlandsFurnaceHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * String target (no Betweenlands compile dependency). The abstract furnace is shared by the Sulfur,
 * Dual Sulfur and Draeton furnaces; {@code canSmelt} and {@code smeltItem} each read the recipe.
 */
@Mixin(targets = "thebetweenlands.common.tile.TileEntityAbstractBLFurnace", remap = false)
public abstract class MixinTileEntityAbstractBLFurnace {

    @Redirect(
            method = {"canSmelt", "smeltItem"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/item/crafting/FurnaceRecipes;getSmeltingResult(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/ItemStack;",
                    remap = true
            )
    )
    private ItemStack aqtweaks$getSmeltingResult(FurnaceRecipes recipes, ItemStack stack) {
        return BetweenlandsFurnaceHelper.getSmeltingResult(recipes, stack);
    }
}
