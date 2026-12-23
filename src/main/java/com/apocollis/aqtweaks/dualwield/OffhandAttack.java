package com.apocollis.aqtweaks.dualwield;

import com.apocollis.aqtweaks.ArcanaQuestTweaks;
import com.apocollis.aqtweaks.mixin.AccessorEntityLivingBaseSwing;
import com.apocollis.aqtweaks.network.PacketOffhandSwing;
import com.google.common.collect.Multimap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The offhand melee attack (plan 20261222-1700). The server temporarily swaps the main and offhand stacks and their
 * main-hand attribute modifiers, runs vanilla's {@code attackTargetEntityWithCurrentItem} (so the weapon's own hit
 * effects, enchantments, crits, stamina cost, Reskillable locks, the armor bypass and the DSS combo all see the offhand
 * weapon as the main-hand weapon), and always swaps everything back.
 */
public final class OffhandAttack {

    /** Ticks since the player's last offhand swing; new players start ready. Server thread only. */
    private static final Map<EntityPlayer, int[]> SINCE = new WeakHashMap<>();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) return;
        int[] c = SINCE.computeIfAbsent(event.player, p -> new int[] {1000});
        if (c[0] < 1000) c[0]++;
    }

    static boolean ready(EntityPlayer player) {
        int[] c = SINCE.get(player);
        return c == null || c[0] >= DualWield.cooldownTicks(player);
    }

    private static void reset(EntityPlayer player) {
        SINCE.computeIfAbsent(player, p -> new int[1])[0] = 0;
    }

    /** Server side: attack {@code target} with the offhand weapon if every rule allows it. */
    public static void perform(EntityPlayerMP player, Entity target) {
        if (target == player) return;
        if (!player.isEntityAlive() || player.isSpectator() || player.isHandActive()) return;
        if (!DualWield.eligiblePair(player) || !ready(player)) return;
        if (target == null || !target.isEntityAlive()) {
            // A tap with nothing to hit (or a target that just died): the arm swing only, no damage.
            broadcastSwing(player);
            reset(player);
            return;
        }
        double limit = player.canEntityBeSeen(target) ? 36.0D : 9.0D;
        if (player.getDistanceSq(target) > limit) return;

        InventoryPlayer inv = player.inventory;
        int slot = inv.currentItem;
        ItemStack origMain = inv.mainInventory.get(slot);
        ItemStack origOff = inv.offHandInventory.get(0);
        Multimap<String, AttributeModifier> mainMods = origMain.getAttributeModifiers(EntityEquipmentSlot.MAINHAND);
        Multimap<String, AttributeModifier> offMods = origOff.getAttributeModifiers(EntityEquipmentSlot.MAINHAND);
        AccessorEntityLivingBaseSwing swing = (AccessorEntityLivingBaseSwing) player;
        int savedSwing = swing.aqtweaks$getTicksSinceLastSwing();
        boolean swapped = false;
        try {
            player.getAttributeMap().removeAttributeModifiers(mainMods);
            inv.mainInventory.set(slot, origOff);
            inv.offHandInventory.set(0, origMain);
            player.getAttributeMap().applyAttributeModifiers(offMods);
            swapped = true;
            // The offhand has its own cooldown (checked above); the swing counts as fully charged for vanilla's scaling.
            swing.aqtweaks$setTicksSinceLastSwing(1000);
            DualUseState.inOffhandSwing = true;
            player.attackTargetEntityWithCurrentItem(target);
        } finally {
            DualUseState.inOffhandSwing = false;
            if (swapped) {
                ItemStack nowMain = inv.mainInventory.get(slot); // the offhand weapon, possibly damaged or broken
                player.getAttributeMap().removeAttributeModifiers(offMods);
                inv.mainInventory.set(slot, origMain);
                inv.offHandInventory.set(0, nowMain);
                player.getAttributeMap().applyAttributeModifiers(mainMods);
            }
            swing.aqtweaks$setTicksSinceLastSwing(savedSwing);
        }
        broadcastSwing(player);
        reset(player);
    }

    /**
     * Tells the players tracking this player to swing the offhand arm. The player's own client starts its swing when
     * it sends the click, and vanilla's single swing slot is not used, so both hands can swing at once.
     */
    private static void broadcastSwing(EntityPlayerMP player) {
        if (!(player.world instanceof WorldServer)) return;
        PacketOffhandSwing msg = new PacketOffhandSwing(player.getEntityId());
        for (EntityPlayer other : ((WorldServer) player.world).getEntityTracker().getTrackingPlayers(player)) {
            if (other instanceof EntityPlayerMP) ArcanaQuestTweaks.NETWORK.sendTo(msg, (EntityPlayerMP) other);
        }
    }
}
