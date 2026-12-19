package com.apocollis.aqtweaks.questing.client;

import betterquesting.api.questing.IQuest;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.IGuiPanel;
import betterquesting.api2.storage.DBEntry;
import com.apocollis.aqtweaks.questing.TaskGameStage;
import net.minecraft.client.gui.GuiScreen;

/**
 * Client-side screens for {@link TaskGameStage}. {@code TaskGameStage} calls these instead of constructing the screens itself:
 * returning a {@code GuiEditTaskGameStage} as a {@code GuiScreen} makes the JVM verifier load {@code GuiScreen} when it
 * verifies {@code TaskGameStage}, which does not exist on a dedicated server.
 */
public final class TaskGameStageGuis {

    private TaskGameStageGuis() {}

    public static IGuiPanel panel(IGuiRect rect, TaskGameStage task) {
        return new PanelTaskGameStage(rect, task);
    }

    public static GuiScreen editor(GuiScreen parent, DBEntry<IQuest> quest, TaskGameStage task) {
        return new GuiEditTaskGameStage(parent, quest, task);
    }
}
