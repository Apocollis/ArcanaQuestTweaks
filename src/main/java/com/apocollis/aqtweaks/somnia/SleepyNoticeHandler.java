package com.apocollis.aqtweaks.somnia;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.StaminaModuleConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/**
 * One action-bar line per Somnia fatigue tier when a player first reaches it (Sleepiness, Exhaustion, Fading), and
 * once at login for a player who is already tired. The line says stamina recovers more slowly until they rest, but
 * only when {@code StaminaRegenPace} really slows that tier (state regen on, Somnia slowdown on, multiplier above 1).
 *
 * <p>Somnia keeps these effects up while fatigue lasts, so the announced tier is only lowered after the player has
 * been below it for {@link #CLEAR_CHECKS} checks in a row; a flicker does not repeat the line.
 */
public final class SleepyNoticeHandler {

    private static final int CHECK_INTERVAL = 20;
    /** Wait this long after joining so the line is not drowned by login messages. */
    private static final int LOGIN_DELAY_TICKS = 40;
    private static final int CLEAR_CHECKS = 5;

    private static final String[] POTION_IDS = {"sleepy", "exhausted", "fading"};
    private static final String[] KEYS = {"sleepy", "exhausted", "fading"};

    private static final class State {
        int announced;
        int below;
    }

    private final Map<UUID, State> states = new HashMap<>();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient() || !(event.player instanceof EntityPlayerMP)
                || !ArcanaQuestTweaksConfig.SomniaModuleConfig.enableSomniaModule
                || !ArcanaQuestTweaksConfig.SomniaModuleConfig.announceSleepiness) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (player.ticksExisted < LOGIN_DELAY_TICKS || player.ticksExisted % CHECK_INTERVAL != 0) {
            return;
        }
        State state = states.computeIfAbsent(player.getUniqueID(), id -> new State());
        int tier = tier(player);
        if (tier > state.announced) {
            state.announced = tier;
            state.below = 0;
            player.sendStatusMessage(new TextComponentTranslation(key(tier, slowsRegen(tier))), true);
        } else if (tier < state.announced) {
            if (++state.below >= CLEAR_CHECKS) {
                state.announced = tier;
                state.below = 0;
            }
        } else {
            state.below = 0;
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        states.remove(event.player.getUniqueID());
    }

    /** 0 none, 1 sleepy, 2 exhausted, 3 fading. The highest active tier wins. */
    static int tier(EntityPlayer player) {
        for (int tier = POTION_IDS.length; tier >= 1; tier--) {
            Potion potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation("somnia", POTION_IDS[tier - 1]));
            if (potion != null && player.isPotionActive(potion)) {
                return tier;
            }
        }
        return 0;
    }

    private static boolean slowsRegen(int tier) {
        ArcanaQuestTweaksConfig.RegenPace cfg = StaminaModuleConfig.regenPace;
        if (!cfg.enable || !cfg.somniaSlowdown) {
            return false;
        }
        double multiplier = tier == 1 ? cfg.somniaSleepyMultiplier
                : tier == 2 ? cfg.somniaExhaustedMultiplier : cfg.somniaFadingMultiplier;
        return multiplier > 1.0D;
    }

    static String key(int tier, boolean slow) {
        return "aqtweaks.somnia.notice." + KEYS[tier - 1] + (slow ? ".slow" : "");
    }
}
