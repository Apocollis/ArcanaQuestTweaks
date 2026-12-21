package com.apocollis.aqtweaks.ftb;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.feed_the_beast.ftblib.lib.data.ForgePlayer;
import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import com.feed_the_beast.ftblib.lib.data.Universe;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.common.util.FakePlayer;

/** Cancels damage between players that a team's "Required Level for Damaging Players" protects. */
public final class FriendlyFireHandler {

    private static final long MESSAGE_COOLDOWN_TICKS = 300L;
    private static final int STATUS_NONE = 1;

    private final Map<UUID, Long> lastMessage = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAttack(LivingAttackEvent event) {
        if (!ArcanaQuestTweaksConfig.TeamsConfig.friendlyFireProtection || event.isCanceled()
                || !(event.getEntityLiving() instanceof EntityPlayerMP) || event.getEntityLiving().world.isRemote) {
            return;
        }
        Entity source = event.getSource().getTrueSource();
        if (!(source instanceof EntityPlayerMP) || source == event.getEntityLiving() || source instanceof FakePlayer
                || !Universe.loaded()) {
            return;
        }
        Universe universe = Universe.get();
        ForgePlayer victim = universe.getPlayer((EntityPlayerMP) event.getEntityLiving());
        ForgePlayer attacker = universe.getPlayer((EntityPlayerMP) source);
        if (victim == null || attacker == null) {
            return;
        }
        ForgeTeam victimTeam = usable(victim.team) ? victim.team : null;
        ForgeTeam attackerTeam = usable(attacker.team) ? attacker.team : null;
        int victimView = victimTeam == null ? STATUS_NONE : victimTeam.getHighestStatus(attacker).ordinal();
        int attackerView = attackerTeam == null ? STATUS_NONE : attackerTeam.getHighestStatus(victim).ordinal();
        int by = FriendlyFireRules.blockedBy(victimView, level(victimTeam), attackerView, level(attackerTeam));
        if (by == 0) {
            return;
        }
        event.setCanceled(true);
        tell((EntityPlayerMP) source, by == 1 ? victimTeam : attackerTeam);
    }

    private static boolean usable(ForgeTeam t) {
        return t != null && t.isValid() && t.type.isPlayer;
    }

    private static int level(ForgeTeam team) {
        AqTeamData data = AqTeamData.of(team);
        return data == null ? FriendlyFireRules.NONE : data.damage.ordinal();
    }

    private void tell(EntityPlayerMP attacker, ForgeTeam team) {
        NoticeStore store = NoticeStore.get();
        if (store == null || team == null || !store.showFriendlyFire(attacker.getUniqueID())) {
            return;
        }
        long now = attacker.world.getTotalWorldTime();
        Long last = lastMessage.get(attacker.getUniqueID());
        if (last != null && now - last < MESSAGE_COOLDOWN_TICKS && now >= last) {
            return;
        }
        lastMessage.put(attacker.getUniqueID(), now);
        attacker.sendStatusMessage(new TextComponentTranslation("aqtweaks.teams.friendly_fire",
                team.getTitle().getUnformattedText()), true);
    }
}
