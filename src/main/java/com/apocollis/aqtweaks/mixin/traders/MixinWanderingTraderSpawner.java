package com.apocollis.aqtweaks.mixin.traders;

import com.apocollis.aqtweaks.traders.TraderHomeAnchor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.Village;
import net.minecraft.village.VillageCollection;
import net.minecraft.world.WorldServer;
import net.smileycorp.traders.common.WanderingTraderSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Home-anchored trader spawn. {@code spawn(world, player)} centres the trader on the player's position (or the nearest
 * village within 48 blocks) and searches 48 blocks around it. While {@link TraderHomeAnchor} is active (the dawn
 * scheduler spawning for a home owner) the base becomes the home's bed, the village snap is skipped and the search
 * radius is {@code traderHomeRadius}. Any other caller (the admin spawn command) is untouched.
 */
@Mixin(value = WanderingTraderSpawner.class, remap = false)
public abstract class MixinWanderingTraderSpawner {

    @Redirect(method = "spawn(Lnet/minecraft/world/WorldServer;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/smileycorp/traders/common/entities/EntityWanderingTrader;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;func_180425_c()Lnet/minecraft/util/math/BlockPos;", remap = false),
            remap = false)
    private BlockPos aqtweaks$anchorPosition(EntityPlayer player) {
        BlockPos home = TraderHomeAnchor.active();
        return home != null ? home : player.getPosition();
    }

    @Redirect(method = "spawn(Lnet/minecraft/world/WorldServer;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/smileycorp/traders/common/entities/EntityWanderingTrader;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/village/VillageCollection;func_176056_a(Lnet/minecraft/util/math/BlockPos;I)Lnet/minecraft/village/Village;", remap = false),
            remap = false)
    private Village aqtweaks$noVillageSnap(VillageCollection villages, BlockPos pos, int radius) {
        return TraderHomeAnchor.active() != null ? null : villages.getNearestVillage(pos, radius);
    }

    @ModifyConstant(method = "spawn(Lnet/minecraft/world/WorldServer;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/smileycorp/traders/common/entities/EntityWanderingTrader;",
            constant = @Constant(intValue = 48), remap = false)
    private int aqtweaks$homeRadius(int original) {
        return TraderHomeAnchor.radius(original);
    }
}
