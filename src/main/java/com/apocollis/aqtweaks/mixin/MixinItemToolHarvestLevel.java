package com.apocollis.aqtweaks.mixin;

import com.apocollis.aqtweaks.harvest.ToolTierOverrides;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemTool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * {@code ItemTool.getHarvestLevel} calls {@code Item.getHarvestLevel} (which has no entry for tools built from a material,
 * so it returns -1) and then falls back to the material's level. {@link MixinItemHarvestLevel} therefore never sees a
 * level to replace for those tools; this inject applies the same override to the final result.
 */
@Mixin(ItemTool.class)
public abstract class MixinItemToolHarvestLevel {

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
