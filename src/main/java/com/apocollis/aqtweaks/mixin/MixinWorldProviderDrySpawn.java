package com.apocollis.aqtweaks.mixin;

import com.apocollis.aqtweaks.spawning.DrySpawnHooks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla's randomised player spawn counts water as ground; move a wet result to the nearest dry spot. */
@Mixin(WorldProvider.class)
public abstract class MixinWorldProviderDrySpawn {

    @Shadow
    protected World world;

    @Inject(method = "getRandomizedSpawnPoint", at = @At("RETURN"), cancellable = true, remap = false)
    private void aqtweaks$dryRandomizedSpawn(CallbackInfoReturnable<BlockPos> cir) {
        BlockPos adjusted = DrySpawnHooks.adjust(this.world, cir.getReturnValue());
        if (adjusted != cir.getReturnValue()) {
            cir.setReturnValue(adjusted);
        }
    }
}
