package com.apocollis.aqtweaks.spawning;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.SpawningModuleConfig;
import com.apocollis.aqtweaks.spawning.rules.ConditionTable;
import com.apocollis.aqtweaks.spawning.rules.Decision;
import com.apocollis.aqtweaks.spawning.rules.GearTable;
import com.apocollis.aqtweaks.spawning.rules.ModifierPlan;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * With {@code Spawn Rules Decide} on, Tweaks decides every spawn from the three rule files and In Control's own spawn
 * rules do nothing (see MixinInControlSpawnRules). At the spawn check the conditions table sets the result; at join it
 * can cancel the mob, and a mob that stays gets its modifiers and gear once. Anything not loaded cleanly leaves the
 * decision to In Control.
 */
public final class SpawnRuleDecider {
    private static final Logger LOGGER = LogManager.getLogger("AQTweaks-Spawning");
    /** Set on a mob once its modifiers and gear were applied, so a chunk reload does not apply them again. */
    static final String DONE_TAG = "aqtweaks:spawnrules";
    private static final String IN_CONTROL_TAG = "incontrol:onjoinaction";
    private static boolean failureLogged;

    /** True when Tweaks, not In Control, is deciding spawns now. */
    public static boolean deciding() {
        return SpawningModuleConfig.general.enable && SpawningModuleConfig.general.spawnRulesDecide
                && ConditionShadow.conditions() != null && SpawnRuleTables.ready();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void spawnCheck(LivingSpawnEvent.CheckSpawn event) {
        if (!deciding() || event.getWorld() == null || event.getWorld().isRemote) {
            return;
        }
        try {
            Decision decision = ConditionShadow.conditions().decide(ConditionTable.Phase.SPAWN, new LiveQuery.Check(event));
            if (decision.result != null) {
                event.setResult(ConditionShadow.toEvent(decision.result));
            }
        } catch (RuntimeException failure) {
            failed(failure);
        }
    }

    /** The join event {@link #decideJoin} last handled, so the fallback handler does not decide the same event twice. */
    private static EntityJoinWorldEvent lastDecided;

    /** Fallback: decides the join here when In Control's {@code onEntityJoinWorldLast} did not do it first (see {@link #decideJoin}). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void joinDecide(EntityJoinWorldEvent event) {
        decideJoin(event);
    }

    /**
     * The allow/deny decision. {@code MixinInControlSpawnRules} calls this at the start of In Control's
     * {@code onEntityJoinWorldLast} (priority HIGHEST), before it calls {@code RuleCache.registerSpawn}. In Control's cache
     * counts the joining mob once registered, so a {@code maxcount} such as the dragons' 1 would otherwise see the mob
     * itself and always fail. A cancelled join is then never counted either.
     */
    public static void decideJoin(EntityJoinWorldEvent event) {
        if (event == lastDecided || !deciding() || !(event.getEntity() instanceof EntityLiving)
                || event.getWorld().isRemote || event.isCanceled()) {
            return;
        }
        lastDecided = event;
        try {
            LiveQuery.Join query = new LiveQuery.Join(event);
            Decision decision = ConditionShadow.conditions().decide(ConditionTable.Phase.JOIN, query);
            boolean deny = decision.result == com.apocollis.aqtweaks.spawning.rules.Decision.Result.DENY;
            String mobId = SpawnTraceHandler.idOf(event.getEntity());
            if (SpawnTrace.watching(mobId)) {
                traceDecision(event, mobId, query, decision, deny);
            }
            if (deny) {
                event.getEntity().getEntityData().setBoolean(DENIED_TAG, true);
                event.setCanceled(true);
            }
        } catch (RuntimeException failure) {
            failed(failure);
        }
    }

    /** Entity tag set on a mob this decider cancelled, so the spawn trace can tell who cancelled a join. */
    static final String DENIED_TAG = "aqtweaks:decider_denied";

    /** Spawn trace only: what the rules saw at the moment of the decision, and which entities of this class are really in the world. */
    private static void traceDecision(EntityJoinWorldEvent event, String mobId, LiveQuery.Join query, Decision decision,
            boolean deny) {
        StringBuilder alive = new StringBuilder();
        int total = 0;
        Class<?> clazz = event.getEntity().getClass();
        for (net.minecraft.entity.Entity other : new java.util.ArrayList<>(event.getWorld().loadedEntityList)) {
            if (other != event.getEntity() && other.getClass() == clazz) {
                if (total++ < 8) {
                    alive.append(' ').append(other.getUniqueID().toString(), 0, 8).append('@')
                            .append(other.getPosition().getX()).append(',').append(other.getPosition().getY()).append(',')
                            .append(other.getPosition().getZ()).append(other.isDead ? "(dead)" : "");
                }
            }
        }
        SpawnTrace.line("decide " + mobId + " at join: " + (deny ? "DENY" : "allow") + " " + decision
                + " | other loaded entities of this class: " + total + alive
                + " | In Control's count for its class: "
                + mcjty.incontrol.InControl.setup.cache.getCount(event.getWorld(), clazz.asSubclass(net.minecraft.entity.Entity.class))
                + " | " + ConditionShadow.conditions().explain(ConditionTable.Phase.JOIN, query, mobId));
    }

    /** Stats, potions and gear for a mob that was let in. Stays last so it sees what other mods did at join. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void join(EntityJoinWorldEvent event) {
        if (!deciding() || !(event.getEntity() instanceof EntityLiving) || event.getWorld().isRemote
                || event.isCanceled()) {
            return;
        }
        try {
            LiveQuery.Join query = new LiveQuery.Join(event);
            NBTTagCompound data = event.getEntity().getEntityData();
            if (data.getBoolean(DONE_TAG) || data.getBoolean(IN_CONTROL_TAG)) {
                return;
            }
            ModifierPlan plan = SpawnRuleTables.modifiers().decide(query);
            GearTable.Loadout loadout = SpawnRuleTables.gear().decide(query);
            data.setBoolean(DONE_TAG, true);
            if (!plan.isEmpty() || !loadout.slots().isEmpty()) {
                SpawnRuleApplier.apply((EntityLiving) event.getEntity(), plan, loadout);
            }
            String mobId = SpawnTraceHandler.idOf(event.getEntity());
            if (SpawnTrace.others() || SpawnTrace.watching(mobId)) {
                SpawnTrace.count(mobId, "applied:" + (plan.isEmpty() ? "no modifiers" : "modifiers") + "/"
                        + (loadout.slots().isEmpty() ? "no gear" : "gear"));
            }
            if (SpawnTrace.watching(mobId)) {
                SpawnRuleApplier.Snapshot after = SpawnRuleApplier.snapshot((EntityLiving) event.getEntity());
                SpawnTrace.line("apply  " + mobId + " dim " + event.getWorld().provider.getDimension() + " y "
                        + event.getEntity().getPosition().getY() + ": modifiers " + plan + ", gear row " + loadout.row()
                        + " " + loadout.slots() + " | now stats " + after.stats + ", potions " + after.potions.keySet()
                        + ", holds " + after.items);
            }
        } catch (RuntimeException failure) {
            failed(failure);
        }
    }

    private static void failed(RuntimeException failure) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.warn("[AQTweaks] Deciding a spawn from the rule files failed; further failures are not logged.", failure);
        }
    }
}
