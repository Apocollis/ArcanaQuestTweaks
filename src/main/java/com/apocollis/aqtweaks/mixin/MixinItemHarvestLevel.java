package com.apocollis.aqtweaks.mixin;

import com.apocollis.aqtweaks.harvest.ToolTierOverrides;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * Pack tool tiers on Forge's {@code Item.getHarvestLevel}. Tool items read their harvest level through this method (the
 * material's level is copied in when the tool is constructed), so the override is applied to the return value. Items that
 * override the method themselves are not covered; see docs/harvest-audit.md.
 */
@Mixin(Item.class)
public abstract class MixinItemHarvestLevel {

    @Inject(method = "getHarvestLevel", at = @At("RETURN"), cancellable = true, remap = false)
    private void aqtweaks$toolTier(ItemStack stack, String toolClass, @Nullable EntityPlayer player,
                                   @Nullable IBlockState state, CallbackInfoReturnable<Integer> cir) {
        int current = cir.getReturnValueI();
        int adjusted = ToolTierOverrides.adjust((Item) (Object) this, current);
        if (adjusted != current) {
            cir.setReturnValue(adjusted);
        }
    }
}
