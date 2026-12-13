package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.Loader;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides whether a Gem Cutter's Table recipe is locked by a Game Stage. The gated output to stage table is
 * {@code Gem Cutter Stage Gates} in {@code aqtweaks_gamestages.cfg}; the mixin on the table's recipe calls
 * {@link #locked}.
 */
public final class GemCutterStageGate {

    private static final int NOTIFY_COOLDOWN_TICKS = 40;
    private static final Map<UUID, Long> LAST_NOTIFY_TICK = new ConcurrentHashMap<>();

    private static String[] sourceEntries;
    private static Map<String, String> parsed = java.util.Collections.emptyMap();

    private GemCutterStageGate() {}

    /** True when the recipe output is gated and the player does not have its stage. */
    public static boolean locked(EntityPlayer player, ItemStack output) {
        return missingStage(player, output) != null;
    }

    /** The stage the player still needs for this output, or null when the output is not gated or the player has it. */
    public static String missingStage(EntityPlayer player, ItemStack output) {
        ArcanaQuestTweaksConfig.GameStagesGeneral cfg = ArcanaQuestTweaksConfig.GameStagesModuleConfig.general;
        if (!cfg.enable || !cfg.enableGemCutterGate) {
            return null;
        }
        if (player == null || player instanceof FakePlayer || output == null || output.isEmpty()) {
            return null;
        }
        if (!Loader.isModLoaded("gamestages")) {
            return null;
        }
        ResourceLocation id = output.getItem().getRegistryName();
        if (id == null) {
            return null;
        }
        String stage = gates(cfg.gemCutterStageGates).get(id.toString());
        if (stage == null) {
            return null;
        }
        return Lookup.has(player, stage) ? null : stage;
    }

    /** Server side action bar notice for a player who tried to take a gated output; at most once every two seconds. */
    public static void notifyLocked(EntityPlayer player, ItemStack output) {
        if (!(player instanceof EntityPlayerMP) || player.world == null || player.world.isRemote) {
            return;
        }
        String stage = missingStage(player, output);
        if (stage == null) {
            return;
        }
        long now = player.world.getTotalWorldTime();
        Long last = LAST_NOTIFY_TICK.get(player.getUniqueID());
        if (last != null && now - last < NOTIFY_COOLDOWN_TICKS) {
            return;
        }
        if (LAST_NOTIFY_TICK.size() > 64) {
            LAST_NOTIFY_TICK.values().removeIf(t -> now - t >= NOTIFY_COOLDOWN_TICKS);
        }
        LAST_NOTIFY_TICK.put(player.getUniqueID(), now);
        player.sendStatusMessage(new TextComponentTranslation("chat.aqtweaks.gamestages.gem_cutter_locked",
                dimensionName(stage)).setStyle(new Style().setColor(TextFormatting.RED)), true);
    }

    /** Reads naturally after "traveled to": {@code visited_nether} gives "the Nether". Unknown stages are title-cased. */
    static String dimensionName(String stage) {
        String name = stage.startsWith("visited_") ? stage.substring("visited_".length()) : stage;
        switch (name) {
            case "aurorian": return "the Aurorian";
            case "atum": return "Atum";
            case "beneath": return "the Beneath";
            case "nether": return "the Nether";
            case "aether": return "the Aether";
            case "twilight":
            case "twilight_forest": return "the Twilight Forest";
            default: return GameStagesChiselHooks.displayName(name);
        }
    }

    private static synchronized Map<String, String> gates(String[] entries) {
        if (entries != sourceEntries) {
            sourceEntries = entries;
            parsed = StageMaps.parse(entries);
        }
        return parsed;
    }

    private static final class Lookup {
        private Lookup() {}

        static boolean has(EntityPlayer player, String stage) {
            if (player.world != null && player.world.isRemote) {
                return net.darkhax.gamestages.GameStageHelper.clientHasStage(player, stage);
            }
            return net.darkhax.gamestages.GameStageHelper.hasStage(player, stage);
        }
    }
}
