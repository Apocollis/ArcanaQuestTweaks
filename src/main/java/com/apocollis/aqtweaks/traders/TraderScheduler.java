package com.apocollis.aqtweaks.traders;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.comfort.home.HomeRecord;
import com.apocollis.aqtweaks.comfort.home.HomeRegistry;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.smileycorp.traders.common.WanderingTraderSpawner;
import net.smileycorp.traders.common.entities.EntityWanderingTrader;
import net.smileycorp.traders.config.SpawnConfig;

/**
 * Dawn scheduler for wandering traders. The Traders Backport's own timer is switched off in the pack
 * ({@code tradersSpawn=false}); at the first tick of each game day every registered home whose owner is online and not
 * cooling down rolls once. The chance starts at the parent's {@code spawnChance}, rises by its increment per failed roll
 * and is capped at {@code traderMaxChance} (100 = a guaranteed trader). A success spawns through the parent's own
 * {@code spawn(world, player)} with the spawn anchored on the home's bed ({@link TraderHomeAnchor}), starts a cooldown
 * and tells the owner. Overworld clock; server thread only.
 */
public final class TraderScheduler {

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || event.world.provider.getDimension() != 0
                || !ArcanaQuestTweaksConfig.TradersConfig.enableDawnSpawn) {
            return;
        }
        World overworld = event.world;
        TraderSavedData data = TraderSavedData.get(overworld);
        if (data == null) {
            return;
        }
        long time = overworld.getWorldTime();
        if (data.lastDay < 0L) {
            data.lastDay = TraderSchedule.dayIndex(time);
            data.markDirty();
            return;
        }
        if (!TraderSchedule.dayChanged(data.lastDay, time)) {
            return;
        }
        data.lastDay = TraderSchedule.dayIndex(time);
        data.markDirty();
        if (!overworld.getGameRules().getBoolean("doMobSpawning")) {
            return;
        }
        MinecraftServer server = overworld.getMinecraftServer();
        if (server == null) {
            return;
        }
        for (HomeRecord record : HomeRegistry.records()) {
            rollHome(server, data, record, data.lastDay);
        }
    }

    private static void rollHome(MinecraftServer server, TraderSavedData data, HomeRecord record, long today) {
        EntityPlayerMP owner = server.getPlayerList().getPlayerByUUID(record.owner);
        WorldServer world = DimensionManager.getWorld(record.dimension);
        if (owner == null || world == null) {
            return;
        }
        int start = SpawnConfig.spawnChance;
        int cap = ArcanaQuestTweaksConfig.TradersConfig.traderMaxChance;
        TraderSavedData.HomeState state = data.state(record.owner, start);
        if (TraderSchedule.onCooldownDays(today, state.lastSpawnDay, ArcanaQuestTweaksConfig.TradersConfig.traderHomeCooldownDays)) {
            return;
        }
        boolean spawned = false;
        if (TraderSchedule.succeeds(world.rand.nextInt(100), state.chance)) {
            TraderHomeAnchor.begin(record.bed);
            try {
                EntityWanderingTrader trader = WanderingTraderSpawner.getSpawner(world).spawn(world, owner);
                spawned = trader != null;
            } finally {
                TraderHomeAnchor.end();
            }
        }
        if (spawned) {
            state.chance = start;
            state.lastSpawnDay = today;
            if (ArcanaQuestTweaksConfig.TradersConfig.enableTraderNotice) {
                owner.sendMessage(new TextComponentTranslation("aqtweaks.trader.arrived"));
            }
        } else {
            state.chance = TraderSchedule.nextChance(state.chance, SpawnConfig.spawnChanceIncrement, start, cap);
        }
        data.markDirty();
    }
}
