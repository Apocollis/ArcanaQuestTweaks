package com.apocollis.aqtweaks.questing;

import betterquesting.api.questing.tasks.ITask;
import betterquesting.api2.registry.IFactoryData;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

/** Registered with {@code TaskRegistry} as {@code aqtweaks:gamestage}. */
public final class FactoryTaskGameStage implements IFactoryData<ITask, NBTTagCompound> {

    public static final FactoryTaskGameStage INSTANCE = new FactoryTaskGameStage();
    private static final ResourceLocation ID = new ResourceLocation("aqtweaks", "gamestage");

    private FactoryTaskGameStage() {}

    @Override
    public ResourceLocation getRegistryName() {
        return ID;
    }

    @Override
    public TaskGameStage createNew() {
        return new TaskGameStage();
    }

    @Override
    public TaskGameStage loadFromData(NBTTagCompound nbt) {
        TaskGameStage task = new TaskGameStage();
        task.readFromNBT(nbt);
        return task;
    }

    /** Called from {@code CommonProxy.init} only when betterquesting and gamestages are loaded. */
    public static void register() {
        betterquesting.questing.tasks.TaskRegistry.INSTANCE.register(INSTANCE);
    }
}
