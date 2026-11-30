package com.apocollis.aqtweaks.thaumcraft.praetor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.PraetorConfig;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.fx.PacketFXShield;

/** The Praetor's faked runic shield: vanilla absorption, raised only by this recharge, lowered only by damage. */
final class PraetorShield {

    static final String INIT_TAG = "aqtweaks:praetor_init";

    private PraetorShield() {}

    static boolean active() {
        return PraetorConfig.shieldEnabled && PraetorConfig.shieldMax > 0.0D;
    }

    /** Full shield once, at the first attach of a fresh Praetor (a reloaded one keeps its saved absorption). */
    static void initFull(EntityLiving e) {
        if (!active() || e.getEntityData().getBoolean(INIT_TAG)) {
            return;
        }
        e.getEntityData().setBoolean(INIT_TAG, true);
        e.setAbsorptionAmount((float) PraetorConfig.shieldMax);
    }

    static void tick(PraetorState s) {
        if (!active()) {
            return;
        }
        EntityLiving e = s.entity;
        float current = e.getAbsorptionAmount();
        double next = s.shield.next(e.ticksExisted, current, PraetorConfig.shieldMax, true);
        if (next > current) {
            e.setAbsorptionAmount((float) next);
        }
    }

    /** The rune burst and charge sound when a hit lands while the shield is up. Damage itself is untouched. */
    static void onHurt(EntityLivingBase e, net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!active() || e.getAbsorptionAmount() <= 0.0F) {
            return;
        }
        int attacker = event.getSource().getTrueSource() != null ? event.getSource().getTrueSource().getEntityId() : -2;
        PacketHandler.INSTANCE.sendToAllAround(new PacketFXShield(attacker, e.getEntityId()),
                new NetworkRegistry.TargetPoint(e.world.provider.getDimension(), e.posX, e.posY, e.posZ, 32.0D));
        e.world.playSound(null, e.posX, e.posY, e.posZ, SoundsTC.runicShieldCharge, SoundCategory.HOSTILE, 0.66F,
                1.0F + (e.getRNG().nextFloat() - e.getRNG().nextFloat()) * 0.2F);
    }
}
