package com.apocollis.aqtweaks.mixin.gear;

import com.apocollis.aqtweaks.gear.GearStats;
import com.google.common.collect.Multimap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pack gear stats at the stack level, so items that override the {@code Item} methods themselves are covered too.
 * {@code priority = 900} runs the attribute inject before the armor module's degradation. See docs/gear-stats.md.
 */
@Mixin(value = ItemStack.class, priority = 900)
public abstract class MixinItemStackGearStats {

    @Inject(method = "getMaxDamage", at = @At("RETURN"), cancellable = true)
    private void aqtweaks$gearDurability(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty()) return;
        int current = cir.getReturnValueI();
        int adjusted = GearStats.maxDamage(self, current);
        if (adjusted != current) cir.setReturnValue(adjusted);
    }

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void aqtweaks$gearEfficiency(IBlockState state, CallbackInfoReturnable<Float> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty()) return;
        float current = cir.getReturnValueF();
        float adjusted = GearStats.destroySpeed(self, current);
        if (adjusted != current) cir.setReturnValue(adjusted);
    }

    @Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void aqtweaks$gearAttributes(EntityEquipmentSlot slot, CallbackInfoReturnable<Multimap<String, AttributeModifier>> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty()) return;
        Multimap<String, AttributeModifier> original = cir.getReturnValue();
        Multimap<String, AttributeModifier> adjusted = GearStats.attributes(self, slot, original);
        if (adjusted != original) cir.setReturnValue(adjusted);
    }
}
