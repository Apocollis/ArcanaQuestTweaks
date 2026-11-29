package com.apocollis.aqtweaks.mixin.solcarrot;

import com.cazsius.solcarrot.client.gui.elements.UIStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes {@code Page.mainStack} to {@link MixinStatListPage}; Mixin cannot {@code @Shadow} a field declared on
 * a package-private superclass directly on {@code StatListPage}.
 */
@Mixin(targets = "com.cazsius.solcarrot.client.gui.Page", remap = false)
public interface AccessorPage {

    @Accessor("mainStack")
    UIStack aqtweaks$getMainStack();
}
