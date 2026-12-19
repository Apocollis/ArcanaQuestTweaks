package com.apocollis.aqtweaks.questing;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.IGuiPanel;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.ParticipantInfo;
import betterquesting.questing.tasks.ITaskTickable;
import com.apocollis.aqtweaks.gamestages.AqGameStages;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Better Questing task: complete once the player holds one named game stage. Stages are never revoked in the pack,
 * so a completed task stays completed. "All of several stages" is several of these tasks in one quest.
 * Only constructed when {@code betterquesting} and {@code gamestages} are loaded.
 */
public class TaskGameStage implements ITask, ITaskTickable {

    private final Set<UUID> completeUsers = new TreeSet<>();
    private String stage = "";

    public String getStage() {
        return stage;
    }

    public void setStage(String raw) {
        this.stage = StageNames.normalize(raw);
    }

    @Override
    public String getUnlocalisedName() {
        return "aqtweaks.task.gamestage.name";
    }

    @Override
    public ResourceLocation getFactoryID() {
        return FactoryTaskGameStage.INSTANCE.getRegistryName();
    }

    @Override
    public boolean isComplete(UUID uuid) {
        return completeUsers.contains(uuid);
    }

    @Override
    public void setComplete(UUID uuid) {
        completeUsers.add(uuid);
    }

    @Override
    public void resetUser(UUID uuid) {
        if (uuid == null) {
            completeUsers.clear();
        } else {
            completeUsers.remove(uuid);
        }
    }

    @Override
    public void detect(ParticipantInfo info, DBEntry<IQuest> quest) {
        check(info, quest);
    }

    @Override
    public void tickTask(ParticipantInfo info, DBEntry<IQuest> quest) {
        check(info, quest);
    }

    private void check(ParticipantInfo info, DBEntry<IQuest> quest) {
        if (stage.isEmpty() || info.PLAYER == null || completeUsers.contains(info.UUID)) {
            return;
        }
        if (AqGameStages.hasStage(info.PLAYER, stage)) {
            setComplete(info.UUID);
            info.markDirty(Collections.singletonList(quest.getID()));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setString("stage", stage);
        return nbt;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        setStage(nbt.getString("stage"));
    }

    @Override
    public NBTTagCompound writeProgressToNBT(NBTTagCompound nbt, List<UUID> users) {
        NBTTagList list = new NBTTagList();
        for (UUID id : completeUsers) {
            if (users == null || users.contains(id)) {
                list.appendTag(new NBTTagString(id.toString()));
            }
        }
        nbt.setTag("completeUsers", list);
        return nbt;
    }

    @Override
    public void readProgressFromNBT(NBTTagCompound nbt, boolean merge) {
        if (!merge) {
            completeUsers.clear();
        }
        NBTTagList list = nbt.getTagList("completeUsers", 8);
        for (int i = 0; i < list.tagCount(); i++) {
            try {
                completeUsers.add(UUID.fromString(list.getStringTagAt(i)));
            } catch (IllegalArgumentException ignored) {
                // a malformed uuid in saved progress is dropped
            }
        }
    }

    @Override
    public List<String> getTextForSearch() {
        List<String> out = new ArrayList<>();
        out.add(stage);
        return out;
    }

    @Override
    public IGuiPanel getTaskGui(IGuiRect rect, DBEntry<IQuest> quest) {
        return com.apocollis.aqtweaks.questing.client.TaskGameStageGuis.panel(rect, this);
    }

    @Override
    public GuiScreen getTaskEditor(GuiScreen parent, DBEntry<IQuest> quest) {
        return com.apocollis.aqtweaks.questing.client.TaskGameStageGuis.editor(parent, quest, this);
    }
}
