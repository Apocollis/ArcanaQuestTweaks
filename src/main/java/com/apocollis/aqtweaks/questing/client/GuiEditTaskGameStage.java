package com.apocollis.aqtweaks.questing.client;

import betterquesting.api.api.ApiReference;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.client.gui.misc.IVolatileScreen;
import betterquesting.api.network.IPacketSender;
import betterquesting.api.network.QuestingPacket;
import betterquesting.api.questing.IQuest;
import betterquesting.api2.client.gui.GuiScreenCanvas;
import betterquesting.api2.client.gui.controls.PanelButton;
import betterquesting.api2.client.gui.controls.PanelTextField;
import betterquesting.api2.client.gui.controls.filters.FieldFilterString;
import betterquesting.api2.client.gui.misc.GuiAlign;
import betterquesting.api2.client.gui.misc.GuiPadding;
import betterquesting.api2.client.gui.misc.GuiTransform;
import betterquesting.api2.client.gui.panels.CanvasTextured;
import betterquesting.api2.client.gui.panels.content.PanelTextBox;
import betterquesting.api2.client.gui.themes.presets.PresetColor;
import betterquesting.api2.client.gui.themes.presets.PresetTexture;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.QuestTranslation;
import com.apocollis.aqtweaks.questing.TaskGameStage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;

/** Quest editor screen for {@link TaskGameStage}: one text field for the stage name, then Back saves it. Layout follows BQ's own task editors. */
public class GuiEditTaskGameStage extends GuiScreenCanvas implements IVolatileScreen {

    private static final ResourceLocation QUEST_EDIT = new ResourceLocation("betterquesting", "quest_edit");

    private final DBEntry<IQuest> quest;
    private final TaskGameStage task;

    public GuiEditTaskGameStage(GuiScreen parent, DBEntry<IQuest> quest, TaskGameStage task) {
        super(parent);
        this.quest = quest;
        this.task = task;
    }

    @Override
    public void initPanel() {
        super.initPanel();
        Keyboard.enableRepeatEvents(true);

        CanvasTextured bg = new CanvasTextured(new GuiTransform(), PresetTexture.PANEL_MAIN.getTexture());
        addPanel(bg);

        bg.addPanel(new PanelTextBox(new GuiTransform(GuiAlign.TOP_EDGE, new GuiPadding(0, 16, 0, -32), 0),
                QuestTranslation.translate("aqtweaks.task.gamestage.name")).setAlignment(1).setColor(PresetColor.TEXT_HEADER.getColor()));

        bg.addPanel(new PanelTextBox(new GuiTransform(GuiAlign.MID_CENTER, -100, -24, 200, 16, 0),
                QuestTranslation.translate("aqtweaks.task.gamestage.field")).setAlignment(1).setColor(PresetColor.TEXT_MAIN.getColor()));

        bg.addPanel(new PanelTextField<String>(new GuiTransform(GuiAlign.MID_CENTER, -100, -8, 200, 16, 0),
                task.getStage(), FieldFilterString.INSTANCE).setCallback(task::setStage));

        bg.addPanel(new PanelButton(new GuiTransform(GuiAlign.BOTTOM_CENTER, -100, -16, 200, 16, 0), -1,
                QuestTranslation.translate("gui.back")).setClickAction(b -> {
            sendChanges();
            Minecraft.getMinecraft().displayGuiScreen(parent);
        }));
    }

    private void sendChanges() {
        NBTTagCompound base = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("questID", quest.getID());
        entry.setTag("config", quest.getValue().writeToNBT(new NBTTagCompound(), true));
        list.appendTag(entry);
        base.setTag("data", list);
        base.setInteger("action", 0);
        QuestingAPI.getAPI(ApiReference.PACKET_SENDER).sendToServer(new QuestingPacket(QUEST_EDIT, base));
    }
}
