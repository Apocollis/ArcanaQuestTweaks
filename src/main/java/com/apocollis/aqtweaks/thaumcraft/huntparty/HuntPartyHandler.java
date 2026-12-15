package com.apocollis.aqtweaks.thaumcraft.huntparty;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.CultHuntConfig;
import com.apocollis.aqtweaks.gamestages.AqGameStages;
import com.apocollis.aqtweaks.thaumcraft.battlemage.EntityEscortPortal;
import com.apocollis.aqtweaks.thaumcraft.battlemage.EscortSpawner;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import mcjty.tools.cache.StructureCache;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import thaumcraft.common.lib.SoundsTC;

/**
 * The Cultist Hunt (plan 20261214-0600): once a player holds {@code hunted}, a party of Crimson cultists arrives through a
 * cosmetic portal 24 to 40 blocks away every 30 minutes (plus or minus 10) of play. From {@code empowered} the party is the
 * larger one, or with a small chance a single Battlemage. The clock is per player, kept in the player's persisted data, and
 * only runs while the player is awake, in an allowed dimension and not in a prohibited structure (a player home).
 * Members join the world normally, so the modifier rows of {@code spawn_modifiers.json} give them their level.
 */
public class HuntPartyHandler {
    private static final Logger LOG = LogManager.getLogger("AQTweaks-CultHunt");
    private static final String TAG = "aqtweaks_hunt_remaining";
    private static final int CHECK_INTERVAL = 20;
    private static final int SPOT_TRIES = 8;
    private static final int MEMBER_STAGGER_EXTRA = 15;

    /** A party that has been placed and is dropping out of its portal. Not saved: a restart mid-arrival drops the rest. */
    private static final class Arrival {
        final int dimension;
        final double x;
        final double y;
        final double z;
        final List<String> ids;
        final UUID playerId;
        int elapsed;
        int spawned;

