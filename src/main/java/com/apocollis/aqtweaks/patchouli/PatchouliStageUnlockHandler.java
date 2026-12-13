package com.apocollis.aqtweaks.patchouli;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.gamestages.client.AqGameStagesClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import vazkii.patchouli.client.base.ClientAdvancements;
import vazkii.patchouli.client.book.BookEntry;
import vazkii.patchouli.common.base.PatchouliConfig;
import vazkii.patchouli.common.book.Book;
import vazkii.patchouli.common.book.BookRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * Refreshes Patchouli's locks when Game Stages sync and tells the player when entries actually unlocked. The first sync
 * after connecting refreshes silently (no toast, sound or notice at login); later syncs recompute through Patchouli's
 * {@code setDoneAdvancements(true, false)}, which shows its own book toast, and a sound (and optionally an action-bar
 * line) follows only if at least one entry went from locked to unlocked. Client only; registered by
 * {@code ClientProxy} when {@code patchouli} and {@code gamestages} are loaded.
 */
@SideOnly(Side.CLIENT)
public final class PatchouliStageUnlockHandler {

    private static final Logger LOG = LogManager.getLogger("AQTweaks-Patchouli");

    private PatchouliStageUnlockHandler() {}

    public static void register() {
        if (PatchouliConfig.disableAdvancementLocking && ArcanaQuestTweaksConfig.PatchouliModuleConfig.general.enableGameStageGating) {
            LOG.warn("Patchouli 'Disable Advancement Locking' is true in patchouli.cfg: gamestage: entries will not lock. Set it to false.");
        }
        AqGameStagesClient.registerSyncListener(context -> {
            final boolean initial = context.initialSync;
            Minecraft.getMinecraft().addScheduledTask(() -> refresh(initial));
        });
    }

    private static void refresh(boolean initial) {
        if (!ArcanaQuestTweaksConfig.PatchouliModuleConfig.general.enableGameStageGating
                || Minecraft.getMinecraft().player == null) {
            return;
        }
        if (initial) {
            ClientAdvancements.updateLockStatus(true);
            return;
        }
        List<BookEntry> lockedBefore = lockedEntries();
        ClientAdvancements.setDoneAdvancements(true, false);
        boolean unlocked = false;
        for (BookEntry entry : lockedBefore) {
            if (!entry.isLocked()) {
                unlocked = true;
                break;
            }
        }
        if (unlocked) {
            feedback();
        }
    }

    private static List<BookEntry> lockedEntries() {
        List<BookEntry> out = new ArrayList<>();
        for (Book book : BookRegistry.INSTANCE.books.values()) {
            if (book.contents == null) {
                continue;
            }
            for (BookEntry entry : book.contents.entries.values()) {
                if (entry.isLocked()) {
                    out.add(entry);
                }
            }
        }
        return out;
    }

    private static void feedback() {
        ArcanaQuestTweaksConfig.PatchouliGeneral cfg = ArcanaQuestTweaksConfig.PatchouliModuleConfig.general;
        Minecraft mc = Minecraft.getMinecraft();
        if (Loader.isModLoaded("thaumcraft")) {
            SoundEvent sound = ThaumcraftSounds.get(cfg.unlockSound);
            if (sound != null) {
                mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(sound, 1.0F));
            }
        }
        if (cfg.showActionBarNotice && mc.player != null) {
            mc.player.sendStatusMessage(new TextComponentTranslation("chat.aqtweaks.patchouli.entries_unlocked"), true);
        }
    }

    /** Isolated so Thaumcraft's sound class loads only when the sound is actually played. */
    private static final class ThaumcraftSounds {
        private ThaumcraftSounds() {}

        static SoundEvent get(String name) {
            if ("write".equalsIgnoreCase(name)) {
                return thaumcraft.common.lib.SoundsTC.write;
            }
            if ("learn".equalsIgnoreCase(name)) {
                return thaumcraft.common.lib.SoundsTC.learn;
            }
            return null;
        }
    }
}
