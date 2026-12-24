package com.apocollis.aqtweaks.dualwield;

import com.apocollis.aqtweaks.ArcanaQuestTweaks;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.DualWieldConfig;
import com.apocollis.aqtweaks.dualwield.client.OffhandSwingState;
import com.apocollis.aqtweaks.network.PacketOffhandAttack;
import com.apocollis.aqtweaks.network.PacketOffhandUse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityOwnable;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Client input of the offhand attack (plan 20261222-1700). Right-click with an eligible offhand weapon and a target
 * (the DSS lock-on target, else the crosshair entity) attacks at once. A throwable or parrying dagger uses the tap or
 * hold rule: a click released before {@code Offhand Throw Hold Delay Ticks} swings, a click held past it starts the
 * throw charge or the parry. The rule is the same with or without a target (a tap with nothing to hit is an arm swing
 * only); a block under the crosshair keeps vanilla's right-click. A non dual wield offhand is left to vanilla.
 */
@SideOnly(Side.CLIENT)
public final class DualWieldClient {

    private static final boolean DSS = Loader.isModLoaded("dynamicswordskills");

    private static final int NOTICE_GAP_TICKS = 20;

    private long lastNotice = -1;
    private boolean holding;
    private boolean started;
    private int heldTicks;
    private Entity pendingTarget;

    private static Entity target(Minecraft mc, EntityPlayerSP player) {
        if (DSS) {
            Entity lock = DualWieldDssClient.lockedTarget(player);
            if (lock != null) return lock;
        }
        RayTraceResult r = mc.objectMouseOver;
        if (r != null && r.typeOfHit == RayTraceResult.Type.ENTITY && r.entityHit instanceof EntityLivingBase
                && attackable(r.entityHit)) {
            return r.entityHit;
        }
        return null;
    }

    private static boolean attackable(Entity e) {
        return !(e instanceof EntityVillager) && !(e instanceof IEntityOwnable) && !(e instanceof AbstractHorse)
                && !(e instanceof EntityArmorStand);
    }

    /** Sends the offhand swing; id -1 means nothing to hit, the server plays the arm swing only. */
    private void sendAttack(Entity target) {
        ArcanaQuestTweaks.NETWORK.sendToServer(new PacketOffhandAttack(target == null ? -1 : target.getEntityId()));
        // The local arm swings at once; it has its own timer so the main hand can swing at the same time.
        OffhandSwingState.start(Minecraft.getMinecraft().player);
    }

    private static boolean lookingAtBlock(Minecraft mc) {
        RayTraceResult r = mc.objectMouseOver;
        return r != null && r.typeOfHit == RayTraceResult.Type.BLOCK;
    }

    /** Tells the server to allow the offhand use, then starts it through the normal right-click path. */
    private void startUse(Minecraft mc, EntityPlayerSP player) {
        ArcanaQuestTweaks.NETWORK.sendToServer(new PacketOffhandUse());
        DualUseGate.clientAllow = true;
        mc.playerController.processRightClick(player, mc.world, EnumHand.OFF_HAND);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onMouse(MouseEvent event) {
        if (event.getButton() != 1) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (!event.isButtonstate()) {
            release(mc);
            return;
        }
        if (player == null || mc.currentScreen != null || !mc.inGameHasFocus || player.isHandActive()) return;
        if (!DualWield.eligiblePair(player)) {
            if (DualWieldConfig.deniedNotice && !lookingAtBlock(mc)) notifyDenied(mc, player);
            return;
        }
        DualWield.Kind kind = DualWield.kindOf(player.getHeldItemOffhand());
        Entity target = target(mc, player);
        if (kind == DualWield.Kind.NONE) {
            // A block under the crosshair keeps vanilla's right-click (doors, chests); anything else swings.
            if (target == null && lookingAtBlock(mc)) return;
            event.setCanceled(true);
            sendAttack(target);
            return;
        }
        if (DualWieldConfig.swingOnTap) {
            // Same tap or hold rule with or without a target. On a block the click stays vanilla's (the offhand use
            // is gated), and the timer still decides a hold.
            if (!lookingAtBlock(mc) || target != null) event.setCanceled(true);
            holding = true;
            started = false;
            heldTicks = 0;
            pendingTarget = target;
            return;
        }
        // Tap-to-swing is off: vanilla starts the use at once, which the gate allows through a token.
        ArcanaQuestTweaks.NETWORK.sendToServer(new PacketOffhandUse());
        DualUseGate.clientAllow = true;
    }

    /** Action bar line saying why this right-click does not dual wield. The click itself stays vanilla's. */
    private void notifyDenied(Minecraft mc, EntityPlayerSP player) {
        if (mc.world == null) return;
        long since = mc.world.getTotalWorldTime() - lastNotice;
        if (lastNotice >= 0 && since >= 0 && since < NOTICE_GAP_TICKS) return; // a negative gap is another world
        String key;
        switch (DualWield.deniedReason(player)) {
            case HEAVY_OFFHAND:
                key = "aqtweaks.dualwield.denied.heavy_offhand";
                break;
            case MAIN_TOO_HEAVY:
                key = "aqtweaks.dualwield.denied.main_too_heavy";
                break;
            case MEDIUM_NEEDS_PERK:
                key = "aqtweaks.dualwield.denied.medium_needs_perk";
                break;
            default:
                return;
        }
        lastNotice = mc.world.getTotalWorldTime();
        mc.ingameGUI.setOverlayMessage(I18n.format(key), false);
    }

    private void release(Minecraft mc) {
        if (!holding) return;
        if (!started) {
            Entity target = pendingTarget;
            EntityPlayerSP player = mc.player;
            if (target == null || !target.isEntityAlive()) target = player == null ? null : target(mc, player);
            // A tap on a block is vanilla's interaction, not a swing.
            if (target != null || !lookingAtBlock(mc)) sendAttack(target);
        } else {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), false);
        }
        holding = false;
        started = false;
        pendingTarget = null;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        DualUseGate.clientAllow = false;
        if (!holding || started) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || mc.currentScreen != null || !DualWield.eligiblePair(player)) {
            holding = false;
            pendingTarget = null;
            return;
        }
        if (++heldTicks >= DualWieldConfig.holdDelayTicks) {
            started = true;
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), true);
            startUse(mc, player);
            DualUseGate.clientAllow = false;
        }
    }
}
