package com.apocollis.aqtweaks.questing.client;

import betterquesting.api2.client.gui.misc.GuiAlign;
import betterquesting.api2.client.gui.misc.GuiPadding;
import betterquesting.api2.client.gui.misc.GuiTransform;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.CanvasEmpty;
import betterquesting.api2.client.gui.panels.content.PanelTextBox;
import betterquesting.api2.client.gui.themes.presets.PresetColor;
import betterquesting.api2.utils.QuestTranslation;
import betterquesting.api.api.QuestingAPI;
import com.apocollis.aqtweaks.questing.TaskGameStage;
import net.minecraft.client.Minecraft;

/** Task body shown in the quest screen: "Reach stage: x", with a mark once done. */
public class PanelTaskGameStage extends CanvasEmpty {

    private final TaskGameStage task;

    public PanelTaskGameStage(IGuiRect rect, TaskGameStage task) {
        super(rect);
        this.task = task;
    }

    @Override
    public void initPanel() {
        super.initPanel();
        boolean done = task.isComplete(QuestingAPI.getQuestingUUID(Minecraft.getMinecraft().player));
        String text = QuestTranslation.translate("aqtweaks.task.gamestage.reach", task.getStage()) + (done ? " ✔" : "");
        addPanel(new PanelTextBox(new GuiTransform(GuiAlign.FULL_BOX, new GuiPadding(0, 0, 0, 0), 0), text)
                .setAlignment(1).setColor(PresetColor.TEXT_MAIN.getColor()));
    }
}
