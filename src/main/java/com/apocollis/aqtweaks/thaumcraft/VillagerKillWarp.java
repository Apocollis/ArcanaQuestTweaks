package com.apocollis.aqtweaks.thaumcraft;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.ThaumcraftConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Warp for killing a villager (plan 20261224-0930): a real player whose own damage (melee, a projectile or a spell
 * they fired) kills a listed victim gains permanent, sticky and temporary warp. Golem, pet and other owned-entity
 * kills have a different true source and do not count; fake players and creative or spectator players are ignored.
 */
public class VillagerKillWarp {

    /** World time of the last sound and chat line per player. */
    private static final Map<UUID, Long> LAST_MESSAGE = new ConcurrentHashMap<>();

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!ThaumcraftConfig.enableVillagerKillWarp) return;
        EntityLivingBase victim = event.getEntityLiving();
        if (victim.world.isRemote) return;
        Entity source = event.getSource().getTrueSource();
        if (!(source instanceof EntityPlayerMP) || source instanceof FakePlayer) return;
        EntityPlayerMP player = (EntityPlayerMP) source;
        if (player.isCreative() || player.isSpectator()) return;

        ResourceLocation key = EntityList.getKey(victim);
        if (!VillagerKillWarpRules.isVictim(key == null ? null : key.toString(), victim.isChild(),
                ThaumcraftConfig.villagerKillCountBabies, ThaumcraftConfig.villagerKillVictims)) {
            return;
        }
        int permanent = ThaumcraftConfig.villagerKillPermanentWarp;
        int normal = ThaumcraftConfig.villagerKillNormalWarp;
        int temporary = ThaumcraftConfig.villagerKillTempWarp;
        if (!VillagerKillWarpRules.hasWarp(permanent, normal, temporary) || !ThaumcraftHelper.available()) return;

        if (permanent > 0) ThaumcraftHelper.addWarp(player, 2, permanent);
        if (normal > 0) ThaumcraftHelper.addWarp(player, 0, normal);
        if (temporary > 0) ThaumcraftHelper.addWarp(player, 1, temporary);
        ThaumcraftHelper.syncWarp(player);

        long now = victim.world.getTotalWorldTime();
        int cooldownTicks = ThaumcraftConfig.villagerKillMessageCooldownSeconds * 20;
        if (!VillagerKillWarpRules.messageDue(LAST_MESSAGE.get(player.getUniqueID()), now, cooldownTicks)) return;
        LAST_MESSAGE.put(player.getUniqueID(), now);

        String soundName = ThaumcraftConfig.villagerKillSound;
        if (soundName != null && !soundName.trim().isEmpty()) {
            SoundEvent sound = SoundEvent.REGISTRY.getObject(new ResourceLocation(soundName.trim()));
            if (sound != null) {
                player.world.playSound(null, player.posX, player.posY, player.posZ, sound, SoundCategory.PLAYERS,
                        ThaumcraftConfig.villagerKillSoundVolume, 1.0F);
            }
        }
        String msg = ThaumcraftConfig.villagerKillChatMessageText;
        if (msg != null && !msg.isEmpty()) {
            player.sendMessage(new TextComponentString(msg));
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_MESSAGE.remove(event.player.getUniqueID());
    }
}
