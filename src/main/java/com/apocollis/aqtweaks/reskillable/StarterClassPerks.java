package com.apocollis.aqtweaks.reskillable;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.stamina.StaminaModule;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Event wiring for the starter class perks (plan 13): Hold the Line (Warrior), Steady Draw (Archer), Fleetfoot (Scout) and
 * Vein Rhythm (Miner). The rules live in {@link StarterPerkMath}; the stamina side of Steady Draw and Fleetfoot's free
 * sprint start is in {@code StaminaModule}. Registered with Reskillable in {@code CommonProxy}.
 */
public class StarterClassPerks {

    private static final String HOLD_THE_LINE = "aqtweaks:hold_the_line";
    private static final String STEADY_DRAW = "aqtweaks:steady_draw";
    private static final String FLEETFOOT = "aqtweaks:fleetfoot";
    private static final String VEIN_RHYTHM = "aqtweaks:vein_rhythm";


    private static final UUID SNEAK_UUID = UUID.fromString("5f0e2a64-8c31-4b7d-a9d2-3c6e1b7f4a01");
    private static final UUID SPRINT_UUID = UUID.fromString("5f0e2a64-8c31-4b7d-a9d2-3c6e1b7f4a02");

    private static final Map<UUID, int[]> VEIN_STACKS = new HashMap<>();
    private static final Map<UUID, long[]> VEIN_LAST = new HashMap<>();

    private static ArcanaQuestTweaksConfig.ReskillableStarterCombatPerks cfg() {
        return ArcanaQuestTweaksConfig.ReskillableModuleConfig.starterCombat;
    }

    private static ArcanaQuestTweaksConfig.ReskillablePerks layouts() {
        return ArcanaQuestTweaksConfig.ReskillableModuleConfig.perks;
    }

    // ---- Hold the Line -------------------------------------------------------------------------------------

