package com.apocollis.aqtweaks.gamestages.client;

import net.darkhax.gamestages.event.GameStageEvent;
import net.darkhax.gamestages.event.StagesSyncedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Client sync state for Game Stages consumers (Patchouli unlock toasts and the like). Tracks whether the first
 * sync of this server connection has arrived, so a consumer can stay quiet for the initial catch-up and react only
 * to later grants. The flag resets on {@code ClientDisconnectionFromServerEvent}, never on a dimension change.
 * Registered by {@code ClientProxy} when {@code gamestages} is loaded.
 */
@SideOnly(Side.CLIENT)
public final class AqGameStagesClient {

    /** What a listener is told. */
    public static final class SyncContext {
        /** True for the first sync of this connection, false for later syncs. */
        public final boolean initialSync;

        SyncContext(boolean initialSync) {
            this.initialSync = initialSync;
        }
    }

    private static final List<Consumer<SyncContext>> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile boolean initialSyncCompleted;

    public static void registerSyncListener(Consumer<SyncContext> listener) {
        LISTENERS.add(listener);
    }

    public static boolean isInitialSyncCompleted() {
        return initialSyncCompleted;
    }

    @SubscribeEvent
    public void onSynced(StagesSyncedEvent event) {
        boolean initial = !initialSyncCompleted;
        initialSyncCompleted = true;
        SyncContext context = new SyncContext(initial);
        for (Consumer<SyncContext> listener : LISTENERS) {
            listener.accept(context);
        }
    }

    /** Client-side added events only count once the first sync is done; the listeners get a non-initial context. */
    @SubscribeEvent
    public void onStageAdded(GameStageEvent.Added event) {
        if (!initialSyncCompleted || !event.getEntityPlayer().world.isRemote) {
            return;
        }
        SyncContext context = new SyncContext(false);
        for (Consumer<SyncContext> listener : LISTENERS) {
            listener.accept(context);
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        initialSyncCompleted = false;
    }
}
