package com.apocollis.aqtweaks.traders;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Day-based trader lifetime. The Traders Backport despawn counter counts loaded ticks, which sleeping skips and an unloaded
 * chunk pauses. Every trader and trader llama is stamped with its expiry day when it first loads
 * ({@link TraderSchedule#expireDay}); a later load (chunk reload) on or after that day cancels the join, which removes the
 * entity. Loaded traders are handled by {@link TraderLeaving}.
 */
public final class TraderLifetime {

    static final String EXPIRE = "AQTraderExpireDay";

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !ArcanaQuestTweaksConfig.TradersConfig.enableTraderLifetime) {
            return;
        }
        Entity entity = event.getEntity();
        if (!tracked(entity)) {
            return;
        }
        NBTTagCompound data = entity.getEntityData();
        long time = event.getWorld().getWorldTime();
        if (!data.hasKey(EXPIRE)) {
            data.setLong(EXPIRE, TraderSchedule.expireDay(time, ArcanaQuestTweaksConfig.TradersConfig.traderLifetimeDays));
            return;
        }
        if (TraderSchedule.expiredDays(data.getLong(EXPIRE), TraderSchedule.dayIndex(time))) {
            event.setCanceled(true);
        }
    }

    static boolean tracked(Entity entity) {
        ResourceLocation id = EntityList.getKey(entity);
        if (id == null) {
            return false;
        }
        String name = id.toString();
        for (String wanted : ArcanaQuestTweaksConfig.TradersConfig.traderEntityIds) {
            if (name.equals(wanted)) {
                return true;
            }
        }
        return false;
    }
}
