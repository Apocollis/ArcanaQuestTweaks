package com.apocollis.aqtweaks.embers;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.mixin.AccessorEntityLivingBaseUse;
import com.apocollis.aqtweaks.reskillable.MagicSchoolPresence;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import teamroots.embers.api.item.IProjectileWeapon;

/**
 * Live Spark charges Embers hold-to-charge weapons faster (plan 20261222-2300). While a player with the perk holds
 * an {@link IProjectileWeapon} (Blazing Ray, Cinder Staff) the use count is lowered by extra ticks at a steady rate,
 * so the charge counted on release (and the sounds and particles that read the same count) reaches its maximum
 * sooner. Runs on both sides with the same deterministic counter.
 */
public final class LiveSparkCharge {

    /**
     * One map per side: in singleplayer the client and the integrated server run on two threads and both fire this
     * handler, and a {@code WeakHashMap} is not thread-safe. Each map is then only touched by its own thread.
     */
    private static final Map<EntityPlayer, int[]> SERVER_TICKS = new WeakHashMap<>();
    private static final Map<EntityPlayer, int[]> CLIENT_TICKS = new WeakHashMap<>();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer player = event.player;
        Map<EntityPlayer, int[]> ticks = player.world.isRemote ? CLIENT_TICKS : SERVER_TICKS;
        double speed = ArcanaQuestTweaksConfig.ReskillableModuleConfig.magic.liveSparkChargeSpeed;
        if (speed <= 1.0D || !player.isHandActive()
                || !(player.getActiveItemStack().getItem() instanceof IProjectileWeapon)
                || !MagicSchoolPresence.unlocked(player, "aqtweaks:live_spark",
                        ArcanaQuestTweaksConfig.ReskillableModuleConfig.perks.liveSpark.enable)) {
            ticks.remove(player);
            return;
        }
        int[] counter = ticks.computeIfAbsent(player, p -> new int[1]);
        int extra = LiveSparkChargeMath.extraTicks(counter[0]++, speed);
        if (extra <= 0) return;
        AccessorEntityLivingBaseUse use = (AccessorEntityLivingBaseUse) player;
        use.aqtweaks$setUseCount(Math.max(2, use.aqtweaks$getUseCount() - extra));
    }
}
