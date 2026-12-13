package com.apocollis.aqtweaks.mixin.client;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-only: the item name popup above the hotbar is drawn white from {@code Item.getHighlightTip} (a Forge method,
 * every frame it shows). Colors it by rarity tier, Mythic as the rainbow. Early json: {@link Item} is already loaded.
 */
@Mixin(Item.class)
public abstract class MixinItemHighlightTip {

    @Inject(method = "getHighlightTip", at = @At("RETURN"), cancellable = true, remap = false)
    private void aqtweaks$highlightTip(ItemStack stack, String displayName, CallbackInfoReturnable<String> cir) {
        String out = com.apocollis.aqtweaks.rarity.client.RarityHotbarName.format(stack, cir.getReturnValue());
        if (out != null && !out.equals(cir.getReturnValue())) cir.setReturnValue(out);
    }
}
