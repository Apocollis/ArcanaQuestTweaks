package com.apocollis.aqtweaks.thaumcraft.huntparty;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.CultHuntConfig;
import com.apocollis.aqtweaks.comfort.home.HomeRecord;
import com.apocollis.aqtweaks.comfort.home.HomeRegistry;
import com.apocollis.aqtweaks.gamestages.AqGameStages;
import com.apocollis.aqtweaks.thaumcraft.huntparty.HomeWatchState.Phase;
import com.bewitchment.Util;
import com.bewitchment.api.capability.extendedplayer.ExtendedPlayer;
import com.bewitchment.api.event.VoodooEvent;
import com.bewitchment.api.registry.Curse;
import com.bewitchment.registry.ModObjects;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Home Watch (plan 20261223-0930, docs/cultist-battlemage.md): at midnight a hunted player with a home may sense a
 * hostile presence. If they come home before dawn a cult party is raised at the home; defeating it ends the incident
 * with no taglock. Dawn passing undefended, or losing the raid, gives the cult a taglock, and 2 to 4 dawns later a ritual
 * (a hex or a voodoo stab) lands at the next midnight, off screen, unless a Voodoo Protection poppet absorbs it or a
 * Curse Cleansing rite burns the taglock. Nothing is ever taken from, or landed on, a player who is offline: a logoff
 * during the presence or the raid cancels it with no taglock and queues it for the next midnight, and a pending ritual
 * only waits. The incident state is the player's own ({@link HomeWatchData}); the clock is the overworld's.
 */
public class HomeWatchHandler {
    private static final Logger LOG = LogManager.getLogger("AQTweaks-HomeWatch");
    private static final int CHECK_INTERVAL = 20;

    private final Random rnd = new Random();
    private long lastTime = -1L;

    private static CultHuntConfig.HomeWatch cfg() {
        return CultHuntConfig.homeWatch;
    }

    private static boolean active() {
        return CultHuntConfig.enable && cfg().enable;
    }

