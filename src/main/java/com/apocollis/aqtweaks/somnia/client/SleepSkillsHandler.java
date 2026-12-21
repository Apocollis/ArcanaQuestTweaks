package com.apocollis.aqtweaks.somnia.client;

import codersafterdark.reskillable.api.data.PlayerData;
import codersafterdark.reskillable.api.data.PlayerDataHandler;
import codersafterdark.reskillable.api.data.PlayerSkillInfo;
import codersafterdark.reskillable.base.ConfigHandler;
import codersafterdark.reskillable.client.gui.GuiSkills;
import codersafterdark.reskillable.client.gui.handler.KeyBindings;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.somnia.EntityBedSeat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSleepMP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Something to do while resting: a Skills button and a "you have something to spend" line on the vanilla sleep screen
 * ({@code GuiSleepMP}), and the same line over the hotbar while the player sits on a bed seat
 * ({@link EntityBedSeat}, where Reskillable's own key already opens the screen).
 *
 * <p>The sleep screen reopens by itself when our Skills screen closes: {@code Minecraft.runTick} shows a new
 * {@code GuiSleepMP} whenever the player is asleep and no screen is open. In the other direction, vanilla closes the
 * sleep screen on waking only when the current screen is a {@code GuiSleepMP}, so a Reskillable screen opened from
 * here is closed by {@link #onTick} when the player is no longer resting.
 */
@SideOnly(Side.CLIENT)
public final class SleepSkillsHandler {

    private static final int BUTTON_ID = 9157;
    private static final int LEAVE_BED_ID = 1;
    /** Quark's Emotes toggle (a GuiButtonTranslucent) and its per-emote buttons, added to every GuiChat. */
    private static final int QUARK_EMOTES_ID = 1800;
    private static final String QUARK_EMOTE_BUTTON = "vazkii.quark.vanity.client.gui.GuiButtonEmote";
    /** Gap between the Skills and Leave Bed buttons. */
    private static final int GAP = 8;
    /** Top edge of the chat history on the sleep screen, in scaled pixels: below the reminder line (y 40, 9 tall). */
    private static final int CHAT_TOP = 58;
    private static final String RESKILLABLE_GUI = "codersafterdark.reskillable.client.gui";
    private static final int CHECK_INTERVAL = 20;

    /** True while a Reskillable screen that this handler opened from the sleep screen is the current screen. */
    private boolean openedFromSleep;
    private int sinceCheck = CHECK_INTERVAL;
    private boolean spendLevels;
    private boolean spendPoints;
    /** True while the focused chat height is lowered for one render pass (see {@link #onChatPre}). */
    private boolean chatCapped;
    private float savedChatHeight;

    /**
     * Runs after the other mods' own handlers (LOWEST) so Quark's Emotes buttons exist and can be removed. Skills and
     * the vanilla Leave Bed button end up side by side on the bottom row, 200 x 20 each, centred as a group.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.getGui() instanceof GuiSleepMP)
                || !ArcanaQuestTweaksConfig.SomniaModuleConfig.sleepSkillsButton) {
            return;
        }
        GuiScreen gui = event.getGui();
        List<GuiButton> buttons = event.getButtonList();
        // Quark adds its Emotes toggle (id 1800, bottom right) and one button per emote to every GuiChat, which the
        // sleep screen is. The emote grid can be open from the normal chat (a static flag), so remove all of them:
        // they would sit on the button row, and without the toggle they could not be closed.
        buttons.removeIf(b -> b.id == QUARK_EMOTES_ID || QUARK_EMOTE_BUTTON.equals(b.getClass().getName()));
        int row = gui.height - 40;
        for (GuiButton b : buttons) {
            if (b.id == LEAVE_BED_ID) {
                b.x = gui.width / 2 + GAP / 2;
                b.y = row;
            }
        }
        buttons.add(new GuiButton(BUTTON_ID, gui.width / 2 - 200 - GAP / 2, row, 200, 20,
                I18n.format("aqtweaks.sleep.skills.button")));
    }

    /**
     * Caps the chat history shown over the sleep screen so its top edge stays under the reminder line (the sleep screen
     * draws the normal in-game chat at its focused height). The setting is lowered for the one render pass and put back
     * afterwards, so the saved option never changes.
     */
    @SubscribeEvent
    public void onChatPre(RenderGameOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.CHAT || !(mc.currentScreen instanceof GuiSleepMP)
                || !ArcanaQuestTweaksConfig.SomniaModuleConfig.sleepSkillsButton) {
            return;
        }
        GuiNewChat chat = mc.ingameGUI.getChatGUI();
        float scale = chat.getChatScale();
        if (scale <= 0.0F) {
            return;
        }
        // The chat is anchored so its lowest line ends at (height - 40); each line is 9 high before the chat scale.
        int available = (int) Math.floor((event.getResolution().getScaledHeight() - 40 - CHAT_TOP) / (9.0F * scale));
        if (available < 2 || available >= chat.getLineCount()) {
            return;
        }
        if (!chatCapped) {
            savedChatHeight = mc.gameSettings.chatHeightFocused;
            chatCapped = true;
        }
        // GuiNewChat.calculateChatboxHeight(s) = floor(s * 160 + 20); a height of lines * 9 + 4 gives exactly that many lines.
        float height = available * 9 + 4.5F;
        mc.gameSettings.chatHeightFocused = Math.max(0.0F, Math.min(1.0F, (height - 20.0F) / 160.0F));
    }

    @SubscribeEvent
    public void onChatPost(RenderGameOverlayEvent.Post event) {
        if (chatCapped && event.getType() == RenderGameOverlayEvent.ElementType.CHAT) {
            restoreChat();
        }
    }

    private void restoreChat() {
        Minecraft.getMinecraft().gameSettings.chatHeightFocused = savedChatHeight;
        chatCapped = false;
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (!(event.getGui() instanceof GuiSleepMP) || event.getButton().id != BUTTON_ID) {
            return;
        }
        event.setCanceled(true);
        openedFromSleep = true;
        Minecraft.getMinecraft().displayGuiScreen(new GuiSkills());
    }

    @SubscribeEvent
    public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!(event.getGui() instanceof GuiSleepMP)) {
            return;
        }
        String line = reminder(false);
        if (line == null) {
            return;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        // Somnia's sleep timer ("x7.6 (01:04)") is drawn at x 20 and ends near y 38 in scaled coordinates, above the
        // chat history; the line goes directly under it, left-aligned with it. The bottom of the screen is the chat.
        font.drawStringWithShadow(line, 20.0F, 40.0F, 0xFFD27F);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.TEXT || mc.currentScreen != null
                || !(mc.player != null && mc.player.getRidingEntity() instanceof EntityBedSeat)) {
            return;
        }
        String line = reminder(true);
        if (line == null) {
            return;
        }
        ScaledResolution res = event.getResolution();
        FontRenderer font = mc.fontRenderer;
        font.drawStringWithShadow(line, (res.getScaledWidth() - font.getStringWidth(line)) / 2.0F,
                res.getScaledHeight() - 84, 0xFFD27F);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (chatCapped) {
            restoreChat(); // the Post pass never ran (another mod cancelled the chat draw): never leave the option lowered
        }
        EntityPlayerSP player = mc.player;
        if (player == null) {
            openedFromSleep = false;
            return;
        }
        if (openedFromSleep) {
            GuiScreen screen = mc.currentScreen;
            if (screen == null || !screen.getClass().getName().startsWith(RESKILLABLE_GUI)) {
                // Closed, or the player moved to some other screen: nothing left to look after.
                openedFromSleep = false;
            } else if (!resting(player)) {
                mc.displayGuiScreen(null);
                openedFromSleep = false;
            }
        }
        if (++sinceCheck >= CHECK_INTERVAL) {
            sinceCheck = 0;
            refresh(player);
        }
    }

    private static boolean resting(EntityPlayerSP player) {
        return player.isPlayerSleeping() || player.getRidingEntity() instanceof EntityBedSeat;
    }

    /** Looks at the player's skills the same way Reskillable's skill screen decides its level-up button. */
    private void refresh(EntityPlayerSP player) {
        spendLevels = false;
        spendPoints = false;
        if (!ArcanaQuestTweaksConfig.SomniaModuleConfig.sleepSkillsReminder || !resting(player)
                || player.capabilities.isCreativeMode) {
            return;
        }
        PlayerData data = PlayerDataHandler.get(player);
        if (data == null) {
            return;
        }
        for (PlayerSkillInfo info : data.getAllSkillInfo()) {
            if (!info.skill.isEnabled()) {
                continue;
            }
            if (info.getSkillPoints() > 0) {
                spendPoints = true;
            }
            if (ConfigHandler.enableLevelUp && info.skill.hasLevelButton() && !info.isCapped()
                    && player.experienceLevel >= info.getLevelUpCost()) {
                spendLevels = true;
            }
        }
    }

    private String reminder(boolean withKey) {
        if (!ArcanaQuestTweaksConfig.SomniaModuleConfig.sleepSkillsReminder || !(spendLevels || spendPoints)) {
            return null;
        }
        List<String> parts = new ArrayList<>(2);
        if (spendLevels) {
            parts.add(I18n.format("aqtweaks.sleep.skills.levels"));
        }
        if (spendPoints) {
            parts.add(I18n.format("aqtweaks.sleep.skills.points"));
        }
        String line = String.join(" ", parts);
        if (withKey && KeyBindings.openGUI != null) {
            line += " " + I18n.format("aqtweaks.sleep.skills.key", KeyBindings.openGUI.getDisplayName());
        }
        return line;
    }
}