    /**
     * Warrior: damage from a living non-player attacker is cut by {@code Hold the Line Per Enemy} for each enemy beyond
     * the first within range, up to {@code Hold the Line Cap}. Before armor, so armor and Resistance stack on top.
     */
    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || event.getAmount() <= 0.0F) return;
        Entity attacker = event.getSource().getTrueSource();
        if (!(attacker instanceof EntityLivingBase) || attacker instanceof EntityPlayer) return;
        if (!PerkAccess.on(player, HOLD_THE_LINE, layouts().holdTheLine.enable)) return;
        double reduction = StarterPerkMath.holdTheLineReduction(
                enemiesNear(player, cfg().holdLineRange), cfg().holdLinePerEnemy, cfg().holdLineCap);
        if (reduction > 0.0D) {
            event.setAmount((float) (event.getAmount() * (1.0D - reduction)));
        }
    }

    /** Living entities within {@code range} that are hostile ({@code IMob}) or are targeting the player. */
    private static int enemiesNear(EntityPlayer player, double range) {
        int count = 0;
        double rangeSq = range * range;
        for (EntityLivingBase other : player.world.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().grow(range))) {
            if (other == player || other instanceof EntityPlayer || !other.isEntityAlive()) continue;
            if (other.getDistanceSq(player) > rangeSq) continue;
            boolean hostile = other instanceof IMob
                    || (other instanceof EntityLiving && ((EntityLiving) other).getAttackTarget() == player);
            if (hostile) count++;
        }
        return count;
    }

    // ---- Steady Draw ---------------------------------------------------------------------------------------

    /** 75% (config) of the arrows that hit an entity come back at its feet. */
    @SubscribeEvent
    public void onArrowImpact(ProjectileImpactEvent.Arrow event) {
        EntityArrow arrow = event.getArrow();
        if (arrow.world.isRemote) return;
        RayTraceResult ray = event.getRayTraceResult();
        if (ray == null || ray.typeOfHit != RayTraceResult.Type.ENTITY || !(ray.entityHit instanceof EntityLivingBase)) {
            return;
        }
        if (!(arrow.shootingEntity instanceof EntityPlayer)) return;
        EntityPlayer shooter = (EntityPlayer) arrow.shootingEntity;
        if (ray.entityHit == shooter) return;
        if (!PerkAccess.on(shooter, STEADY_DRAW, layouts().steadyDraw.enable)) return;
        boolean pickup = arrow.pickupStatus == EntityArrow.PickupStatus.ALLOWED;
        boolean vanilla = arrow.getClass() == EntityTippedArrow.class;
        if (!StarterPerkMath.returnsArrow(pickup, vanilla, arrow.world.rand.nextDouble(), cfg().steadyDrawReturnChance)) {
            return;
        }
        Entity target = ray.entityHit;
        EntityItem drop = new EntityItem(arrow.world, target.posX, target.posY, target.posZ, new ItemStack(Items.ARROW));
        drop.setDefaultPickupDelay();
        arrow.world.spawnEntity(drop);
    }

    // ---- Fleetfoot -----------------------------------------------------------------------------------------

    /** Sneak speed restore and the light-weapon sprint bonus, as movement attribute modifiers. */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) return;
        EntityPlayer player = event.player;
        if (player instanceof FakePlayer || player.ticksExisted % 5 != 0) return;
        IAttributeInstance speed = player.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (speed == null) return;
        boolean perk = PerkAccess.on(player, FLEETFOOT, layouts().fleetfoot.enable);
        boolean sneak = perk && player.isSneaking();
        boolean sprint = perk && player.isSprinting()
                && StaminaModule.getWeaponType(player.getHeldItemMainhand()) == StaminaModule.WeaponType.LIGHT;
        sync(speed, SNEAK_UUID, "aqtweaks.fleetfoot.sneak", sneak, StarterPerkMath.sneakModifierAmount(cfg().fleetfootSneakRestore));
        sync(speed, SPRINT_UUID, "aqtweaks.fleetfoot.sprint", sprint, cfg().fleetfootSprintBonus);
    }

    private static void sync(IAttributeInstance attribute, UUID id, String name, boolean want, double amount) {
        AttributeModifier existing = attribute.getModifier(id);
        if (want && amount != 0.0D) {
            if (existing != null && existing.getAmount() == amount) return;
            if (existing != null) attribute.removeModifier(id);
            attribute.applyModifier(new AttributeModifier(id, name, amount, 2).setSaved(false));
        } else if (existing != null) {
            attribute.removeModifier(id);
        }
    }

    // ---- Vein Rhythm ---------------------------------------------------------------------------------------

    /** A pickaxe-class break of stone or ore starts or extends the chain. */
    @SubscribeEvent
    public void onBlockBroken(BlockEvent.BreakEvent event) {
        EntityPlayer player = event.getPlayer();
        if (player == null || player.world.isRemote || player instanceof FakePlayer) return;
        if (!PerkAccess.on(player, VEIN_RHYTHM, layouts().veinRhythm.enable)) return;
        if (!qualifies(player.getHeldItemMainhand(), event.getState())) return;
        long now = player.world.getTotalWorldTime();
        int[] stacks = VEIN_STACKS.computeIfAbsent(player.getUniqueID(), k -> new int[1]);
        long[] last = VEIN_LAST.computeIfAbsent(player.getUniqueID(), k -> new long[1]);
        stacks[0] = StarterPerkMath.stacksAfterBreak(stacks[0], last[0], now, cfg().veinRhythmWindowTicks,
                cfg().veinRhythmMaxStacks);
        last[0] = now;
        if (player instanceof EntityPlayerMP) {
            com.apocollis.aqtweaks.ArcanaQuestTweaks.NETWORK.sendTo(
                    new com.apocollis.aqtweaks.network.PacketVeinRhythm(stacks[0]), (EntityPlayerMP) player);
        }
    }

    /**
     * Both sides: the client decides when a block finishes, so it applies the same multiplier from the stacks the server
     * sends ({@code PacketVeinRhythm}); the server applies its own so its 70% progress check agrees.
     */
    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player == null || player instanceof FakePlayer) return;
        int active;
        if (player.world.isRemote) {
            active = VeinRhythmClient.active(player.world, cfg().veinRhythmWindowTicks);
        } else {
            int[] stacks = VEIN_STACKS.get(player.getUniqueID());
            long[] last = VEIN_LAST.get(player.getUniqueID());
            if (stacks == null || last == null) return;
            active = StarterPerkMath.activeStacks(stacks[0], last[0], player.world.getTotalWorldTime(),
                    cfg().veinRhythmWindowTicks);
        }
        if (active <= 0) return;
        if (!PerkAccess.on(player, VEIN_RHYTHM, layouts().veinRhythm.enable)) return;
        if (!qualifies(player.getHeldItemMainhand(), event.getState())) return;
        event.setNewSpeed(event.getNewSpeed() * StarterPerkMath.breakSpeedMultiplier(active, cfg().veinRhythmBonusPerStack));
    }

    /** Pickaxe-class tool on a block whose harvest tool is the pickaxe (stone and ores). */
    private static boolean qualifies(ItemStack held, IBlockState state) {
        if (held.isEmpty() || state == null) return false;
        if (!held.getItem().getToolClasses(held).contains("pickaxe")) return false;
        return "pickaxe".equals(state.getBlock().getHarvestTool(state));
    }

    @SubscribeEvent
    public void onLogout(PlayerLoggedOutEvent event) {
        UUID id = event.player.getUniqueID();
        VEIN_STACKS.remove(id);
        VEIN_LAST.remove(id);
    }
}
