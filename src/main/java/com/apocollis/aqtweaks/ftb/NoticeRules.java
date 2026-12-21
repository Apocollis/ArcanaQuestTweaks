package com.apocollis.aqtweaks.ftb;

/**
 * Pure rule for relation notices. A notice is the change between what the player was last told ({@code baseline}) and
 * the latest state; equal values show nothing, so a change that was undone while he was offline cancels out.
 */
public final class NoticeRules {

    /** Notice about a hand-made entry in another team's own list: 0 none, 1 Ally, 2 Enemy. */
    public static final String PLAYER = "p";
    /** Notice about a team relation toward the player's team: 0 none, 1 ally request, 2 allied, 3 enemy. */
    public static final String TEAM = "t";

    private NoticeRules() {
    }

    /** Language key (with one team-name argument) for the change, or null when there is nothing to say. */
    public static String langKey(String kind, int baseline, int latest) {
        if (baseline == latest) {
            return null;
        }
        if (PLAYER.equals(kind)) {
            switch (latest) {
                case 1:
                    return "aqtweaks.teams.notice.player_ally";
                case 2:
                    return "aqtweaks.teams.notice.player_enemy";
                default:
                    return "aqtweaks.teams.notice.player_none";
            }
        }
        switch (latest) {
            case 1:
                return "aqtweaks.teams.notice.team_request";
            case 2:
                return "aqtweaks.teams.notice.team_allied";
            case 3:
                return "aqtweaks.teams.notice.team_enemy";
            default:
                if (baseline == 1) {
                    return "aqtweaks.teams.notice.team_request_withdrawn";
                }
                return baseline == 2 ? "aqtweaks.teams.notice.team_alliance_ended"
                        : "aqtweaks.teams.notice.team_enemy_ended";
        }
    }

    /** Notice code of a team relation as the receiving team sees it. */
    public static int teamCode(RelationRules.State stateSeenByReceiver) {
        switch (stateSeenByReceiver) {
            case ALLY_RECEIVED:
                return 1;
            case ALLIED:
                return 2;
            case ENEMY_BY_THEM:
                return 3;
            default:
                return 0;
        }
    }
}
