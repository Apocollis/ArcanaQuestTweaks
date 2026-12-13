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
 * The bypass blink (2026-12-04), shared by the Battlemage and the Praetor, called every tick by their {@link GuardedNavigator}
 * (after the AI tasks, before the move helper), so it is part of the movement and has the last word each tick.
 * <ul>
 * <li><b>Hazard or drop ahead, no target needed.</b> One of the next path nodes, or the cells 1 to 4 blocks along the mage's
 *     actual movement, is lava, fire, magma, cactus, any non-water liquid (Liquid Death, quicksand) or a drop of
 *     {@code bypassDropBlocks} or more. With Blink ready the mage blinks to the first standable column past it; otherwise it
 *     is stopped where it stands (the navigator also refuses to path through harmful fluid, so the AI finds no route in).</li>
 * <li><b>Blocked approach (needs a target).</b> While the mage wants to close on its target and the Rift's path probe says the
 *     target is blocked, a short wall, a stretch of water or a gap on the line to it is blinked past.</li>
 * </ul>
 * A bypass sets a shorter cooldown ({@code bypassCooldownFactor}); below the reserve health no bypass blink is made, so the last
 * blink stays for the escape. A mage already standing in harmful fluid is left alone so its escape can pull it out. One
 * instance per mage.
 */
public final class BypassController {

    private static final Logger LOG = LogManager.getLogger("AQTweaks-Bypass");
    private enum Outcome { BLINKED, NO_LANDING, BLINK_FAILED }

    private int nextCheck;
    private int lastProbe = -1000;
    private int lastDebug = -1000;
    private boolean blocked;
    /** Set by the host each tick: the cultist may roam across hazards when idle (config). */
    public boolean roamEnabled;
    private int nextRoam;
    private boolean hasHome;
    private double homeX;
    private double homeZ;

    /** Clears the cached blocked verdict (target lost). */
    public void reset() {
        blocked = false;
        lastProbe = -1000;
    }

    /**
     * Call every tick from the cultist's navigator (after the AI tasks, before the move helper). Hazard avoidance runs every
     * tick, on or off the ground; the blocked-approach probe runs every {@code bypassCheckIntervalTicks}.
     * @param target         the current target, or null (hazard avoidance does not need one)
     * @param approaching    true when the mage wants to walk toward {@code target} (not holding a firing band)
     * @param healthFraction the mage's health, 0 to 1
     * @param reserveBelow   at or below this no bypass blink is made: the last blink is for the escape
     * @return true when the mage blinked
     */
    public boolean tick(BlinkHost host, EntityLivingBase target, AiTuning ai, boolean approaching, double healthFraction,
            double reserveBelow) {
        EntityLiving e = host.blinkEntity();
        if (!ai.bypassEnabled || e.world.isRemote || !e.isEntityAlive() || inBadFluid(e)) {
            // Already in the hazard: the escape (Praetor hazard escape, stuck unstick) gets the mage out, not a hold.
            return false;
        }
        int now = e.ticksExisted;
        if (target == null) {
            reset();
        }
        boolean canBlink = BattlemageConfig.blinkEnabled && host.blinkReady() && !Stun.isStunned(e) && healthFraction > reserveBelow;

        double[] avoid = pathHazard(e, ai.bypassLookAhead, ai);
        String source = "path";
        if (avoid == null) {
            avoid = motionHazard(e, ai);
            source = "motion";
        }
        if (avoid != null) {
            if (canBlink) {
                Outcome o = bypassAlong(host, e, avoid[0], avoid[1], ai, ai.bypassLookAhead, now);
                debug(e, now, "hazard ahead (" + source + "): " + o);
                if (o == Outcome.BLINKED) {
                    return true;
                }
            } else {
                debug(e, now, "hazard ahead (" + source + "), no blink (" + whyNot(host, healthFraction, reserveBelow) + "): stopping");
            }
            stop(e);
            return false;
        }
        if (now < nextCheck || !e.onGround) {
            return false;
        }
        nextCheck = now + ai.bypassCheckIntervalTicks;
        if (target == null) {
            return roamEnabled && canBlink && roam(host, e, ai, now);
        }
        if (!approaching || !canBlink || e.getDistance(target) < 2.5D) {
            return false;
        }
        if (now - lastProbe >= ai.riftPathProbeIntervalTicks && ReachabilityProbe.tryTakeProbe(e.world.getTotalWorldTime())) {
            lastProbe = now;
            blocked = pathBlocked(e, target, ai);
        }
        if (!blocked) {
            return false;
        }
        Outcome o = bypassAlong(host, e, target.posX - e.posX, target.posZ - e.posZ, ai, ai.bypassMaxTravel, now);
        if (o != Outcome.NO_LANDING) {
            debug(e, now, "blocked approach: " + o);
        }
        return o == Outcome.BLINKED;
    }

