package com.apocollis.aqtweaks.dualwield.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The offhand swing animation, independent of vanilla's single swing slot so both hands can swing at once (plan
 * 20261222-1700). A per-entity timer of the same length as a vanilla swing; the first person render
 * ({@link OffhandSwingRender}) and the third person model mixin read {@link #progress}. Client thread only.
 */
@SideOnly(Side.CLIENT)
public final class OffhandSwingState {

    /** Entity id to {ticks run, duration}. */
    private static final Map<Integer, int[]> ACTIVE = new HashMap<>();

    /** Vanilla's arm swing length: 6 ticks, shorter with Haste, longer with Mining Fatigue. */
    static int duration(EntityLivingBase e) {
        int base = 6;
        PotionEffect haste = e.getActivePotionEffect(MobEffects.HASTE);
        PotionEffect fatigue = e.getActivePotionEffect(MobEffects.MINING_FATIGUE);
        if (haste != null) base = 6 - (1 + haste.getAmplifier());
        else if (fatigue != null) base = 6 + (1 + fatigue.getAmplifier()) * 2;
        return Math.max(2, base);
    }

    /** Starts a swing; like vanilla, one already past its first half may be restarted, an earlier one is left alone. */
    public static void start(Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return;
        int[] c = ACTIVE.get(entity.getEntityId());
        if (c != null && c[0] < c[1] / 2) return;
        ACTIVE.put(entity.getEntityId(), new int[] {0, duration((EntityLivingBase) entity)});
    }

    /** Swing progress 0..1, or 0 when the entity's offhand is not swinging. */
    public static float progress(Entity entity, float partialTicks) {
        if (entity == null || ACTIVE.isEmpty()) return 0.0F;
        int[] c = ACTIVE.get(entity.getEntityId());
        if (c == null) return 0.0F;
        return Math.min(0.999F, (c[0] + partialTicks) / c[1]);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        if (Minecraft.getMinecraft().world == null) {
            ACTIVE.clear();
            return;
        }
        Iterator<int[]> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            int[] c = it.next();
            if (++c[0] >= c[1]) it.remove();
        }
    }
}
