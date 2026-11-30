package com.apocollis.aqtweaks.client;

import java.util.HashMap;
import java.util.Map;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Diagnostic for doubled tile entities on the client (doubled spawner particles). {@code /aqtiles} counts the tile
 * entities the client holds at a block; with {@code Chunk Resend Trace} on, a chunk loaded over an existing one is logged.
 */
public final class ClientChunkTrace {

    private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger("AQTweaks-ChunkTrace");

    private final Map<Long, Chunk> loaded = new HashMap<>();

    private ClientChunkTrace() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ClientChunkTrace());
        ClientCommandHandler.instance.registerCommand(new CommandAqTiles());
    }

    private static boolean enabled() {
        return ArcanaQuestTweaksConfig.ClientModuleConfig.chunkTrace.enabled;
    }

    @SubscribeEvent
    public void onLoad(ChunkEvent.Load event) {
        if (!enabled() || !event.getWorld().isRemote) {
            return;
        }
        Chunk chunk = event.getChunk();
        long key = ChunkPos.asLong(chunk.x, chunk.z);
        Chunk old = loaded.put(key, chunk);
        if (old != null && old != chunk) {
            int tiles = old.getTileEntityMap().size();
            LOGGER.info("[aqtweaks chunk trace] chunk {},{} loaded over an existing chunk (old had {} tile entities, none unloaded)",
                    chunk.x, chunk.z, tiles);
            if (tiles > 0) {
                new Throwable("chunk replace").printStackTrace();
            }
        }
    }

    @SubscribeEvent
    public void onUnload(ChunkEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            return;
        }
        Chunk chunk = event.getChunk();
        long key = ChunkPos.asLong(chunk.x, chunk.z);
        if (loaded.get(key) == chunk) {
            loaded.remove(key);
        }
    }

    public static final class CommandAqTiles extends CommandBase {
        @Override
        public String getName() {
            return "aqtiles";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/aqtiles [x y z]  (default: the block you look at)";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            Minecraft mc = Minecraft.getMinecraft();
            World world = mc.world;
            if (world == null) {
                return;
            }
            BlockPos pos;
            if (args.length >= 3) {
                pos = new BlockPos(Integer.parseInt(args[0]), Integer.parseInt(args[1]), Integer.parseInt(args[2]));
            } else {
                RayTraceResult hit = mc.objectMouseOver;
                if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
                    say(sender, "Look at a block or give x y z.");
                    return;
                }
                pos = hit.getBlockPos();
            }
            int inLoaded = 0;
            int inTickable = 0;
            StringBuilder ids = new StringBuilder();
            for (TileEntity te : world.loadedTileEntityList) {
                if (pos.equals(te.getPos())) {
                    inLoaded++;
                    ids.append(" #").append(Integer.toHexString(System.identityHashCode(te)))
                            .append(te.isInvalid() ? "(invalid)" : "");
                }
            }
            for (TileEntity te : world.tickableTileEntities) {
                if (pos.equals(te.getPos())) {
                    inTickable++;
                }
            }
            Chunk chunk = world.getChunk(pos);
            TileEntity mapped = chunk.getTileEntityMap().get(pos);
            say(sender, pos + " block " + world.getBlockState(pos).getBlock().getRegistryName()
                    + ": loadedTileEntityList " + inLoaded + ", tickable " + inTickable
                    + ", chunk map " + (mapped == null ? "none" : "#" + Integer.toHexString(System.identityHashCode(mapped)))
                    + (inLoaded > 0 ? ", list:" + ids : ""));
            say(sender, "chunk " + chunk.x + "," + chunk.z + " object #" + Integer.toHexString(System.identityHashCode(chunk)));
        }

        private static void say(ICommandSender sender, String text) {
            sender.sendMessage(new TextComponentString(text));
            LOGGER.info("[aqtweaks aqtiles] {}", text);
        }
    }
}
