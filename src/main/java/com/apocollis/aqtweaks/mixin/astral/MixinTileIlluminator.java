package com.apocollis.aqtweaks.mixin.astral;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.astral.IlluminatorLayers;
import hellfirepvp.astralsorcery.common.tile.TileIlluminator;
import hellfirepvp.astralsorcery.common.util.data.DirectionalLayerBlockDiscoverer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedList;

/**
 * Cave Illuminator below Y 0 (Depths Update floor, Y -64). Stock searches layers 1 to tileY-7 and skips any flare spot
 * below Y 0. The search is now the band from {@code Astral Illuminator Depth Limit} below the tile (not below Minimum
 * World Y) up to tileY-7, and flares may be placed down to Minimum World Y. See docs/depths.md.
 */
@Mixin(value = TileIlluminator.class, remap = false)
public abstract class MixinTileIlluminator {

    @Shadow private LinkedList<BlockPos>[] validPositions;

    @Shadow protected abstract LinkedList<BlockPos> repeatList(LinkedList<BlockPos> list);

    private static boolean aqtweaks$enabled() {
        return ArcanaQuestTweaksConfig.DepthsModuleConfig.general.enableDepthsModule
                && ArcanaQuestTweaksConfig.DepthsModuleConfig.compatibility.enableAstralIlluminatorNegativeY;
    }

    /** The {@code Y < 0} skip in {@code placeFlares} becomes {@code Y < Minimum World Y}. */
    @ModifyConstant(method = "placeFlares", constant = @Constant(expandZeroConditions = Constant.Condition.LESS_THAN_ZERO))
    private int aqtweaks$flareFloor(int original) {
        return aqtweaks$enabled() ? ArcanaQuestTweaksConfig.DepthsModuleConfig.general.minWorldY : original;
    }

    /** Same loop as stock, over {@link IlluminatorLayers}' band; layer {@code bottom + j} goes in slot {@code j}. */
    @Inject(method = "recalculate", at = @At("HEAD"), cancellable = true)
    private void aqtweaks$recalculate(CallbackInfo ci) {
        if (!aqtweaks$enabled()) {
            return;
        }
        BlockPos pos = ((TileEntity) (Object) this).getPos();
        int bottom = IlluminatorLayers.bottom(pos.getY(),
                ArcanaQuestTweaksConfig.DepthsModuleConfig.compatibility.astralIlluminatorDepthLimit,
                ArcanaQuestTweaksConfig.DepthsModuleConfig.general.minWorldY);
        int count = IlluminatorLayers.count(bottom, IlluminatorLayers.top(pos.getY()));
        @SuppressWarnings("unchecked")
        LinkedList<BlockPos>[] layers = new LinkedList[count];
        for (int j = 0; j < count; j++) {
            DirectionalLayerBlockDiscoverer discoverer = new DirectionalLayerBlockDiscoverer(
                    new BlockPos(pos.getX(), bottom + j, pos.getZ()), 64, 4);
            layers[j] = repeatList(discoverer.discoverApplicableBlocks());
        }
        validPositions = layers;
        ci.cancel();
    }
}
