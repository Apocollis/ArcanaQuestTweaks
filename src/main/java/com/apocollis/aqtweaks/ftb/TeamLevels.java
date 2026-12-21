package com.apocollis.aqtweaks.ftb;

import com.feed_the_beast.ftblib.lib.util.misc.NameMap;
import net.minecraft.util.text.TextComponentTranslation;

/** Value lists for the team setting rows; names and wording come from the lang file. */
public final class TeamLevels {

    /** Values of "Required Level for Damaging Players"; ordinals match {@link FriendlyFireRules}. */
    public enum DamageLevel {
        NONE, ALLY, MEMBER
    }

    /** Values of "Required Level for Changing Team Relations". */
    public enum ChangeLevel {
        OWNER, MOD, MEMBER
    }

    public static final NameMap<DamageLevel> DAMAGE = NameMap.createWithName(DamageLevel.NONE,
            (sender, v) -> new TextComponentTranslation("aqtweaks.teams.damage_level." + v.name().toLowerCase()),
            DamageLevel.values());

    public static final NameMap<ChangeLevel> CHANGE = NameMap.createWithName(ChangeLevel.MOD,
            (sender, v) -> new TextComponentTranslation("aqtweaks.teams.change_level." + v.name().toLowerCase()),
            ChangeLevel.values());

    public static final NameMap<RelationRules.Level> RELATION = NameMap.createWithName(RelationRules.Level.NONE,
            (sender, v) -> new TextComponentTranslation("aqtweaks.teams.relation." + v.name().toLowerCase()),
            RelationRules.Level.values());

    private TeamLevels() {
    }
}
