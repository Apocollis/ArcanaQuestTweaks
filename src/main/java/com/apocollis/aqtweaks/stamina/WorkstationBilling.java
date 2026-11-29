package com.apocollis.aqtweaks.stamina;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.Workstations;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Stamina for the Rustichromia hand crank and the Embers Dawnstone Anvil hammer. Both are billed like mining
 * ({@link MiningHold}): one payment when a session starts, then one per interval while the player keeps clicking. At
 * empty stamina the click is denied, so the crank does not turn and the hammer does not hit. Blocks and the hammer are
 * matched by registry name, so neither mod is a compile dependency. Creative players, spectators and fake players
 * pay nothing.
 */
public final class WorkstationBilling {

    static final ResourceLocation CRANK = new ResourceLocation("rustichromia", "crank");
    static final ResourceLocation ANVIL = new ResourceLocation("embers", "dawnstone_anvil");
    static final ResourceLocation HAMMER = new ResourceLocation("embers", "tinker_hammer");

    private static final class Sessions {
        final MiningHold.Session crank = new MiningHold.Session();
        final MiningHold.Session anvil = new MiningHold.Session();
    }

    private static final Map<UUID, Sessions> SESSIONS = new HashMap<>();

    private WorkstationBilling() {}

    public static void forget(UUID id) {
        SESSIONS.remove(id);
    }

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player == null || player.world.isRemote || !(player instanceof EntityPlayerMP)
                || player.capabilities.isCreativeMode || player.isSpectator() || player instanceof FakePlayer) {
            return;
        }
        Workstations cfg = ArcanaQuestTweaksConfig.StaminaModuleConfig.workstations;
        if (!cfg.enableCrankCost && !cfg.enableAnvilCost) {
            return;
        }
        // A sneaking player with something in a hand does not activate the block in vanilla.
        if (player.isSneaking() && (!player.getHeldItemMainhand().isEmpty() || !player.getHeldItemOffhand().isEmpty())) {
            return;
        }
        ResourceLocation block = event.getWorld().getBlockState(event.getPos()).getBlock().getRegistryName();
        if (block == null) {
            return;
        }
        MiningHold.Session session;
        int cost;
        int interval;
        Sessions sessions;
        if (CRANK.equals(block)) {
            if (!cfg.enableCrankCost || event.getHand() != EnumHand.MAIN_HAND) {
                return;
            }
            sessions = sessions(player);
            session = sessions.crank;
            cost = cfg.crankCost;
            interval = cfg.crankIntervalTicks;
        } else if (ANVIL.equals(block)) {
            ItemStack held = player.getHeldItem(event.getHand());
            if (!cfg.enableAnvilCost || held.isEmpty() || !HAMMER.equals(held.getItem().getRegistryName())) {
                return;
            }
            sessions = sessions(player);
            session = sessions.anvil;
            cost = cfg.anvilCost;
            interval = cfg.anvilIntervalTicks;
        } else {
            return;
        }
        EntityPlayerMP mp = (EntityPlayerMP) player;
        long now = player.world.getTotalWorldTime();
        if (cost > 0 && MiningHold.wouldPay(session, now, cfg.sessionGapTicks, interval)
                && !StaminaFeathers.hasEnoughStamina(mp, cost)) {
            event.setUseBlock(Event.Result.DENY);
            event.setUseItem(Event.Result.DENY);
            return;
        }
        if (cost > 0 && MiningHold.touch(session, now, cfg.sessionGapTicks, interval) > 0) {
            StaminaFeathers.decreaseFeathers(mp, cost);
        } else if (cost <= 0) {
            MiningHold.touch(session, now, cfg.sessionGapTicks, interval);
        }
        StaminaRegenPace.markWorkstation(player);
    }

    private static Sessions sessions(EntityPlayer player) {
        return SESSIONS.computeIfAbsent(player.getUniqueID(), id -> new Sessions());
    }
}