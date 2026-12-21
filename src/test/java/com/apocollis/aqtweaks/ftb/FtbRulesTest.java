package com.apocollis.aqtweaks.ftb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FtbRulesTest {

    // status ordinals: ENEMY 0, NONE 1, INVITED 2, ALLY 3, MEMBER 4, MOD 5, OWNER 6

    @Test
    void defaultNoneProtectsAllyAndMember() {
        assertTrue(FriendlyFireRules.protects(FriendlyFireRules.NONE, FriendlyFireRules.ALLY));
        assertTrue(FriendlyFireRules.protects(FriendlyFireRules.NONE, FriendlyFireRules.MEMBER));
        assertFalse(FriendlyFireRules.protects(FriendlyFireRules.NONE, 0));
    }

    @Test
    void allyLevelProtectsOnlyMembersAndMemberLevelNobody() {
        assertFalse(FriendlyFireRules.protects(FriendlyFireRules.ALLY, FriendlyFireRules.ALLY));
        assertTrue(FriendlyFireRules.protects(FriendlyFireRules.ALLY, FriendlyFireRules.MEMBER));
        assertFalse(FriendlyFireRules.protects(FriendlyFireRules.MEMBER, FriendlyFireRules.MEMBER));
    }

    @Test
    void ranksFollowStatus() {
        assertEquals(0, FriendlyFireRules.rank(0));
        assertEquals(0, FriendlyFireRules.rank(1));
        assertEquals(0, FriendlyFireRules.rank(2));
        assertEquals(1, FriendlyFireRules.rank(3));
        assertEquals(2, FriendlyFireRules.rank(4));
        assertEquals(2, FriendlyFireRules.rank(6));
    }

    @Test
    void enemyInEitherDirectionRemovesProtection() {
        assertEquals(0, FriendlyFireRules.blockedBy(0, 0, 4, 0));
        assertEquals(0, FriendlyFireRules.blockedBy(4, 0, 0, 0));
    }

    @Test
    void eitherTeamMayBlockAcrossAnAlliance() {
        // victim team sees the attacker as an ally, victim team set to Ally (allows allies), attacker team sees stranger
        assertEquals(0, FriendlyFireRules.blockedBy(3, FriendlyFireRules.ALLY, 1, 0 + 1));
        // attacker's team lists the victim as ally and keeps the default None: it blocks
        assertEquals(2, FriendlyFireRules.blockedBy(1, 0, 3, FriendlyFireRules.NONE));
        // strangers are never blocked
        assertEquals(0, FriendlyFireRules.blockedBy(1, 0, 1, 0));
    }

    @Test
    void sameTeamMembersAreProtectedByDefault() {
        assertEquals(1, FriendlyFireRules.blockedBy(4, FriendlyFireRules.NONE, 4, FriendlyFireRules.NONE));
        assertEquals(0, FriendlyFireRules.blockedBy(4, FriendlyFireRules.MEMBER, 4, FriendlyFireRules.MEMBER));
    }

    @Test
    void stateIsComputedFromBothDirections() {
        RelationRules.Level n = RelationRules.Level.NONE;
        RelationRules.Level a = RelationRules.Level.ALLY;
        RelationRules.Level e = RelationRules.Level.ENEMY;
        assertEquals(RelationRules.State.ALLIED, RelationRules.state(a, a, true));
        assertEquals(RelationRules.State.ALLY_SENT, RelationRules.state(a, n, true));
        assertEquals(RelationRules.State.ALLY_RECEIVED, RelationRules.state(n, a, true));
        assertEquals(RelationRules.State.ENEMY_BY_ME, RelationRules.state(e, a, true));
        assertEquals(RelationRules.State.ENEMY_BY_THEM, RelationRules.state(a, e, true));
        assertEquals(RelationRules.State.ALLY_SENT, RelationRules.state(a, e, false));
        assertEquals(RelationRules.State.NONE, RelationRules.state(n, n, true));
    }

    @Test
    void enemyBeatsAllyAndAllianceLiftsStrangersOnly() {
        assertEquals(0, RelationRules.adjust(3, RelationRules.State.ENEMY_BY_THEM));
        assertEquals(0, RelationRules.adjust(1, RelationRules.State.ENEMY_BY_ME));
        assertEquals(4, RelationRules.adjust(4, RelationRules.State.ENEMY_BY_ME));
        assertEquals(3, RelationRules.adjust(1, RelationRules.State.ALLIED));
        assertEquals(3, RelationRules.adjust(2, RelationRules.State.ALLIED));
        assertEquals(0, RelationRules.adjust(0, RelationRules.State.ALLIED));
        assertEquals(1, RelationRules.adjust(1, RelationRules.State.ALLY_SENT));
        assertEquals(1, RelationRules.adjust(1, RelationRules.State.ALLY_RECEIVED));
    }

    @Test
    void noticesCancelOutAndPickTheRightLine() {
        assertNull(NoticeRules.langKey(NoticeRules.PLAYER, 0, 0));
        assertEquals("aqtweaks.teams.notice.player_enemy", NoticeRules.langKey(NoticeRules.PLAYER, 0, 2));
        assertEquals("aqtweaks.teams.notice.player_none", NoticeRules.langKey(NoticeRules.PLAYER, 1, 0));
        assertEquals("aqtweaks.teams.notice.team_request", NoticeRules.langKey(NoticeRules.TEAM, 0, 1));
        assertEquals("aqtweaks.teams.notice.team_alliance_ended", NoticeRules.langKey(NoticeRules.TEAM, 2, 0));
        assertEquals("aqtweaks.teams.notice.team_enemy_ended", NoticeRules.langKey(NoticeRules.TEAM, 3, 0));
        assertEquals(2, NoticeRules.teamCode(RelationRules.State.ALLIED));
        assertEquals(0, NoticeRules.teamCode(RelationRules.State.ALLY_SENT));
    }
}
