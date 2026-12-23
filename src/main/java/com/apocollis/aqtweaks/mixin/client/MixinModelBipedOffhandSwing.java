package com.apocollis.aqtweaks.mixin.client;

import com.apocollis.aqtweaks.dualwield.client.OffhandSwingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Third person: swings the offhand arm while the offhand swing timer runs (plan 20261222-1700), with vanilla's swing
 * formula on the other arm and a mirrored body twist, on top of whatever the main hand is doing. Runs at the end of
 * {@code setRotationAngles}, so the sleeve layers (copied after the super call) and armor models follow.
 */
@Mixin(ModelBiped.class)
public abstract class MixinModelBipedOffhandSwing {

    @Shadow public ModelRenderer bipedHead;
    @Shadow public ModelRenderer bipedBody;
    @Shadow public ModelRenderer bipedRightArm;
    @Shadow public ModelRenderer bipedLeftArm;

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void aqtweaks$offhandSwing(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch, float scaleFactor, Entity entity, CallbackInfo ci) {
        if (!(entity instanceof EntityLivingBase)) return;
        float p = OffhandSwingState.progress(entity, Minecraft.getMinecraft().getRenderPartialTicks());
        if (p <= 0.0F) return;
        EnumHandSide offSide = ((EntityLivingBase) entity).getPrimaryHand().opposite();
        ModelRenderer arm = offSide == EnumHandSide.LEFT ? bipedLeftArm : bipedRightArm;
        float twist = MathHelper.sin(MathHelper.sqrt(p) * ((float) Math.PI * 2F)) * 0.2F;
        if (offSide == EnumHandSide.LEFT) twist *= -1.0F;
        bipedBody.rotateAngleY += twist;
        float body = bipedBody.rotateAngleY;
        bipedRightArm.rotationPointZ = MathHelper.sin(body) * 5.0F;
        bipedRightArm.rotationPointX = -MathHelper.cos(body) * 5.0F;
        bipedLeftArm.rotationPointZ = -MathHelper.sin(body) * 5.0F;
        bipedLeftArm.rotationPointX = MathHelper.cos(body) * 5.0F;
        bipedRightArm.rotateAngleY += twist;
        bipedLeftArm.rotateAngleY += twist;
        bipedLeftArm.rotateAngleX += twist;
        float f = 1.0F - p;
        f = f * f;
        f = f * f;
        f = 1.0F - f;
        float f2 = MathHelper.sin(f * (float) Math.PI);
        float f3 = MathHelper.sin(p * (float) Math.PI) * -(bipedHead.rotateAngleX - 0.7F) * 0.75F;
        arm.rotateAngleX = (float) ((double) arm.rotateAngleX - ((double) f2 * 1.2D + (double) f3));
        arm.rotateAngleY += twist * 2.0F;
        arm.rotateAngleZ += MathHelper.sin(p * (float) Math.PI) * -0.4F;
    }
}
