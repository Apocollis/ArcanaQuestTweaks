package com.apocollis.aqtweaks.ftb;

/** Pure rules for relations between two teams: each side sets None, Ally or Enemy toward the other. */
public final class RelationRules {

    public enum Level {
        NONE, ALLY, ENEMY;

        public static Level of(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : NONE;
        }
    }

    /** What the pair is, seen from the team that sets {@code mine}. */
    public enum State {
        NONE, ALLY_SENT, ALLY_RECEIVED, ALLIED, ENEMY_BY_ME, ENEMY_BY_THEM
    }

    private static final int STATUS_ENEMY = 0;
    private static final int STATUS_INVITED = 2;
    private static final int STATUS_ALLY = 3;
    private static final int STATUS_MEMBER = 4;

    private RelationRules() {
    }

    /** Enemy wins over everything; an alliance needs both sides to say Ally. {@code mutualEnemy} off keeps Enemy one-way. */
    public static State state(Level mine, Level theirs, boolean mutualEnemy) {
        if (mine == Level.ENEMY) {
            return State.ENEMY_BY_ME;
        }
        if (theirs == Level.ENEMY && mutualEnemy) {
            return State.ENEMY_BY_THEM;
        }
        if (mine == Level.ALLY) {
            return theirs == Level.ALLY ? State.ALLIED : State.ALLY_SENT;
        }
        return theirs == Level.ALLY ? State.ALLY_RECEIVED : State.NONE;
    }

    public static boolean isEnemy(State s) {
        return s == State.ENEMY_BY_ME || s == State.ENEMY_BY_THEM;
    }

    /**
     * Applies a team relation to the status a team gave one player (FTBLib status ordinals). Members and above are never
     * touched. Enemy beats Ally, including a hand-made player entry; an alliance lifts a stranger or invited player to
     * Ally but never overrides a hand-made Enemy entry.
     */
    public static int adjust(int status, State state) {
        if (status >= STATUS_MEMBER) {
            return status;
        }
        if (isEnemy(state)) {
            return STATUS_ENEMY;
        }
        if (state == State.ALLIED && status != STATUS_ENEMY && status < STATUS_ALLY) {
            return STATUS_ALLY;
        }
        return status;
    }

    public static boolean isInvited(int status) {
        return status == STATUS_INVITED;
    }
}
