package com.apocollis.aqtweaks.ftb;

/**
 * Pure rule for the "Required Level for Damaging Players" team setting. Levels read as a protection: the value is the
 * highest relation that may still hurt a player of the team. Ranks of an attacker, as the team sees him: 0 stranger or
 * enemy (the normal PvP rules decide), 1 ally, 2 member (owner and mods count as member).
 */
public final class FriendlyFireRules {

    public static final int NONE = 0;
    public static final int ALLY = 1;
    public static final int MEMBER = 2;

    /** FTBLib's EnumTeamStatus ordinals: ENEMY 0, NONE 1, INVITED 2, ALLY 3, MEMBER 4, MOD 5, OWNER 6. */
    public static final int STATUS_ENEMY = 0;
    private static final int STATUS_ALLY = 3;
    private static final int STATUS_MEMBER = 4;

    private FriendlyFireRules() {
    }

    public static int rank(int statusOrdinal) {
        if (statusOrdinal >= STATUS_MEMBER) {
            return MEMBER;
        }
        return statusOrdinal == STATUS_ALLY ? ALLY : NONE;
    }

    /** True when a team set to {@code level} protects against an attacker of {@code rank}. */
    public static boolean protects(int level, int rank) {
        return rank > level;
    }

    /**
     * Decides one hit. {@code victimTeamView} is the victim team's status ordinal for the attacker and
     * {@code attackerTeamView} the attacker team's status ordinal for the victim (use NONE's ordinal, 1, when a side has
     * no team). Enemy in either direction removes all protection. Otherwise either team may block with its own setting.
     *
     * @return 0 not blocked, 1 blocked by the victim's team, 2 blocked by the attacker's team
     */
    public static int blockedBy(int victimTeamView, int victimLevel, int attackerTeamView, int attackerLevel) {
        if (victimTeamView == STATUS_ENEMY || attackerTeamView == STATUS_ENEMY) {
            return 0;
        }
        if (protects(victimLevel, rank(victimTeamView))) {
            return 1;
        }
        return protects(attackerLevel, rank(attackerTeamView)) ? 2 : 0;
    }
}
