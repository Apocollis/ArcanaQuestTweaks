package com.apocollis.aqtweaks.ftb;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.feed_the_beast.ftblib.lib.data.ForgePlayer;
import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import com.feed_the_beast.ftblib.lib.data.Universe;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Records relation changes and shows them, one line at a time, on the action bar of the affected player. */
public final class NoticeService {

    private static final int CHECK_INTERVAL = 20;
    private static final int GAP_TICKS = 70;
    private static final int LOGIN_DELAY_TICKS = 100;

    private final Map<UUID, Integer> nextAt = new HashMap<>();

    public static void record(ForgePlayer player, String kind, ForgeTeam team, int before, int after) {
        NoticeStore store = NoticeStore.get();
        if (store != null) {
            store.record(player.getId(), kind, team.getUID(), team.getTitle().getUnformattedText(), before, after);
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server != null) {
            nextAt.put(event.player.getUniqueID(), server.getTickCounter() + LOGIN_DELAY_TICKS);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        nextAt.remove(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        int tick = server.getTickCounter();
        if (tick % CHECK_INTERVAL != 0) {
            return;
        }
        NoticeStore store = NoticeStore.get();
        if (store == null) {
            return;
        }
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUniqueID();
            if (!store.hasPending(id) || nextAt.getOrDefault(id, 0) > tick) {
                continue;
            }
            Map.Entry<String, NoticeStore.Entry> e = store.pop(id);
            if (e == null) {
                continue;
            }
            if (!ArcanaQuestTweaksConfig.TeamsConfig.relationNotices || !store.showNotices(id)) {
                continue;
            }
            String kind = e.getKey().substring(0, 1);
            String key = NoticeRules.langKey(kind, e.getValue().baseline, e.getValue().latest);
            if (key != null) {
                player.sendStatusMessage(new TextComponentTranslation(key, e.getValue().name), true);
                nextAt.put(id, tick + GAP_TICKS);
            }
        }
    }

    /** Used by the settings rows. */
    public static Universe universe() {
        return Universe.loaded() ? Universe.get() : null;
    }
}
