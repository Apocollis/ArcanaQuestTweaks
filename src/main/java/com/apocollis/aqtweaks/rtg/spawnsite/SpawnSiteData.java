package com.apocollis.aqtweaks.rtg.spawnsite;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** The saved spawn site of an Overworld: chosen once when the world is created, never moved. */
public final class SpawnSiteData extends WorldSavedData {

    public static final String ID = "aqtweaks_spawn_site";

    public boolean present;
    public int minX;
    public int minZ;
    public int plateY;
    public int pad;
    public int falloff;
    public int cornerRadius;
    /** True once the structure has been pasted. */
    public boolean placed;

    public SpawnSiteData() {
        super(ID);
    }

    public SpawnSiteData(String name) {
        super(name);
    }

    public static SpawnSiteData get(World world, boolean create) {
        MapStorage storage = world.getMapStorage();
        if (storage == null) {
            return null;
        }
        SpawnSiteData data = (SpawnSiteData) storage.getOrLoadData(SpawnSiteData.class, ID);
        if (data == null && create) {
            data = new SpawnSiteData();
            storage.setData(ID, data);
        }
        return data;
    }

    public SpawnSite toSite() {
        return present ? new SpawnSite(minX, minZ, plateY, pad, falloff, cornerRadius) : null;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        present = nbt.getBoolean("present");
        minX = nbt.getInteger("minX");
        minZ = nbt.getInteger("minZ");
        plateY = nbt.getInteger("plateY");
        pad = nbt.getInteger("pad");
        falloff = nbt.getInteger("falloff");
        cornerRadius = nbt.getInteger("cornerRadius");
        placed = nbt.getBoolean("placed");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setBoolean("present", present);
        nbt.setInteger("minX", minX);
        nbt.setInteger("minZ", minZ);
        nbt.setInteger("plateY", plateY);
        nbt.setInteger("pad", pad);
        nbt.setInteger("falloff", falloff);
        nbt.setInteger("cornerRadius", cornerRadius);
        nbt.setBoolean("placed", placed);
        return nbt;
    }
}
