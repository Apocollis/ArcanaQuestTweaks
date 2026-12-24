package com.apocollis.aqtweaks.dualwield;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Offhand throwables and parrying daggers (plan 20261222-1700): their right-click normally starts a throw charge or a
 * parry at once, which would swallow the offhand swing. While the player forms a dual wield pair, starting the use of the
 * offhand item is refused unless a token was granted (the client grants it when the button is held past the delay, or
 * at once when there is no target). Both sides run this handler: the client flag and the server token must agree.
 */
public final class DualUseGate {

    /** Client: set around the call that starts the offhand use. */
    public static boolean clientAllow;

    private static final Map<UUID, Integer> TOKENS = new HashMap<>();

    /** Server: grants one offhand use start to the player for the next few ticks. */
    public static void grant(EntityPlayer player) {
        TOKENS.put(player.getUniqueID(), player.ticksExisted + 10);
    }

    private static boolean take(EntityPlayer player) {
        Integer expiry = TOKENS.remove(player.getUniqueID());
        return expiry != null && player.ticksExisted <= expiry;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (event.getItem() != player.getHeldItemOffhand()) return; // only the offhand item
        if (DualWield.kindOf(event.getItem()) == DualWield.Kind.NONE || !DualWield.eligiblePair(player)) return;
        boolean allowed = player.world.isRemote ? clientAllow : take(player);
        if (!allowed) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TOKENS.remove(event.player.getUniqueID());
    }
}
