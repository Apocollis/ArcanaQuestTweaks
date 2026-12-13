package com.apocollis.aqtweaks.traders;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** Per-home trader roll state, stored once with the overworld: last day index and, per owner, chance and last spawn. */
public final class TraderSavedData extends WorldSavedData {

    static final String ID = "aqtweaks_traders";

    /** The chance and last spawn world time of one home. */
    public static final class HomeState {
        public int chance;
        public long lastSpawnDay = -1L;

        HomeState(int chance) {
            this.chance = chance;
        }
    }

    public long lastDay = -1L;
    private final Map<UUID, HomeState> homes = new HashMap<>();

    public TraderSavedData() {
        super(ID);
    }

    public TraderSavedData(String name) {
        super(name);
    }

    public static TraderSavedData get(World overworld) {
        MapStorage storage = overworld.getMapStorage();
        if (storage == null) {
            return null;
        }
        TraderSavedData data = (TraderSavedData) storage.getOrLoadData(TraderSavedData.class, ID);
        if (data == null) {
            data = new TraderSavedData();
            storage.setData(ID, data);
        }
        return data;
    }

    public HomeState state(UUID owner, int startChance) {
        return homes.computeIfAbsent(owner, k -> new HomeState(startChance));
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        lastDay = nbt.hasKey("LastDay") ? nbt.getLong("LastDay") : -1L;
        homes.clear();
        NBTTagList list = nbt.getTagList("Homes", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (!tag.hasUniqueId("Owner")) {
                continue;
            }
            HomeState state = new HomeState(tag.getInteger("Chance"));
            state.lastSpawnDay = tag.hasKey("LastSpawnDay") ? tag.getLong("LastSpawnDay") : -1L;
            homes.put(tag.getUniqueId("Owner"), state);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setLong("LastDay", lastDay);
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, HomeState> e : homes.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Owner", e.getKey());
            tag.setInteger("Chance", e.getValue().chance);
            tag.setLong("LastSpawnDay", e.getValue().lastSpawnDay);
            list.appendTag(tag);
        }
        nbt.setTag("Homes", list);
        return nbt;
    }
}
