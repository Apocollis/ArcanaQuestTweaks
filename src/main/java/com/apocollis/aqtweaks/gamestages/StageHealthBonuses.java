package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.darkhax.gamestages.event.GameStageEvent;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import java.util.Map;
import java.util.UUID;

/**
 * Max health while a stage is held ({@code Stage Health Bonuses}: stage to hit points, 2 = one heart). A saved-off
 * attribute modifier with a fixed id per stage, reconciled on login, respawn and every stage added or removed, so a
 * respawned or reloaded player always matches the stages they hold. A live grant also heals by the bonus.
 */
public final class StageHealthBonuses {

    private String[] sourceLines;
    private Map<String, Double> parsed = new java.util.HashMap<>();

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        reconcile(event.player, false);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        reconcile(event.player, false);
    }

    @SubscribeEvent
    public void onStageAdded(GameStageEvent.Added event) {
        reconcile(event.getEntityPlayer(), true);
    }

    @SubscribeEvent
    public void onStageRemoved(GameStageEvent.Removed event) {
        reconcile(event.getEntityPlayer(), false);
    }

    private void reconcile(net.minecraft.entity.player.EntityPlayer base, boolean healOnGain) {
        if (!(base instanceof EntityPlayerMP) || base instanceof FakePlayer) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) base;
        IAttributeInstance attribute = player.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        boolean enabled = ProgressionStageRegistry.enabled();
        double gained = 0.0D;
        for (Map.Entry<String, Double> e : bonuses().entrySet()) {
            UUID id = modifierId(e.getKey());
            AttributeModifier existing = attribute.getModifier(id);
            boolean should = enabled && e.getValue() != 0.0D && AqGameStages.hasStage(player, e.getKey());
            if (should && (existing == null || existing.getAmount() != e.getValue())) {
                if (existing != null) {
                    attribute.removeModifier(id);
                }
                attribute.applyModifier(new AttributeModifier(id, "aqtweaks stage health " + e.getKey(), e.getValue(), 0).setSaved(false));
                gained += existing == null ? e.getValue() : e.getValue() - existing.getAmount();
            } else if (!should && existing != null) {
                attribute.removeModifier(id);
            }
        }
        if (healOnGain && gained > 0.0D) {
            player.setHealth((float) Math.min(player.getMaxHealth(), player.getHealth() + gained));
        } else if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    static UUID modifierId(String stage) {
        return UUID.nameUUIDFromBytes(("aqtweaks:stage_health:" + stage).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private Map<String, Double> bonuses() {
        String[] lines = ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression.stageHealthBonuses;
        if (lines != sourceLines) {
            sourceLines = lines;
            parsed = StageMaps.parseDoubles(lines);
        }
        return parsed;
    }
}
