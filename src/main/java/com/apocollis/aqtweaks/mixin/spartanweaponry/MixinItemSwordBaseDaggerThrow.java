package com.apocollis.aqtweaks.mixin.spartanweaponry;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DualWieldConfig;
import com.oblivioussp.spartanweaponry.item.ItemDagger;
import com.oblivioussp.spartanweaponry.item.ItemSwordBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Spartan Weaponry daggers carry the THROWABLE property, so a right-click starts a throw charge and is released as a
 * throw; the pack's other daggers do not throw, and the accidental throws were frequent. Unless {@code Daggers Can Be
 * Thrown}, a right-click with an {@link ItemDagger} (including the Arcana and Arcana Ex addon daggers, which extend it)
 * starts nothing. Parrying daggers are a different class, and throwing knives, javelins and axes are unaffected.
 */
@Mixin(value = ItemSwordBase.class, remap = false)
public abstract class MixinItemSwordBaseDaggerThrow {

    @Inject(method = "func_77659_a", at = @At("HEAD"), cancellable = true)
    private void aqtweaks$noDaggerThrow(World world, EntityPlayer player, EnumHand hand,
            CallbackInfoReturnable<ActionResult<ItemStack>> cir) {
        if (DualWieldConfig.daggersCanBeThrown || !((Object) this instanceof ItemDagger)) return;
        cir.setReturnValue(new ActionResult<>(EnumActionResult.PASS, player.getHeldItem(hand)));
    }
}
