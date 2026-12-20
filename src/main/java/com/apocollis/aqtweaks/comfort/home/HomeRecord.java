package com.apocollis.aqtweaks.comfort.home;

import java.util.UUID;
import net.minecraft.util.math.BlockPos;

/** One player's home: the bed that anchors it. Persisted (see {@link HomeSavedData}). */
public final class HomeRecord {
    public final UUID owner;
    public String ownerName;
    public final int dimension;
    public final BlockPos bed;
    /** Set when the owner holds the Homesteader perk; refreshed by the perk when it exists. */
    public boolean hearthkeeper;
    /** Claimed (false) or a home (true). Only homes are visible to Comfort, traders, titles, hotspots and structure:home. Old saves load as homes until their first rebuild judges them. */
    public boolean qualified = true;
    /** The owner has been told this bed is not a home yet (not saved). */
    boolean told;
    HomeArea area;

    public HomeRecord(UUID owner, String ownerName, int dimension, BlockPos bed, boolean hearthkeeper) {
        this.owner = owner;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.dimension = dimension;
        this.bed = bed.toImmutable();
        this.hearthkeeper = hearthkeeper;
    }

    public HomeArea area() {
        return area;
    }
}
