package com.apocollis.aqtweaks.ftb;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.fml.common.FMLCommonHandler;

/**
 * Pending relation notices per player (kept while he is offline) and the per-player switches for the notice and friendly
 * fire lines. One entry per (kind, team): it remembers what the player was last told and the latest state, so a change
 * undone before delivery shows nothing and repeated changes collapse to the latest.
 */
public final class NoticeStore extends WorldSavedData {

    private static final String ID = "aqtweaks_team_notices";

    public static final class Entry {
        public String name;
        public int baseline;
        public int latest;
    }

    private final Map<UUID, Map<String, Entry>> pending = new HashMap<>();
    private final Set<UUID> noticesOff = new HashSet<>();
    private final Set<UUID> friendlyFireOff = new HashSet<>();

    public NoticeStore() {
        super(ID);
    }

    public NoticeStore(String name) {
        super(name);
    }

    public static NoticeStore get() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) {
            return null;
        }
        World world = server.getWorld(0);
        MapStorage storage = world.getMapStorage();
        NoticeStore store = (NoticeStore) storage.getOrLoadData(NoticeStore.class, ID);
        if (store == null) {
            store = new NoticeStore(ID);
            storage.setData(ID, store);
        }
        return store;
    }

    public void record(UUID player, String kind, short teamUid, String teamName, int oldCode, int newCode) {
        Map<String, Entry> map = pending.computeIfAbsent(player, k -> new LinkedHashMap<>());
        String key = kind + teamUid;
        Entry e = map.get(key);
        if (e == null) {
            e = new Entry();
            e.baseline = oldCode;
            map.put(key, e);
        }
        e.name = teamName;
        e.latest = newCode;
        if (e.latest == e.baseline) {
            map.remove(key);
        }
        markDirty();
    }

    public boolean hasPending(UUID player) {
        Map<String, Entry> map = pending.get(player);
        return map != null && !map.isEmpty();
    }

    /** Removes and returns the oldest pending entry as {kind-and-uid key, entry}, or null. */
    public Map.Entry<String, Entry> pop(UUID player) {
        Map<String, Entry> map = pending.get(player);
        if (map == null || map.isEmpty()) {
            return null;
        }
        Iterator<Map.Entry<String, Entry>> it = map.entrySet().iterator();
        Map.Entry<String, Entry> first = it.next();
        it.remove();
        Map.Entry<String, Entry> copy = new java.util.AbstractMap.SimpleEntry<>(first.getKey(), first.getValue());
        if (map.isEmpty()) {
            pending.remove(player);
        }
        markDirty();
        return copy;
    }

    public boolean showNotices(UUID player) {
        return !noticesOff.contains(player);
    }

    public void setShowNotices(UUID player, boolean show) {
        if (show ? noticesOff.remove(player) : noticesOff.add(player)) {
            markDirty();
        }
    }

    public boolean showFriendlyFire(UUID player) {
        return !friendlyFireOff.contains(player);
    }

    public void setShowFriendlyFire(UUID player, boolean show) {
        if (show ? friendlyFireOff.remove(player) : friendlyFireOff.add(player)) {
            markDirty();
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        pending.clear();
        noticesOff.clear();
        friendlyFireOff.clear();
        NBTTagList players = tag.getTagList("pending", 10);
        for (int i = 0; i < players.tagCount(); i++) {
            NBTTagCompound p = players.getCompoundTagAt(i);
            UUID id = parse(p.getString("id"));
            if (id == null) {
                continue;
            }
            Map<String, Entry> map = new LinkedHashMap<>();
            NBTTagList list = p.getTagList("entries", 10);
            for (int j = 0; j < list.tagCount(); j++) {
                NBTTagCompound t = list.getCompoundTagAt(j);
                Entry e = new Entry();
                e.name = t.getString("name");
                e.baseline = t.getInteger("base");
                e.latest = t.getInteger("latest");
                map.put(t.getString("key"), e);
            }
            if (!map.isEmpty()) {
                pending.put(id, map);
            }
        }
        readSet(tag.getTagList("noticesOff", 8), noticesOff);
        readSet(tag.getTagList("ffOff", 8), friendlyFireOff);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList players = new NBTTagList();
        for (Map.Entry<UUID, Map<String, Entry>> pe : pending.entrySet()) {
            NBTTagCompound p = new NBTTagCompound();
            p.setString("id", pe.getKey().toString());
            NBTTagList list = new NBTTagList();
            for (Map.Entry<String, Entry> e : pe.getValue().entrySet()) {
                NBTTagCompound t = new NBTTagCompound();
                t.setString("key", e.getKey());
                t.setString("name", e.getValue().name == null ? "" : e.getValue().name);
                t.setInteger("base", e.getValue().baseline);
                t.setInteger("latest", e.getValue().latest);
                list.appendTag(t);
            }
            p.setTag("entries", list);
            players.appendTag(p);
        }
        tag.setTag("pending", players);
        tag.setTag("noticesOff", writeSet(noticesOff));
        tag.setTag("ffOff", writeSet(friendlyFireOff));
        return tag;
    }

    private static UUID parse(String s) {
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void readSet(NBTTagList list, Set<UUID> out) {
        for (int i = 0; i < list.tagCount(); i++) {
            UUID id = parse(list.getStringTagAt(i));
            if (id != null) {
                out.add(id);
            }
        }
    }

    private static NBTTagList writeSet(Set<UUID> set) {
        NBTTagList list = new NBTTagList();
        for (UUID id : set) {
            list.appendTag(new net.minecraft.nbt.NBTTagString(id.toString()));
        }
        return list;
    }
}
