package com.apocollis.aqtweaks.gamestages;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import net.darkhax.gamestages.event.GameStageEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Grants stages from the Progression tables: kills, items obtained or consumed, Twilight Forest structures,
 * the trophy pedestal, End gateway use and biomes, then cascades the composite rules. Registered by
 * {@code CommonProxy} when {@code gamestages} is loaded. The static callbacks are called from mixins.
 */
public final class ProgressionTriggerHandler {

    private static final int SCAN_INTERVAL = 40;

    // ------------------------------------------------------------------ kills

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        Entity victim = event.getEntityLiving();
        if (victim == null || victim.world == null || victim.world.isRemote || !ProgressionStageRegistry.enabled()) {
            return;
        }
        ResourceLocation key = EntityList.getKey(victim);
        if (key == null) {
            return;
        }
        List<String> stages = ProgressionRules.get(ProgressionStageRegistry.rules().kills, key.toString());
        if (stages.isEmpty()) {
            return;
        }
        List<EntityPlayerMP> credited = new ArrayList<>(2);
        Entity source = event.getSource() == null ? null : event.getSource().getTrueSource();
        if (source instanceof EntityPlayerMP && !(source instanceof FakePlayer)) {
            credited.add((EntityPlayerMP) source);
        }
        double radius = ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression.bossKillShareRadius;
        if (radius > 0.0D) {
            double r2 = radius * radius;
            for (EntityPlayer other : victim.world.playerEntities) {
                if (other instanceof EntityPlayerMP && !(other instanceof FakePlayer) && !credited.contains(other)
                        && other.getDistanceSq(victim) <= r2) {
                    credited.add((EntityPlayerMP) other);
                }
            }
        }
        for (EntityPlayerMP player : credited) {
            grantAll(player, stages);
        }
    }

    // ------------------------------------------------------------------ items

    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP && event.getItem() != null) {
            obtained((EntityPlayerMP) event.getEntityPlayer(), event.getItem().getItem());
        }
    }

    @SubscribeEvent
    public void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            obtained((EntityPlayerMP) event.player, event.crafting);
        }
    }

    @SubscribeEvent
    public void onSmelted(PlayerEvent.ItemSmeltedEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            obtained((EntityPlayerMP) event.player, event.smelting);
        }
    }

    @SubscribeEvent
    public void onUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP) || !ProgressionStageRegistry.enabled()) {
            return;
        }
        ItemStack stack = event.getItem();
        if (stack == null || stack.isEmpty()) {
            return;
        }
        grantAll((EntityPlayerMP) event.getEntityLiving(),
                ProgressionRules.get(ProgressionStageRegistry.rules().consumes, id(stack.getItem())));
    }

    private static void obtained(EntityPlayerMP player, ItemStack stack) {
        if (stack == null || stack.isEmpty() || !ProgressionStageRegistry.enabled()) {
            return;
        }
        grantAll(player, ProgressionRules.get(ProgressionStageRegistry.rules().obtains, id(stack.getItem())));
    }

    // -------------------------------------------------- periodic scan (items held, biomes)

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)
                || event.player instanceof FakePlayer || event.player.ticksExisted % SCAN_INTERVAL != 0
                || !ProgressionStageRegistry.enabled()) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        ProgressionRules rules = ProgressionStageRegistry.rules();
        if (!rules.obtains.isEmpty()) {
            NonNullList<ItemStack> inv = player.inventory.mainInventory;
            for (int i = 0, n = inv.size(); i < n; i++) {
                ItemStack stack = inv.get(i);
                if (!stack.isEmpty()) {
                    List<String> stages = rules.obtains.get(id(stack.getItem()));
                    if (stages != null) {
                        grantAll(player, stages);
                    }
                }
            }
        }
        if (!rules.biomes.isEmpty()) {
            Biome biome = player.world.getBiome(player.getPosition());
            ResourceLocation key = biome == null ? null : biome.getRegistryName();
            if (key != null) {
                grantAll(player, ProgressionRules.get(rules.biomes, key.toString()));
            }
        }
    }

    // ---------------------------------------------------- mixin callbacks (Twilight Forest, End gateway)

    public static void onTfStructureCleared(EntityPlayerMP player, String structure) {
        if (ProgressionStageRegistry.enabled()) {
            grantAll(player, ProgressionRules.get(ProgressionStageRegistry.rules().events, structure));
        }
    }

    public static void onTfTrophyPedestal(EntityPlayerMP player) {
        if (ProgressionStageRegistry.enabled()) {
            grantAll(player, ProgressionRules.get(ProgressionStageRegistry.rules().events, "@trophy_pedestal"));
        }
    }

    public static void onEndGatewayTeleport(EntityPlayerMP player) {
        if (ProgressionStageRegistry.enabled()) {
            grantAll(player, ProgressionRules.get(ProgressionStageRegistry.rules().events, "@end_gateway"));
        }
    }

    // ------------------------------------------------------------------ composites

    /** Any stage added anywhere (rules, commands, quests, other mods) re-checks the composite rules. */
    @SubscribeEvent
    public void onStageAdded(GameStageEvent.Added event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            cascade((EntityPlayerMP) event.getEntityPlayer(), true);
        }
    }

    /** Players who already hold the inputs (granted before the rules existed) catch up on login, silently. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            cascade((EntityPlayerMP) event.player, false);
        }
    }

    private static void cascade(EntityPlayerMP player, boolean announce) {
        if (player instanceof FakePlayer || !ProgressionStageRegistry.enabled()) {
            return;
        }
        for (ProgressionRules.Composite composite : ProgressionStageRegistry.rules().composites) {
            if (!AqGameStages.hasStage(player, composite.stage) && composite.satisfied(s -> AqGameStages.hasStage(player, s))) {
                AqGameStages.grantStage(player, composite.stage, announce);
            }
        }
    }

    // ------------------------------------------------------------------ shared

    private static void grantAll(EntityPlayerMP player, List<String> stages) {
        for (String stage : stages) {
            grantRule(player, stage);
        }
    }

    /** Grants through a rule: refused while a prerequisite is missing and Enforce Prerequisites is on. */
    private static void grantRule(EntityPlayerMP player, String stage) {
        if (player instanceof FakePlayer || AqGameStages.hasStage(player, stage)) {
            return;
        }
        if (ArcanaQuestTweaksConfig.GameStagesModuleConfig.progression.enforcePrerequisites) {
            List<String> prereq = ProgressionRules.get(ProgressionStageRegistry.rules().prerequisites, stage);
            if (!prereq.isEmpty() && !AqGameStages.hasAllStages(player, prereq)) {
                return;
            }
        }
        AqGameStages.grantStage(player, stage, true);
    }

    private static String id(Item item) {
        ResourceLocation key = item.getRegistryName();
        return key == null ? "" : key.toString();
    }
}
