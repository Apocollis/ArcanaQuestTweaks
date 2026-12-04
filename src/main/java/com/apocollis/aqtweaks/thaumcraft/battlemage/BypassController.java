package com.apocollis.aqtweaks.thaumcraft.battlemage;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.BattlemageConfig;
import com.apocollis.aqtweaks.potion.Stun;
import com.apocollis.aqtweaks.thaumcraft.battlemage.PathAhead.Cell;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The bypass blink (2026-12-04), shared by the Battlemage and the Praetor: instead of walking into a hazard or up against
 * an obstacle and escaping afterwards, blink past it.
 * <ul>
 * <li><b>Hazard or drop ahead, no target needed.</b> One of the next path nodes, or the cells 1 to 4 blocks along the mage's
 *     actual movement, is lava, fire, magma, cactus, any non-water liquid (Liquid Death, quicksand) or a drop of
 *     {@code bypassDropBlocks} or more. With Blink ready the mage blinks to the first standable column past it. Otherwise it
 *     <b>holds</b>: while its (re-issued) path still runs into the hazard within 2 blocks it is held still every tick, and
 *     released as soon as the normal AI picks a safe route.</li>
 * <li><b>Blocked approach (needs a target).</b> While the mage wants to close on its target and the Rift's path probe says the
 *     target is blocked, a short wall, a stretch of water or a gap on the line to it is blinked past.</li>
 * </ul>
 * A bypass sets a shorter cooldown ({@code bypassCooldownFactor}); below the reserve health no bypass blink is made, so the last
 * blink stays for the escape. After a hazard escape the checks run every tick for a while ({@link #noteEscape}), so a mage that
 * has just been pulled out does not walk straight back in. One instance per mage.
 */
public final class BypassController {

    private static final Logger LOG = LogManager.getLogger("AQTweaks-Bypass");
    /** Ticks after a hazard escape during which the checks run every tick. */
    private static final int REENTRY_TICKS = 200;

    private enum Outcome { BLINKED, NO_LANDING, BLINK_FAILED }

    private int nextCheck;
    private int lastProbe = -1000;
    private int holdUntil;
    private int reentryUntil;
    private boolean blocked;

    /** The mage was just pulled out of a hazard (Praetor hazard escape): check every tick for a while. */
    public void noteEscape(int now) {
        reentryUntil = now + REENTRY_TICKS;
    }

    /** Clears the cached blocked verdict (target lost). */
    public void reset() {
        blocked = false;
        lastProbe = -1000;
    }

    /**
     * Call every tick on the server. The full check runs every {@code bypassCheckIntervalTicks} (every tick right after an
     * escape); a hold, once started, is re-applied every tick.
     * @param target         the current target, or null (hazard avoidance does not need one)
     * @param approaching    true when the mage wants to walk toward {@code target} (not holding a firing band)
     * @param healthFraction the mage's health, 0 to 1
     * @param reserveBelow   at or below this no bypass blink is made: the last blink is for the escape
     * @return true when the mage blinked
     */
    public boolean tick(BlinkHost host, EntityLivingBase target, AiTuning ai, boolean approaching, double healthFraction,
            double reserveBelow) {
        EntityLiving e = host.blinkEntity();
        if (!ai.bypassEnabled || e.world.isRemote || !e.isEntityAlive()) {
            return false;
        }
        int now = e.ticksExisted;
        if (target == null) {
            reset();
        }
        if (now < holdUntil) {
            if (pathHazard(e, 2, ai) != null) {
                holdStill(e);
                return false;
            }
            holdUntil = 0;
        }
        if (now < nextCheck || !e.onGround) {
            return false;
        }
        nextCheck = now + (now < reentryUntil ? 1 : ai.bypassCheckIntervalTicks);
        boolean canBlink = BattlemageConfig.blinkEnabled && host.blinkReady() && !Stun.isStunned(e) && healthFraction > reserveBelow;

        double[] avoid = pathHazard(e, ai.bypassLookAhead, ai);
        String source = "path";
        if (avoid == null) {
            avoid = motionHazard(e, ai);
            source = "motion";
        }
        if (avoid != null) {
            if (!canBlink) {
                holdUntil = now + ai.bypassHoldTicks;
                holdStill(e);
                debug(e, "hazard ahead (" + source + "), no blink (" + whyNot(host, healthFraction, reserveBelow) + "): holding");
                return false;
            }
            Outcome o = bypassAlong(host, e, avoid[0], avoid[1], ai, ai.bypassLookAhead);
            debug(e, "hazard ahead (" + source + "): " + o);
            if (o == Outcome.BLINKED) {
                return true;
            }
            holdUntil = now + ai.bypassHoldTicks;
            holdStill(e);
            return false;
        }
        if (target == null || !approaching || !canBlink || e.getDistance(target) < 2.5D) {
            return false;
        }
        if (now - lastProbe >= ai.riftPathProbeIntervalTicks && ReachabilityProbe.tryTakeProbe(e.world.getTotalWorldTime())) {
            lastProbe = now;
            blocked = pathBlocked(e, target, ai);
        }
        if (!blocked) {
            return false;
        }
        Outcome o = bypassAlong(host, e, target.posX - e.posX, target.posZ - e.posZ, ai, ai.bypassMaxTravel);
        if (o != Outcome.NO_LANDING) {
            debug(e, "blocked approach: " + o);
        }
        return o == Outcome.BLINKED;
    }

    private static String whyNot(BlinkHost host, double hp, double reserve) {
        if (!BattlemageConfig.blinkEnabled) return "blink disabled";
        if (!host.blinkReady()) return "blink on cooldown";
        if (Stun.isStunned(host.blinkEntity())) return "stunned";
        if (hp <= reserve) return "health reserve";
        return "?";
    }

    private static void debug(EntityLiving e, String msg) {
        if (BattlemageConfig.bypassDebugLog) {
            LOG.info("{} at {}: {}", e.getName(), e.getPosition(), msg);
        }
    }

    /** Stops the mage where it stands: drops its path and its horizontal motion so it cannot step into the hazard. */
    private static void holdStill(EntityLiving e) {
        e.getNavigator().clearPath();
        e.motionX = 0.0D;
        e.motionZ = 0.0D;
        e.setMoveForward(0.0F);
    }

    private static boolean pathBlocked(EntityLiving e, EntityLivingBase target, AiTuning ai) {
        Path path = e.getNavigator().getPathToEntityLiving(target);
        double straight = e.getDistance(target);
        if (path == null) {
            return ReachabilityRule.blocked(false, 0, 0.0D, straight, ai.riftDetourFactor);
        }
        PathPoint end = path.getFinalPathPoint();
        double gap = end == null ? 0.0D : Math.sqrt(sq(end.x + 0.5D - target.posX) + sq(end.y - target.posY) + sq(end.z + 0.5D - target.posZ));
        return ReachabilityRule.blocked(true, path.getCurrentPathLength(), gap, straight, ai.riftDetourFactor);
    }

    /** The horizontal direction (dx, dz) to the first hazard node among the next path nodes within {@code range}, or null. */
    private static double[] pathHazard(EntityLiving e, double range, AiTuning ai) {
        Path path = e.getNavigator().getPath();
        if (path == null || path.isFinished()) {
            return null;
        }
        World w = e.world;
        int idx = path.getCurrentPathIndex();
        int end = Math.min(path.getCurrentPathLength(), idx + (int) range + 3);
        for (int k = idx; k < end; k++) {
            PathPoint p = path.getPathPointFromIndex(k);
            double dx = p.x + 0.5D - e.posX;
            double dz = p.z + 0.5D - e.posZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < 0.9D) {
                continue;
            }
            if (d > range + 1.5D) {
                break;
            }
            if (column(w, p.x, p.z, p.y, ai.bypassDropBlocks).cell == Cell.HAZARD) {
                return new double[] {dx, dz};
            }
        }
        return null;
    }

    /** The movement direction when the cells 1 to {@code lookAhead} blocks along it hold a hazard or a drop, else null. */
    private static double[] motionHazard(EntityLiving e, AiTuning ai) {
        double mx = e.motionX;
        double mz = e.motionZ;
        double speed = Math.sqrt(mx * mx + mz * mz);
        if (speed < 0.03D) {
            return null;
        }
        double ux = mx / speed;
        double uz = mz / speed;
        int n = ai.bypassLookAhead;
        Cell[] cells = new Cell[n];
        int refY = (int) Math.floor(e.posY + 0.01D);
        World w = e.world;
        for (int k = 1; k <= n; k++) {
            Column c = column(w, (int) Math.floor(e.posX + ux * k), (int) Math.floor(e.posZ + uz * k), refY, ai.bypassDropBlocks);
            cells[k - 1] = c.cell;
            if (c.cell == Cell.WALKABLE) {
                refY = c.y;
            }
        }
        PathAhead.Result r = PathAhead.analyze(cells, n, ai.bypassMaxWallThickness, ai.bypassMaxGap);
        if (r.verdict == PathAhead.Verdict.HAZARD || (r.verdict == PathAhead.Verdict.OBSTACLE && cells[r.start] == Cell.DROP)) {
            return new double[] {ux, uz};
        }
        return null;
    }

    private static Outcome bypassAlong(BlinkHost host, EntityLiving e, double dx, double dz, AiTuning ai, int lookAhead) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.5D) {
            return Outcome.NO_LANDING;
        }
        double ux = dx / len;
        double uz = dz / len;
        int n = Math.max(ai.bypassMaxTravel, lookAhead);
        Cell[] cells = new Cell[n];
        int[] ys = new int[n];
        int refY = (int) Math.floor(e.posY + 0.01D);
        World w = e.world;
        for (int k = 1; k <= n; k++) {
            int bx = (int) Math.floor(e.posX + ux * k);
            int bz = (int) Math.floor(e.posZ + uz * k);
            Column c = column(w, bx, bz, refY, ai.bypassDropBlocks);
            cells[k - 1] = c.cell;
            ys[k - 1] = c.y;
            if (c.cell == Cell.WALKABLE) {
                refY = c.y;
            }
        }
        PathAhead.Result r = PathAhead.analyze(cells, lookAhead, ai.bypassMaxWallThickness, ai.bypassMaxGap);
        if (r.verdict == PathAhead.Verdict.CLEAR || r.landing < 0) {
            return Outcome.NO_LANDING;
        }
        int k = r.landing + 1;
        double lx = Math.floor(e.posX + ux * k) + 0.5D;
        double lz = Math.floor(e.posZ + uz * k) + 0.5D;
        return BattlemageBlink.blinkBypass(host, lx, ys[r.landing], lz, ai) ? Outcome.BLINKED : Outcome.BLINK_FAILED;
    }

    private static final class Column {
        final Cell cell;
        final int y;

        Column(Cell cell, int y) {
            this.cell = cell;
            this.y = y;
        }
    }

    /** Classifies one column, walking down from one block above {@code refY} to the drop limit. */
    private static Column column(World w, int x, int z, int refY, int dropBlocks) {
        for (int yy = refY + 1; yy >= refY - dropBlocks + 1; yy--) {
            BlockPos feet = new BlockPos(x, yy, z);
            if (!w.isBlockLoaded(feet)) {
                return new Column(Cell.DROP, refY);
            }
            BlockPos below = feet.down();
            IBlockState bs = w.getBlockState(below);
            if (bs.getMaterial().isLiquid()) {
                return new Column(liquidCell(bs), yy);
            }
            if (!bs.isSideSolid(w, below, EnumFacing.UP)) {
                continue;
            }
            IBlockState fs = w.getBlockState(feet);
            IBlockState hs = w.getBlockState(feet.up());
            if (BattlemageBlink.hazard(bs) || BattlemageBlink.hazard(fs) || BattlemageBlink.hazard(hs)) {
                return new Column(Cell.HAZARD, yy);
            }
            if (fs.getMaterial().isLiquid()) {
                return new Column(liquidCell(fs), yy);
            }
            if (blocks(w, feet, fs) || blocks(w, feet.up(), hs)) {
                return new Column(Cell.WALL, refY);
            }
            return new Column(Cell.WALKABLE, yy);
        }
        return new Column(Cell.DROP, refY);
    }

    private static Cell liquidCell(IBlockState state) {
        Block b = state.getBlock();
        if (b == Blocks.WATER || b == Blocks.FLOWING_WATER) {
            return Cell.LIQUID;
        }
        // Lava, Liquid Death, quicksand and other fluids: harmful, matched by type as the Praetor's escape does.
        return Cell.HAZARD;
    }

    private static boolean blocks(World w, BlockPos pos, IBlockState state) {
        return state.getCollisionBoundingBox(w, pos) != Block.NULL_AABB;
    }

    private static double sq(double v) {
        return v * v;
    }
}
