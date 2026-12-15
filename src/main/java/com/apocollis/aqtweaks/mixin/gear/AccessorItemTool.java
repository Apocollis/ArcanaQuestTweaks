package com.apocollis.aqtweaks.mixin.gear;

import net.minecraft.item.ItemTool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads a tool's own efficiency so the gear stat override can scale mining speed to a target value. */
@Mixin(ItemTool.class)
public interface AccessorItemTool {

    @Accessor("efficiency")
    float aqtweaks$efficiency();
}
