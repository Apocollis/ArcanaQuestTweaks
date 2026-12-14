package com.apocollis.aqtweaks.mixin.armor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.armor.ArmorGear;
import com.google.common.collect.Multimap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Armor degradation (replaces Universal Tweaks formula [5]). See docs/armor.md. */
@Mixin(ItemStack.class)
public abstract class MixinItemStackArmorDegradation {

    @Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void aqtweaks$degrade(EntityEquipmentSlot slot, CallbackInfoReturnable<Multimap<String, AttributeModifier>> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (!ArcanaQuestTweaksConfig.ArmorModuleConfig.enable || !ArcanaQuestTweaksConfig.ArmorModuleConfig.armorDegradation) return;
        if (self.isEmpty() || slot == EntityEquipmentSlot.MAINHAND || slot == EntityEquipmentSlot.OFFHAND) return;
        if (!self.getItem().isDamageable()) return;
        cir.setReturnValue(ArmorGear.degraded(self, slot, cir.getReturnValue()));
    }
}
