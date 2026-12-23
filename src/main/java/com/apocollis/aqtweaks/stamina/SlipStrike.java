package com.apocollis.aqtweaks.stamina;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DssWeaponConfig;
import com.apocollis.aqtweaks.combat.CritHandler;
import com.elenai.elenaidodge2.api.DodgeEvent;
import com.elenai.elenaidodge2.api.SpendFeatherEvent;
import dynamicswordskills.entity.DSSPlayerInfo;
import dynamicswordskills.skills.Combo;
import dynamicswordskills.skills.ICombo;
import dynamicswordskills.skills.ILockOnTarget;
import dynamicswordskills.skills.SkillBase;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Slip Strike, the DSS Dodge skill as an Elenai dodge upgrade (plans 20261222-1500, reshaped 2026-12-22):
 * <ol>
 * <li>A successful Elenai dodge by a player with the skill opens the strike window (20 ticks).</li>
 * <li>The first melee hit inside it decides the window. On the player's DSS locked-on target it deals bonus damage and
 * crits more often (the crit bonus is read by {@code CritHandler} before the hit), then opens the slip-out window.
 * A first hit on anything else ends the window with no bonus: the boost is the momentum of dashing in.</li>
 * <li>The next Elenai dodge inside the slip-out window costs a share of the normal price that falls with the skill
 * level, free at the maximum level. That dodge does not open a new strike window.</li>
 * </ol>
 * A running DSS combo is kept alive by a dodge. Server side; registered only when DSS and Elenai are loaded.
 */
public final class SlipStrike {

    /** Player to the first tick the strike window is closed. Server thread only. */
    private final Map<UUID, Long> strike = new HashMap<>();
    /** Player to the first tick the slip-out window is closed. */
    private final Map<UUID, Long> slipOut = new HashMap<>();
    /** Player to the tick of a dodge that is the slip-out dodge (it must not open a strike window). */
    private final Map<UUID, Long> slipOutDodge = new HashMap<>();

    public SlipStrike() {
        CritHandler.slipStrikeCritBonus = this::critBonus;
    }

    private static int dodgeLevel(EntityPlayer player) {
        DSSPlayerInfo info = DSSPlayerInfo.get(player);
        SkillBase dodge = info == null ? null : info.getPlayerSkill(SkillBase.dodge);
        return dodge == null ? 0 : dodge.getLevel();
    }

    private static boolean lockedOn(EntityPlayer player, Entity target) {
        DSSPlayerInfo info = DSSPlayerInfo.get(player);
        if (info == null || target == null) return false;
        ILockOnTarget skill = info.getTargetingSkill();
        return skill != null && skill.isLockedOn() && skill.getCurrentTarget() == target;
    }

    private boolean open(Map<UUID, Long> map, EntityPlayer player) {
        Long expiry = map.get(player.getUniqueID());
        return expiry != null && SlipStrikeMath.open(player.world.getTotalWorldTime(), expiry);
    }

    /** Crit chance added to the weapon's chance for this hit (0 outside an open strike window on the locked target). */
    private double critBonus(EntityPlayer player, Entity target) {
        if (!DssWeaponConfig.slipStrikeEnabled || strike.isEmpty() || !open(strike, player)
                || !lockedOn(player, target)) {
            return 0.0D;
        }
        return SlipStrikeMath.bonus(dodgeLevel(player), DssWeaponConfig.slipStrikeCritBonus,
                DssWeaponConfig.slipStrikeCritBonusPerLevel);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDodge(DodgeEvent.ServerDodgeEvent event) {
        if (!DssWeaponConfig.slipStrikeEnabled) return;
        EntityPlayer player = event.getPlayer();
        if (player == null || player.world.isRemote || player instanceof FakePlayer) return;
        DSSPlayerInfo info = DSSPlayerInfo.get(player);
        if (info == null) return;
        SkillBase dodge = info.getPlayerSkill(SkillBase.dodge);
        if (dodge == null || dodge.getLevel() < 1) return;
        long now = player.world.getTotalWorldTime();
        if (DssWeaponConfig.slipStrikeKeepsCombo) refreshCombo(player, info);
        UUID id = player.getUniqueID();
        if (open(slipOut, player)) {
            // The slip-out dodge: the spend listener prices it; it does not open a strike window.
            slipOutDodge.put(id, now);
            strike.remove(id);
            return;
        }
        strike.put(id, SlipStrikeMath.expiryTick(now, DssWeaponConfig.slipStrikeWindowTicks));
    }

    /** The slip-out dodge pays a reduced cost; the window is spent either way. */
    @SubscribeEvent
    public void onSpend(SpendFeatherEvent event) {
        if (!DssWeaponConfig.slipStrikeEnabled || slipOut.isEmpty() || event.getDirection() == null) return;
        EntityPlayer player = event.getPlayer();
        if (player == null || player.world.isRemote) return;
        UUID id = player.getUniqueID();
        Long dodgeTick = slipOutDodge.get(id);
        if (dodgeTick == null || dodgeTick != player.world.getTotalWorldTime()) return;
        slipOutDodge.remove(id);
        slipOut.remove(id);
        DSSPlayerInfo info = DSSPlayerInfo.get(player);
        SkillBase dodge = info == null ? null : info.getPlayerSkill(SkillBase.dodge);
        if (dodge == null) return;
        double mult = SlipStrikeMath.slipOutMultiplier(dodge.getLevel(), dodge.getMaxLevel(),
                DssWeaponConfig.slipOutCostMultiplier);
        event.setCost(SlipStrikeMath.slipOutCost(event.getCost(), mult));
    }

    private static void refreshCombo(EntityPlayer player, DSSPlayerInfo info) {
        ICombo skill = info.getComboSkill();
        if (skill == null) return;
        Combo combo = skill.getCombo();
        if (combo == null || combo.isFinished()) return;
        if (combo instanceof ComboRefresh) ((ComboRefresh) combo).aqtweaks$refreshComboTimer(player);
    }

    /** HIGH: the bonus is part of the hit before armor, like DSS's own combo bonus. The first melee hit decides it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onHurt(LivingHurtEvent event) {
        if (strike.isEmpty()) return;
        DamageSource source = event.getSource();
        if (!(source.getTrueSource() instanceof EntityPlayer) || source.getImmediateSource() != source.getTrueSource()) {
            return;
        }
        EntityPlayer player = (EntityPlayer) source.getTrueSource();
        if (player.world.isRemote || !"player".equals(source.getDamageType())) return;
        UUID id = player.getUniqueID();
        Long expiry = strike.remove(id);
        if (expiry == null || !SlipStrikeMath.open(player.world.getTotalWorldTime(), expiry)) return;
        if (!lockedOn(player, event.getEntityLiving())) return; // a hit on anything else ends the window
        double bonus = SlipStrikeMath.bonus(dodgeLevel(player), DssWeaponConfig.slipStrikeBonus,
                DssWeaponConfig.slipStrikeBonusPerLevel);
        event.setAmount(SlipStrikeMath.apply(event.getAmount(), bonus));
        slipOut.put(id, SlipStrikeMath.expiryTick(player.world.getTotalWorldTime(), DssWeaponConfig.slipOutWindowTicks));
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.player.getUniqueID();
        strike.remove(id);
        slipOut.remove(id);
        slipOutDodge.remove(id);
    }
}
