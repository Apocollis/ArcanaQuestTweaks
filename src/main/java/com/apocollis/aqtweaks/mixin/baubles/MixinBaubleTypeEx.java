package com.apocollis.aqtweaks.mixin.baubles;

import baubles.api.BaubleType;
import baubles.api.BaubleTypeEx;
import com.apocollis.aqtweaks.compat.BaubleTypeNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code getOldType()} is {@code BaubleType.valueOf(name.toUpperCase())}, which throws for BaublesEX slot types the legacy
 * enum does not have ({@code back}, {@code glove}, {@code pouch}, {@code elytra}). Expanded Events calls it every tick
 * through {@code IBauble.getBaubleType}. Unknown names fall back to TRINKET; known names take the stock path.
 */
@Mixin(value = BaubleTypeEx.class, remap = false)
public abstract class MixinBaubleTypeEx {

    @Shadow(remap = false)
    private String name;

    @Inject(method = "getOldType", at = @At("HEAD"), cancellable = true, remap = false)
    private void aqtweaks$fallbackToTrinket(CallbackInfoReturnable<BaubleType> cir) {
        BaubleType[] legacy = BaubleType.values();
        String[] names = new String[legacy.length];
        for (int i = 0; i < legacy.length; i++) {
            names[i] = legacy[i].name();
        }
        if (!BaubleTypeNames.isLegacy(this.name, names)) {
            cir.setReturnValue(BaubleType.TRINKET);
        }
    }
}
