package com.apocollis.aqtweaks.mixin.bewitchment;

import com.apocollis.aqtweaks.thaumcraft.huntparty.HomeWatchData;
import com.bewitchment.common.ritual.RitualCurseCleansing;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Curse Cleansing rite (lesser or greater) burns a pending Home Watch taglock and cancels the ritual (plan
 * 20261223-0930, {@code Cleansing Cancels Pending Ritual}). Runs after the rite has cleansed the performing player.
 */
@Mixin(value = RitualCurseCleansing.class, remap = false)
public abstract class MixinRitualCurseCleansing {

    @Inject(method = "onFinished", at = @At("TAIL"))
    private void aqtweaks$cancelPendingRitual(World world, BlockPos altarPos, BlockPos glyphPos, EntityPlayer player,
            ItemStackHandler inventory, CallbackInfo ci) {
        if (player != null && !world.isRemote) {
            HomeWatchData.cleansed(player);
        }
    }
}
