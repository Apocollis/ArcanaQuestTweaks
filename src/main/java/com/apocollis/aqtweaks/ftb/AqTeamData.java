package com.apocollis.aqtweaks.ftb;

import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import com.feed_the_beast.ftblib.lib.data.NBTDataStorage;
import com.feed_the_beast.ftblib.lib.data.TeamData;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** What Tweaks keeps per FTB team: the friendly fire level, who may change relations, and the relation to other teams. */
public final class AqTeamData extends TeamData {

    public static final String ID = "aqtweaks_teams";

    public TeamLevels.DamageLevel damage = TeamLevels.DamageLevel.NONE;
    public TeamLevels.ChangeLevel change = TeamLevels.ChangeLevel.MOD;
    /** Relation this team sets toward another team (by team uid); None is not stored. */
    private final Map<Short, RelationRules.Level> relations = new HashMap<>();

    public AqTeamData(ForgeTeam team) {
        super(team);
    }

    /** The data of a team, or null for a team that never registered it. */
    public static AqTeamData of(ForgeTeam team) {
        if (team == null) {
            return null;
        }
        NBTDataStorage.Data d = team.getData().getRaw(ID);
        return d instanceof AqTeamData ? (AqTeamData) d : null;
    }

    @Override
    public String getId() {
        return ID;
    }

    public RelationRules.Level relation(short teamUid) {
        RelationRules.Level l = relations.get(teamUid);
        return l == null ? RelationRules.Level.NONE : l;
    }

    public void setRelation(short teamUid, RelationRules.Level level) {
        if (level == RelationRules.Level.NONE) {
            relations.remove(teamUid);
        } else {
            relations.put(teamUid, level);
        }
        team.markDirty();
    }

    public void purge(short teamUid) {
        if (relations.remove(teamUid) != null) {
            team.markDirty();
        }
    }

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("damage", (byte) damage.ordinal());
        tag.setByte("change", (byte) change.ordinal());
        NBTTagList list = new NBTTagList();
        for (Map.Entry<Short, RelationRules.Level> e : relations.entrySet()) {
            NBTTagCompound r = new NBTTagCompound();
            r.setShort("t", e.getKey());
            r.setByte("l", (byte) e.getValue().ordinal());
            list.appendTag(r);
        }
        tag.setTag("relations", list);
        return tag;
    }

    @Override
    public void deserializeNBT(NBTTagCompound tag) {
        int d = tag.getByte("damage");
        damage = d >= 0 && d < TeamLevels.DamageLevel.values().length ? TeamLevels.DamageLevel.values()[d]
                : TeamLevels.DamageLevel.NONE;
        int c = tag.getByte("change");
        change = c >= 0 && c < TeamLevels.ChangeLevel.values().length ? TeamLevels.ChangeLevel.values()[c]
                : TeamLevels.ChangeLevel.MOD;
        relations.clear();
        NBTTagList list = tag.getTagList("relations", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound r = list.getCompoundTagAt(i);
            RelationRules.Level l = RelationRules.Level.of(r.getByte("l"));
            if (l != RelationRules.Level.NONE) {
                relations.put(r.getShort("t"), l);
            }
        }
    }

    public Iterator<Short> relatedTeams() {
        return new java.util.ArrayList<>(relations.keySet()).iterator();
    }
}
