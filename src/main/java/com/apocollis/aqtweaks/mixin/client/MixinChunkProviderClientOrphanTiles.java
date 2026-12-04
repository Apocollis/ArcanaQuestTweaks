package com.apocollis.aqtweaks.mixin.client;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;

import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;

/**
 * Vanilla client bug: a full {@code SPacketChunkData} for a chunk the client already holds makes
 * {@code loadChunk} build a new {@code Chunk} without unloading the old one, so the old chunk's tile entities stay
 * valid in the world's tile lists (N resends leave N orphans per tile entity; Roguelike spawners show N sets of
 * flame particles). Before the replacement, drop the old chunk's tile entities from the world lists and invalidate
 * them. {@code Chunk.onUnload} is not used because it would also unload the chunk's entities, which the server
 * does not resend. Early json (client list): {@code ChunkProviderClient} is already loaded when late mixins prepare.
 */
@Mixin(ChunkProviderClient.class)
public abstract class MixinChunkProviderClientOrphanTiles {

    @Shadow
    private World world;

    @Shadow
    private Long2ObjectMap<Chunk> loadedChunks;

    @Inject(method = "loadChunk", at = @At("HEAD"))
    private void aqtweaks$dropOrphanTiles(int chunkX, int chunkZ, CallbackInfoReturnable<Chunk> cir) {
        if (!ArcanaQuestTweaksConfig.ClientModuleConfig.chunkTrace.fixOrphanTiles) {
            return;
        }
        Chunk old = loadedChunks.get(ChunkPos.asLong(chunkX, chunkZ));
        if (old == null || old.getTileEntityMap().isEmpty()) {
            return;
        }
        Set<TileEntity> orphans = Collections.newSetFromMap(new IdentityHashMap<>());
        orphans.addAll(old.getTileEntityMap().values());
        world.loadedTileEntityList.removeIf(orphans::contains);
        world.tickableTileEntities.removeIf(orphans::contains);
        for (TileEntity te : orphans) {
            te.invalidate();
        }
    }
}
