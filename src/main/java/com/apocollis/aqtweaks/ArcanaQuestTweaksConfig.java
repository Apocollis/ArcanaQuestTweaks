package com.apocollis.aqtweaks;

import com.apocollis.aqtweaks.depths.HeightCache;
import com.apocollis.aqtweaks.rtg.VillageWellCache;
import com.apocollis.aqtweaks.stamina.StaminaFeathers;
import com.apocollis.aqtweaks.stamina.DssSkillCosts;
import com.apocollis.aqtweaks.reskillable.ReskillablePerkLayout;
import com.apocollis.aqtweaks.thaumcraft.ThaumcraftModule;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ArcanaQuestTweaksConfig {

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_stamina", category = "")
    public static class StaminaModuleConfig {
        @Config.Name("Jumping")
        @Config.Comment("Configure jumping stamina consumption")
        public static final Jumping jumping = new Jumping();

        @Config.Name("Sprinting")
        @Config.Comment("Configure sprinting stamina consumption")
        public static final Sprinting sprinting = new Sprinting();

        @Config.Name("Bow Drawing")
        @Config.Comment("Configure bow-drawing stamina consumption")
        public static final BowDrawing bowDrawing = new BowDrawing();

        @Config.Name("Climbing")
        @Config.Comment("Configure ladder, vine, and rope climbing stamina consumption")
        public static final Climbing climbing = new Climbing();

        @Config.Name("Weapons (Melee)")
        @Config.Comment("Configure melee weapon stamina consumption")
        public static final Weapons weapons = new Weapons();

        @Config.Name("Grapple Mod")
        @Config.Comment("Configure grappling hook stamina consumption")
        public static final Grapple grapple = new Grapple();

        @Config.Name("Open Glider")
        @Config.Comment("Configure hang glider stamina consumption")
        public static final Glider glider = new Glider();

        @Config.Name("Shield Blocking")
        @Config.Comment("Configure shield stamina consumption")
        public static final Shield shield = new Shield();

        @Config.Name("Mining")
        @Config.Comment("Configure mining/block breaking stamina consumption")
        public static final Mining mining = new Mining();

        @Config.Name("Workstations")
        @Config.Comment("Stamina cost for the Rustichromia hand crank and hitting the Embers Dawnstone Anvil with the Tinker Hammer. Billed like mining: by how long you keep at it.")
        public static final Workstations workstations = new Workstations();

        @Config.Name("Regen Pace")
        @Config.Comment("State-based stamina refill: Resting, Moving and Active intervals on top of Elenai's regeneration (plan 20261122-0610).")
        public static final RegenPace regenPace = new RegenPace();

        @Config.Name("Reskillable Integration")
        @Config.Comment("Configure Reskillable integration settings")
        public static final Reskillable reskillable = new Reskillable();

        @Config.Name("Simple Difficulty Integration")
        @Config.Comment("Configure Simple Difficulty integration settings")
        public static final SimpleDifficulty simpleDifficulty = new SimpleDifficulty();

        @Config.Name("Ledge Climbing")
        @Config.Comment("Configure ledge climbing stamina consumption")
        public static final LedgeClimb ledgeClimb = new LedgeClimb();

        @Config.Name("Throwing Weapons")
        @Config.Comment("Configure throwing weapon (javelins, throwing knives, etc.) stamina consumption")
        public static final ThrowingWeapons throwingWeapons = new ThrowingWeapons();

        @Config.Name("Dynamic Sword Skills")
        @Config.Comment("Stamina cost when Dynamic Sword Skills activate. All stock skills default to 0 for in-game tuning.")
        public static final DynamicSwordSkills dynamicSwordSkills = new DynamicSwordSkills();
    }

    public static class Jumping {
        @Config.Name("Enable Jump Stamina Cost")
        @Config.Comment("Does jumping consume stamina?")
        public boolean enableJumpCost = true;

        @Config.Name("Jump Feather Cost")
        @Config.Comment("Feather cost (in half-feathers) per jump")
        @Config.RangeInt(min = 1)
        public int jumpCost = 1;

        @Config.Name("Jump Threshold")
        @Config.Comment("Minimum feathers required to jump. If below this, jump will be blocked/reduced.")
        @Config.RangeInt(min = 0)
        public int jumpThreshold = 1;
    }

    /** State-based stamina refill pace (plan 20261122-0610). Intervals are ticks per half-feather. */
    public static class RegenPace {
        @Config.Name("Enable State Regen")
        @Config.Comment("Off restores Elenai's flat rate (Replenishment then also does nothing special).")
        public boolean enable = true;

        @Config.Name("Resting Interval")
        @Config.Comment("Ticks per half-feather while resting: standing still or sneaking for the settle time, no item use.")
        @Config.RangeInt(min = 1, max = 600)
        public int restingInterval = 10;

        @Config.Name("Moving Interval")
        @Config.Comment("Ticks per half-feather while moving or doing light actions (item use, eating, shield hold).")
        @Config.RangeInt(min = 1, max = 600)
        public int movingInterval = 20;

        @Config.Name("Active Interval")
        @Config.Comment("Ticks per half-feather during strenuous activity (sprint, climb, glide, swim, grapple, bow hold, mining, melee). Normally Elenai's own rate (30).")
        @Config.RangeInt(min = 1, max = 600)
        public int activeInterval = 30;

        @Config.Name("Active Linger Ticks")
        @Config.Comment("Active-to-Moving delay after the last strenuous action (15 = 0.75 s).")
        @Config.RangeInt(min = 0, max = 200)
        public int activeLingerTicks = 15;

        @Config.Name("Combo Base Grace Ticks")
        @Config.Comment("Melee keeps the player Active for this plus the weapon's attack period after a swing. 20 is the Dynamic Sword Skills level-0 grace; rank is deliberately not included.")
        @Config.RangeInt(min = 0, max = 200)
        public int comboBaseGraceTicks = 20;

        @Config.Name("Rest Settle Ticks")
        @Config.Comment("Ticks of stillness (or sneaking) after the Active cooldown before Resting starts.")
        @Config.RangeInt(min = 0, max = 200)
        public int restSettleTicks = 15;

        @Config.Name("Rest Speed Threshold")
        @Config.Comment("Horizontal speed squared (blocks per tick, squared) below which the player counts as still.")
        @Config.RangeDouble(min = 0.0D, max = 0.1D)
        public double restSpeedThreshold = 0.003D;

        @Config.Name("Item Use Linger Ticks")
        @Config.Comment("Right-click item use (and eating, drinking) blocks Resting for this long.")
        @Config.RangeInt(min = 0, max = 200)
        public int itemUseLingerTicks = 20;

        @Config.Name("Mining Counts As Active")
        public boolean miningActive = true;

        @Config.Name("Grapple Counts As Active")
        public boolean grappleActive = true;

        @Config.Name("Melee Swing Counts As Active")
        @Config.Comment("Only the player's own attack; taking damage never counts.")
        public boolean meleeActive = true;

        @Config.Name("Shield Hold Counts As")
        @Config.Comment("MOVING (default, never Resting), ACTIVE, or RESTING_ALLOWED (a held shield may still reach Resting).")
        public String shieldHold = "MOVING";

        @Config.Name("Replenishment Active Interval")
        @Config.Comment("Active-state interval at Replenishment amplifier 0. 0 disables the potion's pace effect. Elenai's own regen modifier from the potion is always cancelled.")
        @Config.RangeInt(min = 0, max = 600)
        public int replenishmentInterval = 15;

        @Config.Name("Replenishment Step Per Level")
        @Config.Comment("Ticks taken off the interval for each further amplifier.")
        @Config.RangeInt(min = 0, max = 100)
        public int replenishmentStep = 5;

        @Config.Name("Replenishment Minimum Interval")
        @Config.Comment("Floor for the interval. Keeps a high amplifier from reaching instant (0 ticks).")
        @Config.RangeInt(min = 1, max = 100)
        public int replenishmentMinimum = 5;

        @Config.Name("Enable Somnia Fatigue Regen Slowdown")
        @Config.Comment("While the player has Somnia's Sleepiness, Exhaustion or Fading effect, every pace refills slower by the multiplier below (worst tier wins). Needs Enable State Regen.")
        public boolean somniaSlowdown = true;

        @Config.Name("Somnia Sleepiness Interval Multiplier")
        @Config.Comment("Multiplies the refill interval (ticks per half-feather) under somnia:sleepy. 1.0 disables this tier.")
        @Config.RangeDouble(min = 1.0D, max = 50.0D)
        public double somniaSleepyMultiplier = 1.5D;

        @Config.Name("Somnia Exhaustion Interval Multiplier")
        @Config.Comment("Multiplies the refill interval under somnia:exhausted. 1.0 disables this tier.")
        @Config.RangeDouble(min = 1.0D, max = 50.0D)
        public double somniaExhaustedMultiplier = 3.0D;

        @Config.Name("Somnia Fading Interval Multiplier")
        @Config.Comment("Multiplies the refill interval under somnia:fading. 1.0 disables this tier.")
        @Config.RangeDouble(min = 1.0D, max = 50.0D)
        public double somniaFadingMultiplier = 8.0D;
    }

    public static class Sprinting {
        @Config.Name("Enable Sprint Stamina Cost")
        @Config.Comment("Does sprinting consume stamina?")
        public boolean enableSprintCost = true;

        @Config.Name("Sprint Feather Cost")
        @Config.Comment("Feather cost (in half-feathers) per sprint interval")
        @Config.RangeInt(min = 0)
        public int sprintCost = 1;

        @Config.Name("Sprint Tick Interval")
        @Config.Comment("Ticks between feather consumption while sprinting (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int sprintInterval = 20;

        @Config.Name("Sprint Threshold")
        @Config.Comment("Minimum usable half-feathers (after weight, via hasEnoughStamina) to start or keep sprinting")
        @Config.RangeInt(min = 0)
        public int sprintThreshold = 2;
    }

    public static class BowDrawing {
        @Config.Name("Enable Bow Stamina Cost")
        @Config.Comment("Does drawing and holding a bow consume stamina?")
        public boolean enableBowCost = true;

        @Config.Name("Bow Draw Cost")
        @Config.Comment("Stamina cost (in half-feathers) charged instantly upon drawing a bow")
        @Config.RangeInt(min = 0)
        public int bowDrawCost = 2;

        @Config.Name("Bow Hold Tick Interval")
        @Config.Comment("Ticks between feather consumption while a bow is drawn or held (20 ticks = 1 second). Billed once per interval from the start of the draw.")
        @Config.RangeInt(min = 1)
        public int bowHoldInterval = 20;

        @Config.Name("Bow Hold Cost")
        @Config.Comment("Stamina cost (in half-feathers) consumed per hold interval. Also the throwing-weapon hold cost.")
        @Config.RangeInt(min = 0)
        public int bowHoldCost = 1;
    }

    public static class ThrowingWeapons {
        @Config.Name("Enable Throwing Weapon Stamina Cost")
        @Config.Comment("Does holding and throwing throwing weapons consume stamina?")
        public boolean enableThrowingCost = true;

        @Config.Name("Throwing Hold Interval Multiplier")
        @Config.Comment("Multiplier on Bow Hold Interval for throwing weapons (2 = half the bow drain rate)")
        @Config.RangeInt(min = 1)
        public int throwingHoldIntervalMultiplier = 2;

        @Config.Name("Throwing Release Cost")
        @Config.Comment("Stamina cost (in half-feathers) charged when releasing a throw (same as light weapon attack)")
        @Config.RangeInt(min = 0)
        public int throwingReleaseCost = 1;
    }

    public static class DynamicSwordSkills {
        @Config.Name("Enable DSS Skill Stamina Cost")
        @Config.Comment("Should Dynamic Sword Skills spend Elenai feathers when a skill triggers?")
        public boolean enableSkillCost = true;

        @Config.Name("Replace Hunger Exhaustion")
        @Config.Comment("If true, DSS hunger exhaustion is skipped and feathers are the cost instead.")
        public boolean replaceHungerExhaustion = true;

        @Config.Name("Default Skill Cost")
        @Config.Comment("Half-feathers spent if a skill is missing from Skill Costs. 0 = free.")
        @Config.RangeInt(min = 0)
        public int defaultSkillCost = 0;

        @Config.Name("Skill Costs")
        @Config.Comment("Per-skill costs as registry_name=cost. 0 = free. Tune in this cfg without rebuilding.")
        public String[] skillCosts = new String[] {
                "dynamicswordskills:basic_technique=0",
                "dynamicswordskills:armor_break=0",
                "dynamicswordskills:dodge=0",
                "dynamicswordskills:leaping_blow=0",
                "dynamicswordskills:parry=0",
                "dynamicswordskills:dash=0",
                "dynamicswordskills:spin_attack=0",
                "dynamicswordskills:super_spin_attack=0",
                "dynamicswordskills:mortal_draw=0",
                "dynamicswordskills:sword_break=0",
                "dynamicswordskills:rising_cut=0",
                "dynamicswordskills:ending_blow=0",
                "dynamicswordskills:back_slice=0",
                "dynamicswordskills:sword_beam=0"
        };
    }

    public static class Climbing {
        @Config.Name("Enable Climbing Stamina Cost")
        @Config.Comment("Does ascending or clinging to ladders/vines consume stamina?")
        public boolean enableClimbCost = true;

        @Config.Name("Ladder Climb Tick Interval")
        @Config.Comment("Ticks between feather consumption while ascending ladders (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int ladderInterval = 20;

        @Config.Name("Ladder Climb Cost")
        @Config.Comment("Stamina cost (in half-feathers) per ascend interval on ladders")
        @Config.RangeInt(min = 0)
        public int ladderCost = 1;

        @Config.Name("Vine Climb Tick Interval")
        @Config.Comment("Ticks between feather consumption while ascending vines (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int vineInterval = 20;

        @Config.Name("Vine Climb Cost")
        @Config.Comment("Stamina cost (in half-feathers) per ascend interval on vines")
        @Config.RangeInt(min = 0)
        public int vineCost = 3;

        @Config.Name("Enable Rope Climb Cost")
        @Config.Comment("Does ascending or clinging to ropes consume stamina?")
        public boolean enableRopeCost = true;

        @Config.Name("Rope Climb Tick Interval")
        @Config.Comment("Ticks between feather consumption while ascending ropes (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int ropeInterval = 20;

        @Config.Name("Rope Climb Cost")
        @Config.Comment("Stamina cost (in half-feathers) per ascend interval on ropes")
        @Config.RangeInt(min = 0)
        public int ropeCost = 3;

        @Config.Name("Cling Interval Multiplier")
        @Config.Comment("Multiplier applied to the climb interval while holding/clinging without ascending (2 = half the ascend drain rate)")
        @Config.RangeInt(min = 1)
        public int clingIntervalMultiplier = 2;

        @Config.Name("Fall on Stamina Depleted")
        @Config.Comment("If true, the player will lose their grip and fall/slide when out of stamina.")
        public boolean fallOnDepleted = true;
    }

    public static class Weapons {
        @Config.Name("Enable Melee Attack Cost")
        @Config.Comment("Does attacking with melee weapons consume stamina?")
        public boolean enableAttackCost = true;

        @Config.Name("Light Weapons Cost")
        @Config.Comment("Feather cost (in half-feathers) for light weapons")
        @Config.RangeInt(min = 0)
        public int lightCost = 2;

        @Config.Name("Light Weapons Damage Multiplier")
        @Config.Comment("Damage multiplier applied if attacking without enough feathers")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double lightDamageMultiplier = 0.8;

        @Config.Name("Light Weapons Custom List")
        @Config.Comment("List of registry names of custom items to treat as light weapons (e.g. modid:item_id)")
        public String[] lightWeaponsCustom = new String[] {};

        @Config.Name("Medium Weapons Cost")
        @Config.Comment("Feather cost (in half-feathers) for medium weapons")
        @Config.RangeInt(min = 0)
        public int mediumCost = 3;

        @Config.Name("Medium Weapons Damage Multiplier")
        @Config.Comment("Damage multiplier applied if attacking without enough feathers")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double mediumDamageMultiplier = 0.5;

        @Config.Name("Medium Weapons Custom List")
        @Config.Comment("List of registry names of custom items to treat as medium weapons")
        public String[] mediumWeaponsCustom = new String[] {};

        @Config.Name("Heavy Weapons Cost")
        @Config.Comment("Feather cost (in half-feathers) for heavy weapons")
        @Config.RangeInt(min = 0)
        public int heavyCost = 4;

        @Config.Name("Heavy Weapons Damage Multiplier")
        @Config.Comment("Damage multiplier applied if attacking without enough feathers")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double heavyDamageMultiplier = 0.3;

        @Config.Name("Heavy Weapons Custom List")
        @Config.Comment("List of registry names of custom items to treat as heavy weapons")
        public String[] heavyWeaponsCustom = new String[] {};
    }

    public static class Grapple {
        @Config.Name("Enable Grapple Stamina Cost")
        @Config.Comment("Does active grappling consume stamina?")
        public boolean enableGrappleCost = true;

        @Config.Name("Grapple Climb Tick Interval")
        @Config.Comment("Ticks between feather consumption while reeling in / climbing the rope (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int grappleClimbInterval = 20;

        @Config.Name("Grapple Climb Cost")
        @Config.Comment("Stamina cost (in half-feathers) per climb interval")
        @Config.RangeInt(min = 0)
        public int grappleClimbCost = 3;

        @Config.Name("Grapple Swing Tick Interval")
        @Config.Comment("Ticks between feather consumption while swinging (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int grappleSwingInterval = 20;

        @Config.Name("Grapple Swing Cost")
        @Config.Comment("Stamina cost (in half-feathers) per swing interval")
        @Config.RangeInt(min = 0)
        public int grappleSwingCost = 2;

        @Config.Name("Grapple Hold Tick Interval")
        @Config.Comment("Ticks between feather consumption while hanging still (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int grappleHoldInterval = 20;

        @Config.Name("Grapple Hold Cost")
        @Config.Comment("Stamina cost (in half-feathers) per hold interval. Lower than climb/swing; 1 is the minimum non-zero cost.")
        @Config.RangeInt(min = 0)
        public int grappleHoldCost = 1;

        @Config.Name("Grapple Swing Speed Threshold")
        @Config.Comment("3D speed at or above which hanging becomes swinging. High enough to ignore small hook bob; pendulum arcs still keep swing cost through the apex.")
        @Config.RangeDouble(min = 0.0)
        public double grappleSwingSpeedThreshold = 0.35;

        @Config.Name("Motor Uses Hang Cost")
        @Config.Comment("If true, an active motor pull drains hang stamina instead of climb/swing")
        public boolean motorUsesHangCost = true;

        @Config.Name("Motor Requires Ember")
        @Config.Comment("If true, motor pull also consumes portable Ember (jar / cartridge / bulb). Ignored if Embers is not loaded.")
        public boolean motorRequiresEmber = true;

        @Config.Name("Motor Ember Tick Interval")
        @Config.Comment("Ticks between Ember consumption while the motor is pulling (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int motorEmberInterval = 20;

        @Config.Name("Motor Ember Cost")
        @Config.Comment("Ember consumed per motor interval (40 = one standard Ember pulse)")
        @Config.RangeDouble(min = 0.0)
        public double motorEmberCost = 40.0;
    }

    public static class Glider {
        @Config.Name("Enable Glider Stamina Cost")
        @Config.Comment("Does gliding with a hang glider consume stamina?")
        public boolean enableGliderCost = true;

        @Config.Name("Glider Glide Tick Interval")
        @Config.Comment("Ticks between feather consumption while gliding (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int gliderInterval = 20;

        @Config.Name("Glider Glide Cost")
        @Config.Comment("Stamina cost (in half-feathers) consumed per glide interval")
        @Config.RangeInt(min = 0)
        public int gliderCost = 2;
    }

    public static class Shield {
        @Config.Name("Enable Shield Stamina Cost")
        @Config.Comment("Does raising and holding a shield consume stamina?")
        public boolean enableShieldCost = true;

        @Config.Name("Shield Hold Tick Interval")
        @Config.Comment("Ticks between feather consumption while holding a shield raised (20 ticks = 1 second)")
        @Config.RangeInt(min = 1)
        public int shieldHoldInterval = 20;

        @Config.Name("Shield Hold Cost")
        @Config.Comment("Stamina cost (in half-feathers) consumed per hold interval")
        @Config.RangeInt(min = 0)
        public int shieldHoldCost = 1;
    }

    public static class Mining {
        @Config.Name("Enable Mining Stamina Cost")
        @Config.Comment("Does breaking blocks consume stamina? Real blocks are billed by how long you keep digging; plants break for a flat cost.")
        public boolean enableMiningCost = true;

        @Config.Name("Mine Hold Interval Ticks")
        @Config.Comment("Digging a block (hardness above 0) bills Mine Hold Cost at the start of each interval of this many ticks, the first at the moment you start hitting. The timer runs across consecutive blocks, so faster tools cost less in total.")
        @Config.RangeInt(min = 1, max = 400)
        public int holdIntervalTicks = 15;

        @Config.Name("Mine Hold Cost")
        @Config.Comment("Stamina (in half-feathers) billed at the start of each hold interval.")
        @Config.RangeInt(min = 0, max = 20)
        public int holdCost = 1;

        @Config.Name("Mine Session Gap Ticks")
        @Config.Comment("A new session (with its start payment) begins when more than this many ticks passed since the last dig activity. Longer than the 5 tick delay between two blocks.")
        @Config.RangeInt(min = 1, max = 100)
        public int sessionGapTicks = 10;

        @Config.Name("Plant Break Cost")
        @Config.Comment("Flat stamina (in half-feathers) for breaking a block of hardness 0 (grass, flowers, crops, saplings, torches). The Forager perk makes plants free.")
        @Config.RangeInt(min = 0, max = 20)
        public int plantBreakCost = 1;

        @Config.Name("Forager Free Blocks")
        @Config.Comment("Extra registry names (wildcards allowed, for example 'rustic:*') that the Forager perk treats as plants, for modded plants the built-in test misses.")
        public String[] foragerFreeBlocks = new String[0];

        @Config.Name("Mining Fatigue Feather Threshold")
        @Config.Comment("Usable stamina (in half-feathers, after the armor weight floor and counting Feathers-potion absorption) at or below which Mining Fatigue III is applied. 3 = a feather and a half.")
        @Config.RangeInt(min = 0)
        public int miningFatigueThreshold = 3;
    }

    public static class Workstations {
        @Config.Name("Enable Hand Crank Cost")
        @Config.Comment("Turning a Rustichromia hand crank (rustichromia:crank) by right-click or hold costs stamina. At empty stamina the crank does not turn.")
        public boolean enableCrankCost = true;

        @Config.Name("Hand Crank Cost")
        @Config.Comment("Stamina (in half-feathers) billed at the start of each interval.")
        @Config.RangeInt(min = 0, max = 20)
        public int crankCost = 1;

        @Config.Name("Hand Crank Interval Ticks")
        @Config.Comment("Ticks between two payments while you keep cranking; the first is paid when you start.")
        @Config.RangeInt(min = 1, max = 400)
        public int crankIntervalTicks = 10;

        @Config.Name("Enable Dawnstone Anvil Cost")
        @Config.Comment("Hitting an Embers Dawnstone Anvil (embers:dawnstone_anvil) with the Tinker Hammer costs stamina. At empty stamina the hammer does not hit. Moving items in and out costs nothing.")
        public boolean enableAnvilCost = true;

        @Config.Name("Dawnstone Anvil Hit Cost")
        @Config.Comment("Stamina (in half-feathers) billed at the start of each interval.")
        @Config.RangeInt(min = 0, max = 20)
        public int anvilCost = 1;

        @Config.Name("Dawnstone Anvil Interval Ticks")
        @Config.Comment("Ticks between two payments while you keep hammering; the first is paid when you start.")
        @Config.RangeInt(min = 1, max = 400)
        public int anvilIntervalTicks = 10;

        @Config.Name("Workstation Session Gap Ticks")
        @Config.Comment("A new session (with its start payment) begins when more than this many ticks passed since the last click. Holding right-click repeats about every 4 ticks.")
        @Config.RangeInt(min = 1, max = 100)
        public int sessionGapTicks = 10;

        @Config.Name("Workstations Count As Active")
        @Config.Comment("Cranking and hammering put the player in the Active regen pace (needs Enable State Regen).")
        public boolean workstationsActive = true;
    }

    public static class Reskillable {
        @Config.Name("Enable Reskillable Perks")
        @Config.Comment("Should we enable integration with custom Reskillable perks?")
        public boolean enableReskillable = true;

        @Config.Name("Armor Mastery Perk ID")
        @Config.Comment("Registry ID of the Armor Mastery perk (defaults to aqtweaks:armor_mastery)")
        public String armorMasteryPerkId = "aqtweaks:armor_mastery";

        @Config.Name("Armor Mastery Reduction")
        @Config.Comment("Stamina weight cost reduction (in half-feathers) per piece of armor worn")
        @Config.RangeDouble(min = 0.0, max = 10.0)
        public double armorMasteryReductionPerPiece = 1.0;

        @Config.Name("Mining Efficiency Perk ID")
        @Config.Comment("Registry ID of the Mining Efficiency perk (defaults to aqtweaks:mining_efficiency)")
        public String miningEfficiencyPerkId = "aqtweaks:mining_efficiency";

        @Config.Name("Mining Efficiency Interval Ticks")
        @Config.Comment("With Mining Efficiency, non-forage blocks bill every this many ticks instead of Mine Hold Interval Ticks (20 = 25% less drain than the 15-tick base).")
        @Config.RangeInt(min = 1, max = 400)
        public int miningEfficiencyIntervalTicks = 20;

        @Config.Name("Gathering Efficiency Perk ID")
        public String gatheringEfficiencyPerkId = "aqtweaks:gathering_efficiency";

        @Config.Name("Gathering Efficiency Interval Ticks")
        @Config.Comment("With Gathering Efficiency, forage blocks (logs, leaves, gravel, mushrooms, trees) bill every this many ticks instead of Mine Hold Interval Ticks (20 = 25% less drain than the 15-tick base). Plants keep their flat cost; only Forager changes that.")
        @Config.RangeInt(min = 1, max = 400)
        public int gatheringEfficiencyIntervalTicks = 20;

        @Config.Name("Melee Efficiency Perk ID")
        public String meleeEfficiencyPerkId = "aqtweaks:melee_efficiency";

        @Config.Name("Weapon Tempo Perk ID")
        public String weaponTempoPerkId = "aqtweaks:weapon_tempo";

        @Config.Name("Weapon Tempo Free Hit Interval")
        @Config.Comment("While locked on in a DSS combo, every Nth combo hit (3, 6, 9, 12 at 3) costs no stamina.")
        @Config.RangeInt(min = 2, max = 10)
        public int weaponTempoInterval = 3;

        @Config.Name("Weapon Tempo Bonus Chance Per Level")
        @Config.Comment("Every other combo hit from the 3rd on has this chance times the Basic Technique level (1 to 10) to be free too (0.05 = 50% at level 10). 0 turns the rolls off.")
        @Config.RangeDouble(min = 0.0D, max = 0.1D)
        public double weaponTempoChancePerLevel = 0.05D;

        @Config.Name("Melee Efficiency Reduction")
        @Config.Comment("Subtracted from light/medium/heavy melee costs (half-feathers). Floor 0.")
        @Config.RangeInt(min = 0, max = 20)
        public int meleeEfficiencyReduction = 1;

        @Config.Name("Ranged Efficiency Perk ID")
        public String rangedEfficiencyPerkId = "aqtweaks:ranged_efficiency";

        @Config.Name("Ranged Draw Reduction")
        @Config.Comment("Subtracted from bow draw cost (half-feathers). Floor 0.")
        @Config.RangeInt(min = 0, max = 20)
        public int rangedDrawReduction = 1;

        @Config.Name("Ranged Hold Interval Multiplier")
        @Config.Comment("Multiplies bow hold interval (and throw hold, which uses bow interval). 1.5 → 20 becomes 30.")
        @Config.RangeDouble(min = 1.0, max = 8.0)
        public double rangedHoldIntervalMultiplier = 1.5;

        @Config.Name("Shield Efficiency Perk ID")
        public String shieldEfficiencyPerkId = "aqtweaks:shield_efficiency";

        @Config.Name("Shield Hold Interval Multiplier")
        @Config.Comment("Multiplies shield hold interval. 2.0 → 20 becomes 40.")
        @Config.RangeDouble(min = 1.0, max = 8.0)
        public double shieldHoldIntervalMultiplier = 2.0;

        @Config.Name("Adrenaline Perk ID")
        public String adrenalinePerkId = "aqtweaks:adrenaline";

        @Config.Name("Adrenaline Threshold")
        @Config.Comment("Proc when regular feathers (half-feathers) are below this.")
        @Config.RangeInt(min = 0, max = 40)
        public int adrenalineThreshold = 3;

        @Config.Name("Adrenaline Restore")
        @Config.Comment("Set regular feathers to this (half-feathers), capped at max.")
        @Config.RangeInt(min = 0, max = 40)
        public int adrenalineRestore = 20;

        @Config.Name("Adrenaline Cooldown Ticks")
        @Config.Comment("Ticks after a proc before it can fire again. 400 = 20 seconds.")
        @Config.RangeInt(min = 0, max = 12000)
        public int adrenalineCooldownTicks = 400;

        @Config.Name("Expert Climber Perk ID")
        public String expertClimberPerkId = "aqtweaks:expert_climber";

        @Config.Name("Expert Climber Reduction")
        @Config.Comment("Subtracted from ladder/vine/rope/cling, ledge, and grapple climb/swing/hang (half-feathers).")
        @Config.RangeInt(min = 0, max = 20)
        public int expertClimberReduction = 1;

        @Config.Name("Marathon Runner Perk ID")
        @Config.Comment("Sprinting and jumping refill as Moving (not Active); plain walking refills at the Resting rate. See the regen pace category.")
        public String marathonRunnerPerkId = "aqtweaks:marathon_runner";

        @Config.Name("Cardio Master Perk ID")
        @Config.Comment("Active counts as Moving for stamina refill (the Active interval becomes the Moving interval).")
        public String cardioMasterPerkId = "aqtweaks:cardio_master";

        @Config.Name("Evasion Perk ID")
        public String evasionPerkId = "aqtweaks:evasion";

        @Config.Name("Evasion Cooldown Ticks")
        @Config.Comment("Ticks after a successful evade. 600 = 30 seconds. Feather cost is Elenai dodge cost.")
        @Config.RangeInt(min = 0, max = 12000)
        public int evasionCooldownTicks = 600;

        @Config.Name("Power Attack Perk ID")
        public String powerAttackPerkId = "aqtweaks:power_attack";

        @Config.Name("Power Attack Extra Spend")
        @Config.Comment("Extra half-feathers on a full-bar medium/heavy hit. Not reduced by Melee Efficiency.")
        @Config.RangeInt(min = 0, max = 40)
        public int powerAttackExtraSpend = 2;

        @Config.Name("Power Attack Medium Multiplier")
        @Config.RangeDouble(min = 1.0, max = 8.0)
        public double powerAttackMediumMultiplier = 1.5;

        @Config.Name("Power Attack Heavy Multiplier")
        @Config.RangeDouble(min = 1.0, max = 8.0)
        public double powerAttackHeavyMultiplier = 2.0;
    }

    public static class SimpleDifficulty {
        @Config.Name("Enable Thirst Cost")
        @Config.Comment("Should restoring feathers consume Simple Difficulty hydration?")
        public boolean enableThirstCost = true;

        @Config.Name("Thirst Exhaustion Per Feather")
        @Config.Comment("Thirst exhaustion added per half-feather regenerated (4.0 exhaustion consumes 1 point of thirst saturation/level)")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double thirstExhaustionPerFeather = 0.25;

        @Config.Name("Enable Temperature Effects")
        @Config.Comment("Hypothermia and hyperthermia replace Simple Difficulty's periodic thermia damage with a temporary max-stamina cap, slowness, and thirst.")
        public boolean enableTemperatureEffects = true;

        @Config.Name("Disable Thermia Damage")
        @Config.Comment("Cancel Simple Difficulty hypothermia and hyperthermia attack ticks while temperature effects are on. The zero-max kill still uses those damage sources.")
        public boolean disableThermiaDamage = true;

        @Config.Name("Hypothermia Slowness")
        public boolean hypothermiaSlowness = true;

        @Config.Name("Hypothermia Max Slowness Amplifier")
        @Config.Comment("0 is Slowness I. 2 is Slowness III.")
        @Config.RangeInt(min = 0, max = 4)
        public int hypothermiaMaxSlownessAmplifier = 2;

        @Config.Name("Hypothermia Slowness Ramp Ticks")
        @Config.Comment("Exposure ticks per slowness amplifier step.")
        @Config.RangeInt(min = 1)
        public int hypothermiaSlownessRampTicks = 200;

        @Config.Name("Hypothermia Max Stamina Ramp Ticks")
        @Config.Comment("Exposure ticks per half-feather of max stamina lost. 100 is about 5 seconds.")
        @Config.RangeInt(min = 1)
        public int hypothermiaMaxStaminaReductionRampTicks = 100;

        @Config.Name("Hypothermia Lethal At Zero Max Stamina")
        public boolean hypothermiaLethalZeroMaxStamina = true;

        @Config.Name("Hyperthermia Thirst Exhaustion Per Second")
        @Config.Comment("Passive thirst exhaustion each second while hyperthermic. 4.0 exhaustion consumes 1 thirst point, so 0.4 is 1 point per 10 seconds.")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double hyperthermiaThirstExhaustionPerSecond = 0.4;

        @Config.Name("Hyperthermia Max Stamina Ramp Ticks")
        @Config.Comment("Exposure ticks per half-feather of max stamina lost while hyperthermic.")
        @Config.RangeInt(min = 1)
        public int hyperthermiaMaxStaminaReductionRampTicks = 100;

        @Config.Name("Hyperthermia Lethal At Zero Max Stamina")
        public boolean hyperthermiaLethalZeroMaxStamina = true;

        @Config.Name("Indoor Insulation Enabled")
        @Config.Comment("Pull biome, time, altitude, snow, and Serene Seasons temperature toward neutral when the sampled position is sheltered. Simple Difficulty only insulates below Y=64; this covers surface houses.")
        public boolean indoorInsulationEnabled = true;

        @Config.Name("Indoor Insulation Factor")
        @Config.Comment("How far toward neutral a sheltered position is pulled. 0.5 removes half of the biome/time/altitude/snow/season offset. Heaters, chillers, armor, and wetness keep their full effect.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double indoorInsulationFactor = 0.5;

        @Config.Name("Indoor Insulation Enclosure Strictness")
        @Config.Comment("0 = roof only. 1 = at least 3 of 4 cardinal directions walled. 2 = all 4. An air gap is the opening; an open door still counts as a wall.")
        @Config.RangeInt(min = 0, max = 2)
        public int indoorInsulationEnclosureStrictness = 1;

        @Config.Name("Indoor Insulation Max Distance")
        @Config.Comment("Horizontal ray length in blocks when looking for walls. A hall wider than this does not count as enclosed.")
        @Config.RangeInt(min = 2, max = 16)
        public int indoorInsulationMaxDistance = 5;

        @Config.Name("Indoor Insulation Ceiling Max Height")
        @Config.Comment("How far up to look for a glass or opaque ceiling. Only scanned when the position can still see sky, which is the glass case; opaque roofs short-circuit on the light heightmap.")
        @Config.RangeInt(min = 2, max = 32)
        public int indoorInsulationCeilingMaxHeight = 16;

        @Config.Name("Greenhouse Glass Target Temperature")
        @Config.Comment({
                "Target temperature when sheltered under Serene Seasons greenhouse glass instead of neutral 12.",
                "More heating in cold, less cooling in hot. 14 is the top of Simple Difficulty's NORMAL band; HOT starts at 15, so values above 14 are deliberately dangerous.",
                "The actual indoor delta is this offset times Indoor Insulation Factor, so 14.0 at factor 0.5 is +1, not +2."
        })
        @Config.RangeDouble(min = 10.0, max = 18.0)
        public double greenhouseGlassTargetTemperature = 14.0;

        @Config.Name("Greenhouse Glass Max Height")
        @Config.Comment("How far up to look for greenhouse glass, ignoring blocks in between. Keep this equal to Serene Seasons' greenhouse_glass_max_height in config/sereneseasons/cropfertility.cfg so warmth and crop fertility agree.")
        @Config.RangeInt(min = 1, max = 16)
        public int greenhouseGlassMaxHeight = 7;

        @Config.Name("Wet Scaling Enabled")
        @Config.Comment("Scale Simple Difficulty's flat Wet drop (water and rain only) by the dry temperature: gentle near neutral, harsher in the cold, the full flat value when hot. Fluid overrides in fluidTemperatures.json are never scaled.")
        public boolean wetScalingEnabled = true;

        @Config.Name("Wet Scaling Neutral Min")
        @Config.Comment("Lowest dry temperature of the neutral band, where the wet drop is the neutral value.")
        @Config.RangeDouble(min = 0.0, max = 25.0)
        public double wetScalingNeutralMin = 11.0;

        @Config.Name("Wet Scaling Neutral Max")
        @Config.Comment("Highest dry temperature of the neutral band, where the wet drop is the neutral value.")
        @Config.RangeDouble(min = 0.0, max = 25.0)
        public double wetScalingNeutralMax = 14.0;

        @Config.Name("Wet Scaling Neutral Value")
        @Config.Comment("Temperature change from getting wet inside the neutral band (negative cools).")
        @Config.RangeDouble(min = -25.0, max = 25.0)
        public double wetScalingNeutralValue = -2.0;

        @Config.Name("Wet Scaling Cold Threshold")
        @Config.Comment("Dry temperature at or below which the wet drop is the cold value.")
        @Config.RangeDouble(min = 0.0, max = 25.0)
        public double wetScalingColdThreshold = 2.0;

        @Config.Name("Wet Scaling Cold Value")
        @Config.Comment("Wet drop at or below the cold threshold.")
        @Config.RangeDouble(min = -25.0, max = 25.0)
        public double wetScalingColdValue = -8.0;

        @Config.Name("Wet Scaling Cold Curve Power")
        @Config.Comment("Ramp shape between the neutral band and the cold threshold: 1 is linear, 2 is quadratic (mild near neutral, steeper in the cold).")
        @Config.RangeDouble(min = 0.1, max = 6.0)
        public double wetScalingColdCurvePower = 2.0;

        @Config.Name("Wet Scaling Hot Threshold")
        @Config.Comment("Dry temperature at or above which the wet drop is the hot value (dry 20 then reads 14 when wet at the default).")
        @Config.RangeDouble(min = 0.0, max = 40.0)
        public double wetScalingHotThreshold = 18.0;

        @Config.Name("Wet Scaling Hot Value")
        @Config.Comment("Wet drop at or above the hot threshold. -6 matches Simple Difficulty's flat WetValue.")
        @Config.RangeDouble(min = -25.0, max = 25.0)
        public double wetScalingHotValue = -6.0;

        @Config.Name("Wet Scaling Hot Curve Power")
        @Config.Comment("Ramp shape between the neutral band and the hot threshold: 1 is linear.")
        @Config.RangeDouble(min = 0.1, max = 6.0)
        public double wetScalingHotCurvePower = 1.0;
    }

    public static class LedgeClimb {
        @Config.Name("Enable Ledge Climbing")
        @Config.Comment("Should players be able to grab and climb up ledges?")
        public boolean enableLedgeClimb = true;

        @Config.Name("Ledge Climb Cost")
        @Config.Comment("Half-feathers spent when the grab starts (short mantle). Expert Climber applies.")
        @Config.RangeInt(min = 0)
        public int ledgeClimbCost = 2;

        @Config.Name("Ledge Climb Extra Cost")
        @Config.Comment("Half-feathers added each extra interval after the short-mantle window")
        @Config.RangeInt(min = 0)
        public int ledgeClimbExtraCost = 1;

        @Config.Name("Ledge Climb Extra After Ticks")
        @Config.Comment("Mantle ticks before the first extra spend. Short catch is about 7 ticks at current speed.")
        @Config.RangeInt(min = 1)
        public int ledgeClimbExtraAfterTicks = 7;

        @Config.Name("Ledge Climb Extra Interval")
        @Config.Comment("Ticks between extra spends after the first extra window. 8 × 3 extras → max climb ≈ 5 with grab 2.")
        @Config.RangeInt(min = 1)
        public int ledgeClimbExtraInterval = 8;

        @Config.Name("Ledge Climb Max Extra Spends")
        @Config.Comment("Cap on extra spends after the grab (3 → total 5 when grab is 2 and extra is 1).")
        @Config.RangeInt(min = 0, max = 20)
        public int ledgeClimbMaxExtraSpends = 3;

        @Config.Name("Ledge Climb Land Pause Ticks")
        @Config.Comment("After a successful mantle, suppress jump and WASD so held W+space does not hop or run off. 0 disables.")
        @Config.RangeInt(min = 0, max = 40)
        public int ledgeClimbLandPauseTicks = 8;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_titles")
    public static class StructureTitlesConfig {
        @Config.Name("Structure Titles Enabled")
        @Config.Comment("The server tells each client which structure the player is in (a player home, a Roguelike dungeon, a village, a mineshaft and so on) so Traveler's Titles can show it. Inert without Traveler's Titles on the client.")
        public static boolean enabled = true;

        @Config.Name("Structure Titles Interval Ticks")
        @Config.Comment("How often each player's structure is checked, in ticks. 20 is one second. Checks are staggered per player.")
        @Config.RangeInt(min = 5, max = 200)
        public static int intervalTicks = 20;

        @Config.Name("Structure Titles Repeat Cooldown Ticks")
        @Config.Comment("Entering the same structure again within this many ticks of its last title does not show a second title. 200 is 10 seconds.")
        @Config.RangeInt(min = 0, max = 12000)
        public static int repeatCooldownTicks = 200;

        @Config.Name("Structure Titles Extra Names")
        @Config.Comment({
            "Extra structure names asked through vanilla's structure test (the names /locate takes), one per entry.",
            "Built in: RoguelikeDungeon, Village, Mineshaft, Mansion, Stronghold, Monument, Fortress, EndCity, Igloo, Desert_Pyramid, Jungle_Pyramid, Swamp_Hut, Temple. A player home (Home) is always checked first.",
            "Add a lang entry aqtweaks.structure.<name in lower case> for a readable title; without one the name is prettified."
        })
        public static String[] extraNames = new String[0];
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_client", category = "")
    public static class ClientModuleConfig {
        @Config.Name("HUD")
        @Config.Comment("Client overlay placement. Does not change Elenai feather or thirst icons.")
        public static final Hud hud = new Hud();

        @Config.Name("Tooltips")
        @Config.Comment("Client item tooltip lines.")
        public static final Tooltips tooltips = new Tooltips();

        @Config.Name("Relight")
        @Config.Comment("Client-side repair of light emitters that arrive dark in chunk data.")
        public static final ClientRelight relight = new ClientRelight();

        @Config.Name("World Creation")
        @Config.Comment("World creation GUI options.")
        public static final WorldCreation worldCreation = new WorldCreation();

        @Config.Name("Atum Fog")
        @Config.Comment("Client-side fog adjustments in the Atum dimension.")
        public static final AtumFog atumFog = new AtumFog();

        @Config.Name("Comfort")
        @Config.Comment("Rested panel and messages. Tooltips stay available when messages are off.")
        public static final Comfort comfort = new Comfort();

        @Config.Name("Runic HUD")
        @Config.Comment("Thaumcraft runic shield rune overlay diagnostics.")
        public static final RunicHud runicHud = new RunicHud();

        @Config.Name("Chunk Trace")
        @Config.Comment("Diagnostic for doubled tile entities (doubled spawner particles). /aqtiles always works.")
        public static final ChunkTrace chunkTrace = new ChunkTrace();

        public static class ChunkTrace {
            @Config.Name("Chunk Resend Trace")
            @Config.Comment("Logs [aqtweaks chunk trace] with a stack trace whenever the client loads a chunk over one it already holds. Diagnostic only.")
            public boolean enabled = false;

            @Config.Name("Fix Orphaned Client Tile Entities")
            @Config.Comment("When the client replaces a chunk it already holds (a repeated full chunk packet), drops the old chunk's tile entities from the world lists. Stops doubled spawner particles and duplicate tile ticking. Needs a restart.")
            @Config.RequiresMcRestart
            public boolean fixOrphanTiles = true;
        }

        public static class RunicHud {
            @Config.Name("Runic HUD Debug")
            @Config.Comment("Logs the client runic cap, per-slot charge and overlay state once every 5 seconds ([aqtweaks runic HUD]). Diagnostic only.")
            public boolean debug = false;
        }

        @Config.Name("Structure Titles")
        @Config.Comment("Traveler's Titles structure titles (needs Traveler's Titles). Server side options are in aqtweaks_titles.")
        public static final StructureTitlesClient structureTitles = new StructureTitlesClient();

        public static class StructureTitlesClient {
            @Config.Name("Structure Title Y Offset")
            @Config.Comment("Added to Traveler's Titles' biome title Y offset. 0 puts a structure title exactly where the biome title it replaces would be.")
            @Config.RangeDouble(min = -500.0D, max = 500.0D)
            public double yOffset = 0.0D;

            @Config.Name("Show Owner Name On Homes")
            @Config.Comment("A player home shows as \"<owner>'s Home\". Off shows plain \"Home\".")
            public boolean showOwnerNameOnHomes = true;
        }

        @Config.Name("Hotbar Side")
        @Config.Comment("Right of the hotbar, nearest first: the offhand slot, the Spartan Weaponry quiver, then Smart HUD's item slots. Each takes room only while it is on screen.")
        public static final HotbarSide hotbarSide = new HotbarSide();

        public static class HotbarSide {
            @Config.Name("Offhand Slot Side")
            @Config.Comment("right puts the offhand slot, the quiver and Smart HUD's slots in order on the right of the hotbar (any main hand), keeping the left free for the Rested panel. left restores vanilla and leaves the quiver and Smart HUD where their own configs put them.")
            public String offhandSide = "right";

            @Config.Name("Offhand Reserve")
            @Config.Comment("GUI pixels the offhand slot takes beside the hotbar while the offhand holds an item.")
            @Config.RangeInt(min = 0, max = 100)
            public int offhandReserve = 29;

            @Config.Name("Quiver Reserve")
            @Config.Comment("GUI pixels the quiver slot takes (frame plus gap) while the quiver HUD is showing.")
            @Config.RangeInt(min = 0, max = 100)
            public int quiverReserve = 24;

            @Config.Name("Quiver Bottom Offset")
            @Config.Comment("GUI pixels from the bottom of the screen up to the top of the quiver frame. 22 puts it level with the hotbar slots.")
            @Config.RangeInt(min = 0, max = 100)
            public int quiverBottomOffset = 22;

            @Config.Name("Smart HUD Wrap")
            @Config.Comment("When the offhand slot and quiver leave too little room for all of Smart HUD's slots, draw the rest as a second row above, right-aligned. false keeps one row that runs off the screen edge. Only with Offhand Slot Side = right.")
            public boolean smartHudWrap = true;

            @Config.Name("Smart HUD Max Slots")
            @Config.Comment("Most Smart HUD slots shown while Smart HUD Wrap is on, replacing Smart HUD's own slot limit (5). Slots past the first row go on the second row, so keep this at most twice what fits in a row.")
            @Config.RangeInt(min = 1, max = 16)
            public int smartHudMaxSlots = 8;
        }

        public static String getDefaultWorldType() {
            return worldCreation.defaultWorldType;
        }
    }

    public static class Comfort {
        @Config.Name("Comfort Messages")
        @Config.Comment("Panel, action-bar lines, toast and placement particles. Rested and item tooltips stay either way.")
        public boolean comfortMessages = true;

        @Config.Name("Panel Anchor")
        @Config.Comment("bottom-left (fits beside health/hotbar), top-center (beneath Hwyla), top-left, top-right, center-right, or bottom-right.")
        public String panelAnchor = "bottom-left";

        @Config.Name("Panel Offset X")
        public int panelOffsetX = 0;

        @Config.Name("Panel Offset Y")
        public int panelOffsetY = 0;

        @Config.Name("Toggle Offset X")
        public int toggleOffsetX = 0;

        @Config.Name("Toggle Offset Y")
        public int toggleOffsetY = 0;
    }

    public static class WorldCreation {
        @Config.Name("Default World Type")
        @Config.Comment("WorldType.getName() to select on Create New World, e.g. RTG. This is the registry name, not the button label (RTG - Realistic will not match). Empty, or a name that is not registered, leaves the vanilla Default type.")
        public String defaultWorldType = "RTG";
    }

    public static class ClientRelight {
        @Config.Name("Enable Client Relight Sweep")
        @Config.Comment("When a chunk arrives on the client, scan it for torches, lanterns and other emitters whose stored light is too low and re-run the light check for them, so they light without placing a torch nearby. Spread over client ticks. Restart after change.")
        public boolean enable = true;

        @Config.Name("Client Relight Debug")
        @Config.Comment("Log one [AQ-CLIENT-RELIGHT] line per minute with sections scanned, stale emitters found and checks run. Off by default.")
        public boolean debug = false;
    }

    public static class Hud {
        @Config.Name("Move Toughness Bar To Armor Side")
        @Config.Comment("If Toughness Bar is loaded, draw it above armor (left), left to right. Feathers and thirst stay above hunger (right).")
        public boolean moveToughnessBarToArmorSide = true;
    }

    public static class Tooltips {
        @Config.Name("Metallurgy Tooltip Compat")
        @Config.Comment("Add Metallurgy-style harvest / durability / efficiency lines to non-Metallurgy pickaxes, axes, shovels, and tools.")
        public boolean metallurgyTooltipCompat = true;

        @Config.Name("Enable Ingot Tier Tooltip")
        @Config.Comment("Add Metallurgy's 'Tier: N' line to non-Metallurgy ingots that have an entry in Ingot Tiers.")
        public boolean enableIngotTier = true;

        @Config.Name("Ingot Tiers")
        @Config.Comment({"Tier shown on ingots, one 'name=tier' per line. name is an ore dictionary name (ingotIron) or a registry id (twilightforest:fiery_ingot).",
                "Ore names match any item with that ore dictionary entry (Metallurgy's own Tier line is replaced). Tier is 0 to 7 (0 entry, 1 basic overworld, 2 advanced overworld, 3 late overworld / early dimensions, 4 advanced dimensions, 5 late dimensions / End, 6 near endgame, 7 paragon). Ingots not listed show no line.",
                "A tool of tier N harvests blocks needing level N, and ore sits one tier above the metal it gives. Weapons and armor take the tier of their repair ingot."})
        public String[] ingotTiers = new String[] {
                "ingotGold=0",
                "ingotCopper=1", "ingotTin=1", "ingotZinc=1", "ingotPrometheum=1", "ingotBrass=1",
                "ingotIron=2", "ingotBronze=2", "ingotDeepIron=2", "ingotAluminum=2", "ingotAluminium=2", "ingotNickel=2", "ingotLead=2",
                "ingotElectrum=2", "ingotInfuscolium=2", "ingotManganese=2",
                "twilightforest:ironwood_ingot=2",
                "ingotSilver=3", "ingotSteel=3", "ingotBlackSteel=3", "ingotDamascusSteel=3", "ingotShadowIron=3", "ingotThaumium=3", "ingotManasteel=3",
                "ingotElvenElementium=3", "ingotDawnstone=3", "minecraft:diamond=3",
                "theaurorian:moonstoneingot=3", "theaurorian:aurorianiteingot=3", "theaurorian:crystallineingot=3", "theaurorian:umbraingot=3", "theaurorian:ceruleaningot=3", "theaurorian:auroriansteel=4",
                "ingotColdIron=4", "ingotCeruclase=4", "ingotIgnatius=4", "ingotKalendrite=4", "ingotVulcanite=4", "ingotSanguinite=4", "ingotVyroxeres=4",
                "ingotOrichalcum=4", "ingotAstralSilver=4", "ingotAstralStarmetal=4", "ingotCarmot=4",
                "twilightforest:knightmetal_ingot=4", "twilightforest:steeleaf_ingot=4", "twilightforest:fiery_ingot=4",
                "thebetweenlands:octine_ingot=4", "aether_legacy:gravitite_gemstone=4", "aether_legacy:zanite_gemstone=4",
                "ingotTerrasteel=5", "ingotMeutoite=5",
                "ee:amber_ingot=5", "ee:dark_ingot=5", "ee:star_shard=5",
                "da:aegyptia_metal_ingot=5", "da:draugr_ingot=5", "da:frost_ingot=5",
                "da:gaelon_ingot=5", "da:knight_ingot=5", "da:lightning_ingot=5",
                "ingotPlatinum=5", "ingotEximite=5", "ingotCelenegil=5", "ingotShadowSteel=5", "ingotDesichalkos=5", "ingotAmordrine=5",
                "ingotMithril=6", "ingotAtlarus=6", "ingotQuicksilver=6", "ingotVoid=6",
                "ingotTartarite=7"
        };

        @Config.Name("Enable Gear Tier Tooltip")
        @Config.Comment("Add the same 'Tier: N' line to weapons, armor and mining tools (tools keep their Harvest Level stars as well).")
        public boolean enableGearTier = true;

        @Config.Name("Gear Tiers")
        @Config.Comment({"Explicit tiers for weapons and armor, one 'name=tier' per line. name is an item registry id or a tool / armor material name.",
                "Checked before the repair ingot, so use it for gear whose repair item is not in Ingot Tiers."})
        public String[] gearTiers = new String[] {
                "ICHORIUM=7", "TA_MOONSTONE=3", "aqtweaks:infinity_blade=7"
        };

        @Config.Name("Hide Turret Skin Tooltip")
        @Config.Comment("Remove Mystical Gears' 'Can be used to skin a mechanical turret' line from ingot tooltips.")
        public boolean hideTurretSkinTooltip = true;
    }

    public static class AtumFog {
        @Config.Name("Disable Underground Fog")
        @Config.Comment("Replaces Atum's blinding exponential yellow fog with clean linear fog across the dimension, so sky, pyramids, caves, and desert horizon have clear visibility.")
        public boolean disableUndergroundFog = true;

        @Config.Name("Enable Outdoor Dust Particles")
        @Config.Comment("Spawn 3D yellowish-sandy volumetric dust particles in outdoor desert air to provide rich atmosphere without blinding screen tint.")
        public boolean enableOutdoorDustParticles = true;

        @Config.Name("Max Outdoor Dust Particles")
        @Config.Comment("Maximum simultaneous active outdoor dust particles in clear weather.")
        @Config.RangeInt(min = 20, max = 3000)
        public int maxOutdoorDustParticles = 45;

        @Config.Name("Max Sandstorm Dust Particles")
        @Config.Comment("Maximum simultaneous active outdoor dust particles during Atum sandstorms. Provides dense, vision-obscuring haboob sandstorms.")
        @Config.RangeInt(min = 100, max = 25000)
        public int maxSandstormDustParticles = 14400;

        @Config.Name("Sandstorm Veil Density")
        @Config.Comment("Multiplier on the dense ring of sand kept around the player in a sandstorm (the storm has no fog; this limits visibility). 0 turns the veil off.")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double sandstormVeilDensity = 1.0;

        @Config.Name("Sandstorm Veil Radius")
        @Config.Comment("Blocks from the player where the sand veil is densest (it spreads from about 0.7 times this to this plus 8).")
        @Config.RangeDouble(min = 3.0, max = 30.0)
        public double sandstormVeilRadius = 10.0;

        @Config.Name("Enable Dynamic Wind Direction")
        @Config.Comment("If true, desert wind direction dynamically veers over time and all active particles follow the shifting wind in unison.")
        public boolean enableDynamicWindDirection = true;

        @Config.Name("Enable Sandstorm Wind Sound")
        @Config.Comment("If true, a continuous howling wind sound plays during Atum sandstorms, modulating with storm strength and shelter.")
        public boolean enableSandstormWindSound = true;

        @Config.Name("Sandstorm Wind Sound Event")
        @Config.Comment("Sound event registry name to play for howling sandstorm wind. Defaults to 'aqtweaks:sandstorm.wind'.")
        public String sandstormWindSound = "aqtweaks:sandstorm.wind";

        @Config.Name("Sandstorm Wind Sound Volume")
        @Config.Comment("Volume multiplier for the sandstorm howling wind sound effect.")
        @Config.RangeDouble(min = 0.0, max = 2.0)
        public double sandstormWindVolume = 1.0;

        @Config.Name("Suppress Animal Sounds in Atum")
        @Config.Comment("Suppresses Dynamic Surroundings and AmbientSounds animal/bird sounds (chirping songbirds, owls, crickets, frogs) in Atum.")
        public boolean suppressAnimalSoundsInAtum = true;

        @Config.Name("Suppress External Storm Wind in Atum")
        @Config.Comment("Suppresses external Dynamic Surroundings and AmbientSounds wind loops during Atum sandstorms so AQTweaks howling wind plays cleanly.")
        public boolean suppressExternalStormWindInAtum = true;

        @Config.Name("Enable Storm Warning")
        @Config.Comment("Before an Atum sandstorm the blowing sand gradually picks up (faster, denser flecks) so the storm does not arrive without warning. Particles only: no fog, sound or gameplay change.")
        public boolean enableStormWarning = true;

        @Config.Name("Storm Warning Seconds")
        @Config.Comment("How many seconds before a sandstorm the warning starts to build.")
        @Config.RangeInt(min = 5, max = 120)
        public int stormWarningSeconds = 30;

        @Config.Name("Warning Dust Fraction")
        @Config.Comment("How close to full sandstorm intensity the dust is at the end of the warning (0.6 = 60%). The storm then ramps on from that level.")
        @Config.RangeDouble(min = 0.1D, max = 1.0D)
        public double warningDustFraction = 0.6D;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_atum")
    public static class AtumModuleConfig {
        @Config.Name("Enable Pyramid Terrain Smoothing")
        @Config.Comment("On new Atum chunks, set the apron to the average height of the pyramid's 32x32 footprint and blend the dunes into that plateau. The door is raised by Pyramid Door Lift. The maze stays underground.")
        public static boolean enablePyramidTerrainSmoothing = true;

        @Config.Name("Pyramid Apron Blocks")
        @Config.Comment("Flat terrace, in blocks, around the pyramid footprint before the slope starts.")
        @Config.RangeInt(min = 1, max = 8)
        public static int pyramidApronBlocks = 4;

        @Config.Name("Pyramid Falloff Blocks")
        @Config.Comment("Width of the Hermite slope that blends the apron into the surrounding dunes.")
        @Config.RangeInt(min = 4, max = 32)
        public static int pyramidFalloffBlocks = 16;

        @Config.Name("Enable Pyramid Entrance Corridor")
        @Config.Comment("Clear a 6-block-wide walk from the entrance face out to the dunes, with the floor sloping from the raised door down to the natural sand.")
        public static boolean enablePyramidEntranceCorridor = true;

        @Config.Name("Pyramid Entrance Corridor Length")
        @Config.Comment("How far, in blocks, the entrance walk extends past the pyramid face.")
        @Config.RangeInt(min = 6, max = 24)
        public static int pyramidEntranceCorridorLength = 14;

        @Config.Name("Pyramid Door Lift")
        @Config.Comment("Blocks a new pyramid is raised above the dune apron, so the entrance stairs stand on the sand and the door is above them. 0 keeps the door at sand level. Pyramids already pasted keep the door they were given.")
        @Config.RangeInt(min = 0, max = 8)
        public static int pyramidDoorLift = 3;

        @Config.Name("Enable Sandstorm Gameplay Effects")
        @Config.Comment("If true, players exposed to the wind path of an Atum sandstorm experience physical and survival gameplay mechanics.")
        public static boolean enableSandstormGameplayEffects = true;

        @Config.Name("Enable Looming Sandstorms")
        @Config.Comment("Overrides Atum's sparse hardcoded storm timers with configurable, frequent intervals to make sandstorms a looming environmental threat.")
        public static boolean enableLoomingSandstorms = true;

        @Config.Name("Storm Interval Min Seconds")
        @Config.Comment("Minimum clear weather time between sandstorms in seconds.")
        @Config.RangeInt(min = 60, max = 72000)
        public static int stormIntervalMinSeconds = 840;

        @Config.Name("Storm Interval Max Seconds")
        @Config.Comment("Maximum clear weather time between sandstorms in seconds.")
        @Config.RangeInt(min = 60, max = 72000)
        public static int stormIntervalMaxSeconds = 2040;

        @Config.Name("Storm Duration Min Seconds")
        @Config.Comment("Minimum active sandstorm duration in seconds.")
        @Config.RangeInt(min = 30, max = 3600)
        public static int stormDurationMinSeconds = 240;

        @Config.Name("Storm Duration Max Seconds")
        @Config.Comment("Maximum active sandstorm duration in seconds.")
        @Config.RangeInt(min = 30, max = 3600)
        public static int stormDurationMaxSeconds = 360;

        @Config.Name("Enable Wind Push")
        @Config.Comment("If true, unsheltered players in a sandstorm are physically pushed by the gale (tailwind boost, headwind resistance).")
        public static boolean enableWindPush = true;

        @Config.Name("Wind Push Force")
        @Config.Comment("Base physical velocity force applied to unsheltered players in a sandstorm.")
        @Config.RangeDouble(min = 0.005D, max = 0.100D)
        public static double windPushForce = 0.020D;

        @Config.Name("Enable Headwind Stamina Drain")
        @Config.Comment("If true, sprinting or fighting movement directly against the howling wind drains stamina (feathers) and increases exhaustion.")
        public static boolean enableHeadwindStaminaDrain = true;

        @Config.Name("Enable Stinging Grit Blindness")
        @Config.Comment("If true, looking directly into the blowing sandstorm without protective headgear causes stinging sand blindness and slowness.")
        public static boolean enableStingingGritBlindness = true;

        @Config.Name("Grit Exposure Seconds Before Blindness")
        @Config.Comment("Seconds of continuous headwind eye exposure before stinging sand blindness triggers.")
        @Config.RangeDouble(min = 1.0D, max = 10.0D)
        public static double gritExposureSecondsBeforeBlindness = 3.0D;

        @Config.Name("Shelter Wind Shadow Distance")
        @Config.Comment("Distance in blocks upwind to raytrace for solid obstacles (dune crests, walls, cliffs) that block the wind and grant shelter.")
        @Config.RangeDouble(min = 3.0D, max = 16.0D)
        public static double shelterWindShadowDistance = 6.5D;

        @Config.Name("Enable Abrasive Sand Scour")
        @Config.Comment("If true, unsheltered entities in a sandstorm take periodic sand scour damage every 4 seconds. Shelter prevents damage.")
        public static boolean enableAbrasiveSandScour = true;

        @Config.Name("Enable Desert Storm Ambience")
        @Config.Comment("If true, an unsheltered player in a strong sandstorm occasionally hears a low cave-wind howl.")
        public static boolean enableDesertStormAmbience = true;

        @Config.Name("Enable Sand Accumulation")
        @Config.Comment("While an Atum sandstorm rages, exposed ground gradually gains Atum sand layers, smoothly and shadowed by the wind. Replaces Atum's own weather sand (which stops at three layers). Nothing is removed afterwards.")
        public static boolean enableSandAccumulation = true;

        @Config.Name("Sand Layers Per Chunk Per Second")
        @Config.Comment("How fast sand builds up at full storm strength, in layers per loaded chunk per second (it scales with the square of the storm strength).")
        @Config.RangeDouble(min = 0.0D, max = 64.0D)
        public static double sandLayersPerChunkPerSecond = 6.0D;

        @Config.Name("Sand Max Changes Per Tick")
        @Config.Comment("Hard cap on sand block changes per tick for the whole dimension, whatever the other settings.")
        @Config.RangeInt(min = 10, max = 1000)
        public static int sandMaxChangesPerTick = 120;

        @Config.Name("Sand Accumulation Radius")
        @Config.Comment("Sand builds up in the loaded chunks within this many blocks of any player (in practice limited by the server view distance).")
        @Config.RangeInt(min = 16, max = 256)
        public static int sandAccumulationRadius = 128;

        @Config.Name("Max Sand Layers")
        @Config.Comment("Deepest a column of storm sand can get, in layers (8 per block). Collision is (layers - 2) x 0.125: 6 layers is 0.5, still walked over; 7 and 8 need a jump and are walls for mobs. Storms build on each other up to this depth and nothing erodes afterwards.")
        @Config.RangeInt(min = 1, max = 16)
        public static int maxSandLayers = 6;

        @Config.Name("Sand Max Step")
        @Config.Comment("Neighbouring sand columns never differ by more than this many layers; the layer goes to the lower neighbour instead.")
        @Config.RangeInt(min = 1, max = 4)
        public static int sandMaxStep = 2;

        @Config.Name("Sand Wind Shadow")
        @Config.Comment("Sand builds up more slowly in the lee of walls, pyramids and dunes (using the slant of the blowing sand). False gives an even rate.")
        public static boolean sandWindShadow = true;

        @Config.Name("Sand Wind Shadow Angle")
        @Config.Comment("Slant of the blowing sand in degrees below horizontal; a lower angle casts longer drift shadows (35 gives drifts about 1.4 times the obstacle height downwind).")
        @Config.RangeDouble(min = 10.0D, max = 80.0D)
        public static double sandWindShadowAngle = 35.0D;

        @Config.Name("Accumulate On Strange Sand")
        @Config.Comment("If true, sand layers also build on Strange Sand dunes and limestone gravel (Atum's own weather sand skipped them). Oasis and cracked limestone pyramid floors are separate settings and rules.")
        public static boolean accumulateOnStrangeSand = true;

        @Config.Name("Skip Oasis Biome")
        @Config.Comment("If true, oasis biomes never gain storm sand, so oases stay clear.")
        public static boolean skipOasisBiome = true;

        @Config.Name("Warning Resync Seconds")
        @Config.Comment("Server: how often (seconds) the Atum storm countdown is re-sent to players in Atum while no storm is active, so every client's storm warning stays in step. 0 = only on login, entering Atum and respawn. Not sent while vanilla clean weather is active.")
        @Config.RangeInt(min = 0, max = 600)
        public static int warningResyncSeconds = 30;

        @Config.Name("Enable Baubles Goggles Protection")
        @Config.Comment("If true, eye-protection gear equipped in the Baubles head slot protects against sandstorm blindness.")
        public static boolean enableBaublesGogglesProtection = true;

        @Config.Name("Scour Damage Exposed")
        @Config.Comment("Damage dealt every 4 seconds when unsheltered and missing any of the 4 armor slots (HEAD, CHEST, LEGS, FEET).")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public static double scourDamageExposed = 6.0D;

        @Config.Name("Scour Damage Full Armor")
        @Config.Comment("Damage dealt every 4 seconds when unsheltered and wearing full standard armor across all 4 slots.")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public static double scourDamageFullArmor = 4.0D;

        @Config.Name("Scour Damage Atum Armor")
        @Config.Comment("Damage dealt every 4 seconds when unsheltered and wearing full Atum or whitelisted resistant armor across all 4 slots.")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public static double scourDamageAtumArmor = 2.0D;

        @Config.Name("Enable Sandstorm Mob Effects")
        @Config.Comment("If true, unsheltered mobs in an Atum sandstorm experience physical wind push, slowness, and scour damage.")
        public static boolean enableSandstormMobEffects = true;

        @Config.Name("Enable Armor Abrasion Wear")
        @Config.Comment("If true, sandstorms slowly degrade durability on unsheltered non-Atum, non-whitelisted armor.")
        public static boolean enableArmorAbrasionWear = true;

        @Config.Name("Abrasion Wear Interval Seconds")
        @Config.Comment("Seconds between durability wear ticks on unsheltered non-Atum armor.")
        @Config.RangeInt(min = 1, max = 60)
        public static int abrasionWearIntervalSeconds = 10;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_aurorian")
    public static class AurorianModuleConfig {
        @Config.Name("Enable Fixed Lighting")
        @Config.Comment("Pin the Aurorian to a permanent moonlit look (fixed moon phase and celestial angle) and a fixed gameplay sky light, so the time-driven brightness swing stops.")
        public static boolean enableFixedLighting = true;

        @Config.Name("Sky Light Level")
        @Config.Comment("Gameplay sky light of open sky in the Aurorian (crops and saplings need 9, hostile spawns stop above 7). Does not change the screen brightness.")
        @Config.RangeInt(min = 0, max = 15)
        public static int skyLightLevel = 9;

        @Config.Name("Moon Phase")
        @Config.Comment("Fixed moon phase for the Aurorian. 0 = full moon, 4 = new moon. The Darkness mod darkens the screen with the phase. A full moon also maxes regional difficulty.")
        @Config.RangeInt(min = 0, max = 7)
        public static int moonPhase = 0;

        @Config.Name("Celestial Angle")
        @Config.Comment("Fixed celestial angle for the Aurorian. 0.5 = moon overhead.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double celestialAngle = 0.5D;

        @Config.Name("Enable Moonfrost Storms")
        @Config.Comment("Scheduled cold storms in the Aurorian: frostbite, rime, blizzard snow, snow that piles up on the ground, wind and slowed stamina regeneration while exposed.")
        public static boolean enableMoonfrostStorms = true;

        @Config.Name("Storm Interval Min Seconds")
        @Config.Comment("Minimum clear time between Moonfrost storms in seconds. Editing the storm timing re-hashes the schedule once.")
        @Config.RangeInt(min = 60, max = 72000)
        public static int stormIntervalMinSeconds = 840;

        @Config.Name("Storm Interval Max Seconds")
        @Config.Comment("Maximum clear time between Moonfrost storms in seconds.")
        @Config.RangeInt(min = 60, max = 72000)
        public static int stormIntervalMaxSeconds = 2040;

        @Config.Name("Storm Duration Min Seconds")
        @Config.Comment("Minimum Moonfrost storm duration in seconds.")
        @Config.RangeInt(min = 30, max = 3600)
        public static int stormDurationMinSeconds = 240;

        @Config.Name("Storm Duration Max Seconds")
        @Config.Comment("Maximum Moonfrost storm duration in seconds.")
        @Config.RangeInt(min = 30, max = 3600)
        public static int stormDurationMaxSeconds = 360;

        @Config.Name("Warning Ticks")
        @Config.Comment("Ticks before a storm during which the snow thickens and the wind rises. No chat message is sent.")
        @Config.RangeInt(min = 0, max = 6000)
        public static int warningTicks = 600;

        @Config.Name("Ramp Ticks")
        @Config.Comment("Ticks a storm takes to ramp up to full strength, and to fade out again.")
        @Config.RangeInt(min = 20, max = 6000)
        public static int rampTicks = 600;

        @Config.Name("Enable Frostbite")
        @Config.Comment("If true, unsheltered players in a Moonfrost storm take periodic armor-bypassing frostbite damage every 4 seconds.")
        public static boolean enableFrostbite = true;

        @Config.Name("Frostbite Damage Exposed")
        @Config.Comment("Damage every 4 seconds when unsheltered with any armor slot empty.")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public static double frostbiteDamageExposed = 6.0D;

        @Config.Name("Frostbite Damage Armored")
        @Config.Comment("Damage every 4 seconds when unsheltered in four slots of ordinary armor.")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public static double frostbiteDamageArmored = 4.0D;

        @Config.Name("Frostbite Damage Proper")
        @Config.Comment("Damage every 4 seconds when unsheltered with proper cold gear (Cold Resistance effect or a full Proper Gear Whitelist set).")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public static double frostbiteDamageProper = 2.0D;

        @Config.Name("Enable Rime")
        @Config.Comment("If true, standing still unsheltered in a Moonfrost storm builds rime (up to 15), which slows and weakens the player. Moving or sheltering thaws it. Never immobilizes fully.")
        public static boolean enableRime = true;

        @Config.Name("Rime Move Threshold Factor")
        @Config.Comment("A player counts as moving if they covered more than this factor times their current movement speed in the last second. Relative to speed, so Slowness cannot make thawing impossible.")
        @Config.RangeDouble(min = 0.0D, max = 2.0D)
        public static double rimeMoveThresholdFactor = 0.5D;

        @Config.Name("Rime Gain Exposed")
        @Config.Comment("Rime gained per second while standing still, no full armor.")
        @Config.RangeDouble(min = 0.0D, max = 15.0D)
        public static double rimeGainExposed = 1.0D;

        @Config.Name("Rime Gain Armored")
        @Config.Comment("Rime gained per second while standing still in ordinary full armor.")
        @Config.RangeDouble(min = 0.0D, max = 15.0D)
        public static double rimeGainArmored = 0.6D;

        @Config.Name("Rime Gain Proper")
        @Config.Comment("Rime gained per second while standing still in proper cold gear.")
        @Config.RangeDouble(min = 0.0D, max = 15.0D)
        public static double rimeGainProper = 0.25D;

        @Config.Name("Enable Regen Pause")
        @Config.Comment("If true, the Elenai Dodge stamina regeneration interval is multiplied while exposed in a storm (Regen Interval Multiplier settings). Max stamina is never touched.")
        public static boolean enableRegenPause = true;

        @Config.Name("Regen Interval Multiplier Exposed")
        @Config.Comment("Multiplier on the interval between regenerated feathers while exposed with no full armor. 20 is about 30 s per feather (effectively paused).")
        @Config.RangeDouble(min = 1.0D, max = 100.0D)
        public static double regenIntervalMultiplierExposed = 20.0D;

        @Config.Name("Regen Interval Multiplier Armored")
        @Config.Comment("Multiplier on the feather interval while exposed in ordinary full armor.")
        @Config.RangeDouble(min = 1.0D, max = 100.0D)
        public static double regenIntervalMultiplierArmored = 2.0D;

        @Config.Name("Regen Interval Multiplier Proper")
        @Config.Comment("Multiplier on the feather interval while exposed in proper cold gear.")
        @Config.RangeDouble(min = 1.0D, max = 100.0D)
        public static double regenIntervalMultiplierProper = 1.25D;

        @Config.Name("Enable Wind Push")
        @Config.Comment("If true, unsheltered players in a Moonfrost storm are pushed by the wind (tailwind boost, headwind resistance). Sneaking anchors.")
        public static boolean enableWindPush = true;

        @Config.Name("Wind Push Force")
        @Config.Comment("Base velocity force applied to unsheltered players in a Moonfrost storm.")
        @Config.RangeDouble(min = 0.005D, max = 0.100D)
        public static double windPushForce = 0.020D;

        @Config.Name("Enable Headwind Stamina Drain")
        @Config.Comment("If true, sprinting directly into the Moonfrost wind drains feathers and adds exhaustion.")
        public static boolean enableHeadwindStaminaDrain = true;

        @Config.Name("Shelter Wind Shadow Distance")
        @Config.Comment("Distance in blocks upwind to trace for solid blocks that shield the player from the wind.")
        @Config.RangeDouble(min = 3.0D, max = 16.0D)
        public static double shelterWindShadowDistance = 6.5D;

        @Config.Name("Enable Storm Particles")
        @Config.Comment("Client: spawn wind-blown moon snow around the player during a Moonfrost storm.")
        public static boolean enableStormParticles = true;

        @Config.Name("Max Storm Snow Particles")
        @Config.Comment("Client: cap on live moon snow particles at full strength (Atum's sandstorm allows 20000).")
        @Config.RangeInt(min = 0, max = 40000)
        public static int maxStormSnowParticles = 12000;

        @Config.Name("Warning Particle Fraction")
        @Config.Comment("Client: fraction of full storm snow density reached at the end of the warning; the storm ramps on from there.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double warningParticleFraction = 0.6D;

        @Config.Name("Snow Fall Angle")
        @Config.Comment("Client: how steeply the blizzard snow falls, in degrees below horizontal (it leans with the wind).")
        @Config.RangeDouble(min = 5.0D, max = 80.0D)
        public static double snowFallAngle = 58.0D;

        @Config.Name("Snow Speed Multiplier")
        @Config.Comment("Client: multiplier on the speed of the blizzard snow.")
        @Config.RangeDouble(min = 0.5D, max = 2.0D)
        public static double snowSpeedMultiplier = 1.0D;

        @Config.Name("Snow Streaks")
        @Config.Comment("Client: draw the fastest flakes as streaks aligned with their motion instead of dots.")
        public static boolean snowStreaks = true;

        @Config.Name("Cull Snow Under Roofs")
        @Config.Comment("Client: snow particles vanish when they get under a roof or overhang (tree canopies do not count).")
        public static boolean cullSnowUnderRoofs = true;

        @Config.Name("Visibility Perimeter Radius")
        @Config.Comment("Client: radius in blocks of the dense veil of snow around the player that limits how far they can see in a storm. 0 turns the veil off.")
        @Config.RangeInt(min = 0, max = 32)
        public static int visibilityPerimeterRadius = 10;

        @Config.Name("Perimeter Density")
        @Config.Comment("Client: multiplier on the snow veil around the player.")
        @Config.RangeDouble(min = 0.0D, max = 4.0D)
        public static double perimeterDensity = 1.0D;

        @Config.Name("Enable Snow Accumulation")
        @Config.Comment("While a Moonfrost storm rages, ground exposed to the sky gradually gains snow layers (vanilla snow: it melts only near bright light and can be harvested for snowballs).")
        public static boolean enableSnowAccumulation = true;

        @Config.Name("Snow Layers Per Chunk Per Second")
        @Config.Comment("How fast snow builds up at full storm strength, in layers per loaded chunk per second (it scales with the square of the storm strength).")
        @Config.RangeDouble(min = 0.0D, max = 64.0D)
        public static double snowLayersPerChunkPerSecond = 8.0D;

        @Config.Name("Snow Max Changes Per Tick")
        @Config.Comment("Hard cap on snow block changes per tick for the whole dimension, whatever the other settings.")
        @Config.RangeInt(min = 10, max = 1000)
        public static int snowMaxChangesPerTick = 120;

        @Config.Name("Max Snow Layers")
        @Config.Comment("Deepest a column of storm snow can get, in layers (8 per block, so 16 is two blocks). Storms build on each other up to this depth. From 6 layers a column is a step players must jump; lower it for a one-block world.")
        @Config.RangeInt(min = 1, max = 16)
        public static int maxSnowLayers = 16;

        @Config.Name("Snow Max Step")
        @Config.Comment("Neighbouring snow columns never differ by more than this many layers; the layer goes to the lower neighbour instead.")
        @Config.RangeInt(min = 1, max = 4)
        public static int snowMaxStep = 2;

        @Config.Name("Snow Accumulation Radius")
        @Config.Comment("Snow builds up in the loaded chunks within this many blocks of any player (in practice limited by the server view distance).")
        @Config.RangeInt(min = 16, max = 256)
        public static int snowAccumulationRadius = 128;

        @Config.Name("Snow Wind Shadow")
        @Config.Comment("Snow builds up more slowly in the lee of walls, hills and trees (using the slant of the falling snow). False gives an even rate.")
        public static boolean snowWindShadow = true;

        @Config.Name("Snow Replaces Plants")
        @Config.Comment("Server: if true, storm snow layers overwrite the ground plants listed in Snow Replaceable Plants (no drops) instead of leaving bare stems poking out of the drifts. Crops, saplings, water and every other block are never replaced.")
        public static boolean snowReplacesPlants = true;

        @Config.Name("Snow Replaceable Plants")
        @Config.Comment("Block registry names (wildcards supported) that storm snow may overwrite. Wild plants only; planted crops such as theaurorian:lavendercrop and theaurorian:silkberrycrop are deliberately not listed.")
        public static String[] snowReplaceablePlants = new String[] {
                "theaurorian:lavenderplant", "theaurorian:auroriantallgrass", "theaurorian:auroriantallgrasslight"
        };

        @Config.Name("Enable Snow Burial")
        @Config.Comment("A player who stands still in a storm can be buried by the snow: slowed when it reaches the chest, and out of air and losing health (never below 1 heart) when it covers the head. Dig out with a hand or shovel.")
        public static boolean enableSnowBurial = true;

        @Config.Name("Snow Burial Slowness")
        @Config.Comment("Slowness II while the snow is at chest height or deeper.")
        public static boolean snowBurialSlowness = true;

        @Config.Name("Snow Burial Air Drain Per Second")
        @Config.Comment("Air lost per second with the head under snow (out of 300). 0 turns suffocation off.")
        @Config.RangeInt(min = 0, max = 300)
        public static int snowBurialAirDrainPerSecond = 40;

        @Config.Name("Snow Burial Damage")
        @Config.Comment("Damage per second once the air is gone. It never takes a player below 1 heart.")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public static double snowBurialDamage = 2.0D;

        @Config.Name("Shelter Change Delay Seconds")
        @Config.Comment("The sheltered or exposed state must hold this long before it changes, so passing under a branch or a doorway does not flip the storm effects. 0 turns the hold off.")
        @Config.RangeDouble(min = 0.0D, max = 30.0D)
        public static double shelterChangeDelaySeconds = 2.0D;

        @Config.Name("Hazard Debug")
        @Config.Comment("Client: show a HUD line per hazard channel in this world with the phase, warning, strength and seconds to start and end.")
        public static boolean hazardDebug = false;

        @Config.Name("Enable Storm Sound")
        @Config.Comment("Client: looping wind that rises through the warning and follows storm strength.")
        public static boolean enableStormSound = true;

        @Config.Name("Storm Wind Volume")
        @Config.Comment("Client: volume of the Moonfrost wind loop.")
        @Config.RangeDouble(min = 0.0D, max = 2.0D)
        public static double stormWindVolume = 1.0D;

        @Config.Name("Suppress External Wind in Aurorian")
        @Config.Comment("Client: during a storm, suppress Dynamic Surroundings and AmbientSounds wind and animal loops in the Aurorian.")
        public static boolean suppressExternalWindInAurorian = true;

        @Config.Name("Enable Frost Overlay")
        @Config.Comment("Client: draw a frost vignette on the HUD that grows with rime.")
        public static boolean enableFrostOverlay = true;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_armor")
    public static class ArmorModuleConfig {
        @Config.Name("Enable Armor Module")
        @Config.Comment("Tweaks owns the armor/toughness curve, armor degradation and the enchant step (replaces the Universal Tweaks armor curve; set its [1] Armor Curve Toggle to false). Off leaves vanilla math.")
        public static boolean enable = true;

        @Config.Name("Armor Cap")
        @Config.Comment("Armor is clamped to this value inside the formula (was Universal Tweaks [17]).")
        @Config.RangeDouble(min = 1.0, max = 1000.0)
        public static double armorCap = 40.0;

        @Config.Name("Toughness Cap")
        @Config.Comment("Toughness is clamped to this value inside the formula (was Universal Tweaks [19]).")
        @Config.RangeDouble(min = 1.0, max = 1000.0)
        public static double toughnessCap = 40.0;

        @Config.Name("Armor Degradation")
        @Config.Comment("Scale the attribute modifiers of damageable worn gear by remaining durability / max durability (was Universal Tweaks [5]).")
        public static boolean armorDegradation = true;

        @Config.Name("Enchant Bonus Per Point At 25 Armor")
        @Config.Comment("Protection enchants add armor equal to points * share * gear armor, where share = this value * gear armor / 25. 0.02 means each enchant point adds 2% of the gear armor when the gear armor is 25 (0.64% at 8, 1.68% at 21). Gear armor only (not skills, buffs or potions). No cap on points; the Armor Cap is the only bound.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public static double enchantBonusPerPointAt25Armor = 0.02;

        @Config.Name("Bypass Reduction Per Point")
        @Config.Comment("Armor-bypassing damage (magic, fall, drowning...): share of damage removed per enchant point (the per-source enchant sum, including Magic Protection levels). 0.01 means 16 points remove 16%. Limited to 90% total.")
        @Config.RangeDouble(min = 0.0, max = 0.5)
        public static double bypassReductionPerPoint = 0.01;

        @Config.Name("Apply To Mobs")
        @Config.Comment("Off: mobs use the vanilla enchant step instead of the armor-scaled bonus (not recommended).")
        public static boolean applyToMobs = true;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_somnia")
    public static class SomniaModuleConfig {
        @Config.Name("Enable Somnia Module")
        @Config.Comment("Master toggle for AQTweaks Somnia enhancements. When enabled, AQTweaks controls sleep threshold, time multipliers, and fatigue rates, overriding Somnia's corresponding config keys.")
        public static boolean enableSomniaModule = true;

        @Config.Name("Sleep Percentage Threshold")
        @Config.Comment("Percentage of non-spectator players required to activate time fast-forward (0.50 = 50%). Below this is Case C.")
        @Config.RangeDouble(min = 0.01, max = 1.0)
        public static double sleepPercentage = 0.50;

        @Config.Name("Case B Partial Sleep Time Multiplier")
        @Config.Comment("Total world-time and sleeper-fatigue rate vs one vanilla world tick during Case B (>=50% and <100%). Default 2.0 = double (vanilla +1 already ran; Tweaks adds multiplier-1). Mobs and awake players remain at 1x tick rate.")
        @Config.RangeDouble(min = 1.0, max = 100.0)
        public static double caseBTimeMultiplier = 2.0;

        @Config.Name("Fatigue Recovered Per In-Game Hour")
        @Config.Comment("Points of Somnia fatigue recovered per in-game hour spent sleeping in bed (1 in-game hour = 1000 ticks). Default: 10.0.")
        @Config.RangeDouble(min = 0.0, max = 100.0)
        public static double fatigueRecoveredPerHour = 10.0;

        @Config.Name("Enable Sleep Notifications")
        @Config.Comment("Broadcast Morpheus-style chat notifications when players enter/leave bed and when fast-forward sleep begins.")
        public static boolean enableSleepNotifications = true;

        @Config.Name("Rest on Beds When Not Tired")
        @Config.Comment("When Somnia detects the player is not tired enough to sleep, sit on beds and hammocks instead of doing nothing.")
        public static boolean restOnBedsWhenNotTired = true;

        @Config.Name("Announce Sleepiness")
        @Config.Comment("Shows one action-bar line when a player first reaches each Somnia fatigue tier (Sleepiness, Exhaustion, Fading) and once at login if already tired. The line mentions slower stamina regen only when Regen Pace really slows that tier.")
        public static boolean announceSleepiness = true;

        @Config.Name("Sleep Skills Button")
        @Config.Comment("Client. Adds a Skills button to the sleep screen that opens Reskillable's skills screen. Needs Reskillable.")
        public static boolean sleepSkillsButton = true;

        @Config.Name("Sleep Skills Reminder")
        @Config.Comment("Client. While in bed or sitting on a bed seat, shows a line when the player can afford a skill level or has unspent skill points. Needs Reskillable.")
        public static boolean sleepSkillsReminder = true;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_teams")
    public static class TeamsConfig {
        @Config.Name("Enable Team Friendly Fire Protection")
        @Config.Comment("FTB team setting 'Required Level for Damaging Players' (default None): members and allies of a team cannot hurt each other. Off removes the hook; the team setting row stays but does nothing.")
        public static boolean friendlyFireProtection = true;

        @Config.Name("Enable Team Relations")
        @Config.Comment("Teams can set None, Ally or Enemy toward another team (team action 'Relations'). Both teams must choose Ally for an alliance; Enemy from either side wins. Off removes the hook and hides the action.")
        public static boolean teamRelations = true;

        @Config.Name("Mutual Enemy")
        @Config.Comment("When a team marks another team Enemy, the other team sees the first as an Enemy too. Off makes Enemy one-way (only the team that set it).")
        public static boolean mutualEnemy = true;

        @Config.Name("Team Relation Notices")
        @Config.Comment("Tell a player on the action bar when another team marks him Ally or Enemy, or changes its relation to his team (shown on login if it happened while he was offline). Players can switch it off on their own settings screen.")
        public static boolean relationNotices = true;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_grimoireofgaia")
    public static class GrimoireOfGaiaConfig {
        @Config.Name("Disable Piercing Damage")
        @Config.Comment("When true, drop Gaia melee/archer extra MAGIC pierce, retype bolts/bombs, and apply per-mob attack JSON. When false, Gaia vanilla.")
        public static boolean disablePiercingDamage = true;

        @Config.Name("Feral Goblin Explodes On Death")
        @Config.Comment("Gaia's bomber Feral Goblin explodes on any kill. False (default): it only explodes when its fuse runs out, like a creeper. True: Gaia vanilla.")
        public static boolean feralGoblinExplodesOnDeath = false;

        @Config.Name("Enable Deep Dwarf")
        @Config.Comment("Register aqtweaks:deep_dwarf, a hostile Gaia dwarf clone. Requires Grimoire of Gaia.")
        public static boolean enableDeepDwarf = true;
    }

    /** Dynamic Sword Skills follows weapon speed; combo window, combo bonus and heavy armor bypass (plan 20261122-0327). */
    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_dss")
    public static class DssWeaponConfig {
        @Config.Name("Enforce Weapon Attack Speed")
        @Config.Comment("Lock-on and combo attacks wait for the weapon's own attack cooldown, so no weapon swings faster than its attack speed. Does not touch DSS skills, lock-on or special attacks.")
        public static boolean enforceWeaponSpeed = true;

        @Config.Name("Attack Ready Threshold")
        @Config.Comment("Cooldown charge (0.5 to 1.0) needed before a lock-on swing. 0.9 forgives a click a few ticks early; 1.0 is strict.")
        @Config.RangeDouble(min = 0.5D, max = 1.0D)
        public static double attackReadyThreshold = 0.9D;

        @Config.Name("Scale Combo Window By Attack Speed")
        @Config.Comment("Adds the weapon's attack period (20 / attack speed ticks) to the DSS combo timer, so slow weapons keep the same grace after their cooldown refills.")
        public static boolean scaleComboWindow = true;

        @Config.Name("Scale Combo Bonus By Weapon Category")
        @Config.Comment("Multiplies DSS's flat combo bonus (+1 damage per hit already landed) by the weapon category of the stamina module (light, medium, heavy).")
        public static boolean scaleComboBonus = true;

        @Config.Name("Combo Bonus Multiplier Light")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double comboBonusLight = 1.0D;

        @Config.Name("Combo Bonus Multiplier Medium")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double comboBonusMedium = 1.6D;

        @Config.Name("Combo Bonus Multiplier Heavy")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double comboBonusHeavy = 3.0D;

        @Config.Name("Combo Bonus Multiplier Unclassified")
        @Config.Comment("Weapons the stamina module does not class as a weapon.")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double comboBonusUnclassified = 1.0D;

        @Config.Name("Enable Armor Bypass")
        @Config.Comment("Direct melee hits by a player ignore a share of the target's armor reduction, by weapon category.")
        public static boolean enableArmorBypass = true;

        @Config.Name("Armor Bypass Light")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double armorBypassLight = 0.0D;

        @Config.Name("Armor Bypass Medium")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double armorBypassMedium = 0.10D;

        @Config.Name("Armor Bypass Heavy")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double armorBypassHeavy = 0.25D;

        @Config.Name("Slip Strike Enabled")
        @Config.Comment("A successful Elenai dodge by a player who has learned the DSS Dodge skill opens a strike window: the next melee hit in it, on the player's DSS locked-on target, deals bonus damage and crits more often, then opens the slip-out window (a cheaper dodge). A first hit on anything else ends the window.")
        public static boolean slipStrikeEnabled = true;

        @Config.Name("Slip Strike Window Ticks")
        @Config.Comment("How long after the dodge the strike window stays open. 20 = 1 second: jump in and swing quickly.")
        @Config.RangeInt(min = 1, max = 200)
        public static int slipStrikeWindowTicks = 20;

        @Config.Name("Slip Strike Bonus")
        @Config.Comment("Extra damage fraction on the counter hit at Dodge level 1 (0.25 = +25%).")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public static double slipStrikeBonus = 0.25D;

        @Config.Name("Slip Strike Bonus Per Level")
        @Config.Comment("Added to the bonus for each Dodge level above 1.")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public static double slipStrikeBonusPerLevel = 0.10D;

        @Config.Name("Slip Strike Crit Bonus")
        @Config.Comment("Extra crit chance on the strike hit at Dodge level 1 (0.30 = +30 points), added to the weapon's chance before the Crit Chance Cap.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double slipStrikeCritBonus = 0.30D;

        @Config.Name("Slip Strike Crit Bonus Per Level")
        @Config.Comment("Added to the crit bonus for each Dodge level above 1.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double slipStrikeCritBonusPerLevel = 0.05D;

        @Config.Name("Slip Out Window Ticks")
        @Config.Comment("After a strike, the next dodge inside this window costs less. 40 = 2 seconds.")
        @Config.RangeInt(min = 1, max = 400)
        public static int slipOutWindowTicks = 40;

        @Config.Name("Slip Out Cost Multiplier")
        @Config.Comment("Share of the normal dodge cost the slip-out dodge pays at Dodge level 1 (0.5 = half). It falls in even steps to 0 (free) at the skill's maximum level. 1.0 turns the cost reduction off.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double slipOutCostMultiplier = 0.5D;

        @Config.Name("Slip Strike Keeps Combo")
        @Config.Comment("A dodge with the skill refreshes a running DSS combo timer, so dodging does not break the combo.")
        public static boolean slipStrikeKeepsCombo = true;

        @Config.Name("Dodge Uses Movement Keys")
        @Config.Comment("True restores DSS Dodge's own double-tap on the movement keys (it overlaps Elenai's dodge and also opens DSS's chance-based negate window). False: the skill only works as Slip Strike. Client side; restart after change.")
        @Config.RequiresMcRestart
        public static boolean dodgeUsesMovementKeys = false;
    }

    /** Melee crits are chance based instead of jump based (plan 20261222-1900). */
    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_combat")
    public static class CritConfig {
        @Config.Name("Enable Crit Rework")
        @Config.Comment("Melee hits roll a crit chance by weapon category; the vanilla jump and fall crit is suppressed (see Allow Vanilla Jump Crit).")
        public static boolean enableCritRework = true;

        @Config.Name("Crit Chance Light")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double chanceLight = 0.15D;

        @Config.Name("Crit Chance Medium")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double chanceMedium = 0.10D;

        @Config.Name("Crit Chance Heavy")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double chanceHeavy = 0.05D;

        @Config.Name("Crit Chance Unarmed")
        @Config.Comment("Bare hands and items the stamina module does not class as a weapon.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double chanceUnarmed = 0.05D;

        @Config.Name("Crit Multiplier Light")
        @Config.RangeDouble(min = 1.0D, max = 10.0D)
        public static double multiplierLight = 1.5D;

        @Config.Name("Crit Multiplier Medium")
        @Config.RangeDouble(min = 1.0D, max = 10.0D)
        public static double multiplierMedium = 2.0D;

        @Config.Name("Crit Multiplier Heavy")
        @Config.RangeDouble(min = 1.0D, max = 10.0D)
        public static double multiplierHeavy = 3.0D;

        @Config.Name("Crit Multiplier Unarmed")
        @Config.RangeDouble(min = 1.0D, max = 10.0D)
        public static double multiplierUnarmed = 1.5D;

        @Config.Name("Crit Chance Cap")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double chanceCap = 0.60D;

        @Config.Name("Crit Blocked While Sprinting")
        @Config.Comment("As in vanilla, a sprinting hit cannot crit.")
        public static boolean blockedWhileSprinting = true;

        @Config.Name("Crit Needs Full Cooldown")
        @Config.Comment("A hit below Attack Ready Threshold (aqtweaks_dss.cfg) cannot crit, so spamming does not roll crits.")
        public static boolean needsFullCooldown = true;

        @Config.Name("Allow Vanilla Jump Crit")
        @Config.Comment("True keeps the vanilla jump crit as an extra chance (it is then a crit with the category multiplier).")
        public static boolean allowVanillaJumpCrit = false;

        @Config.Name("Keen Edge Chance Per Attack Level")
        @Config.Comment("The Keen Edge perk adds this much crit chance per level of the Attack skill (0.0025 = 0.25 percentage points: 3 points at level 12, 8 at the cap of 32).")
        @Config.RangeDouble(min = 0.0D, max = 0.1D)
        public static double keenEdgePerAttackLevel = 0.0025D;

        @Config.Name("Keen Edge Bonus Multiplier")
        @Config.Comment("Added to the crit multiplier by Keen Edge.")
        @Config.RangeDouble(min = 0.0D, max = 5.0D)
        public static double keenEdgeBonusMultiplier = 0.0D;
    }

    /** Passive shield: a carried idle shield cuts damage and shares armor wear (plan 20261222-1730). */
    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_shield")
    public static class ShieldConfig {
        @Config.Name("Enable Passive Shield")
        public static boolean enablePassiveShield = true;

        @Config.Name("Passive Shield Reduction")
        @Config.Comment("Fraction of melee and projectile damage negated while a shield is held in either hand and not raised.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double reduction = 0.20D;

        @Config.Name("Passive Shield All Damage")
        @Config.Comment("True also applies it to damage without an attacking entity (fire, falls, magic). Unblockable and absolute damage is always skipped.")
        public static boolean allDamage = false;

        @Config.Name("Passive Shield Needs Skill Lock Met")
        @Config.Comment("A shield the player may not use yet (Reskillable item lock) gives no passive reduction.")
        public static boolean needsLockMet = true;

        @Config.Name("Passive Shield Armor Divisor")
        @Config.Comment("While the passive reduction applies, armor pieces lose damage / this instead of damage / 4 durability and the shield loses the same amount (it counts as a fifth piece at 5). 4 is stock armor wear.")
        @Config.RangeDouble(min = 4.0D, max = 16.0D)
        public static double armorDivisor = 5.0D;

        @Config.Name("Hide Idle Offhand Shield")
        @Config.Comment("Client: the offhand shield is not drawn in first person unless it is raised.")
        public static boolean hideIdleOffhandShield = true;

        @Config.Name("Shield Item Names")
        @Config.Comment("Extra item registry names that count as shields (for shields that do not report isShield).")
        public static String[] extraShieldItems = new String[0];
    }

    /** Dual wield: an offhand melee attack through the vanilla attack path (plan 20261222-1700). */
    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_dualwield")
    public static class DualWieldConfig {
        @Config.Name("Enable Dual Wield")
        public static boolean enable = true;

        @Config.Name("Offhand Medium Needs Perk")
        @Config.Comment("A medium offhand weapon needs the Twin Blades perk. Light offhand weapons never need it. Heavy is never allowed.")
        public static boolean mediumNeedsPerk = true;

        @Config.Name("Max Main Hand Category For Dual Wield")
        @Config.Comment("LIGHT or MEDIUM: no offhand swing while a heavier weapon is in the main hand (a heavy weapon needs both hands).")
        public static String maxMainHandCategory = "MEDIUM";

        @Config.Name("Daggers Can Be Thrown")
        @Config.Comment("False: a right-click with a Spartan Weaponry dagger (and addon daggers built on it) starts nothing, like the pack's other daggers. Throwing knives, javelins and axes, and parrying daggers, are unaffected. Restart after change.")
        @Config.RequiresMcRestart
        public static boolean daggersCanBeThrown = false;

        @Config.Name("Offhand Attack Cooldown Floor Ticks")
        @Config.RangeInt(min = 1, max = 40)
        public static int cooldownFloorTicks = 4;

        @Config.Name("Offhand Blocked Use Actions")
        @Config.Comment("An offhand item whose own use action is one of these is not used for the offhand attack (BLOCK, BOW, EAT, DRINK). Throwing weapons and parrying daggers are handled by the tap or hold rule.")
        public static String[] offhandBlockedUseActions = {"BLOCK", "BOW", "EAT", "DRINK"};

        @Config.Name("Blocked Main Hand Use Actions")
        @Config.Comment("While the main hand item has one of these use actions the offhand right-click is left to it.")
        public static String[] mainHandBlockedUseActions = {"BLOCK", "BOW", "EAT", "DRINK"};

        @Config.Name("Eligible Item Names")
        @Config.Comment("Registry names always allowed in the offhand (when the category rules would allow nothing).")
        public static String[] eligibleItems = new String[0];

        @Config.Name("Blocked Item Names")
        @Config.Comment("Registry names never allowed in the offhand.")
        public static String[] blockedItems = new String[0];

        @Config.Name("Speed Main Medium Offhand Light Main")
        @Config.Comment("Medium main hand with a light offhand: main hand attack speed factor.")
        @Config.RangeDouble(min = 0.1D, max = 2.0D)
        public static double speedMainMediumOffLightMain = 0.9D;

        @Config.Name("Speed Main Medium Offhand Light Offhand")
        @Config.Comment("Medium main hand with a light offhand: offhand attack speed factor.")
        @Config.RangeDouble(min = 0.1D, max = 2.0D)
        public static double speedMainMediumOffLightOff = 1.0D;

        @Config.Name("Speed Main Light Offhand Medium Main")
        @Config.Comment("Light main hand with a medium offhand: main hand attack speed factor.")
        @Config.RangeDouble(min = 0.1D, max = 2.0D)
        public static double speedMainLightOffMediumMain = 1.0D;

        @Config.Name("Speed Main Light Offhand Medium Offhand")
        @Config.Comment("Light main hand with a medium offhand: offhand attack speed factor.")
        @Config.RangeDouble(min = 0.1D, max = 2.0D)
        public static double speedMainLightOffMediumOff = 0.9D;

        @Config.Name("Speed Medium Medium Main")
        @Config.Comment("Two medium weapons: main hand attack speed factor.")
        @Config.RangeDouble(min = 0.1D, max = 2.0D)
        public static double speedMediumMediumMain = 0.8D;

        @Config.Name("Speed Medium Medium Offhand")
        @Config.Comment("Two medium weapons: offhand attack speed factor.")
        @Config.RangeDouble(min = 0.1D, max = 2.0D)
        public static double speedMediumMediumOff = 0.8D;

        @Config.Name("Dual Wield Speed Affects Combo Window")
        @Config.Comment("False: the DSS combo window ignores the dual wield attack speed modifier.")
        public static boolean speedAffectsComboWindow = false;

        @Config.Name("Offhand Throw Hold Delay Ticks")
        @Config.Comment("Throwable or parrying offhand weapons: a right-click released before this many ticks swings; held past it starts the throw charge or the parry.")
        @Config.RangeInt(min = 2, max = 20)
        public static int holdDelayTicks = 6;

        @Config.Name("Offhand Dual Use Swing On Tap")
        @Config.Comment("False makes an offhand throwable always throw and an offhand parrying dagger always parry (never swing).")
        public static boolean swingOnTap = true;

        @Config.Name("Dual Wield Denied Notice")
        @Config.Comment("Show an action bar line when a right-click with an offhand weapon does not dual wield because of the weapon category or the missing Twin Blades perk.")
        public static boolean deniedNotice = true;

        @Config.Name("Enable Parry Stamina Cost")
        @Config.Comment("A parrying dagger parry costs Parry Hit Cost per parried attack (holding it is free).")
        public static boolean enableParryCost = true;

        @Config.Name("Parry Hit Cost")
        @Config.Comment("Half-feathers per parried attack.")
        @Config.RangeInt(min = 0, max = 20)
        public static int parryHitCost = 3;

        @Config.Name("Parry Drains Remaining Stamina")
        @Config.Comment("A parry that cannot be paid drops the guard, lets the hit land and drains the remaining usable stamina.")
        public static boolean parryDrainsRemaining = true;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_thaumadditions")
    public static class ThaumAdditionsConfig {
        @Config.Name("Enable Shock Focus")
        @Config.RequiresMcRestart
        @Config.Comment("Registers the Shock focus effect (Potentia lightning) and its Auromancy research. Restart after change.")
        public static boolean enableShockFocus = true;

        @Config.Name("Shock Base Damage Offset")
        @Config.Comment("Shock damage is (offset + power) * focus power, power 1 to 5. Thaumcraft's Frost uses an offset of 3.")
        @Config.RangeInt(min = 0, max = 20)
        public static int baseDamageOffset = 3;

        @Config.Name("Shock Wet Damage Multiplier")
        @Config.Comment("Damage multiplier against a wet target (in water, or in rain when Rain Counts As Wet is on).")
        @Config.RangeDouble(min = 1.0D, max = 5.0D)
        public static double wetDamageMultiplier = 1.5D;

        @Config.Name("Shock Rain Counts As Wet")
        @Config.Comment("A target standing in rain counts as wet, not only one in water.")
        public static boolean rainCountsAsWet = true;

        @Config.Name("Shock Chain Jumps")
        @Config.Comment("How many extra targets the bolt can jump to after the first. 0 turns the chain off.")
        @Config.RangeInt(min = 0, max = 8)
        public static int chainJumps = 2;

        @Config.Name("Shock Chain Radius")
        @Config.Comment("Blocks a jump can reach from the current target.")
        @Config.RangeDouble(min = 0.5D, max = 16.0D)
        public static double chainRadius = 4.0D;

        @Config.Name("Shock Wet Chain Radius")
        @Config.Comment("Blocks a jump can reach when both the current target and the next one are wet (water conducts).")
        @Config.RangeDouble(min = 0.5D, max = 32.0D)
        public static double wetChainRadius = 8.0D;

        @Config.Name("Shock Chain Falloff")
        @Config.Comment("Each jump deals this fraction of the previous hit before the wet bonus (0.6: 60% then 36% of the first hit).")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double chainFalloff = 0.6D;

        @Config.Name("Shock Stun Base Ticks")
        @Config.Comment("Stun length (no attacks or item use, Slowness I speed) at duration 1.")
        @Config.RangeInt(min = 0, max = 200)
        public static int stunBaseTicks = 5;

        @Config.Name("Shock Stun Ticks Per Level")
        @Config.Comment("Extra stun ticks for each duration level above 1 (5 and 5 give 5, 10, 15, 20, 25 at levels 1 to 5).")
        @Config.RangeInt(min = 0, max = 100)
        public static int stunTicksPerLevel = 5;

        @Config.Name("Shock Stuns Wet Chained Targets")
        @Config.Comment("Chained targets that are wet are stunned too. The first target is always stunned.")
        public static boolean stunWetChained = true;

        @Config.Name("Shock Charges Creepers")
        @Config.Comment("A creeper hit by Shock becomes powered, as if struck by lightning, with no extra damage.")
        public static boolean chargeCreepers = true;

        @Config.Name("Shock Sound Volume")
        @Config.Comment("Volume scale for the Shock cast zap and hit crackle. 0 is silent.")
        @Config.RangeDouble(min = 0.0D, max = 2.0D)
        public static double soundVolume = 1.0D;

        @Config.Name("Enable Aegis Focus")
        @Config.RequiresMcRestart
        @Config.Comment("Registers the Aegis focus effect (a held, directional shield with a breakable damage pool) and its Auromancy research. Restart after change.")
        public static boolean enableAegisFocus = true;

        @Config.Name("Aegis Pool Per Level")
        @Config.Comment("Damage the Aegis shield can take per power level before it breaks (5 gives 5, 10, 15, 20, 25 at levels 1 to 5).")
        @Config.RangeInt(min = 1, max = 5)
        public static int aegisPoolPerLevel = 5;

        @Config.Name("Aegis Max Pool")
        @Config.Comment("Hard ceiling on the Aegis damage pool, whatever the level. Thaumic Augmentation's Void Shield goes up to 75.")
        @Config.RangeInt(min = 5, max = 25)
        public static int aegisMaxPool = 25;

        @Config.Name("Aegis Vis Per Interval")
        @Config.Comment("Vis billed at the start of every interval while the shield is held. The raise itself pays the first interval (the focus's own cost is this value times 5 in complexity), so every raise costs this much.")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public static double aegisVisPerInterval = 2.0D;

        @Config.Name("Aegis Interval Ticks")
        @Config.Comment("Ticks between vis bills while the shield is held (20 = once a second).")
        @Config.RangeInt(min = 5, max = 200)
        public static int aegisIntervalTicks = 20;

        @Config.Name("Aegis Raise Delay Ticks")
        @Config.Comment("Ticks after raising before Aegis blocks. Vanilla shields use 5; the pack's Responsive Shields mod sets 0.")
        @Config.RangeInt(min = 0, max = 20)
        public static int aegisRaiseDelayTicks = 0;

        @Config.Name("Aegis Break Lockout Ticks")
        @Config.Comment("After the shield breaks, focuses containing Aegis cannot be cast for this long (100 = 5 seconds). Other foci are unaffected.")
        @Config.RangeInt(min = 0, max = 1200)
        public static int aegisBreakLockoutTicks = 100;

        @Config.Name("Aegis Sound Volume")
        @Config.Comment("Volume scale for the Aegis raise, block and break sounds. 0 is silent.")
        @Config.RangeDouble(min = 0.0D, max = 2.0D)
        public static double aegisSoundVolume = 1.0D;

        @Config.Name("Aegis Uses Stamina Shield Cost")
        @Config.Comment("When true, a raised Aegis also pays the stamina shield-hold cost. Default false: it already pays vis.")
        public static boolean aegisUsesStaminaShieldCost = false;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_battlemage")
    public static class BattlemageConfig {
        @Config.Name("Enable Cultist Battlemage")
        @Config.RequiresMcRestart
        @Config.Comment("Registers the caster minibosses aqtweaks:cultist_battlemage (Tier 1), cultist_master_battlemage (Tier 2), cultist_swarm_mage and cultist_bombardier_mage. Requires Thaumcraft. Restart after change.")
        public static boolean enableBattlemage = true;

        @Config.Name("Battlemage Focus Damage Scale")
        @Config.Comment("Multiplies the power of every focus the Battlemage casts. 1.0 is the authored focus.")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double focusDamageScale = 1.0D;

        @Config.Name("Battlemage Focus Cooldown Scale")
        @Config.Comment("Multiplies every focus cooldown (natural cooldown max(5, (complexity/5)*(complexity/4)) ticks). Below 1 casts faster.")
        @Config.RangeDouble(min = 0.05D, max = 10.0D)
        public static double focusCooldownScale = 1.0D;

        @Config.Name("Battlemage Seek Players Only")
        @Config.Comment({
            "A Battlemage's Seek Hostiles projectiles, hostile Spell Bats and hostile clouds affect players only,",
            "ignoring the server PvP flag. Off restores stock Thaumcraft behavior for Battlemage spells."
        })
        public static boolean seekPlayersOnly = true;

        @Config.Name("Battlemage Seek Priority")
        @Config.Comment("Which player a Battlemage projectile or Spell Bat takes first: ATTACK_TARGET (the mob's current target), NEAREST or LOWEST_HEALTH.")
        public static String seekPriority = "ATTACK_TARGET";

        @Config.Name("Battlemage Touch Reach")
        @Config.Comment("Reach in blocks for a Touch focus (Knock Back) cast by a mob. Bolt keeps Thaumcraft's fixed 16 blocks.")
        @Config.RangeDouble(min = 1.0D, max = 8.0D)
        public static double touchReach = 3.0D;

        @Config.Name("Battlemage Melee Damage Scale")
        @Config.Comment("Multiplies the Battlemage's melee damage (the main-hand weapon's attributes already supply the base). 1.0 leaves it alone.")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double meleeDamageScale = 1.0D;

        @Config.Name("Battlemage Soul Sight Potion Fallback")
        @Config.Comment({
            "Gives each Battlemage the dynamicstealth:soulsight potion at spawn. Off by default: the preferred way is to list",
            "aqtweaks:cultist_battlemage, cultist_master_battlemage, cultist_swarm_mage and cultist_bombardier_mage under 'Natural Soul Sight' in config/dynamicstealth/1.12.2.116+.cfg (no icon, no per-spawn work).",
            "Turn this on only if the pack does not carry that line."
        })
        public static boolean soulSightPotion = false;

        @Config.Name("Battlemage Shield Enabled")
        @Config.Comment("Battlemages carry a faked runic shield (vanilla absorption: 16 points Tier 1, 28 Tier 2) that recharges and shows the player's rune burst on a hit. Off removes the shield.")
        public static boolean shieldEnabled = true;

        @Config.Name("Battlemage Shield Drains Aura")
        @Config.Comment("Each recharged shield point costs 1 vis from the chunk aura, as a player's runic shield does. Off by default: the mob pays nothing.")
        public static boolean shieldDrainsAura = false;

        @Config.Name("Battlemage Blink Enabled")
        @Config.Comment("Allows every Battlemage teleport (defensive, reposition, toward an ally). The stuck-in-a-wall escape is not affected.")
        public static boolean blinkEnabled = true;

        @Config.Name("Bypass Debug Log")
        @Config.Comment("Logs one AQTweaks-Bypass line per bypass decision (Battlemage and Praetor): the trigger, the outcome or why no blink was made. Off by default.")
        public static boolean bypassDebugLog = false;

        @Config.Name("Battlemage Roam Across Hazards")
        @Config.Comment("When idle (no target), the Battlemage blinks across pits, liquids and hazards to wander, within ai.roam.leashRadius of where it spawned and only with clear line of sight to the landing (never through a wall; that is the Rift's job).")
        public static boolean roamAcrossHazards = true;

        @Config.Name("Battlemage Rift Enabled")
        @Config.Comment("Allows the Battlemage to tunnel through a wall with a Rift (to escape, or to reach a player behind a wall).")
        public static boolean riftEnabled = true;

        @Config.Name("Allow Real Rift Holes")
        @Config.Comment("The Battlemage's Rift opens real temporary Thaumcraft holes (they close after a few seconds; a player still inside is stuck in the wall). Off: no block changes, the mage only teleports through.")
        public static boolean allowRealHoles = true;

        @Config.Name("Allow Mob Focus Block Placement")
        @Config.Comment("Fire and Frost foci cast by a Battlemage place fire, ice or snow blocks on the ground. Off by default so the mage cannot set the world alight; the damage still applies.")
        public static boolean allowMobFocusBlockPlacement = false;

        @Config.Name("Battlemage Max Move Speed")
        @Config.Comment("The most a Battlemage can move across the ground, in blocks per second. 4.3 is a player walking, 5.6 a player sprinting. Blinks, knockback and dodge hops are not limited. 0 turns the limit off.")
        @Config.RangeDouble(min = 0.0D, max = 30.0D)
        public static double maxMoveSpeed = 4.3D;

        @Config.Name("Battlemage Boss Bar")
        @Config.Comment("A boss bar for each Battlemage near a player (name and health; it changes colour per phase).")
        public static boolean bossBar = true;

        @Config.Name("Battlemage Cast Damage Cap Fraction")
        @Config.Comment("A single hit from a Battlemage (a focus effect or its blade) cannot take more than this share of the target's maximum health. 0 turns the cap off.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double castDamageCapFraction = 0.0D;

        @Config.Name("Battlemage Drops")
        @Config.Comment("The loot table, gear, bauble and focus drops of a player-killed Battlemage (plan 13). Off drops nothing of our own.")
        public static boolean drops = true;

        @Config.Name("Table Looting Chance Per Level")
        @Config.Comment("Looting adds this to each chance roll of the loot table (and 1 to its maximum count) per level.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double tableLootingChance = 0.05D;

        @Config.Name("Gear Extra Chance Per Looting")
        @Config.Comment("Chance per Looting level for one extra worn piece (at most 2 distinct pieces).")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double gearExtraChancePerLooting = 0.15D;

        @Config.Name("Bauble Extra Chance Per Looting")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double baubleExtraChancePerLooting = 0.15D;

        @Config.Name("Fixed Focus Drop Weight")
        @Config.Comment("Drop weight of the fixed-slot foci (Heal Self, Knock Back, Blink, Rift and the like).")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public static double fixedFocusDropWeight = 1.0D;

        @Config.Name("Rolled Focus Drop Weight")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public static double rolledFocusDropWeight = 3.0D;

        @Config.Name("High Tier Focus Drop Weight")
        @Config.Comment("Drop weight of the Tier 2 only foci.")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public static double highTierFocusDropWeight = 5.0D;

        @Config.Name("Battlemage Debug Log")
        @Config.Comment("Logs the loaded loadout and each cast to the server log.")
        public static boolean debug = false;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_thaumcraft")
    public static class ThaumcraftConfig {
        @Config.Name("Enable Sleep Warp Cleansing")
        @Config.Comment("Should sleeping in a bed clear a small amount of Thaumcraft warp?")
        public static boolean enableWarpCleansing = true;

        @Config.Name("Sleep Minimum Hours")
        @Config.Comment("In-game hours a player must have slept (bed to wake, counting Somnia fast-forward time) for the cleanse to apply. 1 hour = 1000 ticks. No morning or full-night requirement. 0 = any sleep that was recorded.")
        @Config.RangeInt(min = 0, max = 24)
        public static int sleepMinHours = 6;

        @Config.Name("Sleep Comfort Temporary Warp Clear")
        @Config.Comment("While sleeping, Somnia time-only fast-forward skips the player ticks that Comfort needs to clear temporary warp. When on, the skipped time is credited on waking at the player's current Homestead rate (2 / 3 / 6 progress per 30s scan, 12 progress clears 1 temporary warp). Time already covered by real player ticks is not counted twice.")
        public static boolean sleepComfortTempClear = true;

        @Config.Name("Clear Normal Warp")
        @Config.Comment("Should normal (sticky) warp be reduced on successful sleep?")
        public static boolean clearNormalWarp = true;

        @Config.Name("Normal Warp Reduction")
        @Config.Comment("Amount of normal (sticky) warp to clear per successful sleep")
        @Config.RangeInt(min = 0)
        public static int normalWarpReduction = 1;

        @Config.Name("Clear Temporary Warp")
        @Config.Comment("Should temporary warp be reduced on successful sleep? Default false: Somnia already ticks TC decay and Comfort Homestead.")
        public static boolean clearTempWarp = false;

        @Config.Name("Temporary Warp Reduction")
        @Config.Comment("Amount of temporary warp to clear per successful sleep")
        @Config.RangeInt(min = 0)
        public static int tempWarpReduction = 2;

        @Config.Name("Enable Sleep Chat Message")
        @Config.Comment("Should players receive a chat message informing them that their mind feels clearer upon waking up?")
        public static boolean enableChatMessage = true;

        @Config.Name("Sleep Chat Message Text")
        @Config.Comment("The text of the message sent to players when their warp is reduced by sleeping")
        public static String chatMessageText = "\u00a75You wake up feeling refreshed, and the whispers in your mind grow quieter...\u00a7r";

        @Config.Name("Enable Dimension Entry Warp")
        @Config.Comment("Should players gain warp when entering a new dimension for the first time?")
        public static boolean enableDimensionWarp = true;

        @Config.Name("Dimension Entry Normal Warp")
        @Config.Comment("Amount of normal (sticky) warp gained when entering a new dimension for the first time")
        @Config.RangeInt(min = 0)
        public static int dimensionNormalWarp = 5;

        @Config.Name("Dimension Entry Temporary Warp")
        @Config.Comment("Amount of temporary warp gained when entering a new dimension for the first time")
        @Config.RangeInt(min = 0)
        public static int dimensionTempWarp = 5;

        @Config.Name("Dimension Chat Message Text")
        @Config.Comment("The text of the message sent to players when they gain warp from entering a new dimension")
        public static String dimensionChatMessageText = "\u00a75Entering this strange new dimension fills your mind with ancient whispers...\u00a7r";

        @Config.Name("Dimension Entry Sound")
        @Config.Comment("The sound registry name to play when the player gains warp from entering a new dimension. Leave empty to play no sound.")
        public static String dimensionEntrySound = "thaumcraft:whispers";

        @Config.Name("Dimension Entry Sound Volume")
        @Config.Comment("The volume of the sound played when entering a new dimension. Higher values increase sound reach and loudness.")
        @Config.RangeDouble(min = 0.0, max = 10.0)
        public static float dimensionEntrySoundVolume = 3.0F;

        @Config.Name("Enable Villager Kill Warp")
        @Config.Comment("A player who kills a villager (or another listed victim) gains permanent, sticky and temporary warp. Only the player's own damage counts (melee, arrows, spells they fired); a golem or pet kill does not, and fake players and creative mode are ignored.")
        public static boolean enableVillagerKillWarp = true;

        @Config.Name("Villager Kill Victim Entities")
        @Config.Comment("Entity registry names that count as a villager for the kill warp.")
        public static String[] villagerKillVictims = new String[] {"minecraft:villager", "traders:wandering_trader"};

        @Config.Name("Villager Kill Permanent Warp")
        @Config.Comment("Permanent warp gained per villager kill (not cleared by sleep or Comfort).")
        @Config.RangeInt(min = 0, max = 100)
        public static int villagerKillPermanentWarp = 1;

        @Config.Name("Villager Kill Normal Warp")
        @Config.Comment("Sticky (normal) warp gained per villager kill (cleared by sleeping).")
        @Config.RangeInt(min = 0, max = 100)
        public static int villagerKillNormalWarp = 2;

        @Config.Name("Villager Kill Temporary Warp")
        @Config.Comment("Temporary warp gained per villager kill.")
        @Config.RangeInt(min = 0, max = 100)
        public static int villagerKillTempWarp = 3;

        @Config.Name("Count Baby Villagers")
        @Config.Comment("Whether killing a baby villager gives the warp.")
        public static boolean villagerKillCountBabies = true;

        @Config.Name("Villager Kill Message Cooldown Seconds")
        @Config.Comment("The sound and chat line play at most once per player in this many seconds. The warp itself is never skipped, so every kill counts.")
        @Config.RangeInt(min = 0, max = 3600)
        public static int villagerKillMessageCooldownSeconds = 30;

        @Config.Name("Villager Kill Sound")
        @Config.Comment("The sound registry name to play on a villager kill. Leave empty for no sound.")
        public static String villagerKillSound = "thaumcraft:whispers";

        @Config.Name("Villager Kill Sound Volume")
        @Config.Comment("The volume of the villager kill sound.")
        @Config.RangeDouble(min = 0.0, max = 10.0)
        public static float villagerKillSoundVolume = 2.0F;

        @Config.Name("Villager Kill Chat Message Text")
        @Config.Comment("The chat line sent to the killer. Leave empty for none.")
        public static String villagerKillChatMessageText = "§5Spilled blood is not forgotten. Something in the dark turns its attention toward you...§r";

        @Config.Name("Enable Mana Repair")
        @Config.Comment("Mana-Weave infusion (Thaumcraft + Botania): the recipe, and tagged items repairing from the carrier's Botania mana at one point per tick. Needs a restart to add or remove the recipe. Items keep their tag.")
        public static boolean enableManaRepair = true;

        @Config.Name("Enable Mana Repair Damage Mitigation")
        @Config.Comment("Mana-Weave items pay durability damage with mana first (60 per tool point, 70 per armor point at multiplier 1), as Botania's Manasteel gear does.")
        public static boolean enableManaRepairMitigation = true;

        @Config.Name("Mana Repair Cost Multiplier")
        @Config.Comment("Scales Botania's prices (120 tool / 140 armor per repaired point, 60 / 70 per damage point). 1.0 matches Botania. 0 makes repair and protection free.")
        @Config.RangeDouble(min = 0.0, max = 100.0)
        public static double manaRepairCostMultiplier = 1.0D;

        @Config.Name("Enable Warp Exposure")
        @Config.Comment("Should players slowly accumulate temporary warp over time when exposed to certain environments?")
        public static boolean enableExposureWarp = true;

        @Config.Name("Exposure Tick Seconds")
        @Config.Comment("How often (real seconds) the exposure pass runs. Progress and grants only happen on this interval.")
        @Config.RangeInt(min = 1, max = 3600)
        public static int exposureTickSeconds = 30;

        @Config.Name("Exposure Grant Seconds")
        @Config.Comment("Seconds banked on the winning source before granting that source's temporary warp.")
        @Config.RangeInt(min = 1, max = 36000)
        public static int exposureGrantSeconds = 300;

        @Config.Name("Exposure Dimension Grants")
        @Config.Comment({
            "Dimensions that grant temporary warp from lingering, with grant amount G (not seconds).",
            "Format: dimension_id=G",
            "Every Exposure Grant Seconds, the matching source with the highest G is banked."
        })
        public static String[] exposureDimensionGrants = new String[] {
            "-1=7",
            "1=9",
            "4=6",
            "7=5",
            "20=8",
            "17=6",
            "10=7",
            "14676=10",
            "424=6"
        };

        @Config.Name("Enable Deep Underground Exposure")
        @Config.Comment("Should players slowly accumulate temporary warp while underground (upper and deep Y bands)?")
        public static boolean enableUndergroundExposure = true;

        @Config.Name("Underground Y Max")
        @Config.Comment("Inclusive max Y for the upper underground band.")
        @Config.RangeInt(min = -256, max = 256)
        public static int exposureUndergroundYMax = 30;

        @Config.Name("Underground Y Min")
        @Config.Comment("Inclusive min Y for the upper underground band. Y below this is the deep band.")
        @Config.RangeInt(min = -256, max = 256)
        public static int exposureUndergroundYMin = -20;

        @Config.Name("Underground Exposure Max Light")
        @Config.Comment({
            "Underground exposure (both Y bands) only counts while the light at the player's head is at or below this.",
            "Combined block and sky light, as mob spawning uses. 15 turns the darkness gate off."
        })
        @Config.RangeInt(min = 0, max = 15)
        public static int exposureUndergroundMaxLight = 6;

        @Config.Name("Underground Exposure Warp")
        @Config.Comment("Temporary warp G for the upper underground band (Y Min through Y Max).")
        @Config.RangeInt(min = 0)
        public static int exposureUndergroundWarp = 5;

        @Config.Name("Deep Underground Exposure Warp")
        @Config.Comment("Temporary warp G for Y strictly below Underground Y Min.")
        @Config.RangeInt(min = 0)
        public static int exposureDeepUndergroundWarp = 6;

        @Config.Name("Enable Dungeon Exposure")
        @Config.Comment("Should players slowly accumulate temporary warp while inside a Roguelike Dungeon?")
        public static boolean enableDungeonExposure = true;

        @Config.Name("Dungeon Exposure Warp")
        @Config.Comment("Temporary warp G while inside a Roguelike Dungeon.")
        @Config.RangeInt(min = 0)
        public static int exposureDungeonWarp = 4;

        @Config.Name("Enable Exposure Sound")
        @Config.Comment("Should a sound effect play when temporary warp is gained from environmental exposure?")
        public static boolean enableExposureSound = true;

        @Config.Name("Exposure Sound Effect")
        @Config.Comment("The sound registry name to play when temporary warp is gained from environmental exposure. Default: thaumcraft:whispers")
        public static String exposureSoundEffect = "thaumcraft:whispers";

        @Config.Name("Exposure Sound Volume")
        @Config.Comment("The volume of the sound played when temporary warp is gained from environmental exposure. Higher values increase sound reach and loudness.")
        @Config.RangeDouble(min = 0.0, max = 10.0)
        public static float exposureSoundVolume = 2.0F;

        @Config.Name("Enable Infernal Furnace Gated Metals")
        @Config.Comment("Infernal Furnace smelts the furnace-gated ores and dusts and may add nugget / Rare Earth bonuses for those ores. Off leaves the CraftTweaker furnace removals in place, and the Infernal Furnace destroys those stacks.")
        public static boolean enableInfernalFurnaceGatedMetals = true;

        @Config.Name("Enable Deep Vis Crystals")
        @Config.Comment("Seed Thaumcraft vis crystal clusters on cave surfaces below Y 0 in new Overworld chunks. Off leaves Thaumcraft's own surface pass unchanged. Also skipped when Thaumcraft's generateCrystals is off.")
        public static boolean enableDeepVisCrystals = true;

        @Config.Name("Deep Crystal Min Y")
        @Config.Comment("Inclusive lowest Y for a deep crystal cluster centre. Bedrock at the Depths floor is solid, so crystals still only attach in air that touches rock.")
        @Config.RangeInt(min = -256, max = 256)
        public static int deepCrystalMinY = -60;

        @Config.Name("Deep Crystal Max Y")
        @Config.Comment("Inclusive highest Y for a deep crystal cluster centre.")
        @Config.RangeInt(min = -256, max = 256)
        public static int deepCrystalMaxY = -1;

        @Config.Name("Deep Crystal Density Scale")
        @Config.Comment("Multiplies Thaumcraft's crystal attempt count (8 * oreDensity/100) and size budget (64 * oreDensity/100) for the deep band. 1.0 matches the surface pass's per-chunk budget. 0 disables placement.")
        @Config.RangeDouble(min = 0.0, max = 8.0)
        public static float deepCrystalDensityScale = 1.0F;

        @Config.Name("Portable Vis Battery Charge")
        @Config.Comment("A broken Vis Battery drops (and middle-click picks) an item that keeps its charge as item damage 0 to 10; placing it restores the charge. Off drops an empty battery as Thaumcraft does. Item subtypes stay on either way so different charges never merge.")
        public static boolean portableVisBatteryCharge = true;

        @Config.Name("Vis Battery Charge Tooltip")
        @Config.Comment("Client: show 'Stored vis: N/10' on a charged Vis Battery item.")
        public static boolean visBatteryChargeTooltip = true;

        @Config.Name("Charged Battery Model")
        @Config.Comment("Client: charged Vis Battery items use the block's charge texture variants. Off keeps the empty icon for every charge. Read at model registration, so a restart is needed.")
        public static boolean chargedBatteryModel = false;

        @Config.Name("Creative Charged Batteries")
        @Config.Comment("List a fully charged Vis Battery beside the empty one in the creative tab.")
        public static boolean creativeChargedBatteries = false;

        @Config.Name("Enable Scorching Desert Fix")
        @Config.Comment("ThaumcraftFix grants the 'scorching desert' research (m_finddesert) in any HOT biome (savanna, mesa, jungle, Nether). When on, only hot + dry + sandy biomes count (vanilla deserts, Atum, BOP deserts), never Nether, wet, jungle or swamp. Needs ThaumcraftFix.")
        public static boolean enableScorchingDesertFix = true;

        @Config.Name("Scorching Desert Excludes Savanna")
        @Config.Comment("When true, biomes also tagged SAVANNA (BOP Outback, Lush Desert, Xeric Shrubland) do not count as scorching desert.")
        public static boolean scorchingDesertExcludeSavanna = false;

        @Config.Name("Deep Down Max Y")
        @Config.Comment("Thaumcraft's m_deepdown research is granted below this Y (Thaumcraft's own value is 10). Applies to Thaumcraft and to ThaumcraftFix together. Still needs UNLOCKAUROMANCY@1 known and @2 not, as in Thaumcraft.")
        @Config.RangeInt(min = -64, max = 255)
        public static int deepDownMaxY = 20;

        @Config.Name("Enable Deeper Trigger")
        @Config.Comment("Grants the m_aq_deeper research flag in the Overworld at or below Deeper Max Y. Not gated by any research.")
        public static boolean enableDeeperTrigger = true;

        @Config.Name("Deeper Max Y")
        @Config.RangeInt(min = -64, max = 255)
        public static int deeperMaxY = -30;

        @Config.Name("Enable Biome Group Triggers")
        @Config.Comment("Grants a m_aq_* research flag the first time a player stands in each enabled biome group (checked every 10 s). Flags do nothing by themselves; a research can list them under required_research.")
        public static boolean enableBiomeGroupTriggers = true;

        @Config.Name("Enabled Biome Groups")
        @Config.Comment("Biome group ids to grant: arctic, jungle, mountain, swamp, badlands, boreal, fungal, magical, spooky, plains, forest. Groups overlap; each flag is granted once. The desert is the fixed m_finddesert.")
        public static String[] enabledBiomeGroups = new String[] {"arctic", "jungle", "mountain", "swamp", "badlands", "boreal", "fungal", "magical", "spooky", "plains", "forest"};

        @Config.Name("Biome Group Excluded Dimensions")
        @Config.Comment("Dimension ids where biome groups never grant (the Aether is treated like the Nether: it only grants its dimension flag).")
        public static int[] biomeGroupExcludedDimensions = new int[] {4};

        @Config.Name("Dimension Triggers")
        @Config.Comment("Format: dimension_id=research_flag. The flag is granted the first time a player is in that dimension. The Nether and End are covered by Thaumcraft (m_hellandback, m_endoftheworld).")
        public static String[] dimensionTriggers = new String[] {
                "4=m_aq_dim_aether", "7=m_aq_dim_twilight", "10=m_aq_dim_beneath", "17=m_aq_dim_atum",
                "20=m_aq_dim_betweenlands", "424=m_aq_dim_aurorian", "14676=m_aq_dim_emptiness"};
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_bewitchment")
    public static class BewitchmentConfig {
        @Config.Name("Ritual Warp List")
        @Config.Comment({
            "List of Bewitchment ritual registry names that should grant Thaumcraft warp upon completion.",
            "Format: registry_name=normal,temporary,permanent (permanent is optional and defaults to 0)"
        })
        public static String[] ritualWarpList = new String[] {
            "bewitchment:conjure_imp=1,3",
            "bewitchment:conjure_demon=2,5,1",
            "bewitchment:conjure_baphomet=5,15,2",
            "bewitchment:conjure_leonard=5,15,2",
            "bewitchment:lesser_hellmouth=2,5",
            "bewitchment:hellmouth=3,8",
            "bewitchment:greater_hellmouth=4,10,1",
            "bewitchment:sowing_salt=2,4",
            "bewitchment:drought=2,4",
            "bewitchment:hungry_flames=2,4",
            "bewitchment:conjure_wither=3,6"
        };

        @Config.Name("Enable Canon Silver")
        @Config.Comment("Make the pack's canon silver count as Bewitchment silver (silver weakness damage and armor): the Embers silver tools and Metallurgy silver armor below are added to Bewitchment's silver sets at post-init.")
        public static boolean enableCanonSilver = true;

        @Config.Name("Canon Silver Tools")
        @Config.Comment("Item registry ids added to Bewitchment's silver tool set.")
        public static String[] canonSilverTools = new String[] {
            "embers:axe_silver", "embers:hoe_silver", "embers:pickaxe_silver", "embers:shovel_silver", "embers:sword_silver"
        };

        @Config.Name("Canon Silver Armor")
        @Config.Comment("Item registry ids added to Bewitchment's silver armor set.")
        public static String[] canonSilverArmor = new String[] {
            "metallurgy:silver_helmet", "metallurgy:silver_chestplate", "metallurgy:silver_leggings", "metallurgy:silver_boots"
        };
    }

    /**
     * The one supported Depths floor. {@code MixinCaveNoiseGenerator}'s vertical bands are hand
     * calibrated to it, so this is a constant rather than a knob.
     */
    public static final int DEPTHS_FLOOR_Y = -64;

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_depths", category = "")
    public static class DepthsModuleConfig {

        @Config.Name("General")
        @Config.Comment("Core Depths Update compatibility")
        public static final General general = new General();

        @Config.Name("Client")
        @Config.Comment("Client-only visuals for negative Y")
        public static final Client client = new Client();

        @Config.Name("Compatibility")
        @Config.Comment("Per-mod negative-Y hooks")
        public static final Compatibility compatibility = new Compatibility();

        public static class General {
            @Config.Name("Enable Depths Module")
            @Config.Comment("Should negative Y-level compatibility enhancements be enabled for Depths Update?")
            public boolean enableDepthsModule = true;

            @Config.Name("Minimum World Y Elevation")
            @Config.Comment({
                "The minimum Y coordinate boundary of the world. PINNED to -64 and not tunable.",
                "The Depths cave bands (lower cavern, lava level, decor) are calibrated to a -64",
                "floor, so any other value produces a mismatched or out-of-range carve. Edits to",
                "this key are clamped back to -64 on load."
            })
            @Config.RangeInt(min = DEPTHS_FLOOR_Y, max = DEPTHS_FLOOR_Y)
            public int minWorldY = DEPTHS_FLOOR_Y;

            @Config.Name("Better Depths Caves")
            @Config.Comment("Enable AQTweaks Depths cave generation (BC-style upper tunnels, chambers, lower deep, sparse shafts, Y0 mouths into +Y Better Caves). Affects new chunks only. When false, AQTweaks skips that carve path.")
            public boolean enableBetterDepthsCaves = true;

            @Config.Name("Enable Quark Speleothems")
            @Config.Comment("Place Quark speleothem clusters in the lower cavern primer (new chunks only). Skipped if Quark is not loaded. Does not replace Deepslate columns, spikes, or bridges.")
            public boolean enableQuarkSpeleothems = true;

            @Config.Name("Enable HeightManager Cache")
            @Config.Comment("Use a dimension-indexed array table for Depths Update HeightManager.get(int) and isExtended(int) so hot world/chunk/light paths avoid boxing and map lookups.")
            public boolean heightCacheEnabled = true;

            @Config.Name("Verify HeightManager Cache")
            @Config.Comment("Dev-only verification: compare every HeightCache lookup against the original HeightManager map and log the first mismatch. Off by default.")
            public boolean heightCacheVerify = false;

            @Config.Name("Verify Upper Tunnel Noise")
            @Config.Comment("Dev-only verification: recompute every Upper Tunnel column with the original unskipped noise sampling and log the first mismatch ([AQ-VERIFY]). Roughly doubles that cost. Off by default.")
            public boolean verifyUpperTunnelNoise = false;

            @Config.Name("Bulk Template Relight")
            @Config.Comment("While a large Template paste runs (Dungeon Additions High City and other big structures), record the per-block Chunk.relightBlock and World.checkLight calls and run them once per column when the paste returns. Cuts the lighting cost of a paste from tens of seconds to a fraction. New chunks only.")
            public boolean bulkTemplateRelight = true;

            @Config.Name("Bulk Template Relight Min Volume")
            @Config.Comment("Template bounding-box volume (x*y*z) at or above which Bulk Template Relight applies. Default 4096 (16x16x16).")
            @Config.RangeInt(min = 1, max = 1000000)
            public int bulkTemplateRelightMinVolume = 4096;

            @Config.Name("Defer Template Relight")
            @Config.Comment("Queue the Bulk Template Relight replay and drain it over later ticks with the Chunk Steward pacing slice instead of inside the paste tick. Chunks near a player are replayed at once; pending work for a chunk runs before that chunk is saved. Needs Bulk Template Relight.")
            public boolean deferTemplateRelight = true;

            @Config.Name("Defer Template Relight Max Slice Ms")
            @Config.Comment("Most milliseconds of deferred template relight per server tick at 20 TPS, capped by Chunk Steward headroom. A floor of two units per tick always runs. 0 leaves only the floor.")
            @Config.RangeDouble(min = 0.0, max = 50.0)
            public double deferTemplateRelightMaxSliceMs = 15.0;

            @Config.Name("Defer Template Relight Near Chunks")
            @Config.Comment("A paste touching a chunk within this many chunks of a player is a priority batch: it drains first, with Defer Template Relight Near Slice Ms.")
            @Config.RangeInt(min = 0, max = 16)
            public int deferTemplateRelightNearChunks = 4;

            @Config.Name("Defer Template Relight Near Slice Ms")
            @Config.Comment("Most milliseconds of deferred template relight per server tick for a priority (near-player) batch, capped by Chunk Steward headroom. Default 40.")
            @Config.RangeDouble(min = 0.0, max = 50.0)
            public double deferTemplateRelightNearSliceMs = 40.0;

            @Config.Name("Defer Template Relight Immediate Chunks")
            @Config.Comment("Columns in chunks within this many chunks of a player are relit at once in the paste tick, because the player can see them. -1 turns the immediate replay off. Default 1.")
            @Config.RangeInt(min = -1, max = 8)
            public int deferTemplateRelightImmediateChunks = 1;

            @Config.Name("Defer Template Relight Max Age Ticks")
            @Config.Comment("A deferred paste still pending after this many ticks is flushed at once. Default 6000 (5 minutes).")
            @Config.RangeInt(min = 20, max = 72000)
            public int deferTemplateRelightMaxAgeTicks = 6000;

            @Config.Name("Pace Chunk Gap Recheck")
            @Config.Comment("Vanilla Chunk.onTick rechecks every flagged skylight column of a chunk in one call on the server; a big structure paste flags dozens of chunks and one tick ran 18 s. When on, the server rechecks one column per call (as the client does) and skips the call when the shared Chunk Steward slice is spent; the flags stay set and work resumes next tick. New chunks and pastes only.")
            public boolean paceChunkGapRecheck = true;

            @Config.Name("Gap Recheck Max Slice Ms")
            @Config.Comment("Most milliseconds of skylight gap recheck per server tick at 20 TPS for chunks away from players, capped by Chunk Steward headroom. A floor of 2 columns per tick always runs.")
            @Config.RangeDouble(min = 0.0, max = 50.0)
            public double gapRecheckMaxSliceMs = 10.0;

            @Config.Name("Gap Recheck Near Slice Ms")
            @Config.Comment("Slice for chunks within Gap Recheck Near Chunks of a player, so visible light settles first.")
            @Config.RangeDouble(min = 0.0, max = 50.0)
            public double gapRecheckNearSliceMs = 30.0;

            @Config.Name("Gap Recheck Near Chunks")
            @Config.Comment("Chunks within this distance of a player use the near slice.")
            @Config.RangeInt(min = 0, max = 16)
            public int gapRecheckNearChunks = 3;
        }

        public static class Client {
            @Config.Name("Deep Cave Fog")
            @Config.Comment("When below Y = 0 in the Overworld, apply dark gray fog starting about 32 blocks from the camera. Client-only. Skipped in water/lava.")
            public boolean deepCaveFog = true;

            @Config.Name("Hide Skybox Below Y 0")
            @Config.Comment("When below Y = 0 in the Overworld, skip rendering the skybox (sun, moon, stars, sky dome). Client-only.")
            public boolean hideSkyBelowZero = true;
        }

        public static class Compatibility {
            @Config.Name("Enable Astral Illuminator Negative Y")
            @Config.Comment("Astral Sorcery Cave Illuminator: search and place flares below Y 0 down to Minimum World Y, within Astral Illuminator Depth Limit of the tile. Off restores stock (layers 1 to tileY-7, nothing below Y 0).")
            public boolean enableAstralIlluminatorNegativeY = true;

            @Config.Name("Astral Illuminator Depth Limit")
            @Config.Comment("How many blocks below the illuminator its search reaches (down to Minimum World Y at most), so a deeper cave needs a second illuminator lower down. 0 is stock: every layer from Y 1 up to 7 below the tile. Only used while Enable Astral Illuminator Negative Y is on.")
            @Config.RangeInt(min = 0, max = 320)
            public int astralIlluminatorDepthLimit = 60;

            @Config.Name("Enable CoFH World Negative Y")
            @Config.Comment("Should CoFH World features evaluate and place blocks below Y = 0 down to Minimum World Y?")
            public boolean enableCoFHNegativeY = true;

            @Config.Name("Enable Better Caves Negative Y")
            @Config.Comment("Should YUNG's Better Caves -Y compatibility hooks run (e.g. surface altitude utils)? Separate from Better Depths Caves generation.")
            public boolean enableBetterCavesNegativeY = true;

            @Config.Name("Adjust Better Caves Bedrock Height")
            @Config.Comment({
                "Should YUNG's Better Caves bedrock flattening pass be cancelled? Better Caves",
                "flattens bedrock at Y 0-4, which would seal the Y0 breach mouths into the Depths.",
                "Nothing is shifted down — the Depths bedrock floor is laid at Minimum World Y by",
                "the Depths carve instead."
            })
            public boolean adjustBetterCavesBedrock = true;

            @Config.Name("Enable Recurrent Complex Negative Y")
            @Config.Comment("Should Recurrent Complex Volts placement rays scan below Y = 0 down to Minimum World Y?")
            public boolean enableRecurrentComplexNegativeY = true;
        }
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_rtg", category = "")
    public static class RtgModuleConfig {
        @Config.Name("Surface")
        @Config.Comment("RTG surface height and structure placement tweaks")
        public static final Surface surface = new Surface();
    }

    public static class Surface {
        @Config.Name("Enable RTG Village Terrain Smoothing")
        @Config.Comment("Flatten RTG land under village components (well, roads, houses) with a 12-block hard pad around each. Overlapping pads are the village plate. Never fill ocean or river biomes.")
        public boolean enableVillageSmoothing = true;

        @Config.Name("Village Component Pad")
        @Config.Comment("Full-plate radius around each land component (well, roads, houses, RC). Overlapping pads form the village footprint. Default 12.")
        @Config.RangeInt(min = 0, max = 64)
        public int villageComponentPad = 12;

        @Config.Name("Village Edge Falloff")
        @Config.Comment("Blocks of Hermite slope beyond the component pad, back to raw RTG. 0 = hard pad edge. Existing cfg with 48 stays 48 until changed.")
        @Config.RangeInt(min = 0, max = 256)
        public int villageEdgeFalloff = 12;

        @Config.Name("Village Water Bank")
        @Config.Comment("Blocks of slope from the plate down to water or shore. 0 = old vertical cutoff at the waterline.")
        @Config.RangeInt(min = 0, max = 64)
        public int villageWaterBank = 16;

        @Config.Name("Village Plate Depth")
        @Config.Comment("How many blocks below the plate height the seal refills (the plate is this deep). Caves and ravines below that stay open under villages. Never deeper than Village Plate Min Y.")
        @Config.RangeInt(min = 1, max = 255)
        public int villagePlateDepth = 15;

        @Config.Name("Village Plate Min Y")
        @Config.Comment("Lowest Y the village plate seal may refill, whatever the depth. The seal runs from max(Min Y, plate height - Plate Depth) up to the plate height, never lower than Y1 and never above the plate. 1 = no floor.")
        @Config.RangeInt(min = 1, max = 255)
        public int villagePlateMinY = 50;

        @Config.Name("Village Ocean Wall")
        @Config.Comment("Stone brick wall with a brick top on plate columns that drop 2+ blocks to non-plate ground or to water across a chunk edge. Level rims and yards keep the biome top.")
        public boolean villageOceanWall = true;

        @Config.Name("Spawn Structure Enabled")
        @Config.Comment("New worlds only: when an Overworld is created, find a dry site near the first spawn guess (the Dry World Spawn Far Radius, else Dry World Spawn Radius), level a rounded village-style plate there, paste the Recurrent Complex structure named below, and put the world spawn beside its Waystone. Worlds that already exist are not changed.")
        public boolean spawnStructureEnabled = true;

        @Config.Name("Spawn Structure File")
        @Config.Comment("Recurrent Complex structure id to paste at the world spawn (a file in structures/active or structures/inactive without the .rcst). Its size and Waystone cell are the ArcanaSpawn measurements, so only change this to a structure of the same layout.")
        public String spawnStructureFile = "ArcanaSpawn";

        @Config.Name("Spawn Site Corner Radius")
        @Config.Comment("Corner radius of the rounded plate under the spawn structure. 0 = square corners with a Euclidean pad (village behaviour). Clamped so the structure corners stay on the plate (at most 3.4 x Village Component Pad).")
        @Config.RangeInt(min = 0, max = 41)
        public int spawnSiteCornerRadius = 24;

        @Config.Name("Spawn Structure Plate Y")
        @Config.Comment("World Y of the structure ground layer. 0 = the median terrain height under the site, at least the village minimum well height.")
        @Config.RangeInt(min = 0, max = 240)
        public int spawnStructurePlateY = 0;

        @Config.Name("Village Shore Smooth")
        @Config.Comment("Open 1-block sand jetties off the coastal plate and close 1-block notches. Houses and roads stay plated.")
        public boolean villageShoreSmooth = true;

        @Config.Name("Village Shore Smooth Radius")
        @Config.Comment("Chebyshev kernel for shore opening. 1 = default. 0 = no opening (hole fill still uses Village Shore Close Ocean).")
        @Config.RangeInt(min = 0, max = 2)
        public int villageShoreSmoothRadius = 1;

        @Config.Name("Village Shore Close Ocean")
        @Config.Comment("Fill 1-block ocean/river notches inside the hard pad (cardinal-enclosed or 7 of 8 land neighbors). Not a pier into open water.")
        public boolean villageShoreCloseOcean = true;

        @Config.Name("Village Plate Slope")
        @Config.Comment("Inside the village box: 0 = fully flat plate at the box-average height. 30 = allow at most 1 block of height change per 30 blocks from the plate center.")
        @Config.RangeInt(min = 0, max = 256)
        public int villagePlateSlopeBlocks = 0;

        @Config.Name("Skip Water Village Pieces")
        @Config.Comment("If a village house, Recurrent Complex building, waystone, shrine, or path would touch river, ocean, or flooded water, skip it and retry inland. Paths that still touch ocean/river or are mostly lake after retry are omitted. Swamp and other non-ocean water under the pad is filled up to plate Y.")
        public boolean skipWaterVillagePieces = true;

        @Config.Name("Village Water Retry Distance")
        @Config.Comment("How far (blocks) to walk inland when retrying a water village piece (street, then toward the well). 0 = skip only, no retry.")
        @Config.RangeInt(min = 0, max = 48)
        public int villageWaterRetryDistance = 32;

        @Config.Name("Village Min Building Count")
        @Config.Comment("Minimum number of buildings a village attempts to layout. If vanilla layout finishes with fewer buildings and there is dry land available within the 112-block radius, roads and paths are expanded from open ends to layout more buildings. 0 disables expansion.")
        @Config.RangeInt(min = 0, max = 50)
        public int villageMinBuildingCount = 10;

        @Config.Name("Village Path Retry Cap")
        @Config.Comment("How many wet paths one village may slide along their own line. Further wet paths are left out. 0 leaves every wet path out. Buildings use the inland search and do not count toward this.")
        @Config.RangeInt(min = 0, max = 16)
        public int villagePathRetryCap = 3;

        @Config.Name("Village Road Gravel Blocks")
        @Config.Comment("After paste, village road columns on BOP loamy, sandy, and silty grass/dirt turn into the matching BOP grass path. Other variants or configured blocks here become gravel. Vanilla grass still becomes a grass path, sand still becomes gravel, and river bridges are unchanged.")
        public String[] villageRoadGravelBlocks = new String[] {
                "biomesoplenty:grass",
                "biomesoplenty:dirt"
        };

        @Config.Name("Village River Bridges")
        @Config.Comment("Keep a village path that crosses a river (not ocean) when both ends are dry and each water run is at most Village Bridge Max Span. The path becomes a stone brick bridge at plate height with cobblestone wall rails and piers. False = omit river paths.")
        public boolean villageRiverBridges = true;

        @Config.Name("Village Bridge Require Both Ends")
        @Config.Comment("After a village is laid out, keep a wet road only as a bridge joining two village plates that each hold a structure and are reachable from the well; drop the others (ocean arms, bridges into open water or onto a bare bank) and the pieces joined only through them. False keeps every bridge that passes the river test.")
        public boolean villageBridgeRequireBothEnds = true;

        @Config.Name("Village Bridge Max Span")
        @Config.Comment("Longest water run (blocks along the path) a village bridge may cross.")
        @Config.RangeInt(min = 1, max = 48)
        public int villageBridgeMaxSpan = 16;

        @Config.Name("Reject Coastal Village Starts")
        @Config.Comment("Veto a village only if the well is ocean/river (or RTG river) and there is no dry land within Village Water Retry Distance. Land wells too close to ocean still fail Village Coast Buffer. Dry land below Village Min Well Height is kept and raised. Nearby river does not cancel a dry well.")
        public boolean rejectCoastalVillageStarts = true;

        @Config.Name("Village Min Well Height")
        @Config.Comment("Dry village wells and lake/flood plate floors use at least this Y. River/ocean columns are never filled. Vanilla sea level is 63.")
        @Config.RangeInt(min = 1, max = 255)
        public int villageMinWellHeight = 64;

        @Config.Name("Village Coast Buffer")
        @Config.Comment("Chebyshev blocks around a dry land well. Veto if ocean-like is closer than this. Nearby river does not cancel. Distance at or beyond this is allowed. 0 = well column only.")
        @Config.RangeInt(min = 0, max = 128)
        public int villageCoastBuffer = 16;

        @Config.Name("Enable Village Bounding Box Detection")
        @Config.Comment("Treat the flatten plate (Village Component Pad plus Village Edge Falloff around land boxes, including kept roads and yards) as Village for isInsideStructure / InControl. Y is well-shaft floor through plate plus Village Box Height. New villages also save that volume as extra Village.dat pieces.")
        public boolean enableVillageBoxDetection = true;

        @Config.Name("Village Box XZ Pad")
        @Config.Comment("Swamp dock-approach slope radius for flatten only. Detection uses Village Component Pad, not this value.")
        @Config.RangeInt(min = 0, max = 64)
        public int villageBoxXZPad = 8;

        @Config.Name("Village Box Height")
        @Config.Comment("Blocks above the pad surface that still count as Village. Floor is the well shaft (about 11-14 below the plate). Existing cfg with 32 stays 32 until changed.")
        @Config.RangeInt(min = 0, max = 256)
        public int villageBoxHeight = 32;

        @Config.Name("Enable Village Relight")
        @Config.Comment("After village pieces paste in a chunk, re-check block light at torches and other sources so lamps actually light the plate. Does not change blocks.")
        public boolean enableVillageRelight = true;

        @Config.Name("Enable Deferred Relight")
        @Config.Comment("Any server-side light check skipped because the surrounding chunks were not loaded (structures placed during chunk generation: villages, monuments, shrines) is queued and retried once they load, so torches and lanterns in newly generated chunks light without a manual update. Bounded queue, new chunks only. Applies to every dimension. Restart after change.")
        public boolean enableDeferredRelight = true;

        @Config.Name("Deferred Relight Debug")
        @Config.Comment("Once a minute per world, log how many light emitters were lit at placement, queued, retried and lit, expired unlit, or dropped on overflow, with a few coordinates ([AQ-RELIGHT] in latest.log). Also logs how many of those ticks were full TPS and the average slice granted. Off by default; turn on only while diagnosing unlit torches and lanterns in new chunks.")
        public boolean deferredRelightDebug = false;

        @Config.Name("Deferred Relight Max Slice Ms")
        @Config.Comment("At 20 TPS, near-player deferred relight may use up to this many milliseconds of average headroom per server tick, shared by every dimension. Not raised when headroom is smaller. Below 20 TPS the slice is remaining time against 40 ms, and under half load factor it is 0. The 4-check near floor still runs. 0 disables the timed slice and leaves the floors.")
        @Config.RangeDouble(min = 0.0, max = 50.0)
        public double deferredRelightMaxSliceMs = 8.0;

        @Config.Name("Village Flatten Debug")
        @Config.Comment("Write village terrain traces to logs/villagepatch.log (not latest.log). Off by default: appends stall chunk gen. Turn on only while diagnosing villages.")
        public boolean villageFlattenDebug = false;

        @Config.Name("Village Path Link Gap")
        @Config.Comment("After village paste, a road that ends in the open is joined to the nearest other road or the well within this many blocks (a one-wide grass path, or gravel on sand and the Village Road Gravel Blocks). It never crosses a village piece or water. 0 turns the link off.")
        @Config.RangeInt(min = 0, max = 48)
        public int villagePathLinkGap = 16;

        @Config.Name("Village RC Relocate Walk")
        @Config.Comment("A Recurrent Complex natural structure cancelled for overlapping a village is held and, on the next server tick, generated once at the nearest shifted spot (steps of 8) whose whole box is outside the village and in loaded chunks, out to this many blocks. 0 drops the structure (no relocation). If no spot is found, or RC refuses the spot, the structure is dropped.")
        @Config.RangeInt(min = 0, max = 128)
        public int rcRelocateWalk = 64;

        @Config.Name("Skip Structures On Village")
        @Config.Comment("Cancel Astral shrines, Bewitchment Cambion houses, and Dungeon Additions structures on village overlap. Mystical World huts/barrows and Bewitchment stone circles/menhir/wickerman skip that spot and retry nearby. Vanilla water lakes and BOP water/quicksand lakes that overlap a village pad are skipped. Lava lakes are not skipped.")
        public boolean skipStructuresOnVillage = true;

        @Config.Name("Enable Structure Land Settle")
        @Config.Comment("Fill under and ramp around those structures after they place. Does not rewrite the structure blocks.")
        public boolean enableStructureLandSettle = true;

        @Config.Name("Enable Astral Shrine Settle")
        @Config.Comment("Apply village-skip and land settle to Astral Sorcery surface shrines.")
        public boolean enableAstralShrineSettle = true;

        @Config.Name("Enable Cambion House Settle")
        @Config.Comment("Skip Bewitchment Cambion houses that overlap a village. House pastes one above ground (cobble on the grass). The 6-pad stays at plains Y and only fills air holes.")
        public boolean enableCambionHouseSettle = true;

        @Config.Name("Enable Cambion River Walk In")
        @Config.Comment("If a Bewitchment Cambion house attempts to generate over a river or water, walk it inland and retest outline up to two times before placing as is.")
        public boolean enableCambionRiverWalkIn = true;

        @Config.Name("Enable Astral Small Shrine Village Piece")
        @Config.Comment("Allow Astral small shrines as a village building, at most once per village. Disabled by default.")
        public boolean enableAstralSmallShrineVillagePiece = false;

        @Config.Name("Enable Mystical Hut Settle")
        @Config.Comment("Apply village-skip, nearby retry, and land settle to Mystical World thatch huts. Barrows skip/retry on village overlap but are not plated.")
        public boolean enableMysticalHutSettle = true;

        @Config.Name("Structure Fill Depth")
        @Config.Comment("Max blocks to fill downward under a structure pad. 0 = no fill.")
        @Config.RangeInt(min = 0, max = 64)
        public int structureFillDepth = 16;

        @Config.Name("Structure Rim Bank")
        @Config.Comment("Blocks of slope from large shrine and hut pads down to surrounding terrain. Small Astral shrines/ruins use Small Shrine Pad instead. 0 = no rim.")
        @Config.RangeInt(min = 0, max = 64)
        public int structureRimBank = 16;

        @Config.Name("Small Shrine Pad")
        @Config.Comment("Max blocks of land buffer around small Astral shrines/ruins (wild settle rim and village shrine flatten). 0 = footprint only.")
        @Config.RangeInt(min = 0, max = 16)
        public int smallShrinePad = 3;

        @Config.Name("Cambion House Pad")
        @Config.Comment("Radius around a Cambion house AABB used to fill air holes up to ground Y. Default 6. Does not raise the pad above plains.")
        @Config.RangeInt(min = 0, max = 32)
        public int cambionHousePad = 6;

        @Config.Name("Cambion House Falloff")
        @Config.Comment("Hermite slope beyond Cambion House Pad, raise-only, back to RTG. Default 12.")
        @Config.RangeInt(min = 0, max = 64)
        public int cambionHouseFalloff = 12;

        @Config.Name("Defer RTG Light Fix")
        @Config.Comment("RTG fixes the four diagonal neighbours of every chunk it populates, so a chunk can be processed up to four times, each column that trips its wool trick costing two light floods. When on, the fix is queued per chunk (repeat requests are merged), run once after the neighbourhood has been quiet for RTG Light Fix Settle Ticks, and paced by the Chunk Steward slice. Chunks near players are fixed at once or drained first. Flushed on chunk unload, world unload and server stop.")
        public boolean deferRtgLightFix = true;

        @Config.Name("RTG Light Fix Settle Ticks")
        @Config.Comment("Ticks without a new request for a chunk before its light fix runs (priority chunks use at most 10). Default 40 (2 s).")
        @Config.RangeInt(min = 0, max = 1200)
        public int rtgLightFixSettleTicks = 40;

        @Config.Name("RTG Light Fix Max Slice Ms")
        @Config.Comment("Most milliseconds of deferred RTG light fix per server tick at 20 TPS, capped by Chunk Steward headroom. One chunk always runs per tick when due.")
        @Config.RangeDouble(min = 0.0, max = 50.0)
        public double rtgLightFixMaxSliceMs = 15.0;

        @Config.Name("RTG Light Fix Near Slice Ms")
        @Config.Comment("Slice for priority chunks (within RTG Light Fix Near Chunks of a player).")
        @Config.RangeDouble(min = 0.0, max = 50.0)
        public double rtgLightFixNearSliceMs = 30.0;

        @Config.Name("RTG Light Fix Near Chunks")
        @Config.Comment("Chunks within this distance of a player are priority entries.")
        @Config.RangeInt(min = 0, max = 16)
        public int rtgLightFixNearChunks = 6;

        @Config.Name("RTG Light Fix Immediate Chunks")
        @Config.Comment("Chunks within this distance of a player are fixed at once (not deferred). -1 turns the immediate path off.")
        @Config.RangeInt(min = -1, max = 8)
        public int rtgLightFixImmediateChunks = 2;

        @Config.Name("RTG Light Fix Max Age Ticks")
        @Config.Comment("A queued chunk older than this is fixed at once. Default 6000 (5 minutes).")
        @Config.RangeInt(min = 20, max = 72000)
        public int rtgLightFixMaxAgeTicks = 6000;

        @Config.Name("RTG Light Hack Fix")
        @Config.Comment("When true (default), a column that fails RTG's skylight test is repaired with World.checkLightFor(SKY, pos) instead of placing and removing wool. When false, RTG's original wool place-and-remove runs. The direct call sends no block-change packet; after a chunk with at least one repaired column finishes, that chunk is sent once to players who already have it. Wool mode does not send that extra packet.")
        public boolean rtgLightHackFix = true;

        @Config.Name("Non-RTG Light Fix Enable")
        @Config.Comment("Run RTG's own column light fix, through the same Chunk Steward paced queue and with the same repair (RTG Light Hack Fix), on chunks in the dimensions listed in Non-RTG Light Fix Dimensions. Those dimensions are not generated by RTG, so RTG never fixes them itself.")
        public boolean nonRtgLightFixEnable = true;

        @Config.Name("Non-RTG Light Fix Dimensions")
        @Config.Comment("Dimension ids that get RTG's light fix (the overhang test: sky light lower than the brightest neighbour minus 1). Default 17 (Atum). Dimensions generated by RTG are skipped automatically.")
        public int[] nonRtgLightFixDimensions = new int[] {17};

        @Config.Name("RTG Light Fix Adaptive Slice")
        @Config.Comment("When on, the deferred light-fix drain sizes its slice from Chunk Steward headroom and the shared tick clock, and orders chunks by what the player can see. Off restores the fixed near/far slices and distance-only order.")
        public boolean rtgLightFixAdaptiveSlice = true;

        @Config.Name("RTG Light Fix Reserve Ms")
        @Config.Comment("Milliseconds of tick headroom left unused by the adaptive drain. The visible tier may spend up to Near Slice Ms, and never more than remaining headroom minus this reserve.")
        @Config.RangeDouble(min = 0.0, max = 40.0)
        public double rtgLightFixReserveMs = 4.0;

        @Config.Name("RTG Light Fix View Cone Degrees")
        @Config.Comment("Total width of the forward cone. A chunk inside Near Chunks and inside this cone (travel direction while moving, otherwise look direction) drains with the visible tier. 360 treats the whole near radius as visible.")
        @Config.RangeInt(min = 0, max = 360)
        public int rtgLightFixViewConeDegrees = 140;

        @Config.Name("RTG Light Fix Unseen Settle Ticks")
        @Config.Comment("Quiet ticks before an unseen queued chunk runs, when its four diagonal neighbours are not all terrain-populated yet. Visible and near chunks keep the shorter settle (at most 10).")
        @Config.RangeInt(min = 0, max = 1200)
        public int rtgLightFixUnseenSettleTicks = 80;

        @Config.Name("RTG Light Fix Unseen Min Headroom Ms")
        @Config.Comment("Unseen chunks drain only when remaining tick headroom is at least this many milliseconds. Below 20 TPS they wait.")
        @Config.RangeDouble(min = 0.0, max = 50.0)
        public double rtgLightFixUnseenMinHeadroomMs = 15.0;

        @Config.Name("RTG Light Fix Neighbourhood Trigger")
        @Config.Comment("Run a queued chunk as soon as its four diagonal neighbours are loaded and terrain-populated. The settle timer remains the fallback while any of those neighbours is still unpopulated.")
        public boolean rtgLightFixNeighbourhoodTrigger = true;

        @Config.Name("Performance Stage Timers")
        @Config.Comment("Log 5-second worldgen stage timing summaries ([AQ-PERF] in latest.log) for village layout, flatten, seal, paste, and Dungeon Additions starts. Off by default.")
        public boolean perfTimers = false;

        @Config.Name("Verify Village Snapshot")
        @Config.Comment("Dev-only verification: every flatten and seal pass compares its immutable village snapshot (records, boxes, well, plate heights) with the live village records and a fresh plate-height resolve, and logs the first difference ([AQ-VERIFY]). Off by default.")
        public boolean verifyVillageSnapshot = false;

        @Config.Name("Verify Biome Class Cache")
        @Config.Comment("Dev-only verification: compare every cached ocean/river/beach/swamp biome classification against the uncached computation and log the first mismatch ([AQ-VERIFY]). Off by default.")
        public boolean verifyBiomeClassCache = false;

        @Config.Name("Enable Village Well Chunk Cache")
        @Config.Comment("Peek loadedChunks first, cache generated chunks permanently, and cache negative chunkExists answers briefly during village well evaluation.")
        public boolean villageWellCacheEnabled = true;

        @Config.Name("Village Well Chunk Negative TTL Ticks")
        @Config.Comment("Ticks to remember a negative chunkExists answer in VillageWellCache (200 = 10 seconds). 0 disables negative caching.")
        @Config.RangeInt(min = 0, max = 6000)
        public int villageWellNegativeTtlTicks = 200;

        @Config.Name("Enable Village Well Verdict Memo")
        @Config.Comment("Memoize startRejectReason and findDryWell results briefly per (dimension, seed, config) to avoid repeated RTG landscape sampling and disk probes on rejected wells.")
        public boolean villageWellMemoEnabled = true;

        @Config.Name("Village Well Verdict Memo TTL Ticks")
        @Config.Comment("Ticks to remember startRejectReason and findDryWell results (600 = 30 seconds). 0 disables memoization.")
        @Config.RangeInt(min = 0, max = 6000)
        public int villageWellMemoTtlTicks = 600;

        @Config.Name("Verify Village Well Verdict Memo")
        @Config.Comment("Dev-only verification: recompute uncached startRejectReason and findDryWell on memo hits and log any mismatch. Off by default.")
        public boolean villageWellMemoVerify = false;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_portal", category = "")
    public static class PortalModuleConfig {
        @Config.Name("General")
        @Config.Comment("Spatial rift items and entity.")
        public static final PortalGeneral general = new PortalGeneral();
    }

    public static class PortalGeneral {
        @Config.Name("Enable Portal Module")
        @Config.Comment("If false, rift items do not attune or open. Registry still loads.")
        public boolean enable = true;

        @Config.Name("Rift Lifespan Ticks")
        @Config.Comment("How long both rifts stay open. 1200 = 60 seconds.")
        @Config.RangeInt(min = 20, max = 24000)
        public int lifespanTicks = 1200;

        @Config.Name("Teleport Cooldown Ticks")
        @Config.Comment("Vanilla-style timeUntilPortal after open and after a trip so entities do not bounce. 80 = 4 seconds.")
        @Config.RangeInt(min = 1, max = 400)
        public int cooldownTicks = 80;

        @Config.Name("Spawn Offset")
        @Config.Comment("Blocks along look direction to place the source rift in front of the player.")
        @Config.RangeDouble(min = 0.5, max = 4.0)
        public double spawnOffset = 3.0;

        @Config.Name("Exit Offset")
        @Config.Comment("Unused for teleport (arrival is dest rift XYZ). Kept so existing cfg files still load.")
        @Config.RangeDouble(min = 0.5, max = 4.0)
        public double exitOffset = 1.5;

        @Config.Name("Companion Radius")
        @Config.Comment("Blocks around the player to pull standing owned pets and leashed mobs.")
        @Config.RangeDouble(min = 4.0, max = 32.0)
        public double companionRadius = 16.0;

        @Config.Name("Wild Min Distance")
        @Config.Comment("Minimum blocks from the player for an unstable tear landing.")
        @Config.RangeInt(min = 16, max = 8000)
        public int wildMinDistance = 4000;

        @Config.Name("Wild Max Distance")
        @Config.Comment("Maximum blocks from the player for an unstable tear landing.")
        @Config.RangeInt(min = 32, max = 16000)
        public int wildMaxDistance = 8000;

        @Config.Name("Wild Search Attempts")
        @Config.Comment("Random land columns to try before giving up.")
        @Config.RangeInt(min = 8, max = 256)
        public int wildSearchAttempts = 48;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_twilightforest", category = "")
    public static class TwilightForestModuleConfig {
        @Config.Name("General")
        @Config.Comment("RandomPortals landings into Twilight Forest.")
        public static final TwilightForestGeneral general = new TwilightForestGeneral();

        @Config.Name("Ley-Rupture")
        @Config.Comment("Timed arcane surges rising from the ground.")
        public static final LeyRupture ley = new LeyRupture();

        @Config.Name("Void Breach Ritual")
        @Config.Comment("Carminite Reactor ritual that opens a permanent Thaumic Augmentation fracture pair to The Emptiness. See docs/twilightforest.md.")
        public static final VoidBreach voidBreach = new VoidBreach();

        @Config.Name("Carminite Reactor")
        @Config.Comment("Settings shared by the Carminite Reactor rituals: the Phlogiston ritual's stage and the casing hints.")
        public static final CarminiteReactor reactor = new CarminiteReactor();
    }

    public static class CarminiteReactor {
        @Config.Name("Phlogiston Required GameStage")
        @Config.Comment("GameStage the player needs to start the Phlogiston (Octine) ritual. The pack grants it when the Adamantine blueprint is studied; Tweaks does not. Empty means no stage is required. [default: stage_blueprint_adamantine]")
        public String phlogistonRequiredStage = "stage_blueprint_adamantine";

        @Config.Name("Enable Casing Hints")
        @Config.Comment("Right-clicking a reactor with Salis Mundus inside an unfinished ritual casing, or a uniform casing that does nothing, shows a short gray chat hint. Six redstone blocks and a plain reactor stay silent, and the click is never cancelled. [default: true]")
        public boolean enableCasingHints = true;
    }

    public static class VoidBreach {
        @Config.Name("Enable Void Breach Ritual")
        @Config.Comment("When false, a Carminite Reactor in the casing is left to Twilight Forest and the ritual never starts. [default: true]")
        public boolean enable = true;

        @Config.Name("Required GameStage")
        @Config.Comment("GameStage the player needs to start the ritual. The pack grants it; Tweaks does not. Empty means no stage is required. [default: voidmastery]")
        public String requiredStage = "voidmastery";

        @Config.Name("Casing Block")
        @Config.Comment("Block (modid:block or modid:block:meta) on all six faces of the reactor, or the four side faces when Cap Block is set. Air, the reactor block and the Betweenlands Octine block (the Phlogiston ritual's shell) are not allowed and fall back to the default. [default: thaumcraft:metal_void]")
        public String casingBlock = "thaumcraft:metal_void";

        @Config.Name("Cap Block")
        @Config.Comment("Optional block for the top and bottom faces, for example thaumcraft:metal_thaumium. Empty means the casing block.")
        public String capBlock = "";

        @Config.Name("Charge Duration Ticks")
        @Config.Comment("Length of the charging sequence in ticks (20 ticks = 1 second). [default: 200]")
        @Config.RangeInt(min = 40, max = 1200)
        public int chargeDurationTicks = 200;
    }

    public static class TwilightForestGeneral {
        @Config.Name("Enable Twilight Forest Portal Safety")
        @Config.Comment("When true, RandomPortals destinations in Destination Dimension ID reroute out of locked biomes and landmarks, and new pads require grass.")
        public boolean enable = true;

        @Config.Name("Destination Dimension ID")
        @Config.Comment("Twilight Forest dimension id. Pack default is 7.")
        public int destinationDimensionId = 7;

        @Config.Name("Always Unsafe Biomes")
        @Config.Comment("Biome registry names that are never valid RandomPortals landings in the destination dimension, including for non-players. Empty entries ignored.")
        public String[] alwaysUnsafeBiomes = {
                "twilightforest:dark_forest_center",
                "twilightforest:fire_swamp",
                "twilightforest:twilight_glacier",
                "twilightforest:thornlands",
                "twilightforest:highlands_center"
        };

        @Config.Name("Safe Biome Allowlist")
        @Config.Comment("If any non-empty names are set, the landing biome must also be one of these registry names. Empty = unused.")
        public String[] safeBiomeAllowlist = {};
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_aether", category = "")
    public static class AetherModuleConfig {
        @Config.Name("General")
        @Config.Comment("RandomPortals landings into The Aether.")
        public static final AetherGeneral general = new AetherGeneral();

        @Config.Name("Silver Squalls")
        @Config.Comment("Aether crosswind gusts and telegraphed lightning.")
        public static final AetherSquall squall = new AetherSquall();
    }

    public static class AetherGeneral {
        @Config.Name("Enable Aether Portal Safety")
        @Config.Comment("When true, RandomPortals destinations in Destination Dimension ID snap onto island ground instead of generating in the void.")
        public boolean enable = true;

        @Config.Name("Destination Dimension ID")
        @Config.Comment("Aether dimension id. Pack default is 4.")
        public int destinationDimensionId = 4;
    }

    /** Gear lists and hazard-protection effect IDs shared by all dimensional hazards ({@code aqtweaks_hazard_gear.cfg}). */
    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_hazard_gear", category = "")
    public static class HazardGearConfig {
        @Config.Name("wind")
        @Config.Comment("Shared wind-push resistance across Aether squalls, Atum sandstorms, and Aurorian Moonfrost.")
        public static final WindGear wind = new WindGear();

        @Config.Name("eye_protection")
        @Config.Comment("Goggles, eyewear, and sealed helmets that protect against stinging grit blindness (checked across armor HEAD and Baubles HEAD).")
        public static final EyeProtectionGear eyeProtection = new EyeProtectionGear();

        @Config.Name("aether")
        @Config.Comment("Aether Silver Squalls electrostatic lightning gear classes.")
        public static final AetherHazardGear aether = new AetherHazardGear();

        @Config.Name("atum")
        @Config.Comment("Atum sandstorm scour mitigation and abrasion-immune armor.")
        public static final AtumHazardGear atum = new AtumHazardGear();

        @Config.Name("aurorian")
        @Config.Comment("Aurorian Moonfrost storm cold protection gear and effect.")
        public static final AurorianHazardGear aurorian = new AurorianHazardGear();

        @Config.Name("nether")
        @Config.Comment("Nether lava spout fire resistance and ash cloud proper gear rules.")
        public static final NetherHazardGear nether = new NetherHazardGear();

        @Config.Name("twilightforest")
        @Config.Comment("Twilight Forest Ley-Rupture proper arcane gear list.")
        public static final TwilightForestHazardGear twilightforest = new TwilightForestHazardGear();
    }

    public static class WindGear {
        @Config.Name("Enable Wind Gear")
        @Config.Comment("Master switch for iron-feather weight, Wind Resistant gear, and Anchoring boots wind-push reduction.")
        public boolean enableWindGear = true;

        @Config.Name("Enable Weight Push Resistance")
        @Config.Comment("Scale wind-push resistance dynamically from Elenai Dodge 2 iron-feather weight (before Armor Mastery reduction).")
        public boolean enableWeightPushResistance = true;

        @Config.Name("Weight Reduction Threshold")
        @Config.Comment("Weight (in half-feathers) below which weight grants no wind resistance.")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public double weightReductionThreshold = 0.0D;

        @Config.Name("Weight Full Reduction At")
        @Config.Comment("Weight (in half-feathers) at which weight reaches Max Weight Push Reduction (20.0 = 10 iron feathers).")
        @Config.RangeDouble(min = 1.0D, max = 40.0D)
        public double weightFullReductionAt = 20.0D;

        @Config.Name("Max Weight Push Reduction")
        @Config.Comment("Maximum wind-push reduction from armor weight (scales linearly from Threshold to Full Reduction At).")
        @Config.RangeDouble(min = 0.0D, max = 0.9D)
        public double maxWeightPushReduction = 0.50D;

        @Config.Name("Wind Resistant Gear Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix). Aerodynamic/wind-cutting armor active both grounded and mid-air across the 4 armor slots.")
        public String[] windResistantGear = new String[] {
                "aether_legacy:valkyrie_*",
                "atum:wanderer_*",
                "twilightforest:naga_*",
                "twilightforest:steeleaf_*",
                "thebetweenlands:lurker_skin_*",
                "embers:ashen_cloak_*",
                "metallurgy:quicksilver_*",
                "metallurgy:mithril_*",
                "metallurgy:atlarus_*",
                "crimsonrevelations:crimson_ranger_*",
                "theaurorian:spectral*",
                "da:adventure_*"
        };

        @Config.Name("Wind Resistant Full Set Push Reduction")
        @Config.Comment("Wind-push reduction for a full 4-piece Wind Resistant set (each worn piece grants 1/4 of this value).")
        @Config.RangeDouble(min = 0.0D, max = 0.9D)
        public double windResistantFullSetPushReduction = 0.40D;

        @Config.Name("Anchoring Boots Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix) in the FEET slot that grant extra push reduction while standing on solid ground.")
        public String[] anchoringBoots = new String[] {
                "aether_legacy:sentry_boots",
                "lost_aether:agility_boots",
                "thaumcraft:traveller_boots",
                "grapplemod:longfallboots",
                "thaumicwonders:void_walker_boots",
                "crimsonrevelations:comet_boots",
                "crimsonrevelations:meteor_boots",
                "atum:feet_of_ra",
                "atum:feet_of_atum"
        };

        @Config.Name("Anchoring Grounded Push Reduction")
        @Config.Comment("Extra wind-push reduction granted by Anchoring Boots while touching the ground (drops immediately when airborne).")
        @Config.RangeDouble(min = 0.0D, max = 0.9D)
        public double anchoringGroundedPushReduction = 0.25D;
    }

    public static class EyeProtectionGear {
        @Config.Name("Eye Protection Gear Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix) protecting eyes in armor HEAD or Baubles HEAD slots against sandstorm blindness.")
        public String[] eyeProtectionGear = new String[] {
                // Atum headgear
                "atum:desert_helmet_iron", "atum:desert_helmet_gold", "atum:desert_helmet_diamond",
                "atum:wanderer_helmet", "atum:mummy_helmet", "atum:eyes_of_atum", "atum:halo_of_ra",
                // Goggles & goggled helmets
                "*goggles*", "thaumcraft:goggles", "congregamystica:goggled_thaumium_helmet",
                "thaumicwonders:night_vision_goggles",
                "artifacts:night_vision_goggles", "embers:ashen_cloak_head",
                "aetherworks:aetherium_ashen_cloak_head", "botania:manasteelhelmreveal",
                "botania:terrasteelhelmreveal", "botania:elementiumhelmreveal", "botania:cosmetic:4",
                // Eyepieces & glasses
                "embers:eyepiece", "bibliocraft:biblioglasses:0", "bibliocraft:biblioglasses:1",
                // Full-face / sealed / masked helmets & hoods
                "thaumcraft:fortress_helm", "thaumcraft:void_robe_helm", "thaumicwonders:void_fortress_helm",
                "thaumicwonders:voidcaller_helm", "thaumicaugmentation:thaumium_robes_hood",
                "thaumcraft:crimson_plate_helm", "thaumcraft:crimson_praetor_helm",
                "thaumcraft:crimson_robe_helm", "crimsonrevelations:*_helmet",
                "kami:ichorweave_hood", "kami:awakened_ichorweave_hood",
                "thebetweenlands:silk_mask", "thebetweenlands:skull_mask",
                "thebetweenlands:amphibious_helmet", "aether_legacy:phoenix_helmet",
                "aether_legacy:obsidian_helmet", "lost_aether:swetty_mask",
                "mysticalworld:beetle_mask", "bewitchment:besmirched_hood"
        };
    }

    public static class AetherHazardGear {
        @Config.Name("Channeling Gear Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix) worn in all four armor slots that channel lightning: locked onto like conductive gear, but takes no damage and no slowness from any bolt.")
        public String[] channelingGear = new String[] {
                "aether_legacy:valkyrie_*", "aether_legacy:neptune_*", "da:imperial_*",
                "aetherworks:aetherium_ashen_cloak_*", "metallurgy:astral_silver_*",
                "metallurgy:celenegil_*", "botania:elementium*", "kami:ichorweave_*",
                "kami:awakened_ichorweave_*", "thaumcraft:void_*", "thaumicwonders:void_*",
                "thaumicwonders:voidcaller_*", "thaumicaugmentation:void_boots", "ee:endfall_*"
        };

        @Config.Name("Insulated Gear Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix) worn in all four armor slots: no lightning lock-on (strikes land 3 to 8 blocks away) and reduced shock damage.")
        public String[] insulatedGear = new String[] {
                "aether_legacy:phoenix_*", "aether_legacy:obsidian_*", "aether_legacy:sentry_boots",
                "embers:ashen_cloak_*", "minecraft:leather_*", "netherex:black_salamander_hide_*",
                "netherex:orange_salamander_hide_*", "twilightforest:yeti_*",
                "thaumcraft:traveller_boots", "thaumcraft:crimson_*", "crimsonrevelations:crimson_*",
                "crimsonrevelations:ancient_crimson_*", "crimsonrevelations:comet_boots",
                "crimsonrevelations:meteor_boots", "thaumicaugmentation:thaumium_robes_*",
                "thaumcraft:fortress_*", "bewitchment:besmirched_*"
        };

        @Config.Name("Conductive Gear List")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix) worn or held that attract lightning. Insulated and Channeling items are automatically excluded.")
        public String[] conductiveGear = new String[] {
                "minecraft:iron_*", "minecraft:chainmail_*", "minecraft:golden_*",
                "aether_legacy:zanite_*", "aether_legacy:gravitite_*",
                "metallurgy:copper_*", "metallurgy:bronze_*", "metallurgy:brass_*", "metallurgy:steel_*",
                "metallurgy:silver_*", "metallurgy:damascus_steel_*", "metallurgy:deep_iron_*",
                "metallurgy:prometheum_*", "metallurgy:platinum_*", "metallurgy:quicksilver_*",
                "metallurgy:ignatius_*", "metallurgy:shadow_iron_*", "metallurgy:shadow_steel_*",
                "metallurgy:vyroxeres_*", "metallurgy:ceruclase_*", "metallurgy:kalendrite_*",
                "metallurgy:vulcanite_*", "metallurgy:sanguinite_*", "metallurgy:amordrine_*",
                "metallurgy:mithril_*", "metallurgy:orichalcum_*", "metallurgy:tartarite_*",
                "metallurgy:atlarus_*", "metallurgy:black_steel_*", "metallurgy:desichalkos_*",
                "metallurgy:eximite_*",
                "botania:manasteel*", "botania:terrasteel*",
                "bewitchment:cold_iron_*", "bewitchment:silver_*",
                "thaumcraft:thaumium_*",
                "atum:desert_*_iron", "atum:desert_*_gold", "atum:halo_of_ra", "atum:body_of_ra",
                "atum:legs_of_ra", "atum:feet_of_ra", "atum:eyes_of_atum", "atum:body_of_atum",
                "atum:legs_of_atum", "atum:feet_of_atum",
                "theaurorian:cerulean*", "theaurorian:auroriansteel*", "theaurorian:knight*",
                "twilightforest:knightmetal_*", "twilightforest:fiery_*", "thebetweenlands:syrmorite_*",
                "da:dark_metal_*", "da:novik_*", "da:fallen_*"
        };
    }

    public static class AtumHazardGear {
        @Config.Name("Sandstorm Resistant Armor Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix) immune to sandstorm abrasion wear and qualifying for Tier 2 scour mitigation alongside native Atum armor.")
        public String[] sandstormResistantArmorWhitelist = new String[] {
                "thaumcraft:goggles", "thaumcraft:traveller_boots", "thaumicaugmentation:thaumium_robes_*",
                "thaumicaugmentation:void_boots", "thaumcraft:fortress_*", "thaumcraft:void_*",
                "thaumcraft:crimson_*", "thaumicwonders:void_*", "thaumicwonders:voidcaller_*",
                "crimsonrevelations:crimson_*", "crimsonrevelations:ancient_crimson_*",
                "crimsonrevelations:comet_boots", "crimsonrevelations:meteor_boots",
                "kami:ichorweave_*", "kami:awakened_ichorweave_*",
                "bewitchment:besmirched_*", "bewitchment:alchemist_*", "bewitchment:green_witch_*",
                "embers:ashen_cloak_*", "aetherworks:aetherium_ashen_cloak_*",
                "botania:manasteel*", "botania:elementium*", "botania:terrasteel*", "botania:manaweave*",
                "aether_legacy:phoenix_*", "aether_legacy:obsidian_*", "aether_legacy:valkyrie_*",
                "aether_legacy:neptune_*", "aether_legacy:sentry_boots",
                "twilightforest:fiery_*", "twilightforest:knightmetal_*", "twilightforest:naga_*",
                "netherex:black_salamander_hide_*", "netherex:orange_salamander_hide_*"
        };
    }

    public static class AurorianHazardGear {
        @Config.Name("Proper Gear Effect")
        @Config.Comment("Potion registry name that marks proper cold gear. The pack's SetBonus gives this to full Aurorian, Arctic and Yeti sets, and a Cold Resistance potion gives it too. Empty disables the effect check.")
        public String properGearEffect = "simpledifficulty:cold_resist";

        @Config.Name("Proper Gear Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix). Wearing four armor slots from this list counts as proper cold gear.")
        public String[] properGearWhitelist = new String[] {
                "simpledifficulty:wool_*", "twilightforest:yeti_*", "twilightforest:arctic_*",
                "metallurgy:ceruclase_*", "theaurorian:*", "da:wyrk_*", "da:draugr_*",
                "aether_legacy:phoenix_*", "thaumicaugmentation:thaumium_robes_*",
                "thaumicaugmentation:void_boots", "thaumcraft:fortress_*", "thaumcraft:void_*",
                "thaumcraft:crimson_*", "thaumcraft:traveller_boots", "thaumicwonders:void_*",
                "thaumicwonders:voidcaller_*", "crimsonrevelations:crimson_*",
                "crimsonrevelations:ancient_crimson_*", "crimsonrevelations:comet_boots",
                "crimsonrevelations:meteor_boots", "kami:ichorweave_*",
                "kami:awakened_ichorweave_*", "bewitchment:besmirched_*",
                "bewitchment:alchemist_*", "bewitchment:green_witch_*", "embers:ashen_cloak_*",
                "aetherworks:aetherium_ashen_cloak_*", "aether_legacy:sentry_boots"
        };
    }

    public static class NetherHazardGear {
        @Config.Name("Fire Resistance Effect")
        @Config.Comment("Potion registry name that fully protects against the spout column.")
        public String fireResistanceEffect = "minecraft:fire_resistance";

        @Config.Name("Wither Ward Effect")
        @Config.Comment("Potion registry name that marks proper ash gear (the pack's SetBonus gives it to Wither Bone and Black Salamander sets).")
        public String witherWardEffect = "rustic:wither_ward";

        @Config.Name("Ash Proper Gear Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix). Four armor slots from this list count as proper ash gear without the effect.")
        public String[] ashProperGearWhitelist = new String[0];
    }

    public static class TwilightForestHazardGear {
        @Config.Name("Proper Arcane Gear Whitelist")
        @Config.Comment("Item registry names (wildcards supported, optional :meta suffix). Four armor slots from this list count as proper arcane gear.")
        public String[] properGear = new String[] {
                "twilightforest:steeleaf_*", "twilightforest:ironwood_*", "twilightforest:knightmetal_*",
                "twilightforest:naga_*", "twilightforest:fiery_*", "twilightforest:phantom_*",
                "twilightforest:arctic_*", "twilightforest:yeti_*",
                "thaumcraft:goggles", "thaumcraft:thaumium_*", "thaumcraft:fortress_*",
                "thaumcraft:void_*", "thaumcraft:crimson_*", "thaumcraft:traveller_boots",
                "thaumicaugmentation:thaumium_robes_*", "thaumicaugmentation:void_boots",
                "congregamystica:goggled_thaumium_helmet", "thaumicwonders:void_*",
                "thaumicwonders:voidcaller_*", "crimsonrevelations:crimson_*",
                "crimsonrevelations:ancient_crimson_*", "crimsonrevelations:comet_boots",
                "crimsonrevelations:meteor_boots", "kami:ichorweave_*", "kami:awakened_ichorweave_*",
                "botania:manaweave*", "botania:manasteel*", "botania:elementium*", "botania:terrasteel*",
                "bewitchment:besmirched_*", "bewitchment:alchemist_*", "bewitchment:green_witch_*",
                "bewitchment:witches_*", "bewitchment:cold_iron_*", "bewitchment:silver_*",
                "embers:ashen_cloak_*", "aetherworks:aetherium_ashen_cloak_*", "astralsorcery:itemcape",
                "metallurgy:astral_silver_*", "metallurgy:tartarite_*", "aether_legacy:phoenix_*",
                "da:lich_*", "da:voidiant_*", "ee:endfall_*", "theaurorian:auroriansteel*",
                "atum:halo_of_ra", "atum:body_of_ra", "atum:legs_of_ra", "atum:feet_of_ra",
                "atum:eyes_of_atum", "atum:body_of_atum", "atum:legs_of_atum", "atum:feet_of_atum"
        };
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_qualitytools", category = "")
    public static class QualityToolsModuleConfig {
        @Config.Name("General")
        @Config.Comment("Quality Tools Module: loot stamp, wear/break overlays, Dawnstone rune upgrades.")
        public static final QualityToolsGeneral general = new QualityToolsGeneral();
    }

    public static class QualityToolsGeneral {
        @Config.Name("Trace Wear")
        @Config.Comment("Log one INFO line (quality-wear ...) for every durability damage check. Off by default: it floods latest.log. Turn on only while diagnosing wear and break.")
        public boolean traceWear = false;

        @Config.Name("Enable Quality Tools Module")
        @Config.Comment("Master switch. When false, QT living-update stamp is not skipped and Tweaks wear/break/runes/loot stamp are off.")
        public boolean enable = true;

        @Config.Name("Low Durability")
        @Config.Comment("Wear overlay may apply at or below this remaining/max ratio. Broken items never take wear.")
        @Config.RangeDouble(min = 0.01, max = 1.0)
        public double lowDurability = 0.20;

        @Config.Name("Broken To Wear")
        @Config.Comment("Broken (dark_gray) repaired to at least this remaining/max ratio, and still below Clear Wear, becomes the wear tier (gray). QualityBase is kept.")
        @Config.RangeDouble(min = 0.01, max = 1.0)
        public double brokenToGray = 0.26;

        @Config.Name("Clear Wear")
        @Config.Comment("Wear (gray), or Broken repaired in one step past this remaining/max ratio, drops the damage stamp and restores QualityBase. Exactly this ratio does neither.")
        @Config.RangeDouble(min = 0.01, max = 1.0)
        public double clearWear = 0.51;

        @Config.Name("Wear Chance")
        @Config.Comment("Multiplier on used × (ref / (max/2)). 0 disables wear. 1 is the default curve.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double wearChance = 1.0;

        @Config.Name("Wear Chance Floor")
        @Config.Comment("Minimum p after the curve when Wear Chance is above 0.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double wearChanceFloor = 0.05;

        @Config.Name("Wear Chance Ceiling")
        @Config.Comment("Maximum p after the curve when Wear Chance is above 0. Stops low-max tools from a near-certain first roll.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double wearChanceCeiling = 0.50;

        @Config.Name("Wear Durability Ref")
        @Config.Comment("Reference max durability (vanilla iron tool = 250). Hardness term is ref / (max/2).")
        @Config.RangeInt(min = 1, max = 100000)
        public int wearDurabilityRef = 250;

        @Config.Name("Wear Check Interval Ticks")
        @Config.Comment("Minimum ticks between wear roll attempts on one stack.")
        @Config.RangeInt(min = 1, max = 1200)
        public int wearCheckIntervalTicks = 40;

        @Config.Name("Common Rune")
        @Config.Comment("sccraftingrunes Common Rune (common_mat). Place the tool first, then this rune. red→white, white→yellow, yellow reroll. itemcommonmat is accepted as an alias.")
        public String commonRune = "sccraftingrunes:common_mat";

        @Config.Name("Uncommon Rune")
        @Config.Comment("yellow→green, then green reroll. itemuncommonmat is accepted as an alias.")
        public String uncommonRune = "sccraftingrunes:uncommon_mat";

        @Config.Name("Rare Rune")
        @Config.Comment("green→dark_aqua (blue), then dark_aqua (blue) reroll. itemraremat is accepted as an alias.")
        public String rareRune = "sccraftingrunes:rare_mat";

        @Config.Name("Legendary Rune")
        @Config.Comment("dark_aqua (blue)→gold, then gold reroll. itemlegendarymat is accepted as an alias.")
        public String legendaryRune = "sccraftingrunes:legendary_mat";
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_statskeeper", category = "")
    public static class StatsKeeperModuleConfig {
        @Config.Name("General")
        @Config.Comment("Elixir of Vitality drink sound when Stats Keeper accepts the heart.")
        public static final StatsKeeperGeneral general = new StatsKeeperGeneral();
    }

    public static class StatsKeeperGeneral {
        @Config.Name("Elixir Drink Sound")
        @Config.Comment("Sound event id played when Elixir of Vitality is successfully drunk. Empty disables the sound. Unknown or invalid ids fall back to minecraft:entity.player.levelup.")
        public String elixirDrinkSound = "minecraft:entity.player.levelup";
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_gamestages", category = "")
    public static class GameStagesModuleConfig {
        @Config.Name("General")
        @Config.Comment("Gate Chisel crafts behind Recipe Stages / Game Stages.")
        public static final GameStagesGeneral general = new GameStagesGeneral();

        @Config.Name("Progression")
        @Config.Comment("Progression stage rules, spine announcements and bonuses.")
        public static final GameStagesProgression progression = new GameStagesProgression();
    }

    public static class GameStagesGeneral {
        @Config.Name("Enable Game Stages Module")
        @Config.Comment("When false, Chisel GUI and in-world carving are not gated by Recipe Stages.")
        public boolean enable = true;

        @Config.Name("Chisel Stage Allowlist")
        @Config.Comment("Recipe Stages that can lock a Chisel output. Empty = every captured stage. Pack defaults are the Building skill stages.")
        public String[] chiselStageAllowlist = {
                "apprentice_builder",
                "experienced_builder",
                "master_builder"
        };

        @Config.Name("Enable Dimension Visit Stages")
        @Config.Comment("Grant a Game Stage when a player enters, logs in inside, or respawns inside a tracked dimension. Silent (no chat line).")
        public boolean enableDimensionVisitStages = true;

        @Config.Name("Dimension Visit Stages")
        @Config.Comment("dimensionId=stage lines. Pack defaults: Aurorian 424, Atum 17, Beneath 10, Nether -1, Aether 4, Twilight Forest 7, End 1, Betweenlands 20, Emptiness 14676.")
        public String[] dimensionVisitStages = {
                "424=visited_aurorian",
                "17=visited_atum",
                "10=visited_beneath",
                "-1=visited_nether",
                "4=visited_aether",
                "7=visited_twilight_forest",
                "1=visited_end",
                "20=visited_betweenlands",
                "14676=visited_emptiness"
        };

        @Config.Name("Enable Stage Research Bridge")
        @Config.Comment("Holding a Game Stage grants the Thaumcraft research keys listed in Stage To Thaumcraft Research: on login for stages the player already has, and live when a stage is added. Needs gamestages and thaumcraft.")
        public boolean enableStageResearchBridge = true;

        @Config.Name("Stage To Thaumcraft Research")
        @Config.Comment("stage=researchKey lines. A stage may appear on several lines for several keys. Use a hidden key (starts with !, for example arcane_infusion=!aq_arcane_infusion) to grant it silently; a visible key may show Thaumcraft's completion feedback. A key with unmet parent research is not granted (a warning is logged). Empty by default: nothing is granted until the pack lists real keys.")
        public String[] stageToThaumcraftResearch = {};

        @Config.Name("Revoke Research On Stage Removed")
        @Config.Comment("When a stage is removed, also remove the research keys it granted. Off by default: research is knowledge and is kept.")
        public boolean revokeResearchOnStageRemoved = false;

        @Config.Name("Enable Gem Cutter Stage Gate")
        @Config.Comment("Arcane Archives Gem Cutter's Table: recipes whose output is listed below need the matching Game Stage to craft (server and GUI).")
        public boolean enableGemCutterGate = true;

        @Config.Name("Gem Cutter Stage Gates")
        @Config.Comment("outputRegistryId=stage lines for Gem Cutter's Table recipes.")
        public String[] gemCutterStageGates = {
                "contenttweaker:portal_key_aurorian=visited_aurorian",
                "contenttweaker:portal_key_atum=visited_atum",
                "contenttweaker:portal_key_beneath=visited_beneath",
                "contenttweaker:portal_key_nether=visited_nether",
                "contenttweaker:portal_key_aether=visited_aether",
                "contenttweaker:portal_key_twilight=visited_twilight_forest"
        };
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_betweenlands")
    public static class BetweenlandsFurnaceConfig {
        @Config.Name("Enable Betweenlands Furnace Gated Metals")
        @Config.Comment("The Sulfur, Dual Sulfur and Draeton furnaces smelt Syrmorite and Octine (ore and raw ore) again, one ingot each. The vanilla furnace stays blocked by furnace_gated_metals.zs. Off leaves those ores unsmeltable in the Betweenlands furnaces.")
        public static boolean enableGatedMetals = true;
    }

    public static class GameStagesProgression {
        @Config.Name("Enable Progression Rules")
        @Config.Comment("Kill, obtain, consume, structure and biome rules grant Game Stages; composite rules cascade; advancement aliases make Twilight Forest, End Expansion and Dungeon Additions treat a stage as their advancement (their vanilla advancements are disabled in this pack).")
        public boolean enable = true;

        @Config.Name("Enforce Prerequisites")
        @Config.Comment("When true, a rule only grants a stage once its Stage Prerequisites are held (Twilight Forest boss order). Composite rules and commands ignore this.")
        public boolean enforcePrerequisites = true;

        @Config.Name("Boss Kill Share Radius")
        @Config.Comment("Kill rules also credit every other player within this many blocks of the killed entity (co-op, indirect kills). 0 credits only the killer.")
        @Config.RangeDouble(min = 0.0, max = 512.0)
        public double bossKillShareRadius = 48.0;

        @Config.Name("Kill Rules")
        @Config.Comment("entityRegistryId=stage lines. Killing the entity grants the stage.")
        public String[] killRules = {
                "twilightforest:naga=tf_naga",
                "twilightforest:lich=tf_lich",
                "twilightforest:minoshroom=tf_labyrinth",
                "twilightforest:hydra=tf_hydra",
                "twilightforest:ur_ghast=tf_ur_ghast",
                "twilightforest:yeti_alpha=tf_yeti",
                "twilightforest:snow_queen=tf_glacier",
                "ee:buffker=ee_kill_constructor",
                "ee:end_seeker=ee_kill_seeker",
                "ee:end_seeker_prime=ee_kill_seeker_prime",
                "ee:controller=ee_kill_guilder",
                "ee:crystal_boss=ee_kill_lamentor",
                "ee:lidoped=ee_kill_lidoped",
                "ee:end_bug=ee_kill_end_bug",
                "ee:snatcher=ee_kill_stalker",
                "ee:end_lord=ee_kill_ultra_knight",
                "ee:depths_chomper=ee_kill_chomper",
                "ee:end_king=ee_kill_king",
                "aqtweaks:nameless_one=nameless_one_defeated",
                "da:void_blossom=da_void_blossom",
                "da:great_wyrk=da_great_wyrk",
                "da:night_lich=da_night_lich",
                "da:obsidilith=da_obsidilith",
                "da:voidclysm=da_voidclysm",
                "da:flame_knight=da_flame_knight",
                "da:high_king=da_high_king",
                "da:imperial_halberd=da_imperial_halberd",
                "da:aegyptian_colossus=da_aegyptian_colossus",
                "da:aegyptian_warlord=da_aegyptian_warlord",
                "da:everator=da_everator",
                "da:ancient_fallen=da_fallen_stormvier",
                "da:dauntless=da_dauntless",
                "da:apathyr=da_apathyr",
                "da:cursed_sentinel=da_cursed_sentinel",
                "minecraft:wither=killed_wither",
                "minecraft:ender_dragon=killed_ender_dragon",
                "atum:pharaoh=atum_pharaoh",
                "theaurorian:runestonedungeonkeeper=aurorian_runestone_keeper",
                "theaurorian:moonqueen=aurorian_moon_queen",
                "aether_legacy:sun_spirit=aether_sun_spirit",
                "thebetweenlands:fortress_boss=betweenlands_malevolence"
        };

        @Config.Name("Obtain Rules")
        @Config.Comment("itemRegistryId=stage lines. Picking up, crafting, smelting, or holding the item (checked every 2 seconds) grants the stage.")
        public String[] obtainRules = {
                "elementalend:earth_eye=eye_earth",
                "elementalend:arid_eye=eye_arid",
                "elementalend:icy_eye=eye_icy",
                "elementalend:fire_eye=eye_fire",
                "elementalend:aether_eye=eye_aether",
                "elementalend:order_eye=eye_order",
                "elementalend:chaos_eye=eye_chaos",
                "ee:dark_ingot=ee_kill_knights",
                "ee:arena_key_1=ee_find_arena_key",
                "ee:purple_chunk=ee_find_purple",
                "ee:red_chunk=ee_find_red",
                "ee:amber_raw=ee_find_cordium",
                "ee:infusion_core=ee_find_core",
                "ee:soul=ee_find_soul",
                "ee:memory_stone=ee_craft_memory_stone",
                "ee:compulsor=ee_craft_compulsor",
                "ee:infused_crystal=ee_craft_infused_crystal",
                "twilightforest:lamp_of_cinders=tf_troll",
                "da:dark_ruins_locator=da_blood_pendant",
                "da:blood_pendant=da_blood_pendant",
                "da:soul_star_item=da_find_soul_star"
        };

        @Config.Name("Consume Rules")
        @Config.Comment("itemRegistryId=stage lines. Finishing eating or drinking the item grants the stage.")
        public String[] consumeRules = {
                "twilightforest:meef_stroganoff=tf_labyrinth"
        };

        @Config.Name("Event Rules")
        @Config.Comment("name=stage lines. Plain names are Twilight Forest STRUCTURE_CLEARED structures; @trophy_pedestal is a trophy placed on the latent pedestal; @end_gateway is a player teleporting through an End gateway.")
        public String[] eventRules = {
                "naga_courtyard=tf_naga",
                "lich_tower=tf_lich",
                "hydra_lair=tf_hydra",
                "knight_stronghold=tf_knights",
                "dark_tower=tf_ur_ghast",
                "yeti_lairs=tf_yeti",
                "ice_tower=tf_glacier",
                "final_castle=tf_castle",
                "@trophy_pedestal=tf_trophy_pedestal",
                "@end_gateway=ee_end_gateway"
        };

        @Config.Name("Biome Rules")
        @Config.Comment("biomeRegistryId=stage lines. Standing in the biome (checked every 2 seconds) grants the stage, subject to Stage Prerequisites.")
        public String[] biomeRules = {
                "twilightforest:thornlands=tf_thorns",
                "twilightforest:final_plateau=tf_thorns"
        };

        @Config.Name("Composite Rules")
        @Config.Comment("stage=all(a,b) or stage=any(a,b) lines. The stage is granted once its condition holds, re-checked whenever any stage is added and on login.")
        public String[] compositeRules = {
                "tf_merge=all(tf_hydra,tf_ur_ghast,tf_glacier)",
                "crossed=any(visited_nether,visited_end,visited_aether,visited_twilight_forest,visited_beneath,visited_atum,visited_betweenlands,visited_aurorian,visited_emptiness)",
                "hunted=all(da_void_blossom,da_aegyptian_colossus,da_aegyptian_warlord,da_great_wyrk)",
                "empowered=all(hunted,da_flame_knight,aether_sun_spirit)",
                "harmonized=all(tf_merge)",
                "resonant=all(betweenlands_malevolence)",
                "ascendant=all(ee_kill_king)"
        };

        @Config.Name("Stage Prerequisites")
        @Config.Comment("stage=a,b lines: stages that must be held before a rule grants this one (when Enforce Prerequisites is on).")
        public String[] stagePrerequisites = {
                "tf_lich=tf_naga",
                "tf_labyrinth=tf_lich",
                "tf_hydra=tf_labyrinth",
                "tf_trophy_pedestal=tf_lich",
                "tf_knights=tf_trophy_pedestal",
                "tf_ur_ghast=tf_knights,tf_hydra,tf_glacier",
                "tf_yeti=tf_lich",
                "tf_glacier=tf_yeti",
                "tf_troll=tf_merge",
                "tf_thorns=tf_troll",
                "tf_castle=tf_troll"
        };

        @Config.Name("Advancement Aliases")
        @Config.Comment("modid:advancement=stage[,stage] lines. Twilight Forest, End Expansion and Dungeon Additions count the advancement as complete while the player holds every listed stage.")
        public String[] advancementAliases = {
                "twilightforest:root=visited_twilight_forest",
                "twilightforest:progress_naga=tf_naga",
                "twilightforest:progress_lich=tf_lich",
                "twilightforest:progress_labyrinth=tf_labyrinth",
                "twilightforest:progress_hydra=tf_hydra",
                "twilightforest:progress_trophy_pedestal=tf_trophy_pedestal",
                "twilightforest:progress_knights=tf_knights",
                "twilightforest:progress_ur_ghast=tf_ur_ghast",
                "twilightforest:progress_yeti=tf_yeti",
                "twilightforest:progress_glacier=tf_glacier",
                "twilightforest:progress_merge=tf_merge",
                "twilightforest:progress_troll=tf_troll",
                "twilightforest:progress_thorns=tf_thorns",
                "twilightforest:progress_castle=tf_castle",
                "ee:root=visited_end",
                "minecraft:end/enter_end_gateway=ee_end_gateway",
                "ee:kill_constructor=ee_kill_constructor",
                "ee:kill_seeker=ee_kill_seeker",
                "ee:kill_seeker_prime=ee_kill_seeker_prime",
                "ee:kill_guilder=ee_kill_guilder",
                "ee:kill_lamentor=ee_kill_lamentor",
                "ee:kill_lidoped=ee_kill_lidoped",
                "ee:kill_knights=ee_kill_knights",
                "ee:kill_end_bug=ee_kill_end_bug",
                "ee:kill_stalker=ee_kill_stalker",
                "ee:kill_ultra_knight=ee_kill_ultra_knight",
                "ee:kill_chomper=ee_kill_chomper",
                "ee:kill_king=ee_kill_king",
                "ee:find_arena_key=ee_find_arena_key",
                "ee:find_purple=ee_find_purple",
                "ee:find_red=ee_find_red",
                "ee:find_cordium=ee_find_cordium",
                "ee:find_core=ee_find_core",
                "ee:find_soul=ee_find_soul",
                "ee:craft_memory_stone=ee_craft_memory_stone",
                "ee:craft_compulsor=ee_craft_compulsor",
                "ee:craft_infused_crystal=ee_craft_infused_crystal",
                "da:kill_void_blossom=da_void_blossom",
                "da:kill_great_wyrk=da_great_wyrk",
                "da:kill_night_lich=da_night_lich",
                "da:kill_obsidilith=da_obsidilith",
                "da:kill_voidclysm=da_voidclysm",
                "da:kill_kobf=da_flame_knight",
                "da:kill_high_king=da_high_king",
                "da:craft_blood_pendant=da_blood_pendant",
                "da:kill_imperial_halberd=da_imperial_halberd",
                "da:kill_aegyptian_colossus=da_aegyptian_colossus",
                "da:kill_aegyptian_warlord=da_aegyptian_warlord",
                "da:kill_everator=da_everator",
                "da:kill_fallen_stormvier=da_fallen_stormvier",
                "da:kill_dauntless=da_dauntless",
                "da:kill_apathyr=da_apathyr",
                "da:kill_cursed_sentinel=da_cursed_sentinel",
                "da:find_soul_star=da_find_soul_star"
        };

        @Config.Name("Research Stage Triggers")
        @Config.Comment("researchKey=stage lines. Completing the Thaumcraft research grants the stage (live, announced) and is also checked on login (silent). Do not map the same key in Stage To Thaumcraft Research.")
        public String[] researchStageTriggers = {
                "UNLOCKALCHEMY=awakened"
        };

        @Config.Name("Stage Announcements")
        @Config.Comment("stage=title|subtitle|chat|sound lines. Shown when the stage is granted live (not on login). Any part may be empty; sound empty uses Announcement Sound and - means no sound. Do not use | inside the text.")
        public String[] stageAnnouncements = {
                "awakened=Awakened|The arcane stirs in your blood once more.|The old magic wakes within you, as if it had only been sleeping.",
                "crossed=Crossed|Something stirs in the dark as you cross worlds.|As you cross the border between worlds, you feel as if something beyond the veil has noticed you.",
                "hunted=Hunted|The Cult has marked you.|Beneath, in the dunes and under the frozen castle, the old guardians have fallen to you. The Cult has taken notice, and it is hunting you now.",
                "empowered=Empowered|Your strength returns as the guardians fall.|With the Knight of Burning Flame and the Sun Spirit defeated, you feel your strength return. The Cult will not let it stand.",
                "harmonized=Harmonized|You stand at the summit of the old order.|You stand at the summit of what the old Arcanists achieved. Nothing of their craft remains beyond your mastery.",
                "resonant=Resonant|The old limits fall; new power answers.|You press past the limits the Arcanists set, and new knowledge and strength answer your call.",
                "ascendant=Ascendant|You have mastered all worlds and the void.|You have gained powers beyond anything the Arcanists ever comprehended. You are ready to face the threat that waits beyond the bounds of reality."
        };

        @Config.Name("Announcement Sound")
        @Config.Comment("Sound event played to the player (only them) with each announcement. [default: aqtweaks:spine_stage]")
        public String announcementSound = "aqtweaks:spine_stage";

        @Config.Name("Announcement Sound Volume")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double announcementSoundVolume = 1.0;

        @Config.Name("Announcement Sound Min Gap Ticks")
        @Config.Comment("A second announcement sound within this many ticks of the last one for the same player is skipped so the 15-second track never layers. 0 disables the guard. The text still shows.")
        @Config.RangeInt(min = 0, max = 24000)
        public int announcementSoundMinGapTicks = 320;

        @Config.Name("Stage Health Bonuses")
        @Config.Comment("stage=hitPoints lines (2 = one heart): max health added while the stage is held, on top of elixirs.")
        public String[] stageHealthBonuses = {
                "awakened=2",
                "crossed=2",
                "hunted=4",
                "empowered=6",
                "harmonized=8",
                "resonant=8",
                "ascendant=10"
        };

        @Config.Name("Stage Feather Bonuses")
        @Config.Comment("stage=halfFeathers lines (2 = one feather): max stamina added while the stage is held, on top of SolCarrot milestones.")
        public String[] stageFeatherBonuses = {
                "awakened=2",
                "crossed=2",
                "hunted=2",
                "empowered=2",
                "harmonized=4",
                "resonant=4",
                "ascendant=4"
        };
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_cult_hunt")
    public static class CultHuntConfig {
        @Config.Name("Enable Cult Hunt")
        @Config.Comment("A Crimson Cult hunting party periodically arrives near each player who holds the hunted stage (see docs/cultist-battlemage.md).")
        public static boolean enable = true;

        @Config.Name("Interval Minutes")
        @Config.Comment("Average minutes of play between two parties for one player (the clock stops while the player is somewhere prohibited, asleep or in an excluded dimension). Same at hunted and empowered.")
        @Config.RangeInt(min = 1, max = 1440)
        public static int intervalMinutes = 30;

        @Config.Name("Interval Jitter Minutes")
        @Config.Comment("The next party comes after the interval plus or minus up to this many minutes.")
        @Config.RangeInt(min = 0, max = 720)
        public static int jitterMinutes = 10;

        @Config.Name("Hunted Party")
        @Config.Comment("entityRegistryId=count lines: the party at the hunted stage.")
        public static String[] huntedParty = {
                "thaumcraft:cultistcleric=1",
                "thaumcraft:cultistknight=2",
                "crimsonrevelations:cultist_archer=1"
        };

        @Config.Name("Empowered Party")
        @Config.Comment("entityRegistryId=count lines: the party once the player holds the empowered stage (extermination protocol).")
        public static String[] empoweredParty = {
                "thaumcraft:cultistcleric=2",
                "thaumcraft:cultistknight=3",
                "crimsonrevelations:cultist_archer=2"
        };

        @Config.Name("Empowered Battlemage Chance")
        @Config.Comment("At the empowered stage, the chance that a party is a single Battlemage (Battlemage Entity) instead of the Empowered Party. Rolled once per party. 0 turns it off.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public static double empoweredBattlemageChance = 0.10;

        @Config.Name("Battlemage Entity")
        @Config.Comment("Registry id of the mage that can replace an empowered party.")
        public static String battlemageEntity = "aqtweaks:cultist_battlemage";

        @Config.Name("Enable Guaranteed Empowered Battlemage")
        @Config.Comment("A player who holds empowered and not the Battlemage Encounter Stage gets one guaranteed Battlemage ambush after returning to the Overworld (outside prohibited structures), bypassing the interval and the chance roll. Needs Enable Cult Hunt.")
        public static boolean guaranteedBattlemage = true;

        @Config.Name("Guaranteed Battlemage Delay Seconds")
        @Config.Comment("Seconds a player must stay in the Overworld, outside prohibited structures, before the guaranteed Battlemage arrives. Entering the Overworld or leaving a prohibited structure restarts the delay.")
        @Config.RangeInt(min = 1, max = 600)
        public static int guaranteedBattlemageDelaySeconds = 15;

        @Config.Name("Battlemage Encounter Stage")
        @Config.Comment("Game stage granted when the Battlemage ambush arrives, when a hunt party rolls the Battlemage, or when the player kills a Battlemage Entity. It also stops the guaranteed ambush from firing again. Blank turns the guaranteed ambush off.")
        public static String battlemageEncounterStage = "encountered_battlemage";

        @Config.Name("Min Distance")
        @Config.Comment("The portal opens at least this many blocks from the player.")
        @Config.RangeInt(min = 8, max = 96)
        public static int minDistance = 24;

        @Config.Name("Max Distance")
        @Config.RangeInt(min = 12, max = 128)
        public static int maxDistance = 40;

        @Config.Name("Nearby Cult Mob Cap")
        @Config.Comment("A party is held back (retried) while this many cult mobs from the party lists are already within Cap Radius blocks of the player. The empowered party has 7 members, so keep this at 8 or more.")
        @Config.RangeInt(min = 1, max = 64)
        public static int nearbyCap = 8;

        @Config.Name("Cap Radius")
        @Config.RangeInt(min = 16, max = 256)
        public static int capRadius = 64;

        @Config.Name("Retry Seconds")
        @Config.Comment("When a party cannot arrive (no spot, cap reached), try again after this many seconds.")
        @Config.RangeInt(min = 5, max = 3600)
        public static int retrySeconds = 30;

        @Config.Name("Prohibited Structures")
        @Config.Comment("Structure names (In Control's structure test, so Home works): the clock stops while the player is in one, and no party portal opens in one.")
        public static String[] prohibitedStructures = {"Home"};

        @Config.Name("Excluded Dimensions")
        @Config.Comment("Dimension ids where the clock stops and no party arrives.")
        public static int[] excludedDimensions = new int[0];

        @Config.Name("Skip Creative And Spectator")
        public static boolean skipCreative = true;

        @Config.Name("Home Watch")
        public static final HomeWatch homeWatch = new HomeWatch();

        /** Home Watch (plan 20261223-0930, docs/cultist-battlemage.md): the cult comes for a taglock, then works a ritual. */
        public static class HomeWatch {
            @Config.Name("Enable Home Watch")
            @Config.Comment("At midnight a hunted player with a home may sense a hostile presence near it. If they do not defend the home before dawn, the cult takes a taglock and a ritual (a hex or a voodoo stab) lands some days later. Needs Bewitchment, Game Stages and In Control.")
            public boolean enable = true;

            @Config.Name("Home Watch Stage")
            @Config.Comment("The game stage a player must hold to be watched (the hunting stage).")
            public String stage = "hunted";

            @Config.Name("Roll Time Of Day")
            @Config.Comment("Time of day (0 to 23999, 18000 = midnight) at which each home rolls. Detected on the world clock, so Somnia sleeping still crosses it once.")
            @Config.RangeInt(min = 0, max = 23999)
            public int rollTimeOfDay = 18000;

            @Config.Name("Window Ends Time Of Day")
            @Config.Comment("Time of day at which the window closes (0 = dawn). The player has from the roll until then to reach the home.")
            @Config.RangeInt(min = 0, max = 23999)
            public int windowEndsTimeOfDay = 0;

            @Config.Name("Roll Base Chance")
            @Config.Comment("Percent chance per night (once the cooldown has passed) that a hunted player with a home senses a presence.")
            @Config.RangeInt(min = 0, max = 100)
            public int rollBaseChance = 5;

            @Config.Name("Roll Increment")
            @Config.Comment("Percent added to the chance after each night that did not roll an incident (0 = a flat chance).")
            @Config.RangeInt(min = 0, max = 100)
            public int rollIncrement = 0;

            @Config.Name("Roll Max")
            @Config.Comment("The chance never rises above this percent.")
            @Config.RangeInt(min = 1, max = 100)
            public int rollMax = 100;

            @Config.Name("Home Cooldown Days")
            @Config.Comment("World days after an incident ends (the ritual lands, is absorbed or is cancelled, or the home is defended) before another can roll.")
            @Config.RangeInt(min = 0, max = 365)
            public int cooldownDays = 14;

            @Config.Name("Wake Sleeping Player")
            @Config.Comment("Wake a player who is in bed when the presence is sensed, so they can react before dawn.")
            public boolean wakeSleepingPlayer = true;

            @Config.Name("Arrive Radius")
            @Config.Comment("Blocks from the home bed (same dimension) within which the player counts as having come to defend it.")
            @Config.RangeInt(min = 4, max = 128)
            public int arriveRadius = 24;

            @Config.Name("Leave Radius")
            @Config.Comment("During the raid, going farther than this from the home bed (or to another dimension) loses it.")
            @Config.RangeInt(min = 8, max = 512)
            public int leaveRadius = 80;

            @Config.Name("Raid Timeout Minutes")
            @Config.Comment("Minutes of game time (1200 ticks each) after the party arrives before an undefended home is lost.")
            @Config.RangeInt(min = 1, max = 120)
            public int raidTimeoutMinutes = 10;

            @Config.Name("Already Home Arrival Delay Seconds")
            @Config.Comment("When the player is already home as the presence is sensed, the party arrives after this many seconds.")
            @Config.RangeInt(min = 0, max = 600)
            public int alreadyHomeDelaySeconds = 20;

            @Config.Name("Enable Home Watch Notice")
            @Config.Comment("Chat lines for the presence, the fade, and the taglock warning.")
            public boolean enableNotice = true;

            @Config.Name("Ritual Delay Min Days")
            @Config.Comment("The ritual lands this many to Ritual Delay Max Days dawns (counted only while the owner is online) after the taglock, at the next midnight.")
            @Config.RangeInt(min = 1, max = 30)
            public int ritualDelayMinDays = 2;

            @Config.Name("Ritual Delay Max Days")
            @Config.RangeInt(min = 1, max = 30)
            public int ritualDelayMaxDays = 4;

            @Config.Name("Hex Chance")
            @Config.Comment("Chance the ritual is a hex (a Bewitchment curse); otherwise it is a voodoo stab. 0.4 = 40% hex, 60% stab.")
            @Config.RangeDouble(min = 0.0D, max = 1.0D)
            public double hexChance = 0.4D;

            @Config.Name("Hex Curses")
            @Config.Comment("Curse registry ids the hex picks from (a curse the player already carries is skipped).")
            public String[] hexCurses = {"bewitchment:misfortune", "bewitchment:hydrophobia", "bewitchment:overheating",
                    "bewitchment:solar_hatred", "bewitchment:darkness", "bewitchment:palor_pestilence",
                    "bewitchment:paranoia"};

            @Config.Name("Hex Duration Ticks")
            @Config.Comment("How long a hex lasts (6000 = 5 minutes).")
            @Config.RangeInt(min = 20, max = 1728000)
            public int hexDurationTicks = 6000;

            @Config.Name("Hex Duration Empowered Ticks")
            @Config.Comment("How long a hex lasts for a player who also holds the empowered stage.")
            @Config.RangeInt(min = 20, max = 1728000)
            public int hexDurationEmpoweredTicks = 9000;

            @Config.Name("Voodoo Damage")
            @Config.Comment("Magic damage of the voodoo stab (half hearts).")
            @Config.RangeDouble(min = 0.0D, max = 100.0D)
            public double voodooDamage = 6.0D;

            @Config.Name("Voodoo Damage Empowered")
            @Config.Comment("Magic damage of the voodoo stab for a player who also holds the empowered stage.")
            @Config.RangeDouble(min = 0.0D, max = 100.0D)
            public double voodooDamageEmpowered = 9.0D;

            @Config.Name("Voodoo Weakness Ticks")
            @Config.Comment("Weakness applied by the stab (200 = 10 seconds).")
            @Config.RangeInt(min = 0, max = 12000)
            public int voodooWeaknessTicks = 200;

            @Config.Name("Cleansing Cancels Pending Ritual")
            @Config.Comment("A Bewitchment Curse Cleansing rite performed while a ritual is pending burns the taglock and cancels it.")
            public boolean cleansingCancels = true;

            @Config.Name("Grace Minutes After Stage")
            @Config.Comment("Minutes after the player is first seen holding the stage before any incident can start.")
            @Config.RangeInt(min = 0, max = 600)
            public int graceMinutes = 20;
        }
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_harvest", category = "")
    public static class HarvestModuleConfig {
        @Config.Name("General")
        @Config.Comment("Pack tool tiers: tool harvest level overrides for mods whose tool materials have no config.")
        public static final HarvestGeneral general = new HarvestGeneral();
    }

    public static class HarvestGeneral {
        @Config.Name("Enable Tool Tier Overrides")
        @Config.Comment("When false, every tool keeps the harvest level its own mod gives it.")
        public boolean enable = true;

        @Config.Name("Tool Material Levels")
        @Config.Comment("toolMaterialName=harvestLevel lines. Names are printed by /aqharvest dump (Tool materials). Metallurgy metals are set in metallurgy_reforged/materials.json instead.")
        public String[] toolMaterialLevels = {
                "embers:copper=1",
                "KNIGHTMETAL=4",
                "spartantwilight:knightly=4",
                "STEELEAF=4",
                "spartantwilight:steeleaf=4",
                "octine=4",
                "valonite=5",
                "TERRASTEEL=5",
                "VOID=6",
                "AETHERIUM=6",
                "ICHORIUM=7",
                "TA_MOONSTONE=3",
                "TA_AURORIANSTEEL=4",
                "spartanweaponry:nickel=2",
                "spartanweaponry:lead=2",
                "spartanweaponry:silver=2",
                "spartanweaponry:electrum=2",
                "spartanweaponry:steel=3",
                "spartanweaponry:platinum=6"
        };

        @Config.Name("Item Levels")
        @Config.Comment("itemRegistryId=harvestLevel lines, checked before the material. For items that share a material with items at another tier.")
        public String[] itemLevels = {
                "astralsorcery:itemchargedcrystalaxe=4",
                "astralsorcery:itemchargedcrystalpickaxe=4",
                "astralsorcery:itemchargedcrystalshovel=4",
                "astralsorcery:itemchargedcrystalsword=4"
        };
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_gearstats", category = "")
    public static class GearStatsModuleConfig {
        @Config.Name("General")
        @Config.Comment("Pack gear stats: durability, mining efficiency, attack damage and speed, armor and toughness for items whose mod has no stat config (docs/gear-stats.md).")
        public static final GearStatsGeneral general = new GearStatsGeneral();
    }

    public static class GearStatsGeneral {
        @Config.Name("Enable Gear Stat Overrides")
        @Config.Comment("When false, every item keeps the stats its own mod gives it. Metallurgy, Embers tools, The Aurorian and a few End Expansion weapons are edited in their own config files instead.")
        public boolean enable = true;

        @Config.Name("Tool Materials")
        @Config.Comment("toolMaterialName=durability,efficiency,damage,speed lines. Blank field keeps the item's own value. Names are printed by /aqharvest dump (Tool materials). damage is the full sword damage the dump prints; speed is attacks per second.")
        public String[] toolMaterials = {};

        @Config.Name("Armor Materials")
        @Config.Comment("armorMaterialName=setArmor,setToughness,chestplateDurability lines. setArmor is split over the four pieces in the ratio of the material's own values (remainder to the chestplate); setToughness is divided by four; piece durability follows the vanilla 11:16:15:13 ratio. Names are printed by /aqharvest dump (Armor materials).")
        public String[] armorMaterials = {};

        @Config.Name("Items")
        @Config.Comment("itemRegistryId=durability,efficiency,damage,speed,pieceArmor,pieceToughness lines, checked before the material. For items that share a material with items at another tier, and for sets with missing pieces. pieceArmor and pieceToughness are for that one piece; durability is that item's own maximum.")
        public String[] items = {};
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_patchouli", category = "")
    public static class PatchouliModuleConfig {
        @Config.Name("Inventory Tab")
        @Config.Comment("Patchouli's inventory guidebook button as a left-side tab (client only).")
        public static final PatchouliInventoryTab inventoryTab = new PatchouliInventoryTab();

        @Config.Name("General")
        @Config.Comment("Game Stage gating of Patchouli entries and the unlock feedback (client). Needs Patchouli's own 'Disable Advancement Locking' set to false in patchouli.cfg.")
        public static final PatchouliGeneral general = new PatchouliGeneral();
    }

    public static class PatchouliGeneral {
        @Config.Name("Enable Game Stage Gating")
        @Config.Comment("An entry, page or turn-in whose advancement is gamestage:<stage> is unlocked while the player holds that stage. An advancement listed in Advancement Aliases (Twilight Forest progress, End Expansion and Dungeon Additions) is unlocked while the player holds its aliased stages.")
        public boolean enableGameStageGating = true;

        @Config.Name("Treat Unmapped Advancements As Done")
        @Config.Comment("This pack disables vanilla advancements, so with Patchouli's advancement locking on every entry that names an ordinary advancement would stay locked forever (the Twilight Forest and Arcane Archives guides do). True treats those as done, so the books read as they do with locking off and only gamestage: and aliased entries are gated. False leaves them to Patchouli.")
        public boolean treatUnmappedAdvancementsAsDone = true;

        @Config.Name("Show Action Bar Notice")
        @Config.Comment("Also show 'New entries unlocked' on the action bar when a stage unlocks Patchouli entries. Patchouli's own toast is the main alert.")
        public boolean showActionBarNotice = false;

        @Config.Name("Unlock Sound")
        @Config.Comment("Thaumcraft sound played when a stage unlocks Patchouli entries: write, learn, or none. Needs Thaumcraft.")
        public String unlockSound = "write";
    }

    public static class PatchouliInventoryTab {
        @Config.Name("Move Inventory Button To Sidebar")
        @Config.Comment("Replace Patchouli's small inventory book button with a 32x28 tab on the left of the inventory (between the Skills tab and the Comfort tab). False keeps Patchouli's own button.")
        public boolean moveInventoryButtonToSidebar = true;

        @Config.Name("Inventory Tab Offset X")
        @Config.Comment("Pixels added to the tab's X position (negative moves it left).")
        @Config.RangeInt(min = -200, max = 200)
        public int tabOffsetX = 0;

        @Config.Name("Inventory Tab Offset Y")
        @Config.Comment("Pixels added to the tab's Y position (negative moves it up).")
        @Config.RangeInt(min = -200, max = 200)
        public int tabOffsetY = 0;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_spawning", category = "")
    public static class SpawningModuleConfig {
        @Config.Name("General")
        @Config.Comment("Filter InControl/vanilla potential spawn lists by pack surface vs underground ids.")
        public static final SpawningGeneral general = new SpawningGeneral();
    }

    public static class SpawningGeneral {
        @Config.Name("Enable Spawning Module")
        @Config.Comment("Master switch. When false, PotentialSpawns is not filtered, pack fill and mixed groups are off, the hostile cap is vanilla 70, and cage fail delay is not applied.")
        public boolean enable = true;

        @Config.Name("Index In Control Potential Spawn Rules")
        @Config.Comment({"In Control checks every potentialspawn rule for every spawn-list query and each biome-restricted rule asks the world for the biome again.",
                "With this on, the rules whose dimension, biomereg and creaturetype cannot match the query are skipped before In Control's own matching,",
                "in the original order, so adding rules costs almost nothing. Rules are matched exactly as before; turn off to compare."})
        public boolean indexPotentialSpawnRules = true;

        @Config.Name("Use Potential Spawn Table")
        @Config.Comment({"Builds the rows that regenerate_potentialspawn.py writes to In Control's potentialspawn.json from the same pack files",
                "(mob_tier.json, mob_spawnrules.cfg, mob_biometypes.json, biome_mappings.json and the others) and uses them instead of In Control's rules:",
                "one lookup per spawn-list query. In Control's potentialspawn.json is then not read for spawning (see the next option).",
                "Run /aqspawntable verify first: it compares the table with In Control's file for every dimension, biome and creature type.",
                "If the files cannot be read, In Control's rules are used."})
        public boolean usePotentialSpawnTable = true;

        @Config.Name("Shadow Spawn Conditions")
        @Config.Comment({"Runs spawn_conditions.json, spawn_modifiers.json and spawn_gear.json (pack folder) beside In Control at every spawn check and join,",
                "without deciding anything, and counts every case where they would decide or give differently. See /aqspawntable shadow.",
                "Costs a little per spawn; for testing the rule files. Does nothing while Spawn Rules Decide is on."})
        public boolean shadowSpawnConditions = false;

        @Config.Name("Spawn Trace")
        @Config.Comment({"Writes what happened to the mobs listed in Spawn Trace Mobs to config/arcanaquesttweaks/spawn_trace.log: every spawn check and join",
                "(In Control's result, the conditions table's result, the live counts), each time the potential spawn table offered or withheld the mob,",
                "and what the pack filler and spawn parties did. For finding out why a mob appeared or did not. /aqspawntable trace on does the same until restart."})
        public boolean spawnTrace = false;

        @Config.Name("Spawn Trace All Mobs")
        @Config.Comment({"With the spawn trace on, every other mob is also covered: each spawn check and join is counted per mob and written as a tally with each summary.",
                "A mob that is not in Spawn Trace Mobs is only logged line by line after the shadow comparison finds a mismatch for it (up to 50 mobs per session);",
                "from then on it is watched in full. Mobs in Spawn Trace Mobs get a line for every event."})
        public boolean spawnTraceAllMobs = false;

        @Config.Name("Spawn Trace Mobs")
        @Config.Comment("Mob ids that get a line for every spawn check, join and potential-spawn offer. Use * for every mob (a lot of output).")
        public String[] spawnTraceMobs = {"minecraft:squid", "minecraft:vindication_illager", "grimoireofgaia:goblin_feral",
                "thaumcraft:cultistknight", "thaumcraft:cultistcleric", "crimsonrevelations:cultist_archer"};

        @Config.Name("Spawn Trace Summary Seconds")
        @Config.Comment({"While the spawn trace is on, every this many seconds it also writes the comparison with In Control (the /aqspawntable shadow counts,",
                "and the list of differences when it has changed) and, for each watched mob, how many are really alive against In Control's count. 0 turns this off."})
        @Config.RangeInt(min = 0, max = 3600)
        public int spawnTraceSummarySeconds = 60;

        @Config.Name("Spawn Rules Decide")
        @Config.Comment({"Tweaks decides every spawn from spawn_conditions.json, spawn_modifiers.json and spawn_gear.json, and In Control's own spawn.json rules do nothing:",
                "conditions at the spawn check and join, then each mob that joins gets its modifiers and gear once.",
                "Needs all three files to load cleanly (see /aqspawntable check); if any does not, In Control keeps deciding.",
                "Takes effect at once. Run with Shadow Spawn Conditions first: the comparison is not available while this is on."})
        public boolean spawnRulesDecide = true;

        @Config.Name("Potential Spawn Table Directory")
        @Config.Comment("Pack folder under the Forge config directory that holds the files the table is built from.")
        public String potentialSpawnTableDirectory = "arcanaquest";

        @Config.Name("Potential Spawn Table Keeps In Control Rules")
        @Config.Comment({"Also run In Control's own potentialspawn.json rules after the table, for hand-written rules.",
                "Leave off while that file still holds the generated rules, or every mob is added twice."})
        public boolean potentialSpawnTableKeepsInControlRules = false;

        @Config.Name("Filter Potential Spawns")
        @Config.Comment("At the spawn pick coordinate, drop surface-only mobs in caves and underground-only mobs on the surface.")
        public boolean filterPotentialSpawns = true;

        @Config.Name("Spawn Type File")
        @Config.Comment("Pack JSON under the Forge config directory. Default is DEVBOX config/arcanaquest/mob_overworldspawntype.json. Tweaks does not ship or write this file.")
        public String spawnTypeFile = "arcanaquest/mob_overworldspawntype.json";

        @Config.Name("Spawn Structure File")
        @Config.Comment("Pack JSON under the Forge config directory. Structure name to entity ids for cave layer exemption. Tweaks does not ship or write this file.")
        public String spawnStructureFile = "arcanaquest/mob_structurespawns.json";

        @Config.Name("Cave Max Y")
        @Config.Comment("Cave pick when Y is strictly below this and sky light is at or below Max Cave Sky Light.")
        @Config.RangeInt(min = -64, max = 256)
        public int caveMaxY = 60;

        @Config.Name("Max Cave Sky Light")
        @Config.Comment("Closed cave if sky light (0-15) is <= this. 0 avoids treating forest canopy as cave.")
        @Config.RangeInt(min = 0, max = 15)
        public int maxCaveSkyLight = 0;

        @Config.Name("Layer Filter Dimensions")
        @Config.Comment("Dimension ids where the cave/surface filter runs (surface-only mobs dropped in caves, underground-only mobs dropped on the surface; a cave is Y below Cave Max Y with sky light at or below Max Cave Sky Light). Default 0 (Overworld). Add an id to opt a dimension in. Only mobs on the spawn type lists are affected, and the cave test assumes a dimension with a sky, so check Nether/End-like dimensions before adding one. Pack size and mixed groups are not limited by dimension.")
        public int[] layerFilterDimensions = new int[] {0};

        @Config.Name("Monster Only")
        @Config.Comment("Only EnumCreatureType.MONSTER. Animals, water, and ambient are unchanged.")
        public boolean monsterOnly = true;

        @Config.Name("Fill Pack Size")
        @Config.Comment("After the first ticking spawn, roll a pack size in [min, max] from pack mob_tier + mob_spawnrules unless overridden.")
        public boolean fillPackSize = true;

        @Config.Name("Max Extra Attempts")
        @Config.Comment("Placement tries (each with a Y scan) to finish a pack after the first mob.")
        @Config.RangeInt(min = 1, max = 64)
        public int maxExtraAttempts = 24;

        @Config.Name("Pack Radius")
        @Config.Comment("XZ radius around the first mob for extra members.")
        @Config.RangeInt(min = 1, max = 16)
        public int packRadius = 8;

        @Config.Name("Y Range")
        @Config.Comment("Vertical scan around the first mob so cave floors still fill when vanilla ΔY is 0.")
        @Config.RangeInt(min = 0, max = 16)
        public int yRange = 8;

        @Config.Name("Group Size Cap")
        @Config.Comment("Hard ceiling for rolled pack size and overrides.")
        @Config.RangeInt(min = 1, max = 16)
        public int groupSizeCap = 8;

        @Config.Name("Group Size Overrides")
        @Config.Comment("modid:path=min-max (or min,max). Overrides pack tier group counts for that id. Delete a line to use the tier table.")
        public String[] groupSizeOverrides = new String[] {
            "grimoireofgaia:goblin_feral=3-5"
        };

        @Config.Name("Spawn Tier File")
        @Config.Comment("Pack JSON under the Forge config directory. Maps entity ids to common/uncommon/rare/…. Tweaks does not ship or write this file.")
        public String spawnTierFile = "arcanaquest/mob_tier.json";

        @Config.Name("Spawn Rules File")
        @Config.Comment("Pack Forge cfg under the Forge config directory. *_group_min / *_group_max per tier. Tweaks does not ship or write this file.")
        public String spawnRulesFile = "arcanaquest/mob_spawnrules.cfg";

        @Config.Name("Enable Mixed Groups")
        @Config.Comment("After a natural ticking spawn, place companions from pack JSON. Cage spawners and TC portals never trigger this.")
        public boolean enableMixedGroups = true;

        @Config.Name("Spawn Parties File")
        @Config.Comment("Pack JSON under the Forge config directory. Tweaks does not ship or write this file. Missing file turns mixed groups off.")
        public String spawnPartiesFile = "arcanaquest/mob_spawnparties.json";

        @Config.Name("Hostile Mob Cap")
        @Config.Comment("EnumCreatureType.MONSTER max used by findChunksForSpawning. Vanilla is 70. Does not affect animals, water, ambient, cage spawners, or TC portals.")
        @Config.RangeInt(min = 1, max = 1000)
        public int hostileMobCap = 140;

        @Config.Name("Cage Fail Recheck Delay")
        @Config.Comment("Ticks to wait after a failed cage spawn attempt. Does not change successful spawn delay (vanilla 200-800). 1 is the minimum to avoid every-tick retry.")
        @Config.RangeInt(min = 1, max = 200)
        public int cageFailRecheckDelay = 20;

        @Config.Name("Dry World Spawn Radius")
        @Config.Comment("When vanilla's randomised player spawn (new world, respawn without a bed) lands in or on water, move it to the nearest dry ground within this many blocks. Loaded chunks only; if none is found the vanilla point is kept. 0 turns it off. Surface dimensions only.")
        @Config.RangeInt(min = 0, max = 256)
        public int dryWorldSpawnRadius = 64;

        @Config.Name("Dry World Spawn Far Radius")
        @Config.Comment("When the near search finds no dry ground (a spawn in the middle of an ocean), look this many blocks out for land using the biome provider, load at most 48 chunks to confirm real dry ground, and move the player and the world spawn there. 0 turns the far search off. Surface dimensions only.")
        @Config.RangeInt(min = 0, max = 4096)
        public int dryWorldSpawnFarRadius = 1536;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_reskillable", category = "")
    public static class ReskillableModuleConfig {
        @Config.Name("General")
        @Config.Comment("Master switch for per-level Reskillable drip bonuses. Stamina perk ids stay in aqtweaks_stamina.cfg.")
        public static final ReskillableGeneral general = new ReskillableGeneral();

        @Config.Name("Attack")
        public static final ReskillableAttack attack = new ReskillableAttack();

        @Config.Name("Defense")
        public static final ReskillableDefense defense = new ReskillableDefense();

        @Config.Name("Agility")
        public static final ReskillableAgility agility = new ReskillableAgility();

        @Config.Name("Building")
        public static final ReskillableBuilding building = new ReskillableBuilding();

        @Config.Name("Mining")
        public static final ReskillableMining mining = new ReskillableMining();

        @Config.Name("Gathering")
        public static final ReskillableGathering gathering = new ReskillableGathering();

        @Config.Name("Farming")
        public static final ReskillableFarming farming = new ReskillableFarming();

        @Config.Name("Magic")
        public static final ReskillableMagic magic = new ReskillableMagic();

        @Config.Name("Perks")
        @Config.Comment("Tree layout for Tweaks-registered traits. Restart after edit. Does not hot-reload.")
        public static final ReskillablePerks perks = new ReskillablePerks();

        @Config.Name("Respite")
        @Config.Comment("Lethal-save effect knobs. Layout/cost stay under Perks.")
        public static final ReskillableRespite respite = new ReskillableRespite();

        @Config.Name("Starter Combat Perks")
        @Config.Comment("Effect knobs for the Warrior, Archer, Scout and Miner class perks (Hold the Line, Steady Draw, Fleetfoot, Vein Rhythm). Layout stays under Perks.")
        public static final ReskillableStarterCombatPerks starterCombat = new ReskillableStarterCombatPerks();

        @Config.Name("Starter Scholar Perks")
        @Config.Comment("Effect knobs for the Scholar class perk Studious (three research cards and Steady Focus). Layout stays under Perks.")
        public static final ReskillableStarterScholarPerks starterScholar = new ReskillableStarterScholarPerks();

        @Config.Name("Starter Home Perks")
        @Config.Comment("Effect knobs for the Homesteader class perk Hearthkeeper (Open Hearth, the home box, Carry the Warmth). Layout stays under Perks.")
        public static final ReskillableStarterHomePerks starterHome = new ReskillableStarterHomePerks();
    }

    /** Studious effect numbers (starter-class plan 13 and 13.8). */
    public static class ReskillableStarterScholarPerks {
        @Config.Name("Studious Extra Choice")
        @Config.Comment("A Scholar's theory starts with a few rounds that offer 3 cards instead of 2 (Thaumcraft bonusDraws).")
        public boolean extraChoice = true;

        @Config.Name("Studious Extra Choice Rounds")
        @Config.Comment("How many rounds of a theory offer the third card when Studious Extra Choice is on.")
        @Config.RangeInt(min = 0, max = 20)
        public int extraChoiceRounds = 3;

        @Config.Name("Eureka Lead Threshold")
        @Config.Comment("Eureka is offered once the leading category has at least this much progress.")
        @Config.RangeInt(min = 1, max = 200)
        public int eurekaLeadThreshold = 30;

        @Config.Name("Eureka Bonus")
        @Config.Comment("Progress Eureka adds to the leading category. A normal Study card adds 15 to 25.")
        @Config.RangeInt(min = 0, max = 100)
        public int eurekaBonus = 15;

        @Config.Name("Eureka Inspiration Cost")
        @Config.Comment("Inspiration Eureka costs. A normal card costs 1, so 0 is the refund of 1. Negative values give inspiration.")
        @Config.RangeInt(min = -3, max = 3)
        public int eurekaInspirationCost = 0;

        @Config.Name("Cross-Reference Bonus")
        @Config.Comment("Progress Cross-Reference adds to each category that already has progress.")
        @Config.RangeInt(min = 0, max = 50)
        public int crossReferenceBonus = 5;

        @Config.Name("Cross-Reference Max Categories")
        @Config.RangeInt(min = 1, max = 8)
        public int crossReferenceMaxCategories = 4;

        @Config.Name("Cross-Reference Min Categories")
        @Config.Comment("Cross-Reference is offered once at least this many categories carry progress.")
        @Config.RangeInt(min = 1, max = 8)
        public int crossReferenceMinCategories = 2;

        @Config.Name("Cross-Reference Inspiration Cost")
        @Config.RangeInt(min = -3, max = 3)
        public int crossReferenceInspirationCost = 1;

        @Config.Name("Second Opinion Extra Draws")
        @Config.Comment("Rounds that offer 3 cards, added to the theory when Second Opinion is played.")
        @Config.RangeInt(min = 0, max = 10)
        public int secondOpinionExtraDraws = 1;

        @Config.Name("Second Opinion Progress")
        @Config.Comment("Progress Second Opinion adds to the leading category.")
        @Config.RangeInt(min = 0, max = 50)
        public int secondOpinionProgress = 5;

        @Config.Name("Second Opinion Inspiration Cost")
        @Config.RangeInt(min = -3, max = 3)
        public int secondOpinionInspirationCost = 0;

        @Config.Name("Steady Focus Cooldown Reduction")
        @Config.Comment("The Scholar's focus cooldowns are this much shorter (0.25 is 25% shorter). 0 turns it off.")
        @Config.RangeDouble(min = 0.0D, max = 0.9D)
        public double steadyFocusCooldownReduction = 0.25D;
    }

    /** Hearthkeeper effect numbers (starter-class plan 13.6). */
    public static class ReskillableStarterHomePerks {
        @Config.Name("Open Hearth Range")
        @Config.Comment("Blocks around the Homesteader (same dimension) that count as nearby. 0 turns Open Hearth off.")
        @Config.RangeDouble(min = 0.0D, max = 64.0D)
        public double openHearthRange = 16.0D;

        @Config.Name("Open Hearth Visitor Bonus")
        @Config.Comment("Comfort score added for every other player (not a Homesteader) near a Homesteader.")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double visitorBonus = 8.0D;

        @Config.Name("Open Hearth Keeper Curve")
        @Config.Comment("The Homesteader's own bonus for company: the first other player nearby adds the first number, the second the second, and so on.")
        public double[] keeperCurve = {6.0D, 4.0D, 3.0D, 2.0D};

        @Config.Name("Open Hearth Keeper Tail")
        @Config.Comment("Bonus for each further player after the curve runs out.")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double keeperTail = 1.0D;

        @Config.Name("Open Hearth Keeper Cap")
        @Config.Comment("The most the Homesteader's company bonus can reach. 0 or less means no cap.")
        @Config.RangeDouble(min = 0.0D, max = 200.0D)
        public double keeperCap = 15.0D;

        @Config.Name("Home Box Score Bonus")
        @Config.Comment("Anyone resting inside a Homesteader's home (the cached home area anchored on their bed, even while they are offline) gets this share of their cozy score on top. 0.15 is +15%.")
        @Config.RangeDouble(min = 0.0D, max = 2.0D)
        public double homeBoxScoreBonus = 0.15D;

        @Config.Name("Carry the Warmth Extra")
        @Config.Comment("Rested lasts this much longer after resting inside a Homesteader's home. 0.5 is half again as long. 0 turns it off.")
        @Config.RangeDouble(min = 0.0D, max = 4.0D)
        public double carryTheWarmthExtra = 0.5D;
    }

    /** Class-perk effect numbers (plan 13). Cell, enable flag and parent skill live in {@link ReskillablePerks}. */
    public static class ReskillableStarterCombatPerks {
        @Config.Name("Hold the Line Range")
        @Config.Comment("Blocks around the player in which hostile mobs (and mobs targeting the player) count for Hold the Line.")
        @Config.RangeDouble(min = 2.0D, max = 32.0D)
        public double holdLineRange = 8.0D;

        @Config.Name("Hold the Line Per Enemy")
        @Config.Comment("Damage reduction for each enemy beyond the first in range. 0.15 = 15 percent.")
        @Config.RangeDouble(min = 0.0D, max = 0.5D)
        public double holdLinePerEnemy = 0.15D;

        @Config.Name("Hold the Line Cap")
        @Config.Comment("Largest total damage reduction from Hold the Line. 0.60 = 60 percent (reached with five enemies at 0.15 each).")
        @Config.RangeDouble(min = 0.0D, max = 0.95D)
        public double holdLineCap = 0.60D;

        @Config.Name("Steady Draw Full Draw Ticks")
        @Config.Comment("Bow draw time at which the hold cost starts. Raise for modded bows that draw slower.")
        @Config.RangeInt(min = 1, max = 200)
        public int steadyDrawFullTicks = 20;

        @Config.Name("Steady Draw Arrow Return Chance")
        @Config.Comment("Chance 0..1 that an arrow which hit an entity is returned as an item at the target's feet.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double steadyDrawReturnChance = 0.75D;

        @Config.Name("Fleetfoot Sneak Speed Restore")
        @Config.Comment("Fraction of the vanilla sneak slowdown given back while sneaking (0.5 = half of the penalty).")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double fleetfootSneakRestore = 0.5D;

        @Config.Name("Fleetfoot Light Weapon Sprint Bonus")
        @Config.Comment("Sprint speed bonus (fraction) while holding a LIGHT weapon or an empty hand.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double fleetfootSprintBonus = 0.10D;

        @Config.Name("Fleetfoot Free Sprint Ticks")
        @Config.Comment("Stamina-free ticks at the start of each sprint. 60 = 3 seconds.")
        @Config.RangeInt(min = 0, max = 400)
        public int fleetfootFreeSprintTicks = 60;

        @Config.Name("Fleetfoot Free Sprint Rearm Ticks")
        @Config.Comment("The free sprint start only applies after this many ticks of not sprinting, so stop-start sprinting cannot chain it.")
        @Config.RangeInt(min = 0, max = 400)
        public int fleetfootFreeSprintRearmTicks = 40;

        @Config.Name("Vein Rhythm Window Ticks")
        @Config.Comment("Breaks closer together than this keep the stacks. 40 = 2 seconds.")
        @Config.RangeInt(min = 1, max = 400)
        public int veinRhythmWindowTicks = 40;

        @Config.Name("Vein Rhythm Max Stacks")
        @Config.RangeInt(min = 1, max = 20)
        public int veinRhythmMaxStacks = 5;

        @Config.Name("Vein Rhythm Bonus Per Stack")
        @Config.Comment("Break speed bonus per stack (0.04 = 4%).")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double veinRhythmBonusPerStack = 0.04D;
    }

    public static class ReskillablePerks {
        @Config.Name("Melee Efficiency")
        public ReskillablePerkLayout meleeEfficiency = new ReskillablePerkLayout(
                3, 0, 3, "reskillable:attack", "reskillable:attack|16", "reskillable:agility|12");

        @Config.Name("Ranged Efficiency")
        public ReskillablePerkLayout rangedEfficiency = new ReskillablePerkLayout(
                2, 2, 3, "reskillable:attack", "reskillable:attack|16", "reskillable:agility|12");

        @Config.Name("Shield Efficiency")
        public ReskillablePerkLayout shieldEfficiency = new ReskillablePerkLayout(
                0, 0, 2, "reskillable:defense", "reskillable:defense|12");

        @Config.Name("Adrenaline")
        public ReskillablePerkLayout adrenaline = new ReskillablePerkLayout(
                1, 1, 3, "reskillable:agility", "reskillable:agility|16", "reskillable:defense|12");

        @Config.Name("Expert Climber")
        public ReskillablePerkLayout expertClimber = new ReskillablePerkLayout(
                2, 2, 3, "reskillable:agility", "reskillable:agility|20");

        @Config.Name("Marathon Runner")
        public ReskillablePerkLayout marathonRunner = new ReskillablePerkLayout(
                0, 1, 3, "reskillable:agility", "reskillable:agility|16");

        @Config.Name("Cardio Master")
        public ReskillablePerkLayout cardioMaster = new ReskillablePerkLayout(
                2, 1, 4, "reskillable:agility", "reskillable:agility|24", "trait|aqtweaks:marathon_runner");

        @Config.Name("Mining Expert")
        public ReskillablePerkLayout miningExpert = new ReskillablePerkLayout(
                3, 0, 4, "reskillable:mining", "reskillable:mining|24");

        @Config.Name("Evasion")
        public ReskillablePerkLayout evasion = new ReskillablePerkLayout(
                3, 0, 3, "reskillable:agility", "reskillable:agility|16");

        @Config.Name("Respite")
        public ReskillablePerkLayout respite = new ReskillablePerkLayout(
                3, 2, 3, "reskillable:defense", "reskillable:defense|16", "reskillable:magic|16");

        @Config.Name("Power Attack")
        public ReskillablePerkLayout powerAttack = new ReskillablePerkLayout(
                0, 0, 2, "reskillable:attack", "reskillable:attack|12");

        @Config.Name("Armor Mastery")
        public ReskillablePerkLayout armorMastery = new ReskillablePerkLayout(
                2, 2, 3, "reskillable:defense", "reskillable:defense|12", "reskillable:agility|16");

        @Config.Name("Mining Efficiency")
        public ReskillablePerkLayout miningEfficiency = new ReskillablePerkLayout(
                0, 0, 3, "reskillable:mining", "reskillable:mining|8");

        @Config.Name("Precision Shot")
        public ReskillablePerkLayout precisionShot = new ReskillablePerkLayout(
                1, 2, 2, "reskillable:attack", "reskillable:attack|12", "reskillable:agility|16");

        @Config.Name("Herbalist")
        public ReskillablePerkLayout herbalist = new ReskillablePerkLayout(
                1, 2, 3, "reskillable:gathering", "reskillable:gathering|16", "reskillable:magic|12");

        @Config.Name("Gathering Efficiency")
        public ReskillablePerkLayout gatheringEfficiency = new ReskillablePerkLayout(
                0, 2, 2, "reskillable:gathering", "reskillable:gathering|8");

        @Config.Name("Bountiful Harvest")
        public ReskillablePerkLayout bountifulHarvest = new ReskillablePerkLayout(
                3, 1, 3, "reskillable:farming", "reskillable:farming|16");

        @Config.Name("Rancher")
        public ReskillablePerkLayout rancher = new ReskillablePerkLayout(
                3, 2, 3, "reskillable:farming", "reskillable:farming|16", "reskillable:gathering|12");

        @Config.Name("Drafter")
        public ReskillablePerkLayout drafter = new ReskillablePerkLayout(
                1, 1, 2, "reskillable:building", "reskillable:building|12");

        @Config.Name("Sculptor")
        public ReskillablePerkLayout sculptor = new ReskillablePerkLayout(
                2, 1, 3, "reskillable:building", "reskillable:building|16");

        @Config.Name("Reach I")
        public ReskillablePerkLayout reach1 = new ReskillablePerkLayout(
                0, 0, 2, "reskillable:building", "reskillable:building|10");

        @Config.Name("Reach II")
        public ReskillablePerkLayout reach2 = new ReskillablePerkLayout(
                1, 0, 3, "reskillable:building", "reskillable:building|20", "trait|aqtweaks:reach1");

        @Config.Name("Reach III")
        public ReskillablePerkLayout reach3 = new ReskillablePerkLayout(
                2, 0, 4, "reskillable:building", "reskillable:building|28", "trait|aqtweaks:reach2");

        @Config.Name("Transpose")
        public ReskillablePerkLayout transpose = new ReskillablePerkLayout(
                3, 1, 3, "reskillable:building", "reskillable:building|20", "reskillable:magic|20");

        @Config.Name("Vis Thrift")
        public ReskillablePerkLayout visThrift = new ReskillablePerkLayout(
                3, 0, 3, "reskillable:magic", "reskillable:magic|16");

        @Config.Name("Quiet Mind")
        public ReskillablePerkLayout quietMind = new ReskillablePerkLayout(
                3, 2, 3, "reskillable:magic", "reskillable:magic|16", "reskillable:defense|12");

        @Config.Name("Glass Cutter")
        public ReskillablePerkLayout glassCutter = new ReskillablePerkLayout(
                0, 1, 2, "reskillable:building", "reskillable:building|8");

        @Config.Name("Herd Abundance")
        public ReskillablePerkLayout herdAbundance = new ReskillablePerkLayout(
                2, 2, 3, "reskillable:gathering", "reskillable:gathering|16", "reskillable:farming|12");

        @Config.Name("Iron Gut")
        public ReskillablePerkLayout ironGut = new ReskillablePerkLayout(
                0, 2, 2, "reskillable:farming", "reskillable:farming|12");

        @Config.Name("Water Collector")
        public ReskillablePerkLayout waterCollector = new ReskillablePerkLayout(
                2, 1, 3, "reskillable:gathering", "reskillable:gathering|16");

        @Config.Name("Full Font")
        public ReskillablePerkLayout fullFont = new ReskillablePerkLayout(
                4, 0, 3, "reskillable:magic", "reskillable:magic|16");

        @Config.Name("Blood Pact")
        public ReskillablePerkLayout bloodPact = new ReskillablePerkLayout(
                3, 1, 4, "reskillable:magic", "reskillable:magic|20");

        @Config.Name("Druid")
        public ReskillablePerkLayout druid = new ReskillablePerkLayout(
                0, 2, 3, "reskillable:magic",
                "reskillable:magic|20",
                "not|trait|aqtweaks:witch",
                "not|trait|aqtweaks:astromancer",
                "not|trait|aqtweaks:artificer");

        @Config.Name("Mana Veil")
        public ReskillablePerkLayout manaVeil = new ReskillablePerkLayout(
                1, 2, 1, "reskillable:magic", "trait|aqtweaks:druid");

        @Config.Name("Living Edge")
        public ReskillablePerkLayout livingEdge = new ReskillablePerkLayout(
                2, 2, 1, "reskillable:magic", "trait|aqtweaks:druid");

        @Config.Name("Witch")
        public ReskillablePerkLayout witch = new ReskillablePerkLayout(
                0, 3, 3, "reskillable:magic",
                "reskillable:magic|20",
                "not|trait|aqtweaks:druid",
                "not|trait|aqtweaks:astromancer",
                "not|trait|aqtweaks:artificer");

        @Config.Name("Cold Iron Mind")
        public ReskillablePerkLayout coldIronMind = new ReskillablePerkLayout(
                1, 3, 1, "reskillable:magic", "trait|aqtweaks:witch");

        @Config.Name("Stitch")
        public ReskillablePerkLayout stitch = new ReskillablePerkLayout(
                2, 3, 1, "reskillable:magic", "trait|aqtweaks:witch");

        @Config.Name("Astromancer")
        public ReskillablePerkLayout astromancer = new ReskillablePerkLayout(
                0, 1, 3, "reskillable:magic",
                "reskillable:magic|20",
                "not|trait|aqtweaks:druid",
                "not|trait|aqtweaks:witch",
                "not|trait|aqtweaks:artificer");

        @Config.Name("Astral Warmth")
        public ReskillablePerkLayout astralWarmth = new ReskillablePerkLayout(
                1, 1, 1, "reskillable:magic", "trait|aqtweaks:astromancer");

        @Config.Name("Star Powered")
        public ReskillablePerkLayout starPowered = new ReskillablePerkLayout(
                2, 1, 1, "reskillable:magic", "trait|aqtweaks:astromancer");

        @Config.Name("Artificer")
        public ReskillablePerkLayout artificer = new ReskillablePerkLayout(
                0, 0, 3, "reskillable:magic",
                "reskillable:magic|20",
                "not|trait|aqtweaks:druid",
                "not|trait|aqtweaks:witch",
                "not|trait|aqtweaks:astromancer");

        @Config.Name("Live Spark")
        public ReskillablePerkLayout liveSpark = new ReskillablePerkLayout(
                1, 0, 1, "reskillable:magic", "trait|aqtweaks:artificer");

        @Config.Name("Cinder Ward")
        public ReskillablePerkLayout cinderWard = new ReskillablePerkLayout(
                2, 0, 1, "reskillable:magic", "trait|aqtweaks:artificer");

        @Config.Name("Benevolent")
        public ReskillablePerkLayout benevolent = new ReskillablePerkLayout(
                4, 1, 3, "reskillable:magic", "reskillable:magic|16");

        @Config.Name("Dark Vision")
        public ReskillablePerkLayout darkVision = new ReskillablePerkLayout(
                0, 2, 2, "reskillable:mining", "reskillable:mining|8");

        @Config.Name("Spelunker")
        public ReskillablePerkLayout spelunker = new ReskillablePerkLayout(
                2, 2, 3, "reskillable:mining", "reskillable:mining|16");

        @Config.Name("Tunnel Sense")
        public ReskillablePerkLayout tunnelSense = new ReskillablePerkLayout(
                1, 2, 3, "reskillable:mining", "reskillable:mining|12");

        @Config.Name("Prospector")
        public ReskillablePerkLayout prospector = new ReskillablePerkLayout(
                1, 1, 2, "reskillable:mining", "reskillable:mining|12");

        @Config.Name("Motherlode")
        public ReskillablePerkLayout motherlode = new ReskillablePerkLayout(
                2, 1, 3, "reskillable:mining", "reskillable:mining|16");

        @Config.Name("Lithomancy")
        public ReskillablePerkLayout lithomancy = new ReskillablePerkLayout(
                3, 1, 3, "reskillable:mining", "reskillable:mining|16", "reskillable:magic|12");

        @Config.Name("Stone Cleaver")
        public ReskillablePerkLayout stoneCleaver = new ReskillablePerkLayout(
                2, 0, 4, "reskillable:mining", "reskillable:mining|20");

        @Config.Name("Lumberjack")
        public ReskillablePerkLayout lumberjack = new ReskillablePerkLayout(
                2, 0, 3, "reskillable:gathering", "reskillable:gathering|16");

        @Config.Name("Heartwood")
        public ReskillablePerkLayout heartwood = new ReskillablePerkLayout(
                1, 0, 3, "reskillable:gathering", "reskillable:gathering|16");

        @Config.Name("Forager")
        public ReskillablePerkLayout forager = new ReskillablePerkLayout(
                0, 1, 1, "reskillable:farming", "reskillable:farming|4");

        @Config.Name("Reforester")
        public ReskillablePerkLayout reforester = new ReskillablePerkLayout(
                0, 0, 2, "reskillable:gathering", "reskillable:gathering|12");

        @Config.Name("Sifter")
        public ReskillablePerkLayout sifter = new ReskillablePerkLayout(
                0, 1, 2, "reskillable:gathering", "reskillable:gathering|8");

        @Config.Name("Wood Splitter")
        public ReskillablePerkLayout woodSplitter = new ReskillablePerkLayout(
                3, 0, 4, "reskillable:gathering", "reskillable:gathering|20");

        @Config.Name("Orchard")
        public ReskillablePerkLayout orchard = new ReskillablePerkLayout(
                2, 1, 2, "reskillable:farming", "reskillable:farming|12");

        @Config.Name("Sower")
        public ReskillablePerkLayout sower = new ReskillablePerkLayout(
                0, 0, 2, "reskillable:farming", "reskillable:farming|12");

        @Config.Name("Husbandry")
        public ReskillablePerkLayout husbandry = new ReskillablePerkLayout(
                2, 2, 3, "reskillable:farming", "reskillable:farming|16");

        @Config.Name("Hearty Meal")
        public ReskillablePerkLayout heartyMeal = new ReskillablePerkLayout(
                1, 2, 3, "reskillable:farming", "reskillable:farming|16");

        @Config.Name("Seed Harvester")
        public ReskillablePerkLayout seedHarvester = new ReskillablePerkLayout(
                1, 0, 2, "reskillable:farming", "reskillable:farming|12");

        @Config.Name("Weapon Tempo")
        public ReskillablePerkLayout weaponTempo = new ReskillablePerkLayout(
                4, 0, 4, "reskillable:attack", "reskillable:attack|24", "trait|aqtweaks:melee_efficiency");

        @Config.Name("Keen Edge")
        public ReskillablePerkLayout keenEdge = new ReskillablePerkLayout(
                0, 1, 3, "reskillable:attack", "reskillable:attack|12", "reskillable:agility|12");

        @Config.Name("Twin Blades")
        public ReskillablePerkLayout twinBlades = new ReskillablePerkLayout(
                2, 1, 4, "reskillable:attack", "reskillable:attack|20", "reskillable:agility|16");

        @Config.Name("Finisher")
        public ReskillablePerkLayout finisher = new ReskillablePerkLayout(
                2, 0, 3, "reskillable:attack", "reskillable:attack|16");

        @Config.Name("Aura Breaker")
        public ReskillablePerkLayout auraBreaker = new ReskillablePerkLayout(
                0, 3, 3, "reskillable:attack", "reskillable:attack|12", "reskillable:magic|20");

        @Config.Name("Bleeding Edge")
        public ReskillablePerkLayout bleedingEdge = new ReskillablePerkLayout(
                1, 0, 2, "reskillable:attack", "reskillable:attack|12");

        @Config.Name("Pinning Shot")
        public ReskillablePerkLayout pinningShot = new ReskillablePerkLayout(
                0, 2, 2, "reskillable:attack", "reskillable:attack|12");

        @Config.Name("Opportunistic")
        public ReskillablePerkLayout opportunistic = new ReskillablePerkLayout(
                1, 1, 4, "reskillable:attack", "reskillable:attack|16", "reskillable:agility|12");

        @Config.Name("Fortify")
        public ReskillablePerkLayout fortify = new ReskillablePerkLayout(
                2, 0, 4, "reskillable:defense", "reskillable:defense|20", "trait|aqtweaks:shield_efficiency");

        @Config.Name("Unyielding")
        public ReskillablePerkLayout unyielding = new ReskillablePerkLayout(
                1, 0, 3, "reskillable:defense", "reskillable:defense|16");

        @Config.Name("Awareness")
        public ReskillablePerkLayout awareness = new ReskillablePerkLayout(
                0, 1, 3, "reskillable:defense", "reskillable:defense|16");

        @Config.Name("Fast Revive")
        public ReskillablePerkLayout fastRevive = new ReskillablePerkLayout(
                0, 2, 2, "reskillable:defense", "reskillable:defense|8");

        @Config.Name("Taunt")
        public ReskillablePerkLayout taunt = new ReskillablePerkLayout(
                2, 1, 3, "reskillable:defense", "reskillable:defense|16", "not|trait|aqtweaks:low_profile");

        @Config.Name("Low Profile")
        public ReskillablePerkLayout lowProfile = new ReskillablePerkLayout(
                1, 1, 3, "reskillable:defense", "reskillable:defense|16", "not|trait|aqtweaks:taunt");

        @Config.Name("Soft Step")
        public ReskillablePerkLayout softStep = new ReskillablePerkLayout(
                0, 2, 2, "reskillable:agility", "reskillable:agility|8");

        @Config.Name("Tumble")
        public ReskillablePerkLayout tumble = new ReskillablePerkLayout(
                1, 0, 2, "reskillable:agility", "reskillable:agility|12");

        @Config.Name("Slow Fall")
        public ReskillablePerkLayout slowFall = new ReskillablePerkLayout(
                2, 0, 3, "reskillable:agility", "reskillable:agility|12");

        // Starter class perks (ClassPerkSupport): free, unobtainable otherwise. Cost and requirements are forced; only
        // the cell, parent skill and enable flag matter. Cells chosen free of every Tweaks and stock perk (2026-11-18).
        @Config.Name("Hold the Line")
        public ReskillablePerkLayout holdTheLine = new ReskillablePerkLayout(
                4, 3, 0, "reskillable:defense");

        @Config.Name("Steady Draw")
        public ReskillablePerkLayout steadyDraw = new ReskillablePerkLayout(
                4, 3, 0, "reskillable:attack");

        @Config.Name("Fleetfoot")
        public ReskillablePerkLayout fleetfoot = new ReskillablePerkLayout(
                4, 3, 0, "reskillable:agility");

        @Config.Name("Vein Rhythm")
        public ReskillablePerkLayout veinRhythm = new ReskillablePerkLayout(
                4, 3, 0, "reskillable:mining");

        @Config.Name("Studious")
        public ReskillablePerkLayout studious = new ReskillablePerkLayout(
                4, 3, 0, "reskillable:magic");

        @Config.Name("Hearthkeeper")
        public ReskillablePerkLayout hearthkeeper = new ReskillablePerkLayout(
                4, 3, 0, "reskillable:building");
    }

    public static class ReskillableRespite {
        @Config.Name("Perk ID")
        public String perkId = "aqtweaks:respite";

        @Config.Name("Cooldown Ticks")
        @Config.Comment("Ticks after a save before it can fire again. 1200 = 60 seconds.")
        @Config.RangeInt(min = 0, max = 12000)
        public int cooldownTicks = 1200;

        @Config.Name("Effect Duration Ticks")
        @Config.Comment("Regen II and Tea Story defence duration. 100 = 5 seconds.")
        @Config.RangeInt(min = 1, max = 12000)
        public int effectDurationTicks = 100;

        @Config.Name("Regen Amplifier")
        @Config.Comment("0 = Regeneration I, 1 = Regeneration II.")
        @Config.RangeInt(min = 0, max = 10)
        public int regenAmplifier = 1;

        @Config.Name("Defence Potion ID")
        public String defencePotionId = "teastory:defence";

        @Config.Name("Defence Amplifier")
        @Config.RangeInt(min = 0, max = 10)
        public int defenceAmplifier = 0;
    }

    public static class ReskillableGeneral {
        @Config.Name("Enable Reskillable Bonuses")
        @Config.Comment("If false, no per-level attributes, harvest extras, magic multiply, or EB building bonuses.")
        public boolean enable = true;

        @Config.Name("Toggleable Perks")
        @Config.Comment("Unlocked perks the player can switch on and off by left-clicking them in the Reskillable skill screen (the choice survives death and relog; refunding the perk resets it to on). Only aqtweaks: perks whose effect Tweaks implements work; other ids are ignored with a warning. If you remove a perk here, also remove 'Can be toggled on and off.' from its description in en_us.lang.")
        public String[] toggleablePerks = {
                "aqtweaks:dark_vision",
                "aqtweaks:tunnel_sense",
                "aqtweaks:power_attack",
                "aqtweaks:respite",
                "aqtweaks:low_profile",
                "aqtweaks:taunt",
                "aqtweaks:full_font",
                "aqtweaks:sower"
        };
    }

    public static class ReskillableAttack {
        @Config.Name("Damage Per Level")
        @Config.Comment("Added to generic.attackDamage (operation 0). 0.125 → +2 at 16, +4 at 32.")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double damagePerLevel = 0.125;
    }

    public static class ReskillableDefense {
        @Config.Name("Armor Per Level")
        @Config.Comment("Added to generic.armor (operation 0). 0.25 → +4 at 16, +8 at 32. Not max health.")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double armorPerLevel = 0.25;
    }

    public static class ReskillableAgility {
        @Config.Name("Speed Per Level")
        @Config.Comment("Added to generic.movementSpeed. 0.0003125 → +5% of 0.1 at 16, +10% at 32.")
        @Config.RangeDouble(min = 0.0, max = 0.01)
        public double speedPerLevel = 0.0003125;
    }

    public static class ReskillableBuilding {
        @Config.Name("Disable EB Reach Upgrade Items")
        @Config.Comment("True = the Effortless Building reach upgrade items cannot be crafted or used, and the Reach I/II/III perks set the reach tier (20/50/100 by EB config). False = EB's own item upgrades work and perks are ignored. Restart after change.")
        public boolean disableReachUpgradeItems = true;

        @Config.Name("EB Place Reach Per Level")
        @Config.Comment("Added to Effortless Building getPlacementReach (its non-Normal build modes). Separate from Vanilla Reach Per Level. 0.125 → +2 at 16, +4 at 32.")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double placeReachPerLevel = 0.125;

        @Config.Name("Vanilla Reach Per Level")
        @Config.Comment("Building skill: blocks added to the Forge block reach attribute (placing, breaking and using blocks, in Normal mode too). Not attack or mob-interaction range. 0.0625 → +1 at 16, +2 at 32. Limited by Vanilla Reach Max.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double vanillaReachPerLevel = 0.0625;

        @Config.Name("Vanilla Reach Max")
        @Config.Comment("Most blocks the Building skill can add to vanilla block reach. The server rejects block interactions beyond roughly 6 to 8 blocks, so keep this small.")
        @Config.RangeDouble(min = 0.0, max = 4.0)
        public double vanillaReachMax = 3.0;

        @Config.Name("EB Max Blocks Per Level")
        @Config.Comment("Added to Effortless Building getMaxBlocksPlacedAtOnce in survival. 1 → +16 at 16, +32 at 32.")
        @Config.RangeDouble(min = 0.0, max = 16.0)
        public double maxBlocksPerLevel = 1.0;
    }

    public static class ReskillableMining {
        @Config.Name("Break Speed Per Level")
        @Config.Comment("BreakSpeed multiply: speed × (1 + level × k). 0.01 → +16% at 16, +32% at 32.")
        @Config.RangeDouble(min = 0.0, max = 0.25)
        public double breakSpeedPerLevel = 0.01;

        @Config.Name("Mining Expert Harvest Floor")
        @Config.Comment("Pickaxes with Mining Expert treat harvest as at least this level. Vanilla diamond = 3 (4 tooltip stars).")
        @Config.RangeInt(min = 0, max = 16)
        public int expertHarvestFloor = 3;
    }

    public static class ReskillableGathering {
        @Config.Name("Extra Drop Chance Per Level")
        @Config.Comment("Chance of +1 forage / extra wool / extra fish. 0.00625 → 10% at 16, 20% at 32. Not ores, not crops.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double extraDropChancePerLevel = 0.00625;

        @Config.Name("Heartwood Chance Per Level")
        @Config.Comment("Heartwood: chance of one extra log per harvested log = Gathering level x this (0.02 -> 32% at 16, 64% at 32).")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double heartwoodChancePerLevel = 0.02;

        @Config.Name("Lumberjack Speed Multiplier")
        @Config.Comment("Lumberjack: logs break this many times faster (2.0 = half the time), also for whole trees felled by Tree Chopper.")
        @Config.RangeDouble(min = 1.0, max = 10.0)
        public double lumberjackSpeedMultiplier = 2.0;

        @Config.Name("Reforester Chance Per Level")
        @Config.Comment("Reforester: chance per broken leaf of a sapling = Gathering level x this, capped at 1. 0.03 -> 36% at 12, 96% at 32. Ignored when Reforester Guaranteed is on.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double reforesterChancePerLevel = 0.03;

        @Config.Name("Reforester Guaranteed")
        @Config.Comment("True = every broken leaf drops its sapling (the old behavior), still limited by Reforester Max Per Tree when a tree is felled.")
        public boolean reforesterGuaranteed = false;

        @Config.Name("Reforester Max Per Tree")
        @Config.Comment("Most saplings Reforester grants from one felled tree (Tree Chopper). 64 = one stack. 0 = unlimited. Hand-broken single leaves are not limited.")
        @Config.RangeInt(min = 0, max = 4096)
        public int reforesterMaxPerTree = 64;

        @Config.Name("Herbalist Namespaces")
        @Config.Comment("Block registry namespaces that always +1 with Herbalist. Restart after edit.")
        public String[] herbalistNamespaces = new String[] {
                "bewitchment", "thaumcraft", "botania", "rustic", "teastory", "astralsorcery", "mysticalworld"
        };
    }

    public static class ReskillableFarming {
        @Config.Name("Extra Drop Chance Per Level")
        @Config.Comment("Chance of +1 on a mature crop harvest. 0.00625 → 10% at 16, 20% at 32.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double extraDropChancePerLevel = 0.00625;

        @Config.Name("Rancher Range")
        @Config.Comment("Blocks from a Rancher player to extra-tick tended Animania animals.")
        @Config.RangeDouble(min = 1.0, max = 64.0)
        public double rancherRange = 16.0;
    }

    public static class ReskillableMagic {
        @Config.Name("Hurt Multiply Per Level")
        @Config.Comment("Spell-like LivingHurtEvent multiply, capped at 40%. 0.0125 → ±20% at 16, ±40% at 32.")
        @Config.RangeDouble(min = 0.0, max = 0.1)
        public double perLevel = 0.0125;

        @Config.Name("Log Damage Classify")
        @Config.Comment("INFO-log unique damageType / isMagicDamage / source classes for player-involved hits (cap 48). Use to lock allow prefixes after a gauntlet shot.")
        public boolean logClassify = false;

        @Config.Name("Allow Type Prefixes")
        @Config.Comment("If isMagicDamage is false, still treat damageType (lowercase prefix) as spell-like. Default fireball = ghast/blaze/Lich. TC foci use the Thaumcraft mixin, not this list. Do not add thrown (snowballs). Instance files keep an empty list until edited.")
        public String[] allowTypePrefixes = new String[] {"fireball"};

        @Config.Name("Deny Types")
        @Config.Comment("Exact damageType strings that never count as spell-like.")
        public String[] denyTypes = new String[] {"wither", "onFire", "lava", "hotFloor"};

        @Config.Name("Vis Thrift Add")
        @Config.Comment("Added to CasterManager.getTotalVisDiscount when Vis Thrift is unlocked. 0.30 = 30% off foci and Arcane Workbench.")
        @Config.RangeDouble(min = 0.0, max = 0.9)
        public double visThriftAdd = 0.30;

        @Config.Name("Quiet Mind Bound Fraction")
        @Config.Comment("Subtract round(fraction × incident bound) from warp severity after visor.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double quietMindBoundFraction = 0.35;

        @Config.Name("Quiet Mind Cancel Chat")
        public String quietMindCancelChat = "Whispers try to cloud your thoughts, but you push them away...";

        @Config.Name("Full Font Aura Ratio")
        @Config.Comment("Chunk vis / aura base at or above this counts as full. Flux is ignored.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double fullFontAuraRatio = 0.9;

        @Config.Name("Full Font Vis Cost")
        @Config.Comment("Multiply ItemCaster.consumeVis amount before Vis Thrift when the aura is full.")
        @Config.RangeDouble(min = 1.0, max = 4.0)
        public double fullFontVisCost = 1.5;

        @Config.Name("Full Font Output")
        @Config.Comment("Outgoing classified Magic / Heal-focus after drip and Blood Pact, then the stamp clears.")
        @Config.RangeDouble(min = 1.0, max = 4.0)
        public double fullFontOutput = 1.5;

        @Config.Name("Blood Pact Max Health")
        @Config.Comment("Unsaved generic.maxHealth add while Blood Pact is unlocked. −8 = four hearts.")
        @Config.RangeDouble(min = -40.0, max = 0.0)
        public double bloodPactMaxHealth = -8.0;

        @Config.Name("Blood Pact Outgoing")
        @Config.Comment("Outgoing classified Magic multiply after drip, before Full Font.")
        @Config.RangeDouble(min = 1.0, max = 4.0)
        public double bloodPactOutgoing = 2.0;

        @Config.Name("School Thrift")
        @Config.Comment("Parent resource spend multiply on the school perk (mana, ritual drain, altar starlight, Ember).")
        @Config.RangeDouble(min = 0.1, max = 1.0)
        public double schoolThrift = 0.70;

        @Config.Name("Grove Range")
        @Config.RangeDouble(min = 1.0, max = 64.0)
        public double groveRange = 24.0;

        @Config.Name("Grove Mana")
        @Config.Comment("Generating-flower addMana multiply while a Druid is in range.")
        @Config.RangeDouble(min = 1.0, max = 2.0)
        public double groveMana = 1.15;

        @Config.Name("Mana Veil Absorb")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double manaVeilAbsorb = 0.20;

        @Config.Name("Mana Veil Per HP")
        @Config.RangeInt(min = 1, max = 100000)
        public int manaVeilManaPerHp = 1000;

        @Config.Name("Living Edge")
        @Config.RangeDouble(min = 1.0, max = 2.0)
        public double livingEdge = 1.15;

        @Config.Name("Hearth Altar Gain")
        @Config.RangeDouble(min = 1.0, max = 2.0)
        public double hearthGain = 1.15;

        @Config.Name("Altar Craft Time")
        @Config.Comment("Astromancer craftingTickTime multiply. 0.8 = 25% faster.")
        @Config.RangeDouble(min = 0.25, max = 1.0)
        public double altarCraftTime = 0.80;

        @Config.Name("Star Powered Damage")
        @Config.RangeDouble(min = 1.0, max = 2.0)
        public double starPoweredDamage = 1.25;

        @Config.Name("Live Spark")
        @Config.RangeDouble(min = 1.0, max = 2.0)
        public double liveSpark = 1.20;

        @Config.Name("Live Spark Charge Speed")
        @Config.Comment("Charge-rate multiplier for Embers hold-to-charge weapons (Blazing Ray, Cinder Staff) while Live Spark is unlocked. 1.0 turns it off; 1.3 reaches full charge in about 77% of the time.")
        @Config.RangeDouble(min = 1.0, max = 3.0)
        public double liveSparkChargeSpeed = 1.30;

        @Config.Name("Cinder Ward Fire")
        @Config.RangeDouble(min = 0.1, max = 1.0)
        public double cinderWardFire = 0.80;

        @Config.Name("Cinder Ward Heal")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double cinderWardHeal = 0.20;

        @Config.Name("Cinder Temp Max")
        @Config.RangeInt(min = 0, max = 25)
        public int cinderTempMax = 15;

        @Config.Name("Astral Temp Min")
        @Config.RangeInt(min = 0, max = 25)
        public int astralTempMin = 9;

        @Config.Name("Foundry Pulse Every")
        @Config.Comment("Extra machine tick when world time modulo this is 0.")
        @Config.RangeInt(min = 1, max = 40)
        public int foundryPulseEvery = 4;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_bettermineshafts", category = "")
    public static class BetterMineshaftsModuleConfig {
        @Config.Name("General")
        @Config.Comment("Tweaks mineshaft rate, spacing, ocean skip, and tunnel Y.")
        public static final BetterMineshaftsGeneral general = new BetterMineshaftsGeneral();
    }

    public static class BetterMineshaftsGeneral {
        @Config.Name("Enable Better Mineshafts Tweaks")
        @Config.Comment("When true, Tweaks owns mineshaft can-spawn (rate, chunk spacing, ocean/beach skip) and tunnel Y. When false, parent Better Mineshafts canSpawn and Y run; locate pin and failed-entrance stub still apply.")
        public boolean enable = true;

        @Config.Name("Mineshaft Spawn Rate")
        @Config.Comment("Chance a spacing-eligible land chunk gets a shaft. Tweaks owns this roll; Better Mineshafts cfg spawn rate is unused while Enable is true. New chunks only.")
        @Config.RangeDouble(min = 0.0, max = 1.0)
        public double mineshaftSpawnRate = 0.001;

        @Config.Name("Chunk Spacing")
        @Config.Comment("Only chunks whose X and Z are multiples of this may roll. 1 = no grid. New chunks only.")
        @Config.RangeInt(min = 1, max = 64)
        public int chunkSpacing = 4;

        @Config.Name("Skip Ocean And Beach")
        @Config.Comment("Skip biome-provider ocean and beach at the chunk center (Y=64). Off lets shafts roll there.")
        public boolean skipOceanAndBeach = true;

        @Config.Name("Surface Shaft Fallback")
        @Config.Comment("When Better Mineshafts cannot build its own entrance (common on RTG terrain), build a ladder shaft from the tunnel up to the ground with a 3x3 stone-brick collar five blocks deep so the mineshaft can be entered. Off keeps the closed underground stub. New chunks only.")
        public boolean surfaceShaftFallback = true;

        @Config.Name("Tunnel Min Y")
        @Config.Comment("Lowest Y for the start tunnel (local copy; does not rewrite Better Mineshafts variant settings). Clamped to 1. New chunks only.")
        @Config.RangeInt(min = 1, max = 255)
        public int tunnelMinY = 17;

        @Config.Name("Tunnel Max Y")
        @Config.Comment("Highest Y for the start tunnel. Clamped to 255. Swapped with min if inverted. Does not go into Depths −Y.")
        @Config.RangeInt(min = 1, max = 255)
        public int tunnelMaxY = 37;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_dynamicstealth", category = "")
    public static class DynamicStealthPerfConfig {
        @Config.Name("General")
        @Config.Comment("Server cost trimming for Dynamic Stealth. No ranges, thresholds or formulas are changed.")
        public static final DynamicStealthPerfGeneral general = new DynamicStealthPerfGeneral();
    }

    public static class DynamicStealthPerfGeneral {
        @Config.Name("Ray Chunk Cache")
        @Config.Comment("Within one line-of-sight trace, keep the last chunk and read block states from it instead of looking the chunk up for every step. Same result as World.getBlockState.")
        public boolean rayChunkCache = true;

        @Config.Name("Tracker Sight Memo Ticks")
        @Config.Comment("Dynamic Stealth's entity tracker asks 'can this player see this entity' for every tracked entity every tick. Reuse the answer for this many ticks while neither moved more than a block. An entity can appear or disappear on the client up to this many ticks late. AI sight and the stealth gauge are not affected. 0 turns it off. Default 3.")
        @Config.RangeInt(min = 0, max = 20)
        public int trackerSightMemoTicks = 3;

        @Config.Name("Visibility Packet Memo Ticks")
        @Config.Comment("Dynamic Stealth rebuilds the per-player 'seen entities' list every tick for its client packet. Reuse the list for this many ticks. Client gauges and outlines update up to this many ticks late. 0 turns it off. Default 3.")
        @Config.RangeInt(min = 0, max = 20)
        public int visibilityPacketMemoTicks = 3;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_minemenu", category = "")
    public static class MineMenuModuleConfig {
        @Config.Name("General")
        @Config.Comment("GUI mouse grab while a screen is open, and on return to play.")
        public static final MineMenuGeneral general = new MineMenuGeneral();
    }

    public static class MineMenuGeneral {
        @Config.Name("Fix GUI Mouse Grab")
        @Config.Comment("When true, mouse look is skipped while any screen is open, and closing a screen back to play re-grabs the cursor and drops the recenter delta. When false, stock Minecraft mouse focus.")
        public boolean fixGuiMouseGrab = true;
    }

    /**
     * Forces values that are documented as non-tunable back to their pinned constants. Runs after
     * every sync, so a hand-edited instance file is corrected rather than honoured. Readers can
     * keep reading the fields directly.
     */
    public static void normalizePinned() {
        DepthsModuleConfig.general.minWorldY = DEPTHS_FLOOR_Y;
        sanitizePerkRequirements();
    }

    private static void sanitizePerkRequirements() {
        ReskillablePerks perks = ReskillableModuleConfig.perks;
        if (perks == null) {
            return;
        }
        for (java.lang.reflect.Field field : ReskillablePerks.class.getFields()) {
            if (field.getType() != ReskillablePerkLayout.class) {
                continue;
            }
            try {
                ReskillablePerkLayout layout = (ReskillablePerkLayout) field.get(perks);
                if (layout != null) {
                    layout.sanitizeRequirements();
                }
            } catch (IllegalAccessException ignored) {
            }
        }
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_backpacks")
    public static class BackpacksModuleConfig {
        @Config.Name("Block Right Click Equip")
        @Config.Comment("When true, right-clicking a Wearable Backpacks backpack in the air no longer equips it into the bauble slot (that path leaves it without inventory data and opening it crashes). Place it on a block and sneak-break it to equip. Placing on a block is unaffected.")
        public static boolean blockRightClickEquip = true;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_nether")
    public static class NetherModuleConfig {
        @Config.Name("Enable Lava Spouts")
        @Config.Comment("Timed eruption events in the Nether: lava lakes throw flame and temporary flowing lava near players.")
        public static boolean enableSpouts = true;

        @Config.Name("Enable Ash Clouds")
        @Config.Comment("Timed withering ash clouds in the Nether that flow through open space and build a Wither dose.")
        public static boolean enableAsh = true;

        @Config.Name("Spout Interval Min Seconds")
        @Config.RangeInt(min = 10, max = 7200)
        public static int spoutIntervalMinSeconds = 180;

        @Config.Name("Spout Interval Max Seconds")
        @Config.RangeInt(min = 10, max = 7200)
        public static int spoutIntervalMaxSeconds = 360;

        @Config.Name("Spout Window Seconds")
        @Config.Comment("Length of one eruption event in seconds.")
        @Config.RangeInt(min = 5, max = 300)
        public static int spoutWindowSeconds = 45;

        @Config.Name("Spout Tremor Seconds")
        @Config.Comment("Warning before an eruption event: rumble, bubbling lava and a faint camera shake.")
        @Config.RangeInt(min = 0, max = 60)
        public static int spoutTremorSeconds = 6;

        @Config.Name("Tremor Camera Shake")
        @Config.Comment("Client: very small camera shake during the tremor.")
        public static boolean tremorCameraShake = true;

        @Config.Name("Tremor Max Particles")
        @Config.Comment("Client: cap on lava bubble particles spawned per tick at full tremor.")
        @Config.RangeInt(min = 0, max = 400)
        public static int tremorMaxParticles = 60;

        @Config.Name("Spout Min Per Player")
        @Config.RangeInt(min = 0, max = 40)
        public static int spoutMinPerPlayer = 10;

        @Config.Name("Spout Max Per Player")
        @Config.RangeInt(min = 0, max = 40)
        public static int spoutMaxPerPlayer = 16;

        @Config.Name("Spout Stagger Min Seconds")
        @Config.RangeDouble(min = 0.5D, max = 30.0D)
        public static double spoutStaggerMinSeconds = 1.5D;

        @Config.Name("Spout Stagger Max Seconds")
        @Config.RangeDouble(min = 0.5D, max = 30.0D)
        public static double spoutStaggerMaxSeconds = 3.5D;

        @Config.Name("Spout Range")
        @Config.RangeInt(min = 8, max = 64)
        public static int spoutRange = 24;

        @Config.Name("Spout Min Distance")
        @Config.RangeInt(min = 0, max = 32)
        public static int spoutMinDistance = 6;

        @Config.Name("Spout Probes Per Eruption")
        @Config.RangeInt(min = 1, max = 200)
        public static int spoutProbes = 64;

        @Config.Name("Max Active Spouts")
        @Config.RangeInt(min = 1, max = 64)
        public static int maxActiveSpouts = 16;

        @Config.Name("Spout Column Radius")
        @Config.RangeDouble(min = 0.5D, max = 6.0D)
        public static double spoutColumnRadius = 1.5D;

        @Config.Name("Spout Damage")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public static double spoutDamage = 4.0D;

        @Config.Name("Throw Lava")
        @Config.Comment("Eruptions place temporary flowing lava nearby. Off leaves flame, noise and damage only.")
        public static boolean throwLava = true;

        @Config.Name("Splash Center Level")
        @Config.Comment("Lava level of the splash centre: 4 reaches about 3 spaces, 5 about 2.")
        @Config.RangeInt(min = 4, max = 5)
        public static int splashCenterLevel = 4;

        @Config.Name("Splashes Per Eruption")
        @Config.RangeInt(min = 0, max = 6)
        public static int splashesPerEruption = 3;

        @Config.Name("Splash Lifetime Seconds")
        @Config.RangeInt(min = 3, max = 300)
        public static int splashLifetimeSeconds = 20;

        @Config.Name("Max Thrown Lava Cells")
        @Config.RangeInt(min = 0, max = 2000)
        public static int maxThrownLavaCells = 320;

        @Config.Name("Splash Warning Ticks")
        @Config.Comment("Ticks between a spout bursting and its thrown lava landing; each landing spot shows a warning marker for this long. The 3 second spout telegraph before the burst is separate.")
        @Config.RangeInt(min = 10, max = 60)
        public static int splashWarningTicks = 25;

        @Config.Name("Ash Interval Min Seconds")
        @Config.RangeInt(min = 10, max = 7200)
        public static int ashIntervalMinSeconds = 480;

        @Config.Name("Ash Interval Max Seconds")
        @Config.RangeInt(min = 10, max = 7200)
        public static int ashIntervalMaxSeconds = 900;

        @Config.Name("Ash Duration Min Seconds")
        @Config.RangeInt(min = 20, max = 3600)
        public static int ashDurationMinSeconds = 180;

        @Config.Name("Ash Duration Max Seconds")
        @Config.RangeInt(min = 20, max = 3600)
        public static int ashDurationMaxSeconds = 300;

        @Config.Name("Ash Cloud Reach Horizontal")
        @Config.RangeDouble(min = 6.0D, max = 48.0D)
        public static double ashReachHorizontal = 20.0D;

        @Config.Name("Ash Cloud Reach Vertical")
        @Config.RangeDouble(min = 4.0D, max = 32.0D)
        public static double ashReachVertical = 16.0D;

        @Config.Name("Ash Cloud Speed")
        @Config.Comment("Drift speed of a cloud centre in blocks per second.")
        @Config.RangeDouble(min = 0.0D, max = 6.0D)
        public static double ashCloudSpeed = 1.5D;

        @Config.Name("Gas Cells Per Tick")
        @Config.Comment("Flood-fill budget per tick for the whole Nether, shared by every ash cloud that is filling. More cells fill clouds faster but cost server time.")
        @Config.RangeInt(min = 200, max = 20000)
        public static int gasCellsPerTick = 3000;

        @Config.Name("Gas Max Cells")
        @Config.RangeInt(min = 1000, max = 200000)
        public static int gasMaxCells = 30000;

        @Config.Name("Gas Blocking Blocks")
        @Config.Comment("Registry names (wildcards supported) that block the gas even though they are not full cubes.")
        public static String[] gasBlockingBlocks = new String[] {
                "minecraft:glass", "minecraft:stained_glass", "minecraft:glass_pane", "minecraft:stained_glass_pane",
                "minecraft:iron_bars", "minecraft:iron_door", "minecraft:iron_trapdoor"
        };

        @Config.Name("Max Ash Clouds Per World")
        @Config.RangeInt(min = 1, max = 32)
        public static int maxAshClouds = 8;

        @Config.Name("Ash Dose Gain Exposed")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double ashGainExposed = 1.0D;

        @Config.Name("Ash Dose Gain Armored")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double ashGainArmored = 0.6D;

        @Config.Name("Ash Dose Gain Proper")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public static double ashGainProper = 0.25D;

        @Config.Name("Ash Dose Threshold 1")
        @Config.Comment("Dose for Slowness I and Wither I.")
        public static double ashThreshold1 = 5.0D;

        @Config.Name("Ash Dose Threshold 2")
        @Config.Comment("Dose for Wither II and short Blindness pulses.")
        public static double ashThreshold2 = 12.0D;

        @Config.Name("Ash Dose Threshold 3")
        @Config.Comment("Dose for Wither III (the cap).")
        public static double ashThreshold3 = 20.0D;

        @Config.Name("Enable Spout Effects")
        @Config.Comment("Client: spout telegraph, eruption and tremor effects.")
        public static boolean enableSpoutEffects = true;

        @Config.Name("Telegraph Splash Landings")
        @Config.Comment("Client: marker particles and a hiss at each spot where a spout's thrown lava is about to land.")
        public static boolean telegraphSplashLandings = true;

        @Config.Name("Enable Ash Particles")
        @Config.Comment("Client: draw the ash cloud as particles.")
        public static boolean enableAshParticles = true;

        @Config.Name("Ash Max Particles Per Cloud")
        @Config.Comment("Client: live ash motes one cloud may have at once (always bounded by the total below).")
        @Config.RangeInt(min = 0, max = 14000)
        public static int ashMaxParticlesPerCloud = 4000;

        @Config.Name("Ash Max Particles Total")
        @Config.Comment("Client: live ash motes at once across all clouds and the warning wisps. The particle manager holds 16384 per list, so keep this well under that.")
        @Config.RangeInt(min = 0, max = 14000)
        public static int ashMaxParticlesTotal = 8000;

        @Config.Name("Ash Swirl Speed")
        @Config.Comment("Client: how fast the ash cloud turns about its centre (1.0 = default, 0 = still).")
        @Config.RangeDouble(min = 0.0D, max = 3.0D)
        public static double ashSwirlSpeed = 1.0D;

        @Config.Name("Ash Warning Seconds")
        @Config.Comment("Warning before an ash storm: ash wisps and cinders stir and the wind rises, then the clouds arrive. 0 = no warning.")
        @Config.RangeInt(min = 0, max = 120)
        public static int ashWarningSeconds = 30;

        @Config.Name("Ash Render Distance")
        @Config.RangeInt(min = 16, max = 128)
        public static int ashRenderDistance = 64;

        @Config.Name("Ash Flake Rate")
        @Config.Comment("Client: falling ash flakes spawned per tick inside a cloud.")
        @Config.RangeInt(min = 0, max = 64)
        public static int ashFlakeRate = 8;

        @Config.Name("Enable Ash Fog")
        @Config.Comment("Client: local fog while the camera is inside a cloud.")
        public static boolean enableAshFog = true;

        @Config.Name("Enable Ash Sound")
        @Config.Comment("Client: muffled wind while inside a cloud.")
        public static boolean enableAshSound = true;

        @Config.Name("Nether Hazard Debug")
        @Config.Comment("Log spout sites, rejected sites and cloud spawns.")
        public static boolean netherHazardDebug = false;
    }

    /** Silver Squalls (category of {@code aqtweaks_aether.cfg}, read through {@code AetherModuleConfig.squall}). */
    public static class AetherSquall {
        @Config.Name("Enable Silver Squalls")
        @Config.Comment("Timed gusts of crosswind in the Aether that push unsheltered players.")
        public boolean enableSqualls = true;

        @Config.Name("Gust Interval Min Seconds")
        @Config.RangeInt(min = 5, max = 3600)
        public int gustIntervalMinSeconds = 45;

        @Config.Name("Gust Interval Max Seconds")
        @Config.RangeInt(min = 5, max = 3600)
        public int gustIntervalMaxSeconds = 120;

        @Config.Name("Gust Duration Min Seconds")
        @Config.RangeInt(min = 1, max = 60)
        public int gustDurationMinSeconds = 2;

        @Config.Name("Gust Duration Max Seconds")
        @Config.RangeInt(min = 1, max = 60)
        public int gustDurationMaxSeconds = 5;

        @Config.Name("Ramp Up Ticks")
        @Config.RangeInt(min = 0, max = 100)
        public int rampUpTicks = 6;

        @Config.Name("Ramp Down Ticks")
        @Config.RangeInt(min = 0, max = 100)
        public int rampDownTicks = 10;

        @Config.Name("Warning Seconds")
        @Config.RangeInt(min = 0, max = 30)
        public int warningSeconds = 5;

        @Config.Name("Crosswind Shift Interval Ticks")
        @Config.Comment("Ticks between heading changes during a gust. 0 (default) keeps one fixed heading from the start of the warning to the end of the gust.")
        @Config.RangeInt(min = 0, max = 400)
        public int crosswindShiftTicks = 0;

        @Config.Name("Crosswind Push Force")
        @Config.RangeDouble(min = 0.0D, max = 0.5D)
        public double crosswindPushForce = 0.050D;

        @Config.Name("Max Gust Speed")
        @Config.Comment("Horizontal speed cap in blocks per tick while pushing.")
        @Config.RangeDouble(min = 0.1D, max = 3.0D)
        public double maxGustSpeed = 0.9D;

        @Config.Name("Sneak Anchor Factor")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double sneakAnchorFactor = 0.25D;

        @Config.Name("Enable Headwind Stamina Drain")
        public boolean enableHeadwindStaminaDrain = true;

        @Config.Name("Shelter Wind Shadow Distance")
        @Config.RangeDouble(min = 1.0D, max = 32.0D)
        public double shelterWindShadowDistance = 6.5D;

        @Config.Name("Enable Electrostatic Lightning")
        public boolean enableLightning = true;

        @Config.Name("Lightning Interval Min Seconds")
        @Config.RangeInt(min = 5, max = 3600)
        public int lightningIntervalMinSeconds = 90;

        @Config.Name("Lightning Interval Max Seconds")
        @Config.RangeInt(min = 5, max = 3600)
        public int lightningIntervalMaxSeconds = 180;

        @Config.Name("Lightning Telegraph Ticks")
        @Config.RangeInt(min = 10, max = 100)
        public int lightningTelegraphTicks = 35;

        @Config.Name("Lightning Warning Seconds")
        @Config.Comment("Warning before a lightning storm: building thunder and static on exposed players, before the first strike marker appears.")
        @Config.RangeInt(min = 3, max = 60)
        public int lightningWarningSeconds = 10;

        @Config.Name("Lightning Warning Message")
        @Config.Comment("Client: one action-bar line when a lightning storm's warning starts.")
        public boolean lightningWarningMessage = true;

        @Config.Name("Lightning Duration Min Seconds")
        @Config.RangeInt(min = 1, max = 120)
        public int lightningDurationMinSeconds = 18;

        @Config.Name("Lightning Duration Max Seconds")
        @Config.RangeInt(min = 1, max = 120)
        public int lightningDurationMaxSeconds = 24;

        @Config.Name("Lightning Salvos Min")
        @Config.Comment("Strike salvos spread across a lightning storm (each locks every exposed player in range, then rains secondary bolts around them).")
        @Config.RangeInt(min = 1, max = 20)
        public int lightningWavesMin = 5;

        @Config.Name("Lightning Salvos Max")
        @Config.RangeInt(min = 1, max = 20)
        public int lightningWavesMax = 6;

        @Config.Name("Lightning Cluster Bolts Min")
        @Config.Comment("Secondary bolts around each marked player spot, per salvo.")
        @Config.RangeInt(min = 0, max = 16)
        public int lightningClusterMin = 5;

        @Config.Name("Lightning Cluster Bolts Max")
        @Config.RangeInt(min = 0, max = 16)
        public int lightningClusterMax = 6;

        @Config.Name("Lightning Cluster Radius")
        @Config.Comment("Secondary bolts land 2 to this many blocks from the marked spot.")
        @Config.RangeInt(min = 2, max = 16)
        public int lightningClusterRadius = 7;

        @Config.Name("Lightning Secondary Damage Factor")
        @Config.Comment("Secondary (cluster) bolts deal this fraction of the strike damage and apply no slowness. Primary and retarget bolts deal full damage.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double lightningSecondaryDamageFactor = 0.5D;

        @Config.Name("Lightning Conductive Extra Bolts")
        @Config.Comment("Extra full-damage bolts per salvo that re-aim at the current position of each player wearing conductive or channeling gear.")
        @Config.RangeInt(min = 0, max = 4)
        public int lightningConductiveExtraBolts = 1;
        @Config.Name("Lightning Strike Damage")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public double lightningDamage = 6.0D;

        @Config.Name("Lightning Insulated Gear Damage")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public double lightningInsulatedDamage = 2.0D;

        @Config.Name("Lightning Stun Ticks")
        @Config.Comment("A primary bolt also stuns what it hits for this many ticks (no attacks or item use, Slowness I speed), on top of the Slowness. 0 turns the stun off. Secondary bolts never stun.")
        @Config.RangeInt(min = 0, max = 200)
        public int lightningStunTicks = 20;

        @Config.Name("Enable Squall Particles")
        @Config.Comment("Client: cloud wisps along the gust and the lightning telegraph effects.")
        public boolean enableSquallParticles = true;

        @Config.Name("Enable Squall Sound")
        @Config.Comment("Client: rising wind before and during a gust, and the telegraph hum.")
        public boolean enableSquallSound = true;
    }

    /** Ley-Rupture (category of {@code aqtweaks_twilightforest.cfg}, read through {@code TwilightForestModuleConfig.ley}). */
    public static class LeyRupture {
        @Config.Name("Enable Ley-Ruptures")
        @Config.Comment("Timed arcane surges in the Twilight Forest that rise from the ground: magic damage, hunger burn, spell backlash.")
        public boolean enable = true;

        @Config.Name("Rupture Interval Min Seconds")
        @Config.RangeInt(min = 30, max = 7200)
        public int intervalMinSeconds = 720;

        @Config.Name("Rupture Interval Max Seconds")
        @Config.RangeInt(min = 30, max = 7200)
        public int intervalMaxSeconds = 1200;

        @Config.Name("Rupture Duration Min Seconds")
        @Config.RangeInt(min = 5, max = 600)
        public int durationMinSeconds = 150;

        @Config.Name("Rupture Duration Max Seconds")
        @Config.RangeInt(min = 5, max = 600)
        public int durationMaxSeconds = 210;

        @Config.Name("Warning Seconds")
        @Config.Comment("Telegraph before the first damage: silence and a faint hum, then glyph wisps in the last third.")
        @Config.RangeInt(min = 20, max = 120)
        public int warningSeconds = 30;

        @Config.Name("Unprotected Magic Scour Damage")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public double scourUnprotected = 5.0D;

        @Config.Name("Proper Gear Magic Scour Damage")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public double scourProper = 3.0D;

        @Config.Name("Scour Interval Seconds")
        @Config.Comment("Seconds between scour hits while exposed (the damage above is per hit, scaled by exposure and biome intensity). Biome extras, fire and warp have their own 4 second timer.")
        @Config.RangeInt(min = 1, max = 60)
        public int scourIntervalSeconds = 4;

        @Config.Name("Fade Height Blocks")
        @Config.Comment("The effect fades linearly to nothing this many blocks above the reference point.")
        @Config.RangeInt(min = 2, max = 64)
        public int fadeHeight = 22;

        @Config.Name("Reference Offset Blocks")
        @Config.Comment("The reference point is the average ground surface minus this.")
        @Config.RangeInt(min = 0, max = 16)
        public int referenceOffset = 2;

        @Config.Name("Exposure Grace Ticks")
        @Config.Comment("Delay before the first scour hit after a player becomes exposed.")
        @Config.RangeInt(min = 0, max = 400)
        public int graceTicks = 80;

        @Config.Name("Hunger Burn")
        @Config.Comment("Exhaustion added each second at full exposure (proper gear takes 40%).")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double hungerBurn = 0.25D;

        @Config.Name("Enable Surge Exposure Updraft")
        @Config.Comment("After continuous outdoor surge exposure, roll once per exposure for a weighted updraft outcome (none, Flight + Slowfall, or Levitation + Slowfall).")
        public boolean enableSurgeUpdraft = true;

        @Config.Name("Surge Exposure Delay Seconds")
        @Config.Comment("Seconds of continuous outdoor surge exposure before rolling the updraft outcome once for that exposure.")
        @Config.RangeInt(min = 1, max = 120)
        public int surgeExposureDelaySeconds = 16;

        @Config.Name("Surge Updraft Weight None")
        @Config.Comment("Relative weight for no additional effect when the updraft roll triggers.")
        @Config.RangeInt(min = 0, max = 100)
        public int surgeWeightNone = 0;

        @Config.Name("Surge Updraft Weight Flight")
        @Config.Comment("Relative weight for granting Flight + Slowfall when the updraft roll triggers.")
        @Config.RangeInt(min = 0, max = 100)
        public int surgeWeightFlight = 1;

        @Config.Name("Surge Updraft Weight Levitation")
        @Config.Comment("Relative weight for granting Levitation + Slowfall when the updraft roll triggers.")
        @Config.RangeInt(min = 0, max = 100)
        public int surgeWeightLevitation = 1;

        @Config.Name("Surge Flight Duration Seconds")
        @Config.Comment("Duration in seconds of the Flight effect granted by the updraft roll.")
        @Config.RangeInt(min = 1, max = 120)
        public int surgeFlightDurationSeconds = 16;

        @Config.Name("Surge Levitation Duration Seconds")
        @Config.Comment("Duration in seconds of the Levitation effect granted by the updraft roll.")
        @Config.RangeInt(min = 1, max = 120)
        public int surgeLevitationDurationSeconds = 16;

        @Config.Name("Surge Slowfall Extra Seconds")
        @Config.Comment("Extra seconds added on top of both Flight and Levitation durations for Slowfall landing protection.")
        @Config.RangeInt(min = 0, max = 120)
        public int surgeSlowfallExtraSeconds = 10;

        @Config.Name("Surge Flight Effect")
        @Config.Comment("Potion registry name granted for the Flight updraft outcome.")
        public String surgeFlightEffect = "potioncore:flight";

        @Config.Name("Surge Slowfall Effect")
        @Config.Comment("Potion registry name granted for Slowfall landing protection.")
        public String surgeSlowfallEffect = "potioncore:slow_fall";

        @Config.Name("Shelter Features")
        @Config.Comment("Twilight Forest feature names whose structure bounds shelter a player.")
        public String[] shelterFeatures = new String[] {
                "LICH_TOWER", "KNIGHT_STRONGHOLD", "LABYRINTH", "DARK_TOWER", "ICE_TOWER", "FINAL_CASTLE",
                "MUSHROOM_TOWER", "WORLD_TREE", "HEDGE_MAZE", "NAGA_COURTYARD", "DRUID_GROVE", "HYDRA_LAIR", "YETI_CAVE",
                "TROLL_CAVE", "FLOATING_RUINS", "QUEST_ISLAND", "QUEST_GROVE"
        };

        @Config.Name("Enable Spell Backlash")
        @Config.Comment("Using a magic item while exposed hurts the user.")
        public boolean enableBacklash = true;

        @Config.Name("Spell Backlash Damage")
        @Config.RangeDouble(min = 0.0D, max = 40.0D)
        public double backlashDamage = 3.0D;

        @Config.Name("Backlash Warp")
        @Config.Comment("Temporary warp for each overchanneled Thaumcraft cast (no per-surge cap; players only).")
        @Config.RangeInt(min = 0, max = 10)
        public int backlashWarp = 1;

        @Config.Name("Backlash Cooldown Ticks")
        @Config.RangeInt(min = 0, max = 400)
        public int backlashCooldown = 20;

        @Config.Name("Backlash Cancels Use")
        public boolean backlashCancelsUse = false;

        @Config.Name("Enable Overchannel")
        @Config.Comment("While exposed in an active surge, focus casts have their power multiplied but cost backlash damage and temporary warp (Aegis costs warp only).")
        public boolean enableOverchannel = true;

        @Config.Name("Overchannel Power Multiplier")
        @Config.RangeDouble(min = 1.0D, max = 10.0D)
        public double overchannelMultiplier = 2.0D;

        @Config.Name("Overchannel Applies To Mobs")
        @Config.Comment("Mob casters (Battlemages) are overchanneled too and take the backlash damage, never warp.")
        public boolean overchannelMobs = true;

        @Config.Name("Overchannel Channel Interval Min Ticks")
        @Config.Comment("Aegis hold: ticks between warp payments while the shield stays raised in a surge (a fresh value between min and max each payment).")
        @Config.RangeInt(min = 1, max = 400)
        public int overchannelChannelMinTicks = 20;

        @Config.Name("Overchannel Channel Interval Max Ticks")
        @Config.RangeInt(min = 1, max = 400)
        public int overchannelChannelMaxTicks = 30;

        @Config.Name("Surge Stops Shield Recharge")
        @Config.Comment("While exposed in an active surge a player's runic shield does not recharge (Thaumcraft's refill is skipped).")
        public boolean surgeStopsShieldRecharge = true;

        @Config.Name("Surge Stops Mob Shield Recharge")
        @Config.Comment("The same for Battlemage shields.")
        public boolean surgeStopsMobShieldRecharge = true;

        @Config.Name("Magic Item Patterns")
        @Config.Comment("Registry names (wildcards supported) of magic items besides Thaumcraft casters and Botania mana-using items.")
        public String[] magicItemPatterns = new String[] {
                "astralsorcery:item*wand", "bewitchment:*broom*", "bewitchment:athame", "bewitchment:leonards_wand",
                "aether_legacy:*_staff", "lycanitesmobs:*summoningstaff", "twilightforest:scepter*",
                "thebetweenlands:*_staff", "arcanearchives:scepter_*", "embers:staff_ember", "embers:caster_orb"
        };

        @Config.Name("Biome Intensity")
        @Config.Comment("biome=multiplier (TFBiomes field names). Unlisted biomes use 1.0.")
        public String[] biomeIntensity = new String[] {
                "clearing=0.6", "oakSavanna=0.6", "tfLake=0.6", "stream=0.6", "enchantedForest=1.2",
                "spookyForest=1.2", "darkForest=1.3", "darkForestCenter=1.5", "tfSwamp=1.1", "fireSwamp=1.4",
                "snowy_forest=1.2", "glacier=1.4", "mushrooms=1.1", "deepMushrooms=1.1", "highlands=1.5",
                "highlandsCenter=1.6", "thornlands=1.5"
        };

        @Config.Name("Biome Extras")
        @Config.Comment("biome=potion,ticks[,amplifier] once per hit while exposed; the potion 'fire' sets the player on fire for ticks.")
        public String[] biomeExtras = new String[] {
                "enchantedForest=minecraft:levitation,20", "spookyForest=minecraft:blindness,40",
                "darkForest=minecraft:blindness,40", "darkForestCenter=minecraft:blindness,60",
                "tfSwamp=minecraft:weakness,80", "fireSwamp=fire,40", "snowy_forest=minecraft:slowness,60",
                "glacier=minecraft:slowness,60", "mushrooms=minecraft:nausea,60", "deepMushrooms=minecraft:nausea,60",
                "highlands=minecraft:mining_fatigue,80", "highlandsCenter=minecraft:mining_fatigue,80",
                "thornlands=minecraft:mining_fatigue,80"
        };

        @Config.Name("Max Biome Intensity")
        @Config.RangeDouble(min = 0.1D, max = 4.0D)
        public double maxBiomeIntensity = 1.6D;

        @Config.Name("Enable Surge Charging")
        @Config.Comment("Carried Embers, Botania and similar energy items gain charge in the open during a surge, at the price of temporary warp.")
        public boolean enableCharging = true;

        @Config.Name("Charge Min Exposure")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double chargeMinExposure = 0.25D;

        @Config.Name("Mana Per Cycle")
        @Config.Comment("Mana added to each carried Botania mana item every charge cycle (one scour interval) at full exposure. About 45 cycles per surge.")
        @Config.RangeInt(min = 0, max = 10000000)
        public int manaPerCycle = 5500;

        @Config.Name("Ember Per Cycle")
        @Config.Comment("Ember added to each carried Embers item every charge cycle at full exposure.")
        @Config.RangeDouble(min = 0.0D, max = 1000000.0D)
        public double emberPerCycle = 50.0D;

        @Config.Name("Vis Per Cycle")
        @Config.Comment("Charge added to each Thaumcraft rechargeable item and each Thaumic Augmentation vis augment every charge cycle at full exposure.")
        @Config.RangeInt(min = 0, max = 1000)
        public int visPerCycle = 8;

        @Config.Name("Warp Temp Cycles")
        @Config.Comment("Exposed cycles per 1 temporary warp (the buildup meter). Each cycle spent out of the surge takes 1 back off.")
        @Config.RangeInt(min = 1, max = 1000)
        public int warpTempCycles = 4;

        @Config.Name("Warp Normal Cycles")
        @Config.Comment("Exposed cycles per 1 normal (sticky) warp.")
        @Config.RangeInt(min = 1, max = 1000)
        public int warpNormalCycles = 40;

        @Config.Name("Charge Vis Batteries")
        @Config.Comment("Thaumcraft Vis Batteries placed in an exposed spot gain charge during a surge.")
        public boolean chargeVisBatteries = true;

        @Config.Name("Battery Levels Per Cycle")
        @Config.Comment("Vis Battery levels (placed and held) gained per charge cycle at full exposure; 0.25 is one level per four cycles.")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double batteryLevelsPerCycle = 0.25D;

        @Config.Name("Battery Flux Per Level")
        @Config.Comment("Flux added to the chunk aura for each charge level added to a battery.")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        public double batteryFluxPerLevel = 0.25D;

        @Config.Name("Enable Ley Mobs")
        @Config.Comment("Impermanent mobs surface near exposed players during the active phase; they drop nothing.")
        public boolean enableLeyMobs = true;

        @Config.Name("Mob Pulse Seconds")
        @Config.RangeInt(min = 1, max = 120)
        public int mobPulseSeconds = 15;

        @Config.Name("Mob Chance")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double mobChance = 0.35D;

        @Config.Name("Ley Mob Pool")
        public String[] mobPool = new String[] {
                "twilightforest:wraith", "twilightforest:mist_wolf", "twilightforest:hostile_wolf"
        };

        @Config.Name("Ley Mobs Per Player")
        @Config.RangeInt(min = 0, max = 32)
        public int mobsPerPlayer = 4;

        @Config.Name("Ley Mobs Total")
        @Config.RangeInt(min = 0, max = 128)
        public int mobsTotal = 16;

        @Config.Name("Enable Ley Vignette")
        @Config.Comment("Client: violet and emerald edge overlay while exposed.")
        public boolean enableVignette = true;

        @Config.Name("Enable Ley Particles")
        @Config.Comment("Client: glyph wisps and motes rising from the ground.")
        public boolean enableParticles = true;

        @Config.Name("Ley Particle Radius")
        @Config.Comment("Client: how far from the player (in blocks) Ley-Rupture particles are spread. Particle density per square block stays the same, so a larger radius means more particles.")
        @Config.RangeInt(min = 16, max = 48)
        public int particleRadius = 48;

        @Config.Name("Max Ley Particles")
        @Config.Comment("Client: cap on live Ley-Rupture glyph and eruption particles (the eruption is meant to be heavy; lower this on slower machines).")
        @Config.RangeInt(min = 100, max = 14000)
        public int maxParticles = 9000;

        @Config.Name("Ley Particle Density")
        @Config.Comment("Client: multiplier on Ley-Rupture particle spawn attempts.")
        @Config.RangeDouble(min = 0.25D, max = 4.0D)
        public double particleDensity = 1.0D;

        @Config.Name("Enable Ley Audio")
        @Config.Comment("Client: ambient forest sounds fall silent and a resonance hum builds.")
        public boolean enableAudio = true;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_paragon", category = "")
    public static class ParagonModuleConfig {
        @Config.Name("General")
        @Config.Comment("Tartarite Paragon absorption of other metals' properties.")
        public static final ParagonGeneral general = new ParagonGeneral();

        @Config.Name("Traits")
        @Config.Comment("Numbers of the absorbed traits.")
        public static final ParagonTraits traits = new ParagonTraits();
    }

    public static class ParagonGeneral {
        @Config.Name("Enable Paragon Absorption")
        @Config.Comment("When false, the aqtweaks Paragon recipes do not match and absorbed traits do nothing. Items keep their stored trait.")
        public boolean enable = true;

        @Config.Name("Disabled Traits")
        @Config.Comment("Trait ids to switch off (recipe and effect): aurorian_steel, fiery, octine, knightmetal, zanite, gravitite.")
        public String[] disabledTraits = {};
    }

    public static class ParagonTraits {
        @Config.Name("Fiery Burn Seconds")
        @Config.Comment("Seconds a target burns after a hit with a Fiery Tartarite weapon or tool. Twilight Forest's Fiery pickaxe uses 15.")
        @Config.RangeInt(min = 0, max = 60)
        public int fieryBurnSeconds = 15;

        @Config.Name("Octine Burn Chance")
        @Config.Comment("Chance (0 to 1) that a hit with an Octine Tartarite weapon or tool sets the target on fire. The Betweenlands uses 0.25, or 0.5 with a Crimson circle gem.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double octineBurnChance = 0.25D;

        @Config.Name("Octine Burn Seconds")
        @Config.Comment("Seconds an Octine hit burns the target. The Betweenlands uses 5.")
        @Config.RangeInt(min = 0, max = 60)
        public int octineBurnSeconds = 5;

        @Config.Name("Knightmetal Bonus Damage")
        @Config.Comment("Extra damage of a Knightmetal Tartarite sword or pickaxe against an armored target, and of an axe against an unarmored one. Twilight Forest uses 2.")
        @Config.RangeDouble(min = 0.0D, max = 20.0D)
        public double knightmetalBonusDamage = 2.0D;

        @Config.Name("Zanite Armor Bonus Per Tier")
        @Config.Comment("Armor points each Zanite Tartarite armor piece adds per wear tier (0 to 4); the tier rises as the piece wears down.")
        @Config.RangeDouble(min = 0.0D, max = 4.0D)
        public double zaniteArmorPerTier = 0.5D;

        @Config.Name("Gravitite Launch Speed")
        @Config.Comment("Upward speed a Gravitite Tartarite sword hit gives the target. The Aether uses 1.")
        @Config.RangeDouble(min = 0.0D, max = 3.0D)
        public double gravititeLaunchSpeed = 1.0D;

        @Config.Name("Gravitite Set Jump Speed")
        @Config.Comment("Upward speed of a jump in a full Gravitite Tartarite armor set. The Aether set uses 1; a plain jump is about 0.42.")
        @Config.RangeDouble(min = 0.42D, max = 2.0D)
        public double gravititeSetJumpSpeed = 1.0D;

        @Config.Name("Gravitite Float Durability")
        @Config.Comment("Durability a Gravitite Tartarite tool loses floating one block. The Aether uses 4.")
        @Config.RangeInt(min = 0, max = 64)
        public int gravititeFloatDurability = 4;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_additions", category = "")
    public static class AdditionsModuleConfig {
        @Config.Name("Infinity Blade")
        @Config.Comment("Infinity Blade weapon settings.")
        public static final InfinityBladeGeneral infinityBlade = new InfinityBladeGeneral();

        @Config.Name("Nameless Vessel")
        @Config.Comment("Stage 1 boss settings for The Nameless Vessel (aqtweaks:nameless_vessel).")
        public static final NamelessVesselConfig namelessVessel = new NamelessVesselConfig();

        @Config.Name("Nameless One")
        @Config.Comment("Stage 2 boss settings for The Nameless One (aqtweaks:nameless_one).")
        public static final NamelessOneConfig namelessOne = new NamelessOneConfig();

        @Config.Name("Drops & Spawning")
        @Config.Comment("Loot and transition settings for additions bosses.")
        public static final AdditionsDropsConfig drops = new AdditionsDropsConfig();
    }

    public static class InfinityBladeGeneral {
        @Config.Name("Attack Damage")
        @Config.Comment("Total attack damage of the Infinity Blade, the player base of 1 included. [default: 18.0]")
        @Config.RangeDouble(min = 1.0D, max = 10000.0D)
        public double attackDamage = 18.0D;

        @Config.Name("Attack Speed")
        @Config.Comment("Attack speed of the Infinity Blade in attacks per second (default 1.6).")
        @Config.RangeDouble(min = 0.1D, max = 20.0D)
        public double attackSpeed = 1.6D;

        @Config.Name("Unbreakable")
        @Config.Comment("The Infinity Blade never takes damage and has no durability bar. When false, Durability applies.")
        public boolean unbreakable = true;

        @Config.Name("Durability")
        @Config.Comment("Durability of the Infinity Blade (default 6000).")
        @Config.RangeInt(min = 1, max = 1000000)
        public int durability = 6000;

        @Config.Name("Repair Item")
        @Config.Comment("Registry name of the item that repairs the Infinity Blade in an anvil, for example minecraft:nether_star. Set to none or leave empty to disable anvil repair. [default: minecraft:nether_star]")
        public String repairItem = "minecraft:nether_star";

        @Config.Name("Enable Default Recipe")
        @Config.Comment("When true, registers a placeholder shaped recipe (8 Nether Stars around a Diamond Sword). Off by default: the real crafting method is undecided, so define the recipe with CraftTweaker or JSON instead. Needs a restart. [default: false]")
        public boolean enableDefaultRecipe = false;
    }

    public static class NamelessVesselConfig {
        @Config.Name("Enable Nameless Vessel")
        @Config.Comment("Register The Nameless Vessel (Stage 1) when SauriaLib 3 and Thaumcraft are loaded. Requires a restart. [default: true]")
        @Config.RequiresMcRestart
        public boolean enable = true;

        @Config.Name("Max Health")
        @Config.Comment("Maximum health of The Nameless Vessel. [default: 450.0]")
        @Config.RangeDouble(min = 10.0D, max = 100000.0D)
        public double maxHealth = 450.0D;

        @Config.Name("Armor")
        @Config.Comment("Armor points of The Nameless Vessel. [default: 8.0]")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double armor = 8.0D;

        @Config.Name("Armor Toughness")
        @Config.Comment("Armor toughness of The Nameless Vessel. [default: 4.0]")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double armorToughness = 4.0D;

        @Config.Name("Knockback Resistance")
        @Config.Comment("Knockback resistance of The Nameless Vessel (0.0 to 1.0). [default: 0.85]")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double knockbackResistance = 0.85D;

        @Config.Name("Melee Attack Damage")
        @Config.Comment("Base melee claw swipe damage of The Nameless Vessel. [default: 12.0]")
        @Config.RangeDouble(min = 1.0D, max = 10000.0D)
        public double attackDamage = 12.0D;

        @Config.Name("Movement Speed")
        @Config.Comment("Hovering glide movement speed of The Nameless Vessel. [default: 0.35]")
        @Config.RangeDouble(min = 0.05D, max = 2.0D)
        public double moveSpeed = 0.35D;

        @Config.Name("Follow Range")
        @Config.Comment("Target detection and tracking range in blocks. [default: 48.0]")
        @Config.RangeDouble(min = 8.0D, max = 128.0D)
        public double followRange = 48.0D;

        @Config.Name("Single Hit Damage Cap")
        @Config.Comment("Maximum damage The Nameless Vessel can take from a single hit before eruption. [default: 100.0]")
        @Config.RangeDouble(min = 1.0D, max = 100000.0D)
        public double damageCap = 100.0D;

        @Config.Name("Eruption Transition Ticks")
        @Config.Comment("Duration in ticks of the Stage 1 -> Stage 2 eruption sequence (30 ticks = 1.5s). [default: 30]")
        @Config.RangeInt(min = 10, max = 200)
        public int eruptionTicks = 30;
    }

    public static class NamelessOneConfig {
        @Config.Name("Enable Nameless One")
        @Config.Comment("Register The Nameless One (Stage 2) when SauriaLib 3 and Thaumcraft are loaded. Requires a restart. [default: true]")
        @Config.RequiresMcRestart
        public boolean enable = true;

        @Config.Name("Max Health")
        @Config.Comment("Maximum health of The Nameless One. [default: 1200.0]")
        @Config.RangeDouble(min = 10.0D, max = 100000.0D)
        public double maxHealth = 1200.0D;

        @Config.Name("Armor")
        @Config.Comment("Armor points of The Nameless One. [default: 12.0]")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double armor = 12.0D;

        @Config.Name("Armor Toughness")
        @Config.Comment("Armor toughness of The Nameless One. [default: 8.0]")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        public double armorToughness = 8.0D;

        @Config.Name("Knockback Resistance")
        @Config.Comment("Knockback resistance of The Nameless One (0.0 to 1.0). [default: 1.0]")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public double knockbackResistance = 1.0D;

        @Config.Name("Melee Attack Damage")
        @Config.Comment("Base melee claw swipe damage of The Nameless One. [default: 18.0]")
        @Config.RangeDouble(min = 1.0D, max = 10000.0D)
        public double attackDamage = 18.0D;

        @Config.Name("Movement Speed")
        @Config.Comment("Hovering glide movement speed of The Nameless One. [default: 0.40]")
        @Config.RangeDouble(min = 0.05D, max = 2.0D)
        public double moveSpeed = 0.40D;

        @Config.Name("Follow Range")
        @Config.Comment("Target detection and tracking range in blocks. [default: 64.0]")
        @Config.RangeDouble(min = 8.0D, max = 128.0D)
        public double followRange = 64.0D;

        @Config.Name("Single Hit Damage Cap")
        @Config.Comment("Maximum damage The Nameless One can take from a single hit. [default: 150.0]")
        @Config.RangeDouble(min = 1.0D, max = 100000.0D)
        public double damageCap = 150.0D;

        @Config.Name("Void Aegis Absorption")
        @Config.Comment("Absorption HP granted per Void Aegis activation (Phase E). [default: 100.0]")
        @Config.RangeDouble(min = 0.0D, max = 10000.0D)
        public double voidAegisAbsorption = 100.0D;

        @Config.Name("Stagger Slump Damage Multiplier")
        @Config.Comment("Damage multiplier applied only while The Nameless One is in the held slump portion of its stagger animation (ticks 9-59 / 2.5s). [default: 1.5]")
        @Config.RangeDouble(min = 1.0D, max = 5.0D)
        public double staggerDamageMultiplier = 1.5D;

        @Config.Name("Spawn Invulnerability Ticks")
        @Config.Comment("Ticks of invulnerability while emerging from The Nameless Vessel (44 ticks = 2.2s animation). [default: 40]")
        @Config.RangeInt(min = 0, max = 200)
        public int spawnInvulnTicks = 40;

        @Config.Name("Death Sequence Ticks")
        @Config.Comment("Duration in ticks of the 3-beat death sequence before entity removal (90 ticks = 4.5s). [default: 90]")
        @Config.RangeInt(min = 20, max = 400)
        public int deathTicks = 90;
    }

    public static class AdditionsDropsConfig {
        @Config.Name("Spawn Stage 2 On Vessel Defeat")
        @Config.Comment("When true, defeating The Nameless Vessel triggers its 1.5s eruption and spawns The Nameless One at its position. [default: true]")
        public boolean spawnStage2OnVesselDefeat = true;

        @Config.Name("Nameless One Drop Items")
        @Config.Comment("Optional list of guaranteed item drops when The Nameless One dies (format: modid:item[:meta][*count], e.g. thaumcraft:primordial_pearl*1). Empty by default.")
        public String[] namelessOneDrops = new String[0];
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_rarity", category = "")
    public static class RarityModuleConfig {
        @Config.Name("Rarity Overhaul")
        @Config.Comment("Unified rarity colors and tiers (Common, Uncommon, Rare, Epic, Legendary, Mythic) for items, enchantments and Quality Tools qualities. See docs/rarity.md.")
        public static final RarityGeneral general = new RarityGeneral();
    }

    public static class RarityGeneral {
        @Config.Name("Enable Rarity Overhaul")
        @Config.Comment("When false, vanilla and mod rarities and colors are untouched and every other key here is ignored. [default: true]")
        public boolean enable = true;

        @Config.Name("Color Uncommon")
        @Config.Comment("Color code for the Uncommon tier: one of 0-9, a-f (vanilla is e, yellow). [default: a, green]")
        public String colorUncommon = "a";

        @Config.Name("Color Rare")
        @Config.Comment("Color code for the Rare tier: one of 0-9, a-f (vanilla is b, aqua). [default: 3, dark aqua]")
        public String colorRare = "3";

        @Config.Name("Color Epic")
        @Config.Comment("Color code for the Epic tier: one of 0-9, a-f. [default: d, light purple, same as vanilla]")
        public String colorEpic = "d";

        @Config.Name("Color Legendary")
        @Config.Comment("Color code for the Legendary tier: one of 0-9, a-f. Mythic uses this as its base color too. [default: 6, gold]")
        public String colorLegendary = "6";

        @Config.Name("Mythic Style")
        @Config.Comment("How a Mythic name is drawn in tooltips: ANIMATED_RAINBOW or STATIC_RAINBOW. [default: ANIMATED_RAINBOW]")
        public String mythicStyle = "ANIMATED_RAINBOW";

        @Config.Name("Enchantment Rarity Mapping")
        @Config.Comment("When true, an enchanted item is at least the tier of its best non-curse enchantment and never lower than its unenchanted tier. [default: true]")
        public boolean enchantmentRarityMapping = true;

        @Config.Name("Enchantment Rarity Map")
        @Config.Comment("Enchantment rarity to item tier, one ENCHANT_RARITY=TIER per line. ENCHANT_RARITY is COMMON, UNCOMMON, RARE or VERY_RARE; TIER is COMMON, UNCOMMON, RARE, EPIC, LEGENDARY or MYTHIC (RELIC = MYTHIC). Missing or bad lines keep the default.")
        public String[] enchantmentRarityMap = {"COMMON=UNCOMMON", "UNCOMMON=UNCOMMON", "RARE=RARE", "VERY_RARE=EPIC"};

        @Config.Name("Quality Rarity Mapping")
        @Config.Comment("When true, an item with a Quality Tools quality is at least the tier mapped from that quality's color. Never lowers a tier. [default: true]")
        public boolean qualityRarityMapping = true;

        @Config.Name("Quality Color Map")
        @Config.Comment("Quality Tools color to item tier, one color=TIER per line (green, yellow, dark_aqua, gold ...). Colors not listed have no effect, so red, gray and dark_gray (negative qualities) never change a tier.")
        public String[] qualityColorMap = {"green=UNCOMMON", "yellow=UNCOMMON", "dark_aqua=RARE", "gold=LEGENDARY"};

        @Config.Name("Custom Item Rarities")
        @Config.Comment("Explicit tier per item, applied last and always winning. One per line: modid:item=TIER, modid:item:meta=TIER or modid:*=TIER. Empty by default, so every item keeps its native rarity. Example: aqtweaks:infinity_blade=LEGENDARY")
        public String[] customItemRarities = new String[0];

        @Config.Name("Show Rarity Subtitle")
        @Config.Comment("When true, a tooltip line under the item name shows the tier (for example a gold star and Legendary). [default: false]")
        public boolean showRaritySubtitle = false;

        @Config.Name("Subtitle Visibility")
        @Config.Comment("Which tiers show the subtitle: ALL, ABOVE_COMMON (Uncommon and up) or HIGH_ONLY (Legendary and Mythic). [default: ALL]")
        public String subtitleVisibility = "ALL";

        @Config.Name("Subtitle Style")
        @Config.Comment("ICON (a symbol before the tier name) or CLEAN (text only). [default: ICON]")
        public String subtitleStyle = "ICON";

        @Config.Name("Hotbar Name Style")
        @Config.Comment("The item name popup above the hotbar: ALL_TIERS (each tier's color replaces any color in the name; Mythic is the rainbow; Common stays white), MYTHIC_ONLY (only the Mythic rainbow) or OFF (vanilla white). [default: ALL_TIERS]")
        public String hotbarNameStyle = "ALL_TIERS";
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_praetor")
    public static class PraetorConfig {
        @Config.Name("Enable Praetor Abilities")
        @Config.Comment("The Crimson Praetor (thaumcraft:cultistleader) borrows Battlemage abilities: blink, self heal, two alternating ranged foci, a faked runic shield and extra drops. Needs Thaumcraft. False leaves the stock Praetor.")
        public static boolean enabled = true;

        @Config.Name("Praetor Ranged Foci")
        @Config.Comment("Battlemage library focus ids cast alternately in the cast band (cultist_battlemages.json). If none resolves the stock orb attack is kept.")
        public static String[] rangedFoci = new String[] {"flux_bolt", "frost"};

        @Config.Name("Praetor Cast Gap")
        @Config.Comment("Ticks between two ranged casts.")
        @Config.RangeInt(min = 5, max = 400)
        public static int castGapTicks = 60;

        @Config.Name("Praetor Cast Power")
        @Config.Comment("Multiplies the power of the ranged foci (the Battlemage Focus Damage Scale also applies).")
        @Config.RangeDouble(min = 0.1D, max = 10.0D)
        public static double castPower = 1.0D;

        @Config.Name("Praetor Cast Min Range")
        @Config.Comment("Offensive bolts are cast only at players between this and Cast Max Range. Closer than this it walks in or blinks in for melee.")
        @Config.RangeDouble(min = 2.0D, max = 40.0D)
        public static double castMinRange = 8.0D;

        @Config.Name("Praetor Cast Max Range")
        @Config.Comment("Farther than this it uses a reposition blink back into the cast band.")
        @Config.RangeDouble(min = 4.0D, max = 64.0D)
        public static double castMaxRange = 24.0D;

        @Config.Name("Praetor Strike Blink Chance")
        @Config.Comment("Chance per 5 tick check, while the target is between melee reach and Cast Min Range and Blink is ready, to blink next to it instead of walking.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double strikeBlinkChance = 0.35D;

        @Config.Name("Praetor Bypass Blink")
        @Config.Comment("The Praetor blinks past a hazard, short wall, liquid stretch or gap on its way to a target instead of walking into it (uses the shared ai.bypass tuning; costs half the normal blink cooldown; not used below the escape health fraction).")
        public static boolean bypassBlink = true;

        @Config.Name("Praetor Roam Across Hazards")
        @Config.Comment("When idle (no target and no player in range), the Praetor blinks across pits, liquids and hazards to wander, within ai.roam.leashRadius of where it spawned and only with clear line of sight to the landing (never through a wall).")
        public static boolean roamAcrossHazards = true;

        @Config.Name("Praetor Never Despawns")
        @Config.Comment("The Praetor is never removed by natural despawning, so leaving the area and waiting does not get rid of it.")
        public static boolean neverDespawn = true;

        @Config.Name("Praetor Blink Cooldown")
        @Config.Comment("Ticks between two blinks.")
        @Config.RangeInt(min = 20, max = 1200)
        public static int blinkCooldownTicks = 100;

        @Config.Name("Praetor Reposition Interval")
        @Config.Comment("Minimum ticks since the last blink before a reposition blink (target beyond Cast Max Range).")
        @Config.RangeInt(min = 20, max = 2400)
        public static int repositionIntervalTicks = 200;

        @Config.Name("Praetor Escape Health")
        @Config.Comment("At or below this health fraction, with the shield down and a target closer than Cast Min Range, it blinks away.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double escapeHealthFraction = 0.30D;

        @Config.Name("Praetor Heal Health")
        @Config.Comment("At or below this health fraction it casts Heal Self (one heal charge each).")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double healHealthFraction = 0.65D;

        @Config.Name("Praetor Heal Charges")
        @Config.RangeInt(min = 0, max = 20)
        public static int healCharges = 4;

        @Config.Name("Praetor Heal Regen Ticks")
        @Config.Comment("Ticks for one heal charge to come back.")
        @Config.RangeInt(min = 10, max = 2400)
        public static int healRegenTicks = 100;

        @Config.Name("Praetor Shield Enabled")
        public static boolean shieldEnabled = true;

        @Config.Name("Praetor Shield Max")
        @Config.Comment("Faked runic shield (vanilla absorption), full at spawn, recharging like the Battlemage shield. 0 turns it off.")
        @Config.RangeDouble(min = 0.0D, max = 500.0D)
        public static double shieldMax = 20.0D;

        @Config.Name("Praetor Drops Enabled")
        @Config.Comment("Extra drops on a player kill: armor pieces, primordial grain, void seed. The stock rare loot bag is unchanged.")
        public static boolean dropsEnabled = true;

        @Config.Name("Praetor Armor Piece Chance")
        @Config.Comment("Chance for each of the four armor pieces (helm, chest, legs, Crimson Boots) to drop.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double pieceChance = 0.75D;

        @Config.Name("Praetor Looting Piece Bonus")
        @Config.Comment("Added to Armor Piece Chance per Looting level (capped at 1).")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double lootingPieceBonus = 0.05D;

        @Config.Name("Praetor Broken Share")
        @Config.Comment("Share of dropped pieces that are Broken (dark gray quality, Broken Remaining Points durability left).")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double brokenShare = 0.50D;

        @Config.Name("Praetor Worn Share")
        @Config.Comment("Share that carry the gray wear quality at Worn Min to Worn Max percent durability. The rest drop plain at Plain Percent.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double wornShare = 0.25D;

        @Config.Name("Praetor Broken Remaining Points")
        @Config.RangeInt(min = 1, max = 5000)
        public static int brokenRemainingPoints = 10;

        @Config.Name("Praetor Worn Min Percent")
        @Config.RangeInt(min = 1, max = 100)
        public static int wornMinPercent = 11;

        @Config.Name("Praetor Worn Max Percent")
        @Config.RangeInt(min = 1, max = 100)
        public static int wornMaxPercent = 25;

        @Config.Name("Praetor Plain Percent")
        @Config.RangeInt(min = 1, max = 100)
        public static int plainPercent = 50;

        @Config.Name("Praetor Void Seed Min")
        @Config.RangeInt(min = 0, max = 64)
        public static int voidSeedMin = 2;

        @Config.Name("Praetor Void Seed Max")
        @Config.RangeInt(min = 0, max = 64)
        public static int voidSeedMax = 4;

        @Config.Name("Praetor Looting Seed Max Bonus")
        @Config.Comment("Added to Void Seed Max per Looting level.")
        @Config.RangeInt(min = 0, max = 16)
        public static int lootingSeedMaxBonus = 1;

        @Config.Name("Praetor Hazard Escape")
        @Config.Comment("In lava, fire, on magma or cactus, or with its head under a liquid, the Praetor teleports to the nearest safe standing spot at once (any target or none). Ignores and does not start the blink cooldown.")
        public static boolean hazardEscape = true;

        @Config.Name("Praetor Hazard Escape Radius")
        @Config.Comment("How far, in blocks, the hazard escape searches for a safe spot (up to 16).")
        @Config.RangeDouble(min = 2.0D, max = 16.0D)
        public static double hazardEscapeRadius = 12.0D;

        @Config.Name("Praetor Drop Foci")
        @Config.Comment("The Praetor's equipped foci (library ids); Praetor Foci Dropped of them drop at random, no Looting. Foci not in the library are skipped.")
        public static String[] dropFoci = new String[] {"blink", "frost", "heal_self", "flux_bolt"};

        @Config.Name("Praetor Foci Dropped")
        @Config.RangeInt(min = 0, max = 8)
        public static int fociDropped = 2;

        @Config.Name("Praetor Bauble Drop Chance")
        @Config.Comment("Chance for one runic shielding bauble from the Battlemage bauble list. No Looting.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double baubleDropChance = 1.0D;

        @Config.Name("Praetor Bauble List Tier")
        @Config.Comment("Which Battlemage tier's baubleDrops list to use: 1 (ring, amulet) or 2 (ring, amulet, girdle).")
        @Config.RangeInt(min = 1, max = 2)
        public static int baubleListTier = 2;

        @Config.Name("Praetor Primordial Grain Count")
        @Config.RangeInt(min = 0, max = 16)
        public static int grainCount = 1;

        @Config.Name("Praetor Looting Grain Chance")
        @Config.Comment("Chance per Looting level of one extra primordial grain.")
        @Config.RangeDouble(min = 0.0D, max = 1.0D)
        public static double lootingGrainChance = 0.10D;
    }

    @Config(modid = ArcanaQuestTweaks.MODID, name = "arcanaquesttweaks/aqtweaks_traders")
    public static class TradersConfig {
        @Config.Name("Enable Dawn Spawn")
        @Config.Comment("Wandering traders (Traders Backport) are scheduled by Tweaks: at the first tick of each game day every home whose owner is online and not cooling down rolls once. Requires tradersSpawn=false in config/traders/spawning.cfg so the mod's own timer is off.")
        public static boolean enableDawnSpawn = true;

        @Config.Name("Enable Home Spawn")
        @Config.Comment("Scheduler spawns appear within Trader Home Radius of the owner's home bed instead of at the player's position (no village snap).")
        public static boolean enableHomeSpawn = true;

        @Config.Name("Trader Home Radius")
        @Config.Comment("Blocks around the home bed searched for the trader's spawn spot (the Traders Backport searches 48).")
        @Config.RangeInt(min = 4, max = 128)
        public static int traderHomeRadius = 32;

        @Config.Name("Trader Max Chance")
        @Config.Comment("Cap of a home's spawn chance (percent). The first roll uses the Traders Backport's spawnChance, each failed roll adds its spawnChanceIncrement. 100 = a trader is guaranteed after enough days.")
        @Config.RangeInt(min = 1, max = 100)
        public static int traderMaxChance = 100;

        @Config.Name("Trader Home Cooldown Days")
        @Config.Comment("Game days (dawns, so sleeping through the night still counts) after a home gets a trader before it rolls again. 2 = no roll the next dawn, rolls again the dawn after.")
        @Config.RangeInt(min = 0)
        public static int traderHomeCooldownDays = 2;

        @Config.Name("Enable Trader Notice")
        @Config.Comment("Tell the home owner (chat, no sound) when a trader arrives at their home.")
        public static boolean enableTraderNotice = true;

        @Config.Name("Enable Trader Lifetime")
        @Config.Comment("Stamp traders and trader llamas with an expiry day when they first load. At that dawn a loaded trader leaves (never mid-trade) and an unloaded one is removed on its next chunk load. Set despawnDelay in config/traders/entities.cfg high (72000) so the mod's own counter is only a backstop.")
        public static boolean enableTraderLifetime = true;

        @Config.Name("Trader Lifetime Days")
        @Config.Comment("Full game days a trader stays, then it leaves at the next dawn. A dawn spawn leaves at the dawn this many days later; a spawn later in the day (admin command) stays one extra day so it always gets the full time.")
        @Config.RangeInt(min = 1)
        public static int traderLifetimeDays = 1;

        @Config.Name("Enable Trader Walk Away")
        @Config.Comment("An expiring trader walks away from its home before it disappears instead of vanishing on the spot.")
        public static boolean enableTraderWalkAway = true;

        @Config.Name("Trader Walk Away Min")
        @Config.Comment("Blocks from the home bed (or the trader's own spot if no home is near) at which a leaving trader is removed.")
        @Config.RangeInt(min = 4, max = 128)
        public static int traderWalkAwayMin = 30;

        @Config.Name("Trader Walk Away Max")
        @Config.Comment("The leaving trader's destination is picked between Walk Away Min and this many blocks from the origin.")
        @Config.RangeInt(min = 4, max = 160)
        public static int traderWalkAwayMax = 40;

        @Config.Name("Trader Walk Away Timeout Ticks")
        @Config.Comment("A leaving trader that has not gotten far enough (blocked path) is removed after this many ticks. 1200 = 60 seconds.")
        @Config.RangeInt(min = 20)
        public static int traderWalkAwayTimeoutTicks = 1200;

        @Config.Name("Trader Entity Ids")
        @Config.Comment("Registry ids that get the lifetime stamp.")
        public static String[] traderEntityIds = new String[] {"traders:wandering_trader", "traders:trader_llama"};
    }

    @Mod.EventBusSubscriber(modid = ArcanaQuestTweaks.MODID)
    public static class ConfigEventHandler {
        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (event.getModID().equals(ArcanaQuestTweaks.MODID)) {
                ConfigManager.sync(ArcanaQuestTweaks.MODID, Config.Type.INSTANCE);
                normalizePinned();
                HeightCache.invalidate();
                VillageWellCache.invalidateAll();
                DssSkillCosts.invalidate();
                StaminaFeathers.invalidateWeightCache();
                com.apocollis.aqtweaks.weather.WindResistanceGear.invalidateCache();
                com.apocollis.aqtweaks.stamina.StaminaModule.clearWeaponCaches();
                com.apocollis.aqtweaks.rarity.RarityModule.reload();
                com.apocollis.aqtweaks.spawning.SpawnTypeLists.reload();
                com.apocollis.aqtweaks.spawning.SpawnStructureLists.reload();
                com.apocollis.aqtweaks.spawning.SpawnParties.reload();
                com.apocollis.aqtweaks.spawning.SpawnGroupCounts.reload();
                com.apocollis.aqtweaks.spawning.SpawnGroupSizes.invalidate();
                com.apocollis.aqtweaks.spawning.PotentialSpawnTable.reload();
                com.apocollis.aqtweaks.spawning.ConditionShadow.reload();
                if (net.minecraftforge.fml.common.Loader.isModLoaded("reskillable")) {
                    com.apocollis.aqtweaks.reskillable.ReskillableModule.restampOnlinePlayers();
                }
                if (net.minecraftforge.fml.common.Loader.isModLoaded("somnia")) {
                    com.apocollis.aqtweaks.somnia.SomniaSleepHandler.applyConfigOverrides();
                }
            }
        }
    }
}
