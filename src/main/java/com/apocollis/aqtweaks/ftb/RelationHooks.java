package com.apocollis.aqtweaks.ftb;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.feed_the_beast.ftblib.lib.EnumTeamStatus;
import com.feed_the_beast.ftblib.lib.data.ForgePlayer;
import com.feed_the_beast.ftblib.lib.data.ForgeTeam;

/** What the {@code ForgeTeam} mixin calls, plus the team-to-team relation state and its changes. */
public final class RelationHooks {

    private RelationHooks() {
    }

    public static boolean relationsOn() {
        return ArcanaQuestTweaksConfig.TeamsConfig.teamRelations;
    }

    private static boolean usable(ForgeTeam t) {
        return t != null && t.isValid() && t.type.isPlayer;
    }

    /** The relation between two teams as {@code mine} sees it. */
    public static RelationRules.State state(ForgeTeam mine, ForgeTeam theirs) {
        AqTeamData a = AqTeamData.of(mine);
        AqTeamData b = AqTeamData.of(theirs);
        RelationRules.Level m = a == null ? RelationRules.Level.NONE : a.relation(theirs.getUID());
        RelationRules.Level t = b == null ? RelationRules.Level.NONE : b.relation(mine.getUID());
        return RelationRules.state(m, t, ArcanaQuestTweaksConfig.TeamsConfig.mutualEnemy);
    }

    /** Called on the return of the private {@code ForgeTeam.getSetStatus}: lets a team relation count everywhere. */
    public static EnumTeamStatus adjust(ForgeTeam team, ForgePlayer player, EnumTeamStatus current) {
        if (!relationsOn() || player == null || current == null || player.isFake() || !usable(team)) {
            return current;
        }
        ForgeTeam other = player.team;
        if (other == team || !usable(other)) {
            return current;
        }
        int adjusted = RelationRules.adjust(current.ordinal(), state(team, other));
        return adjusted == current.ordinal() ? current : EnumTeamStatus.VALUES[adjusted];
    }

    /** Called after {@code ForgeTeam.setStatus} changed a hand-made entry (before and after as ordinals). */
    public static void playerEntryChanged(ForgeTeam team, ForgePlayer player, EnumTeamStatus before, EnumTeamStatus after) {
        if (!ArcanaQuestTweaksConfig.TeamsConfig.relationNotices || player == null || player.isFake()
                || before == null || after == null || !usable(team)) {
            return;
        }
        if (before.ordinal() >= 4 || after.ordinal() >= 4) {
            return; // member, mod and owner changes are not relations
        }
        int b = entryCode(before);
        int a = entryCode(after);
        if (b != a) {
            NoticeService.record(player, NoticeRules.PLAYER, team, b, a);
        }
    }

    private static int entryCode(EnumTeamStatus s) {
        return s == EnumTeamStatus.ALLY ? 1 : s == EnumTeamStatus.ENEMY ? 2 : 0;
    }

    /** Sets what {@code actor} thinks of {@code target}; tells the members of the other team. */
    public static void setRelation(ForgeTeam actor, ForgeTeam target, RelationRules.Level level) {
        AqTeamData data = AqTeamData.of(actor);
        if (data == null || !usable(actor) || !usable(target) || actor == target || data.relation(target.getUID()) == level) {
            return;
        }
        int before = NoticeRules.teamCode(state(target, actor));
        data.setRelation(target.getUID(), level);
        actor.universe.clearCache();
        int after = NoticeRules.teamCode(state(target, actor));
        if (before != after && ArcanaQuestTweaksConfig.TeamsConfig.relationNotices) {
            for (ForgePlayer member : target.getMembers()) {
                NoticeService.record(member, NoticeRules.TEAM, actor, before, after);
            }
        }
    }

    /** Whether the player may change the team's relations, by the team's own level. */
    public static boolean mayChange(ForgeTeam team, ForgePlayer player) {
        AqTeamData data = AqTeamData.of(team);
        TeamLevels.ChangeLevel level = data == null ? TeamLevels.ChangeLevel.MOD : data.change;
        EnumTeamStatus status = team.getHighestStatus(player);
        switch (level) {
            case OWNER:
                return status == EnumTeamStatus.OWNER;
            case MEMBER:
                return status.ordinal() >= EnumTeamStatus.MEMBER.ordinal();
            default:
                return status.ordinal() >= EnumTeamStatus.MOD.ordinal();
        }
    }
}