        Arrival(int dimension, double x, double y, double z, List<String> ids, UUID playerId) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.ids = ids;
            this.playerId = playerId;
        }
    }

    private final List<Arrival> arrivals = new ArrayList<>();
    private final Random rnd = new Random();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (!CultHuntConfig.enable || player.ticksExisted % CHECK_INTERVAL != 0 || !AqGameStages.hasStage(player, "hunted")) {
            return;
        }
        NBTTagCompound data = persisted(player);
        if (!data.hasKey(TAG)) {
            data.setInteger(TAG, HuntSchedule.nextDelayTicks(rnd, CultHuntConfig.intervalMinutes, CultHuntConfig.jitterMinutes));
        }
        boolean counting = canBeHunted(player);
        int remaining = HuntSchedule.advance(data.getInteger(TAG), counting, CHECK_INTERVAL);
        if (counting && HuntSchedule.due(remaining)) {
            remaining = tryParty(player) ? HuntSchedule.nextDelayTicks(rnd, CultHuntConfig.intervalMinutes, CultHuntConfig.jitterMinutes)
                    : CultHuntConfig.retrySeconds * 20;
        }
        data.setInteger(TAG, remaining);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || arrivals.isEmpty()) {
            return;
        }
        net.minecraft.server.MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) {
            return;
        }
        for (Iterator<Arrival> it = arrivals.iterator(); it.hasNext();) {
            Arrival a = it.next();
            World world = server.getWorld(a.dimension);
            int due = EscortSpawner.dueNow(a.elapsed, a.spawned, a.ids.size());
            for (int i = 0; i < due; i++) {
                spawnMember(world, a, a.ids.get(a.spawned));
                a.spawned++;
            }
            a.elapsed++;
            if (a.spawned >= a.ids.size()) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public void onLogout(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        arrivals.removeIf(a -> a.playerId.equals(event.player.getUniqueID()));
    }

    private static NBTTagCompound persisted(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    private static boolean canBeHunted(EntityPlayerMP player) {
        if (player.isDead || player.getHealth() <= 0.0F || player.isPlayerSleeping()) {
            return false;
        }
        if (CultHuntConfig.skipCreative && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        for (int dim : CultHuntConfig.excludedDimensions) {
            if (dim == player.dimension) {
                return false;
            }
        }
        return !prohibited(player.world, player.getPosition());
    }

    private static boolean prohibited(World world, BlockPos pos) {
        for (String name : CultHuntConfig.prohibitedStructures) {
            if (name != null && !name.trim().isEmpty() && StructureCache.CACHE.isInStructure(world, name.trim(), pos)) {
                return true;
            }
        }
        return false;
    }

    /** Opens a portal and queues the party. False when it could not (no spot, cap reached, nothing to send): retry soon. */
    private boolean tryParty(EntityPlayerMP player) {
        World world = player.world;
        if (!(world instanceof WorldServer)) {
            return false;
        }
        int near = countNearby(player);
        if (HuntPicker.capReached(near, CultHuntConfig.nearbyCap)) {
            return false;
        }
        boolean empowered = AqGameStages.hasStage(player, "empowered");
        List<String> ids = HuntPicker.party(rnd, empowered, HuntPicker.expand(CultHuntConfig.huntedParty),
                HuntPicker.expand(CultHuntConfig.empoweredParty), CultHuntConfig.battlemageEntity,
                CultHuntConfig.empoweredBattlemageChance);
        ids.removeIf(id -> !net.minecraftforge.fml.common.registry.ForgeRegistries.ENTITIES.containsKey(new ResourceLocation(id)));
        if (ids.isEmpty()) {
            LOG.warn("[CultHunt] no registered party member to send; check Hunted Party / Empowered Party");
            return false;
        }
        double[] spot = findSpot(player);
        if (spot == null) {
            return false;
        }
        EntityEscortPortal portal = new EntityEscortPortal(world);
        portal.setLocationAndAngles(spot[0], spot[1], spot[2], rnd.nextFloat() * 360.0F, 0.0F);
        int life = Math.max(EscortSpawner.PORTAL_LIFE_TICKS, EscortSpawner.spawnTick(ids.size() - 1) + MEMBER_STAGGER_EXTRA);
        portal.setLifeTicks(life);
        if (!world.spawnEntity(portal)) {
            return false;
        }
        world.playSound(null, spot[0], spot[1], spot[2], SoundsTC.evilportal, SoundCategory.HOSTILE, 1.5F, 1.0F);
        arrivals.add(new Arrival(player.dimension, spot[0], spot[1], spot[2], ids, player.getUniqueID()));
        LOG.info("[CultHunt] {} cult members arrive for {} at {} {} {}", ids.size(), player.getName(),
                (int) spot[0], (int) spot[1], (int) spot[2]);
        return true;
    }

    private int countNearby(EntityPlayerMP player) {
        List<String> known = new ArrayList<>(HuntPicker.expand(CultHuntConfig.huntedParty));
        known.addAll(HuntPicker.expand(CultHuntConfig.empoweredParty));
        known.add(CultHuntConfig.battlemageEntity);
        double r = CultHuntConfig.capRadius;
        AxisAlignedBB box = new AxisAlignedBB(player.posX - r, player.posY - r, player.posZ - r, player.posX + r, player.posY + r, player.posZ + r);
        int n = 0;
        for (EntityLiving e : player.world.getEntitiesWithinAABB(EntityLiving.class, box)) {
            ResourceLocation key = EntityList.getKey(e);
            if (key != null && known.contains(key.toString()) && e.getDistanceSq(player) <= r * r) {
                n++;
            }
        }
        return n;
    }

    /** A floor spot 24 to 40 blocks from the player: solid ground, 3 free blocks above, no liquid, loaded, not prohibited. */
    private double[] findSpot(EntityPlayerMP player) {
        World world = player.world;
        for (int i = 0; i < SPOT_TRIES; i++) {
            double angle = rnd.nextDouble() * 2.0D * Math.PI;
            double dist = HuntPicker.distance(rnd, CultHuntConfig.minDistance, CultHuntConfig.maxDistance);
            int x = (int) Math.floor(player.posX + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.posZ + Math.sin(angle) * dist);
            if (!world.isBlockLoaded(new BlockPos(x, (int) player.posY, z))) {
                continue;
            }
            int top = (int) Math.floor(player.posY) + 8;
            for (int y = top; y >= top - 24; y--) {
                BlockPos feet = new BlockPos(x, y, z);
                BlockPos below = feet.down();
                if (!world.getBlockState(below).isSideSolid(world, below, EnumFacing.UP)) {
                    continue;
                }
                boolean room = true;
                for (int k = 0; k < 3; k++) {
                    if (world.getBlockState(feet.up(k)).getMaterial().blocksMovement() || world.getBlockState(feet.up(k)).getMaterial().isLiquid()) {
                        room = false;
                        break;
                    }
                }
                if (!room) {
                    break;
                }
                if (!prohibited(world, feet)) {
                    return new double[] {x + 0.5D, y, z + 0.5D};
                }
                break;
            }
        }
        return null;
    }

    private void spawnMember(World world, Arrival a, String id) {
        Entity created = EntityList.createEntityByIDFromName(new ResourceLocation(id), world);
        if (!(created instanceof EntityLiving)) {
            return;
        }
        EntityLiving member = (EntityLiving) created;
        member.setLocationAndAngles(a.x + (rnd.nextDouble() - 0.5D), a.y, a.z + (rnd.nextDouble() - 0.5D), rnd.nextFloat() * 360.0F, 0.0F);
        member.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(member)), null);
        if (!world.spawnEntity(member)) {
            return;
        }
        EntityPlayer target = world.getPlayerEntityByUUID(a.playerId);
        if (target != null && !target.isCreative() && !target.isSpectator()) {
            member.setAttackTarget(target);
        }
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.PORTAL, member.posX, member.posY + 1.0D, member.posZ, 25, 0.3D, 0.6D, 0.3D, 0.1D);
        }
    }
}
