package com.apocollis.aqtweaks.mixin.solcarrot;

import com.apocollis.aqtweaks.stamina.SolCarrotHelper;
import com.cazsius.solcarrot.client.gui.elements.UIElement;
import com.cazsius.solcarrot.client.gui.elements.UIImage;
import com.cazsius.solcarrot.client.gui.elements.UILabel;
import com.cazsius.solcarrot.client.gui.elements.UIStack;
import com.cazsius.solcarrot.lib.Localization;
import com.elenai.elenaidodge2.util.HudTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.Rectangle;
import java.util.List;

/**
 * Replaces the Food Book Overview's heart icon and {@code 0/0} count (when SolCarrot {@code heartsPerMilestone} is 0)
 * with Elenai Dodge 2's blue feather icon and the stamina feathers gained ({@code x/10}).
 */
@Mixin(targets = "com.cazsius.solcarrot.client.gui.StatListPage", remap = false)
public abstract class MixinStatListPage {

    private static final ResourceLocation SOLCARROT_BOOK_TEXTURE =
            new ResourceLocation("solcarrot", "textures/gui/food_book.png");
    private static final Rectangle HEART_RECT = new Rectangle(0, 224, 15, 15);
    private static final Rectangle FEATHER_RECT = new Rectangle(34, 0, 9, 9);

    @Inject(method = "<init>", at = @At("RETURN"))
    private void aqtweaks$showFeathersGained(CallbackInfo ci) {
        UIStack mainStack = ((AccessorPage) (Object) this).aqtweaks$getMainStack();
        if (mainStack == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null) return;

        int gained = SolCarrotHelper.feathersGained(player);
        int max = SolCarrotHelper.maxFeathers(player);
        String fraction = Localization.localized("gui", "food_book.fraction", gained, max);

        if (aqtweaks$replaceHeartRow(mainStack, mc, fraction)) {
            mainStack.updateFrames();
        }
    }

    private static boolean aqtweaks$replaceHeartRow(UIStack stack, Minecraft mc, String fraction) {
        for (UIElement child : stack.getChildren()) {
            if (!(child instanceof UIStack)) continue;
            UIStack sub = (UIStack) child;
            List<UIElement> row = sub.getChildren();
            UIImage icon = null;
            UILabel countLabel = null;
            for (UIElement el : row) {
                if (el instanceof UIImage) {
                    UIImage img = (UIImage) el;
                    if (img.image != null
                            && SOLCARROT_BOOK_TEXTURE.equals(img.image.textureLocation)
                            && HEART_RECT.equals(img.image.partOfTexture)) {
                        icon = img;
                    }
                } else if (el instanceof UILabel) {
                    countLabel = (UILabel) el;
                }
            }
            if (icon != null && countLabel != null) {
                icon.image = new UIImage.Image(HudTextures.getIcons(), new Rectangle(FEATHER_RECT));
                countLabel.text = fraction;
                countLabel.setWidth(mc.fontRenderer.getStringWidth(fraction) - 1);
                return true;
            }
            if (aqtweaks$replaceHeartRow(sub, mc, fraction)) {
                return true;
            }
        }
        return false;
    }
}
