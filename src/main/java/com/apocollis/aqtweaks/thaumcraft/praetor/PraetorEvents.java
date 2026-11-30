package com.apocollis.aqtweaks.thaumcraft.praetor;

import com.apocollis.aqtweaks.ArcanaQuestTweaks;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.PraetorConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Crimson Praetor (thaumcraft:cultistleader) hooks, recognised by registry id before any Thaumcraft class is touched so
 * this loads safely without the parent. See docs/cultist-battlemage.md, "Crimson Praetor".
 */
@Mod.EventBusSubscriber(modid = ArcanaQuestTweaks.MODID)
public final class PraetorEvents {

    private static final ResourceLocation PRAETOR = new ResourceLocation("thaumcraft", "cultistleader");

    private PraetorEvents() {}

    private static boolean isPraetor(Entity e) {
        return e != null && PRAETOR.equals(EntityList.getKey(e));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        Entity e = event.getEntity();
        if (!PraetorConfig.enabled || event.getWorld().isRemote || !(e instanceof EntityLiving) || !isPraetor(e)) {
            return;
        }
        PraetorRouter.attach((EntityLiving) e);
    }

    @SubscribeEvent
    public static void onUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!PraetorConfig.enabled || e.world.isRemote || !isPraetor(e)) {
            return;
        }
        PraetorRouter.tick(e);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!PraetorConfig.enabled || e.world.isRemote || !isPraetor(e)) {
            return;
        }
        PraetorRouter.hurt(e, event);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!PraetorConfig.enabled || !PraetorConfig.dropsEnabled || e.world.isRemote || !isPraetor(e)) {
            return;
        }
        PraetorDrops.onDrops(e, event);
    }
}
