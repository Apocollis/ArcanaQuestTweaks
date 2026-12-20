package com.apocollis.aqtweaks.comfort.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Server-side registry of player homes. A home is established automatically when a player sleeps in a bed or
 * sets their spawn there; its region is a cached flood fill of the build (box fallback for open-air or
 * oversized builds), rebuilt lazily after a restart or a block change.
 *
 * <p>{@link #structureAt} is the single entry point for the vanilla structure adapter, the titles feature
 * and spawn rules. Server thread only.
 */
public final class HomeRegistry {

    private static final Map<UUID, HomeRecord> RECORDS = new LinkedHashMap<>();
    private static final List<HomeArea> AREAS = new ArrayList<>();
    private static HomeSavedData saved;

    private HomeRegistry() {}

    // ----- lifecycle -------------------------------------------------------------------------------------

    /** Loads the persisted anchors; call when the overworld loads on the server. */
    public static void load(World overworld) {
        clear();
        saved = HomeSavedData.get(overworld);
        if (saved == null) {
            return;
        }
        for (HomeRecord record : new ArrayList<>(saved.loaded)) {
            attach(record, null);
        }
        HomeHotspots.markChanged();
    }

    public static void clear() {
        HomeHotspots.onCleared();
        RECORDS.clear();
        AREAS.clear();
        saved = null;
    }

    static List<HomeRecord> allRecords() {
        return new ArrayList<>(RECORDS.values());
    }

    /** A snapshot of every registered home record that qualifies (one per owner). Server thread only. */
    public static List<HomeRecord> records() {
        List<HomeRecord> homes = new ArrayList<>();
        for (HomeRecord record : RECORDS.values()) {
            if (record.qualified) {
                homes.add(record);
            }
        }
        return homes;
    }

    public static List<HomeArea> areas() {
        return Collections.unmodifiableList(AREAS);
    }

    private static void save() {
        if (saved != null) {
            saved.markDirty();
        }
    }

    // ----- establish / remove ----------------------------------------------------------------------------

    /** Idempotent. Sets (or moves) the player's home to the bed at {@code bed}. */
    public static HomeRecord establish(World world, EntityPlayer owner, BlockPos bed) {
        if (!HomeConfig.enabled || world == null || world.isRemote) {
            return null;
        }
        int dim = world.provider.getDimension();
        HomeRecord existing = RECORDS.get(owner.getUniqueID());
        if (existing != null && existing.dimension == dim && existing.bed.equals(bed)) {
            if (!existing.ownerName.equals(owner.getName())) {
                existing.ownerName = owner.getName();
                save();
            }
            return existing;
        }
        if (existing != null) {
            detach(existing);
        }
        HomeRecord record = new HomeRecord(owner.getUniqueID(), owner.getName(), dim, bed,
                com.apocollis.aqtweaks.comfort.HearthkeeperHooks.keeper(owner));
        record.qualified = false; // a claimed bed until its build is judged (see judge)
        HomeArea join = null;
        for (HomeArea area : AREAS) {
            HomeRegion region = area.region;
            if (area.dimension == dim && region != null && !region.isBox()
                    && region.contains(bed.getX(), bed.getY() + 1, bed.getZ())) {
                join = area;
                break;
            }
        }
        attach(record, join);
        if (record.area.region != null) {
            judge(world, record.area); // joined a built region: no rebuild is coming, so judge now
        }
        save();
        HomeHotspots.markChanged();
        return record;
    }

    /** The owner set their spawn elsewhere (or the bed is gone): drop their home. */
    public static void removeOwner(UUID owner) {
        HomeRecord record = RECORDS.get(owner);
        if (record != null) {
            detach(record);
            save();
            HomeHotspots.markChanged();
        }
    }

    public static void refreshName(EntityPlayer player) {
        HomeRecord record = RECORDS.get(player.getUniqueID());
        if (record != null && !record.ownerName.equals(player.getName())) {
            record.ownerName = player.getName();
            save();
        }
    }

    /** Set by the Hearthkeeper perk (HearthkeeperHooks.syncFlag on the comfort pass, StarterReward on grant); also read at establish. */
    public static void setHearthkeeper(UUID owner, boolean value) {
        HomeRecord record = RECORDS.get(owner);
        if (record != null && record.hearthkeeper != value) {
            record.hearthkeeper = value;
            save();
        }
    }

    public static HomeRecord recordOf(UUID owner) {
        return RECORDS.get(owner);
    }

    private static void attach(HomeRecord record, HomeArea join) {
        RECORDS.put(record.owner, record);
        HomeArea area = join;
        if (area == null) {
            area = new HomeArea(record.dimension);
            AREAS.add(area);
        }
        area.records.add(record);
        record.area = area;
    }

    private static void detach(HomeRecord record) {
        RECORDS.remove(record.owner);
        HomeArea area = record.area;
        record.area = null;
        if (area == null) {
            return;
        }
        area.records.remove(record);
        if (area.records.isEmpty()) {
            AREAS.remove(area);
        } else if (area.region != null && area.region.isBox()) {
            area.dirty = true; // the box was centred on a bed that is gone
            area.lastChange = Long.MIN_VALUE / 2;
            area.dirtySince = Long.MIN_VALUE / 2;
        }
    }

    // ----- change tracking -------------------------------------------------------------------------------

    /** Marks every home whose bounds touch {@code pos} dirty. Bounding-box test first, so this is cheap. */
    public static void markDirty(World world, BlockPos pos) {
        if (AREAS.isEmpty() || world == null || world.isRemote) {
            return;
        }
        int dim = world.provider.getDimension();
        long now = world.getTotalWorldTime();
        for (HomeArea area : AREAS) {
            if (area.dimension == dim && area.region != null
                    && area.region.affectedBy(pos.getX(), pos.getY(), pos.getZ())) {
                if (!area.dirty) {
                    area.dirtySince = now;
                }
                area.dirty = true;
                area.lastChange = now;
            }
        }
    }

    /** Forces a rebuild now (operator command), ignoring the cooldown. */
    public static boolean rescan(World world, HomeArea area) {
        if (area == null || area.dimension != world.provider.getDimension()) {
            return false;
        }
        area.dirty = true;
        area.lastBuildStart = Long.MIN_VALUE / 2;
        area.lastChange = Long.MIN_VALUE / 2;
        area.dirtySince = Long.MIN_VALUE / 2;
        return startBuild(world, area);
    }

    // ----- queries ---------------------------------------------------------------------------------------

    /** The ready area that contains the player's feet or head block, preferring a precise region over a box. */
    public static HomeArea areaAtPlayer(EntityPlayer player) {
        if (AREAS.isEmpty() || player == null || player.world == null || player.world.isRemote) {
            return null;
        }
        int x = (int) Math.floor(player.posX);
        int y = (int) Math.floor(player.getEntityBoundingBox().minY + 1.0E-3D);
        int z = (int) Math.floor(player.posZ);
        return areaAt(player.world.provider.getDimension(), x, y, z, true);
    }

    private static HomeArea areaAt(int dim, int x, int y, int z, boolean occupy) {
        HomeArea box = null;
        for (HomeArea area : AREAS) {
            HomeRegion region = area.region;
            if (area.dimension != dim || region == null || !area.isHome()) {
                continue; // a claimed bed that is not a home yet is invisible here
            }
            boolean in = occupy ? region.occupies(x, y, z) : region.contains(x, y, z);
            if (!in) {
                continue;
            }
            if (!region.isBox()) {
                return area;
            }
            if (box == null) {
                box = area;
            }
        }
        return box;
    }

    /** Structure-shaped record of the home at {@code pos}, or null. The one lookup other features use. */
    public static HomeStructure structureAt(World world, BlockPos pos) {
        if (AREAS.isEmpty() || world == null || world.isRemote) {
            return null;
        }
        HomeArea area = areaAt(world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ(), false);
        if (area == null || area.primary() == null) {
            return null;
        }
        return new HomeStructure(area, area.primary());
    }

    // ----- building --------------------------------------------------------------------------------------

    /** Called from the comfort state pass for each player (every 40 ticks). */
    public static void touch(EntityPlayer player) {
        if (AREAS.isEmpty() || !HomeConfig.enabled) {
            return;
        }
        World world = player.world;
        int dim = world.provider.getDimension();
        long now = world.getTotalWorldTime();
        for (HomeArea area : new ArrayList<>(AREAS)) {
            if (area.dimension != dim || area.filler != null || area.records.isEmpty()) {
                continue;
            }
            if (!near(player, area)) {
                continue;
            }
            if (area.region == null) {
                startBuild(world, area);
            } else if (area.dirty && now - area.lastBuildStart >= HomeConfig.rebuildCooldownTicks
                    && (now - area.lastChange >= HomeConfig.rebuildQuietTicks
                        || now - area.dirtySince >= HomeConfig.rebuildMaxDeferTicks)) {
                startBuild(world, area);
            } else if (!area.dirty && now - area.builtAt >= HomeConfig.recheckTicks()) {
                area.dirty = true;
                area.lastChange = Long.MIN_VALUE / 2;
                area.dirtySince = Long.MIN_VALUE / 2;
                startBuild(world, area);
            }
        }
    }

    private static boolean near(EntityPlayer player, HomeArea area) {
        int px = (int) Math.floor(player.posX);
        int py = (int) Math.floor(player.posY);
        int pz = (int) Math.floor(player.posZ);
        if (area.region != null && area.region.boundsContain(px, py, pz, 4)) {
            return true;
        }
        BlockPos bed = area.records.get(0).bed;
        int range = Math.max(1, HomeConfig.triggerRange);
        return Math.abs(px - bed.getX()) <= range && Math.abs(pz - bed.getZ()) <= range
                && Math.abs(py - bed.getY()) <= 16;
    }

    private static boolean startBuild(World world, HomeArea area) {
        if (area.filler != null || area.records.isEmpty()) {
            return false;
        }
        // Drop records whose bed is gone. An unloaded bed is left alone and retried on the next touch.
        for (HomeRecord record : new ArrayList<>(area.records)) {
            if (!world.isBlockLoaded(record.bed)) {
                continue;
            }
            if (!HomeBeds.isBed(world, record.bed)) {
                detach(record);
                save();
                HomeHotspots.markChanged();
            }
        }
        if (area.records.isEmpty()) {
            return false;
        }
        BlockPos bed = area.records.get(0).bed;
        if (!world.isBlockLoaded(bed)) {
            return false;
        }
        area.dirty = false;
        area.lastBuildStart = world.getTotalWorldTime();
        area.filler = new HomeFiller(new WorldProbe(world), bed.getX(), bed.getY(), bed.getZ(),
                HomeConfig.maxCells, HomeConfig.fallbackRadius, HomeConfig.fallbackDown, HomeConfig.fallbackUp,
                HomeConfig.doorSettings());
        return true;
    }

    /** Advances running fills; call once per world tick on the server. */
    public static void tick(World world) {
        if (AREAS.isEmpty()) {
            return;
        }
        int dim = world.provider.getDimension();
        for (HomeArea area : new ArrayList<>(AREAS)) {
            if (area.dimension != dim || area.filler == null) {
                continue;
            }
            if (area.filler.step(HomeConfig.fillCellsPerTick)) {
                finish(world, area);
            }
        }
    }

    private static void finish(World world, HomeArea area) {
        area.region = area.filler.result();
        area.filler = null;
        area.version++;
        area.builtAt = world.getTotalWorldTime();
        if (!area.region.isBox()) {
            absorbOverlapping(area);
        }
        // a box result is visible in /aqhome info (the reason says why); the owner is also told, once per change
        if (!judge(world, area)) {
            announceLeak(world, area, false);
        }
    }

    /**
     * Decides whether the built area is a home (sheltered, furnished, or both per {@code home_qualify_mode}) and
     * updates every record in it. A claimed bed is invisible to Comfort, traders, titles, hotspots and
     * {@code structure:home}. Tells an online owner once per bed when it is not a home.
     *
     * @return true when a "not a home yet" line was sent (it already carries the reason, so the plain leak line is
     *         skipped)
     */
    private static boolean judge(World world, HomeArea area) {
        HomeRegion region = area.region;
        if (region == null) {
            return false;
        }
        boolean sheltered = !region.isBox();
        int pieces = -1;
        if (HomeQualifier.needsPieces(HomeConfig.qualifyMode, sheltered)) {
            pieces = com.apocollis.aqtweaks.comfort.ComfortSystemHandler.countHomeFurnishings(world, region,
                    Math.max(1, HomeConfig.minPieces));
        }
        boolean qualifies = HomeQualifier.qualifies(HomeConfig.qualifyMode, sheltered, pieces, HomeConfig.minPieces);
        area.sheltered = sheltered;
        area.pieces = pieces;
        boolean told = false;
        boolean changed = false;
        for (HomeRecord record : area.records) {
            if (record.qualified != qualifies) {
                record.qualified = qualifies;
                changed = true;
            }
            if (qualifies) {
                record.told = false;
            } else if (!record.told) {
                EntityPlayer owner = world.getPlayerEntityByUUID(record.owner);
                if (owner != null) {
                    record.told = true;
                    told = true;
                    owner.sendStatusMessage(notHomeLine(region), true);
                }
            }
        }
        if (changed) {
            save();
            HomeHotspots.markChanged();
        }
        if (told) {
            area.announced = leakKind(region); // the line above already explained an open build
        }
        return told;
    }

    private static net.minecraft.util.text.ITextComponent notHomeLine(HomeRegion region) {
        int need = HomeConfig.minPieces;
        if (HomeQualifier.isBoth(HomeConfig.qualifyMode)) {
            return new net.minecraft.util.text.TextComponentTranslation("aqtweaks.home.notyet.both", need);
        }
        if (region.hasLeak()) {
            return new net.minecraft.util.text.TextComponentTranslation("aqtweaks.home.notyet.open",
                    region.leakX(), region.leakY(), region.leakZ(), need);
        }
        return new net.minecraft.util.text.TextComponentTranslation("aqtweaks.home.notyet", need);
    }

    /** 0 = closed region (or a box for another reason), 1 = open to the sky, 2 = too large or too open. */
    private static int leakKind(HomeRegion region) {
        if (region == null || !region.isBox()) {
            return 0;
        }
        if (region.hasLeak()) {
            return 1;
        }
        return region.reason() != null && region.reason().startsWith(HomeFiller.REASON_TOO_LARGE) ? 2 : 0;
    }

    /** Tells the online owners where their home is open. Sent when the kind of result changes, or when forced. */
    private static void announceLeak(World world, HomeArea area, boolean force) {
        int kind = leakKind(area.region);
        if (kind == 0) {
            area.announced = 0;
            return;
        }
        if (!HomeConfig.leakMessage || (!force && kind == area.announced)) {
            return;
        }
        area.announced = kind;
        for (HomeRecord record : area.records) {
            EntityPlayer owner = world.getPlayerEntityByUUID(record.owner);
            if (owner == null) {
                continue;
            }
            net.minecraft.util.text.ITextComponent line = kind == 1
                    ? new net.minecraft.util.text.TextComponentTranslation("aqtweaks.home.open",
                            area.region.leakX(), area.region.leakY(), area.region.leakZ())
                    : new net.minecraft.util.text.TextComponentTranslation("aqtweaks.home.toolarge");
            owner.sendStatusMessage(line, true);
        }
    }

    /** On waking: repeats the open-home line if the owner's home currently ends as a box. */
    public static void remindLeak(EntityPlayer player) {
        HomeRecord record = RECORDS.get(player.getUniqueID());
        if (record != null && record.qualified && record.area != null && record.area.region != null) {
            announceLeak(player.world, record.area, true);
        }
    }

    /** A second bed that sits inside this filled region belongs to the same home: merge its record in. */
    private static void absorbOverlapping(HomeArea area) {
        for (HomeArea other : new ArrayList<>(AREAS)) {
            if (other == area || other.dimension != area.dimension) {
                continue;
            }
            boolean inside = false;
            for (HomeRecord r : other.records) {
                if (area.region.contains(r.bed.getX(), r.bed.getY() + 1, r.bed.getZ())) {
                    inside = true;
                    break;
                }
            }
            if (!inside) {
                continue;
            }
            for (HomeRecord r : other.records) {
                r.area = area;
                area.records.add(r);
            }
            other.records.clear();
            other.filler = null;
            AREAS.remove(other);
        }
    }

    /** True when any home exists in the dimension (fast exit for hot paths). */
    public static boolean hasHomes(int dimension) {
        for (HomeArea area : AREAS) {
            if (area.dimension == dimension) {
                return true;
            }
        }
        return false;
    }
}
