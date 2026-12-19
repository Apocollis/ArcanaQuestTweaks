package com.apocollis.aqtweaks.gear;

import net.minecraft.item.ItemArmor;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;

/**
 * The armor material's name on both sides. {@code ArmorMaterial.getName()} is {@code @SideOnly(CLIENT)} and is stripped
 * on a dedicated server (NoSuchMethodError), so the private name field is read instead.
 */
public final class ArmorMaterialNames {

    private static Field nameField;

    private ArmorMaterialNames() {}

    public static String of(ItemArmor.ArmorMaterial material) {
        if (material == null) {
            return "";
        }
        try {
            if (nameField == null) {
                nameField = ReflectionHelper.findField(ItemArmor.ArmorMaterial.class, "field_179243_f", "name");
            }
            Object value = nameField.get(material);
            return value == null ? "" : value.toString();
        } catch (ReflectionHelper.UnableToFindFieldException | IllegalAccessException e) {
            return material.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
