package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.darkhax.gamestages.event.GameStageEvent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketCustomSound;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Title, subtitle, chat line and one sound when a configured stage is granted live. Silent for login catch-up
 * grants ({@link AqGameStages#isSilent()}). Config: {@code Stage Announcements} (Progression).
 */
public final class StageAnnouncer {

    private final Map<UUID, Long> lastSound = new HashMap<>();
    private String[] sourceLines;
    private Map<String, String[]> parsed = new HashMap<>();

    @SubscribeEvent
    public void onStageAdded(GameStageEvent.Added event) {
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP) || event.getEntityPlayer() instanceof FakePlayer
                || AqGameStages.isSilent() || !ProgressionStageRegistry.enabled()) {
            return;
        }
        String[] parts = announcements().get(event.getStageName());
        if (parts != null) {
            announce((EntityPlayerMP) event.getEntityPlayer(), parts);
        }
    }

    private void announce(EntityPlayerMP player, String[] parts) {
        ArcanaQuestTweaksConfig.GameStagesProgression cfg = ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression;
        String title = parts[0];
        String subtitle = parts[1];
        String chat = parts[2];
        String sound = parts[3].isEmpty() ? cfg.announcementSound : parts[3];
        if (!title.isEmpty() || !subtitle.isEmpty()) {
            player.connection.sendPacket(new SPacketTitle(10, 80, 30));
            if (!subtitle.isEmpty()) {
                player.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE,
                        colored(subtitle, TextFormatting.GRAY)));
            }
            player.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE,
                    colored(title, TextFormatting.LIGHT_PURPLE)));
        }
        if (!chat.isEmpty()) {
            player.sendMessage(colored(chat, TextFormatting.DARK_PURPLE));
        }
        if (!"-".equals(sound) && !sound.isEmpty() && soundAllowed(player, cfg.announcementSoundMinGapTicks)) {
            player.connection.sendPacket(new SPacketCustomSound(sound, SoundCategory.MASTER,
                    player.posX, player.posY, player.posZ, (float) cfg.announcementSoundVolume, 1.0F));
        }
    }

    private boolean soundAllowed(EntityPlayerMP player, int minGap) {
        long now = player.world.getTotalWorldTime();
        Long last = lastSound.get(player.getUniqueID());
        if (minGap > 0 && last != null && now - last < minGap) {
            return false;
        }
        lastSound.put(player.getUniqueID(), now);
        return true;
    }

    private static ITextComponent colored(String text, TextFormatting color) {
        ITextComponent component = new TextComponentString(text);
        component.getStyle().setColor(color);
        return component;
    }

    private Map<String, String[]> announcements() {
        String[] lines = ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression.stageAnnouncements;
        if (lines != sourceLines) {
            sourceLines = lines;
            parsed = StageMaps.parseAnnouncements(lines);
        }
        return parsed;
    }
}