    // ----- the night clock ------------------------------------------------------------------------------

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient() || event.world.provider.getDimension() != 0) {
            return;
        }
        if (!active()) {
            lastTime = -1L;
            return;
        }
        long now = event.world.getWorldTime();
        if (lastTime < 0L || now < lastTime) { // the first tick, or the clock was set back
            lastTime = now;
            return;
        }
        if (now == lastTime) {
            return;
        }
        long last = lastTime;
        lastTime = now;
        MinecraftServer server = event.world.getMinecraftServer();
        if (server == null) {
            return;
        }
        int rollTod = cfg().rollTimeOfDay;
        int endTod = cfg().windowEndsTimeOfDay;
        long midnight = HomeWatchRules.midnightIn(last, now, rollTod);
        boolean dawn = HomeWatchRules.dawnCrossed(last, now, endTod);
        boolean dawnFirst = dawn && (midnight < 0L || HomeWatchRules.nextTimeOfDay(last, endTod) < midnight);
        if (dawnFirst) {
            onDawn(server);
        }
        if (midnight >= 0L) {
            HomeWatchRules.Crossing crossing = HomeWatchRules.midnight(last, now, rollTod, endTod);
            for (EntityPlayerMP player : new ArrayList<>(server.getPlayerList().getPlayers())) {
                onMidnight(player, event.world, midnight, crossing);
            }
        }
        if (dawn && !dawnFirst) {
            onDawn(server);
        }
    }

    /** A dawn passed: every online owner with a pending ritual spends one day of the delay. */
    private void onDawn(MinecraftServer server) {
        for (EntityPlayerMP player : new ArrayList<>(server.getPlayerList().getPlayers())) {
            HomeWatchState st = HomeWatchData.load(player);
            if (st.phase == Phase.TAGLOCK) {
                st.onDawn();
                HomeWatchData.save(player, st);
            }
        }
    }

    private void onMidnight(EntityPlayerMP player, World overworld, long midnight, HomeWatchRules.Crossing crossing) {
        HomeWatchState st = HomeWatchData.load(player);
        long total = overworld.getTotalWorldTime();
        if (st.phase == Phase.TAGLOCK) {
            if (st.ritualDue() && ritualAllowed(player)) {
                runRitual(player, st, HomeWatchRules.dayOf(midnight));
                HomeWatchData.save(player, st);
            }
            return;
        }
        if (st.phase != Phase.IDLE) {
            return;
        }
        HomeRecord home = HomeRegistry.recordOf(player.getUniqueID());
        if (!eligible(player, home, st, total)) {
            if (st.queued) {
                st.queued = false;
                HomeWatchData.save(player, st);
            }
            return;
        }
        if (crossing == HomeWatchRules.Crossing.SKIPPED) {
            return; // a time skip passed the dawn too: the player had no chance to react, so nothing rolls tonight
        }
        boolean start;
        if (st.queued) {
            start = true;
        } else {
            long today = HomeWatchRules.dayOf(midnight);
            if (HomeWatchRules.cooldownActive(today, st.cooldownUntilDay)) {
                return;
            }
            int base = cfg().rollBaseChance;
            if (st.chance < 0) {
                st.chance = base;
            }
            start = HomeWatchRules.rollSucceeds(rnd.nextInt(100), st.chance);
            st.chance = start ? base : HomeWatchRules.nextChance(st.chance, cfg().rollIncrement, base, cfg().rollMax);
        }
        if (start) {
            beginWatch(player, st, home, midnight, total);
        }
        HomeWatchData.save(player, st);
    }

    private boolean eligible(EntityPlayerMP player, HomeRecord home, HomeWatchState st, long total) {
        if (home == null || !home.qualified || !holdsStage(player) || player.isDead || player.getHealth() <= 0.0F
                || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (st.graceUntil == 0L) {
            st.graceUntil = total + cfg().graceMinutes * 1200L;
        }
        return total >= st.graceUntil;
    }

    private static boolean holdsStage(EntityPlayerMP player) {
        return AqGameStages.hasStage(player, cfg().stage);
    }

    private static boolean ritualAllowed(EntityPlayerMP player) {
        return !player.isDead && player.getHealth() > 0.0F && !player.isCreative() && !player.isSpectator();
    }

    private void beginWatch(EntityPlayerMP player, HomeWatchState st, HomeRecord home, long midnight, long total) {
        long end = HomeWatchRules.windowEnd(midnight, cfg().windowEndsTimeOfDay);
        boolean already = HomeWatchRules.within(player.dimension == home.dimension, player.getDistanceSq(home.bed),
                cfg().arriveRadius);
        st.startWatch(end, already ? total + cfg().alreadyHomeDelaySeconds * 20L : -1L);
        notice(player, "aqtweaks.homewatch.sense");
        if (cfg().wakeSleepingPlayer && player.isPlayerSleeping()) {
            player.wakeUpPlayer(true, true, false);
        }
        LOG.info("[HomeWatch] presence sensed for {}; the window closes at world time {}", player.getName(), end);
    }

    // ----- the presence and the raid --------------------------------------------------------------------

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP) || !active()) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (player.ticksExisted % CHECK_INTERVAL != 0) {
            return;
        }
        World overworld = HomeWatchData.overworld(player);
        if (overworld == null) {
            return;
        }
        HomeWatchState st = HomeWatchData.load(player);
        boolean changed = false;
        if (st.graceUntil == 0L && holdsStage(player)) {
            st.graceUntil = overworld.getTotalWorldTime() + cfg().graceMinutes * 1200L;
            changed = true;
        }
        if (st.phase == Phase.WATCH) {
            tickWatch(player, st, overworld);
            changed = true;
        } else if (st.phase == Phase.RAID) {
            tickRaid(player, st, overworld);
            changed = true;
        }
        if (changed) {
            HomeWatchData.save(player, st);
        }
    }

    private void tickWatch(EntityPlayerMP player, HomeWatchState st, World overworld) {
        HomeRecord home = HomeRegistry.recordOf(player.getUniqueID());
        if (home == null || !home.qualified || !holdsStage(player)) {
            st.dropQuiet(); // the home or the stage is gone: nothing to defend
            return;
        }
        long total = overworld.getTotalWorldTime();
        if (st.windowClosed(overworld.getWorldTime())) {
            obtainTaglock(player, st);
            return;
        }
        boolean inside = HomeWatchRules.within(player.dimension == home.dimension, player.getDistanceSq(home.bed),
                cfg().arriveRadius);
        if (st.shouldLaunch(total, inside)) {
            HuntPartyHandler hunt = HuntPartyHandler.instance();
            if (hunt != null && hunt.launchRaid(player, home.bed, HomeWatchData.raidTag(player))) {
                st.startRaid(total + cfg().raidTimeoutMinutes * 1200L);
                LOG.info("[HomeWatch] raid at {}'s home", player.getName());
            }
        }
    }

    private void tickRaid(EntityPlayerMP player, HomeWatchState st, World overworld) {
        HomeRecord home = HomeRegistry.recordOf(player.getUniqueID());
        if (home == null || !home.qualified || !holdsStage(player)) {
            removeRaid(player);
            st.dropQuiet();
            return;
        }
        long total = overworld.getTotalWorldTime();
        boolean sameDim = player.dimension == home.dimension;
        if (HomeWatchRules.raidLost(sameDim, player.getDistanceSq(home.bed), cfg().leaveRadius, total, st.raidEnd)) {
            removeRaid(player);
            obtainTaglock(player, st);
            return;
        }
        HuntPartyHandler hunt = HuntPartyHandler.instance();
        boolean pending = hunt != null && hunt.hasPendingArrival(HomeWatchData.raidTag(player));
        if (!pending && countMembers(player) == 0) {
            st.defended(HomeWatchData.today(overworld), cfg().cooldownDays);
            notice(player, "aqtweaks.homewatch.fade");
            LOG.info("[HomeWatch] {} defended the home", player.getName());
        }
    }

    private void obtainTaglock(EntityPlayerMP player, HomeWatchState st) {
        st.taglock(HomeWatchRules.ritualDelayDays(rnd, cfg().ritualDelayMinDays, cfg().ritualDelayMaxDays));
        notice(player, "aqtweaks.taglock.marked");
        LOG.info("[HomeWatch] {} was marked; the ritual lands after {} dawns", player.getName(), st.ritualDays);
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!active() || !(event.getEntityLiving() instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        HomeWatchState st = HomeWatchData.load(player);
        if (st.phase == Phase.RAID) { // dying in the raid loses the home
            removeRaid(player);
            obtainTaglock(player, st);
            HomeWatchData.save(player, st);
        }
    }

    // ----- offline and restart --------------------------------------------------------------------------

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        cancelOffline(event.player);
    }

    /** A crash or a restart never fired a logout: the same cancel runs at the next login. */
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        cancelOffline(event.player);
    }

    private void cancelOffline(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP)) {
            return;
        }
        HomeWatchState st = HomeWatchData.load(player);
        if (st.cancelOffline()) {
            removeRaid((EntityPlayerMP) player);
            HomeWatchData.save(player, st);
            LOG.info("[HomeWatch] {}'s incident was cancelled while offline; it is queued for the next midnight", player.getName());
        }
    }

    /** A raid member that loads in with no active raid for its owner (a restart, a logoff) is removed. */
    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        Entity e = event.getEntity();
        if (event.getWorld().isRemote || e.getTags().isEmpty()) {
            return;
        }
        String owner = ownerOf(e);
        if (owner == null) {
            return;
        }
        MinecraftServer server = event.getWorld().getMinecraftServer();
        EntityPlayerMP player = null;
        try {
            player = server == null ? null : server.getPlayerList().getPlayerByUUID(java.util.UUID.fromString(owner));
        } catch (IllegalArgumentException ignored) {
            // a malformed tag: treat as an orphan
        }
        if (player == null || HomeWatchData.load(player).phase != Phase.RAID) {
            event.setCanceled(true);
        }
    }

    private static String ownerOf(Entity e) {
        for (String tag : e.getTags()) {
            if (tag.startsWith(HuntPartyHandler.RAID_TAG)) {
                return tag.substring(HuntPartyHandler.RAID_TAG.length());
            }
        }
        return null;
    }

    private static int countMembers(EntityPlayerMP player) {
        String id = HomeWatchData.raidTag(player);
        int n = 0;
        for (Entity e : player.world.loadedEntityList) {
            if (e instanceof EntityLiving && e.isEntityAlive() && id.equals(ownerOf(e))) {
                n++;
            }
        }
        return n;
    }

    /** Removes every member of this owner's raid (queued or standing) from every loaded world. */
    private static void removeRaid(EntityPlayerMP player) {
        String id = HomeWatchData.raidTag(player);
        HuntPartyHandler hunt = HuntPartyHandler.instance();
        if (hunt != null) {
            hunt.cancelArrivals(id);
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        for (WorldServer world : server.worlds) {
            for (Entity e : new ArrayList<>(world.loadedEntityList)) {
                if (e instanceof EntityLiving && id.equals(ownerOf(e))) {
                    e.setDead();
                }
            }
        }
    }

    // ----- the ritual -----------------------------------------------------------------------------------

    private void runRitual(EntityPlayerMP player, HomeWatchState st, long today) {
        boolean empowered = AqGameStages.hasStage(player, "empowered");
        boolean done = false;
        if (HomeWatchRules.isHex(rnd.nextDouble(), cfg().hexChance)) {
            done = landHex(player, empowered);
        }
        if (!done) {
            landStab(player, empowered);
        }
        st.ritualEnded(today, cfg().cooldownDays);
        LOG.info("[HomeWatch] the ritual landed on {}", player.getName());
    }

    /** False when no curse in the pool is free (the player carries them all), so the caller stabs instead. */
    private boolean landHex(EntityPlayerMP player, boolean empowered) {
        ExtendedPlayer ep = player.getCapability(ExtendedPlayer.CAPABILITY, null);
        if (ep == null) {
            return false;
        }
        Set<String> held = new HashSet<>();
        for (Curse c : ep.getCurses()) {
            if (c.getRegistryName() != null) {
                held.add(c.getRegistryName().toString().toLowerCase(Locale.ROOT));
            }
        }
        String pick = HomeWatchRules.pickCurse(Arrays.asList(cfg().hexCurses), held, rnd.nextDouble());
        if (pick == null) {
            return false;
        }
        IForgeRegistry<Curse> registry = GameRegistry.findRegistry(Curse.class);
        Curse curse = registry == null ? null : registry.getValue(new ResourceLocation(pick));
        if (curse == null) {
            LOG.warn("[HomeWatch] Hex Curses names an unknown curse '{}'", pick);
            return false;
        }
        if (Util.attemptDamagePoppet(player, ModObjects.poppet_voodooprotection)) {
            notice(player, "aqtweaks.homewatch.poppet");
            return true;
        }
        int ticks = HomeWatchRules.hexDuration(cfg().hexDurationTicks, cfg().hexDurationEmpoweredTicks, empowered);
        curse.apply(player, ticks);
        ResourceLocation id = curse.getRegistryName();
        if (cfg().enableNotice && id != null) {
            player.sendMessage(new TextComponentTranslation("aqtweaks.homewatch.hex",
                    new TextComponentTranslation("curse." + id.getNamespace() + "." + id.getPath())));
        }
        return true;
    }

    private void landStab(EntityPlayerMP player, boolean empowered) {
        FakePlayer caster = FakePlayerFactory.getMinecraft((WorldServer) player.world);
        if (MinecraftForge.EVENT_BUS.post(new VoodooEvent(caster, player))) { // the Voodoo Protection poppet cancels it
            notice(player, "aqtweaks.homewatch.poppet");
            return;
        }
        float damage = HomeWatchRules.stabDamage(cfg().voodooDamage, cfg().voodooDamageEmpowered, empowered);
        if (damage > 0.0F) {
            player.attackEntityFrom(DamageSource.MAGIC, damage);
        }
        if (cfg().voodooWeaknessTicks > 0) {
            player.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, cfg().voodooWeaknessTicks));
        }
        notice(player, "aqtweaks.homewatch.stab");
    }

    private static void notice(EntityPlayerMP player, String key) {
        if (cfg().enableNotice) {
            player.sendMessage(new TextComponentTranslation(key));
        }
    }
}
