package com.apocollis.aqtweaks.dualwield;

import java.util.UUID;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Main-hand attack speed while a dual wield pair is held (plan 20261222-1700): a transient multiply-total attribute
 * modifier set from the speed table, so the cooldown, Enforce Weapon Attack Speed and the DSS combo timer all follow.
 * Server side; vanilla syncs the attribute to the client.
 */
public final class DualWieldSpeed {

    public static final UUID MODIFIER_ID = UUID.fromString("3e8a7c11-5d2a-4b7e-9a31-6d1c2f0b7a55");

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) return;
        EntityPlayer player = event.player;
        IAttributeInstance attr = player.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED);
        if (attr == null) return;
        double factor = DualWield.eligiblePair(player) ? DualWield.pairSpeed(player).main : 1.0D;
        AttributeModifier existing = attr.getModifier(MODIFIER_ID);
        if (Math.abs(factor - 1.0D) < 1e-6) {
            if (existing != null) attr.removeModifier(MODIFIER_ID);
            return;
        }
        double amount = factor - 1.0D;
        if (existing != null && Math.abs(existing.getAmount() - amount) < 1e-6) return;
        if (existing != null) attr.removeModifier(MODIFIER_ID);
        attr.applyModifier(new AttributeModifier(MODIFIER_ID, "aqtweaks.dualwield", amount, 2).setSaved(false));
    }

    /** The main-hand factor currently applied to this player (1.0 when none). */
    public static double currentMainFactor(EntityPlayer player) {
        IAttributeInstance attr = player.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED);
        if (attr == null) return 1.0D;
        AttributeModifier m = attr.getModifier(MODIFIER_ID);
        return m == null ? 1.0D : Math.max(0.1D, 1.0D + m.getAmount());
    }
}