    /** True while the mage's own cell holds a harmful fluid (it must be allowed to walk out). */
    private static boolean inBadFluid(EntityLiving e) {
        IBlockState at = e.world.getBlockState(new BlockPos(e.posX, e.posY + 0.1D, e.posZ));
        return GuardedNavigator.harmfulFluid(at);
    }

    private static String whyNot(BlinkHost host, double hp, double reserve) {
        if (!BattlemageConfig.blinkEnabled) return "blink disabled";
        if (!host.blinkReady()) return "blink on cooldown";
        if (Stun.isStunned(host.blinkEntity())) return "stunned";
        if (hp <= reserve) return "health reserve";
        return "?";
    }

    private void debug(EntityLiving e, int now, String msg) {
        if (BattlemageConfig.bypassDebugLog && now - lastDebug >= 20) {
            lastDebug = now;
            LOG.info("{} at {}: {}", e.getName(), e.getPosition(), msg);
        }
    }

    /**
     * Stops the mage where it stands: drops its path and its walking order, so the move helper (which runs right after this
     * guard) does not step into the hazard. The pathfinder no longer plans through harmful fluid, so the AI does not re-issue it.
     */
    private static void stop(EntityLiving e) {
        e.getNavigator().clearPath();
        e.getMoveHelper().action = net.minecraft.entity.ai.EntityMoveHelper.Action.WAIT;
        e.setMoveForward(0.0F);
        if (e.onGround) {
            e.motionX = 0.0D;
            e.motionZ = 0.0D;
        }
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

    /** The spawn point the roaming leash is measured from: loaded from the entity's saved data, else the first position seen. */
    private void ensureHome(EntityLiving e) {
        if (hasHome) {
            return;
        }
        net.minecraft.nbt.NBTTagCompound data = e.getEntityData();
        int[] saved = data.getIntArray("AQRoamHome");
        if (saved.length == 2) {
            homeX = saved[0] + 0.5D;
            homeZ = saved[1] + 0.5D;
        } else {
            homeX = e.posX;
            homeZ = e.posZ;
            data.setIntArray("AQRoamHome", new int[] {(int) Math.floor(e.posX), (int) Math.floor(e.posZ)});
        }
        hasHome = true;
    }

    /**
     * Idle roaming (2026-12-06): every few seconds, while nothing is targeted and the mage is not walking anywhere, look along
     * a few random headings (homeward when it is near the edge of its leash) for a hazard, pit or water run with a standable
     * landing beyond it, and blink across. Needs clear line of sight to the landing (so never through a wall: that is the
     * Rift's job), a landing inside {@code roamLeashRadius} of the spawn point, and a landing the mage can stand on.
     * Dry headings are left to the stock wander task.
     */
    private boolean roam(BlinkHost host, EntityLiving e, AiTuning ai, int now) {
        if (now < nextRoam || !e.getNavigator().noPath()) {
            return false;
        }
        java.util.Random rnd = e.getRNG();
        nextRoam = now + ai.roamIntervalTicks + rnd.nextInt(Math.max(1, ai.roamIntervalTicks));
        ensureHome(e);
        double toHomeX = homeX - e.posX;
        double toHomeZ = homeZ - e.posZ;
        double homeDist = Math.sqrt(toHomeX * toHomeX + toHomeZ * toHomeZ);
        double leash = Math.max(4.0D, ai.roamLeashRadius);
        for (int attempt = 0; attempt < 3; attempt++) {
            double a = (homeDist > leash * 0.75D && homeDist > 1.0D)
                    ? Math.atan2(toHomeZ, toHomeX) + Math.toRadians((rnd.nextDouble() - 0.5D) * 120.0D)
                    : rnd.nextDouble() * (2.0D * Math.PI);
            int reach = 6 + rnd.nextInt(11);
            Crossing c = scan(e, Math.cos(a), Math.sin(a), ai, Math.min(reach, ai.bypassMaxTravel), 0);
            if (c.landingIndex < 0) {
                continue;
            }
            int k = c.landingIndex + 1;
            double lx = Math.floor(e.posX + c.ux * k) + 0.5D;
            double lz = Math.floor(e.posZ + c.uz * k) + 0.5D;
            double hx = lx - homeX;
            double hz = lz - homeZ;
            if (Math.sqrt(hx * hx + hz * hz) > leash && Math.sqrt(hx * hx + hz * hz) > homeDist) {
                continue; // outside the leash and not closer to home
            }
            net.minecraft.util.math.Vec3d eye = new net.minecraft.util.math.Vec3d(e.posX, e.posY + e.getEyeHeight(), e.posZ);
            net.minecraft.util.math.Vec3d end = new net.minecraft.util.math.Vec3d(lx, c.landY + e.getEyeHeight(), lz);
            if (e.world.rayTraceBlocks(eye, end, false, true, false) != null) {
                continue; // a wall is in the way: not by blink
            }
            if (BattlemageBlink.blinkExact(host, lx, c.landY, lz, ai, ai.bypassCooldownFactor)) {
                debug(e, now, "roam crossing " + cellString(c.cells) + " landing " + (int) lx + "," + c.landY + "," + (int) lz
                        + " home " + (int) homeX + "," + (int) homeZ);
                return true;
            }
        }
        return false;
    }

    /** Headings tried for a crossing, as offsets in degrees from the wanted direction. */
    private static final int[] HEADING_OFFSETS = {0, 20, -20, 40, -40};

    private static final class Crossing {
        final Cell[] cells;
        final int landingIndex;
        final int run;
        final double ux;
        final double uz;
        final int landY;
        final int offset;

        Crossing(Cell[] cells, int landingIndex, int run, double ux, double uz, int landY, int offset) {
            this.cells = cells;
            this.landingIndex = landingIndex;
            this.run = run;
            this.ux = ux;
            this.uz = uz;
            this.landY = landY;
            this.offset = offset;
        }
    }

    /** Looks along one heading; null when it is clear or has no landing. */
    private static Crossing scan(EntityLiving e, double ux, double uz, AiTuning ai, int lookAhead, int offset) {
        int n = Math.max(ai.bypassMaxTravel, lookAhead);
        Cell[] cells = new Cell[n];
        int[] ys = new int[n];
        int refY = (int) Math.floor(e.posY + 0.01D);
        World w = e.world;
        for (int k = 1; k <= n; k++) {
            Column c = column(w, (int) Math.floor(e.posX + ux * k), (int) Math.floor(e.posZ + uz * k), refY, ai.bypassDropBlocks);
            cells[k - 1] = c.cell;
            ys[k - 1] = c.y;
            if (c.cell == Cell.WALKABLE) {
                refY = c.y;
            }
        }
        PathAhead.Result r = PathAhead.analyze(cells, lookAhead, ai.bypassMaxWallThickness, ai.bypassMaxGap);
        if (r.verdict == PathAhead.Verdict.CLEAR) {
            return new Crossing(cells, -2, 0, ux, uz, 0, offset);
        }
        return new Crossing(cells, r.landing, r.run, ux, uz, r.landing >= 0 ? ys[r.landing] : 0, offset);
    }

    private static String cellString(Cell[] cells) {
        StringBuilder sb = new StringBuilder();
        for (Cell c : cells) {
            sb.append(c == Cell.WALKABLE ? 'o' : c == Cell.HAZARD ? 'H' : c == Cell.LIQUID ? 'w' : c == Cell.DROP ? 'D' : 'W');
        }
        return sb.toString();
    }

    /**
     * Blinks past the hazard or obstacle along {@code (dx, dz)}. If the straight heading has no landing (a pillar or ledge on
     * that exact line), headings 20 and 40 degrees to each side are tried, shortest crossing first.
     */
    private Outcome bypassAlong(BlinkHost host, EntityLiving e, double dx, double dz, AiTuning ai, int lookAhead, int now) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.5D) {
            return Outcome.NO_LANDING;
        }
        double base = Math.atan2(dz, dx);
        java.util.List<Crossing> options = new java.util.ArrayList<>();
        for (int off : HEADING_OFFSETS) {
            double a = base + Math.toRadians(off);
            Crossing c = scan(e, Math.cos(a), Math.sin(a), ai, lookAhead, off);
            if (c.landingIndex >= 0) {
                options.add(c);
            } else if (off == 0) {
                debug(e, now, "heading 0: " + cellString(c.cells) + (c.landingIndex == -2 ? " clear" : " no landing (run " + c.run + ")"));
            }
        }
        if (options.isEmpty()) {
            return Outcome.NO_LANDING;
        }
        options.sort((p, q) -> Integer.compare(p.run, q.run));
        for (Crossing c : options) {
            int k = c.landingIndex + 1;
            double lx = Math.floor(e.posX + c.ux * k) + 0.5D;
            double lz = Math.floor(e.posZ + c.uz * k) + 0.5D;
            if (BattlemageBlink.blinkExact(host, lx, c.landY, lz, ai, ai.bypassCooldownFactor)) {
                debug(e, now, "crossed heading " + c.offset + " " + cellString(c.cells) + " landing " + (int) lx + "," + c.landY + "," + (int) lz);
                return Outcome.BLINKED;
            }
        }
        Crossing best = options.get(0);
        int k = best.landingIndex + 1;
        double lx = Math.floor(e.posX + best.ux * k) + 0.5D;
        double lz = Math.floor(e.posZ + best.uz * k) + 0.5D;
        if (BattlemageBlink.blinkBypass(host, lx, best.landY, lz, ai)) {
            return Outcome.BLINKED;
        }
        debug(e, now, "blink failed: heading " + best.offset + " " + cellString(best.cells) + " landing " + (int) lx + "," + best.landY + ","
                + (int) lz + ": " + BattlemageBlink.whyNoSpot(e, lx, best.landY, lz));
        return Outcome.BLINK_FAILED;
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
