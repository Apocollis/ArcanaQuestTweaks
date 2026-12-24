package com.apocollis.aqtweaks.shield;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.ShieldConfig;
import com.apocollis.aqtweaks.reskillable.ItemLockHelper;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Passive shield (plan 20261222-1730): a shield carried idle in either hand cuts melee and projectile damage, and the
 * shield shares the armor wear as a fifth piece. {@code onHurt} reduces the hit (before armor) and remembers the
 * shield. For a player, {@code damageEntity} runs Forge's {@code ArmorProperties.applyArmor}, which also wears the armor
 * (never {@code EntityPlayer.damageArmor}), so {@code MixinEntityPlayerArmorPath} calls {@link #beginArmorWear} before it
 * and {@link #endArmorWear} after, and {@code MixinArmorPropertiesWear} reads {@link #armorWearDivisor}.
 */
public final class PassiveShield {

    private static final boolean RESKILLABLE = Loader.isModLoaded("reskillable");
    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();
    /** Set while Forge wears the armor for a hit the passive shield took; null otherwise. */
    private static final ThreadLocal<Double> WEAR_DIVISOR = new ThreadLocal<>();

    private static final class Pending {
        final EntityPlayer player;
        final ItemStack shield;

        Pending(EntityPlayer player, ItemStack shield) {
            this.player = player;
            this.shield = shield;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onHurt(LivingHurtEvent event) {
        PENDING.remove();
        if (!ShieldConfig.enablePassiveShield) return;
        if (!(event.getEntityLiving() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote || player instanceof FakePlayer || player.capabilities.isCreativeMode) return;
        DamageSource source = event.getSource();
        if (source == null || source.isUnblockable() || source.isDamageAbsolute()) return;
        if (!ShieldConfig.allDamage && !isMeleeOrProjectile(source)) return;
        if (player.isActiveItemStackBlocking()) return;
        ItemStack shield = findShield(player);
        if (shield.isEmpty()) return;
        event.setAmount(PassiveShieldMath.reduce(event.getAmount(), ShieldConfig.reduction));
        PENDING.set(new Pending(player, shield));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDamage(LivingDamageEvent event) {
        PENDING.remove();
        WEAR_DIVISOR.remove();
    }

    /**
     * Called just before Forge applies and wears the armor for a hit on a player: wears the shield (the same share an
     * armor piece will lose) and makes the armor wear divide by the configured divisor instead of 4.
     */
    public static void beginArmorWear(EntityPlayer player, float damage) {
        Pending p = PENDING.get();
        if (p == null || p.player != player) return;
        PENDING.remove();
        if (p.shield.isEmpty()) return;
        p.shield.damageItem(PassiveShieldMath.shieldWear(damage, ShieldConfig.armorDivisor), player);
        WEAR_DIVISOR.set(PassiveShieldMath.wearDivisor(ShieldConfig.armorDivisor));
    }

    /** Called right after Forge's armor step. */
    public static void endArmorWear() {
        WEAR_DIVISOR.remove();
    }

    /** The divisor of the armor wear for the current hit: {@code vanilla} (4) unless the passive shield took the hit. */
    public static double armorWearDivisor(double vanilla) {
        Double d = WEAR_DIVISOR.get();
        return d == null ? vanilla : d;
    }

    /** A hit by an entity (melee, thrown or shot), not fire, explosion or magic. */
    static boolean isMeleeOrProjectile(DamageSource source) {
        return source.getImmediateSource() != null && !source.isFireDamage() && !source.isExplosion()
                && !source.isMagicDamage();
    }

    static ItemStack findShield(EntityPlayer player) {
        ItemStack main = player.getHeldItemMainhand();
        if (usable(player, main)) return main;
        ItemStack off = player.getHeldItemOffhand();
        if (usable(player, off)) return off;
        return ItemStack.EMPTY;
    }

    private static boolean usable(EntityPlayer player, ItemStack stack) {
        if (stack.isEmpty() || !isShield(player, stack)) return false;
        return !(ShieldConfig.needsLockMet && RESKILLABLE) || ItemLockHelper.canUse(player, stack);
    }

    /** The configured extra shield names with the array they were built from; swapped whole, so readers never see a mix. */
    private static final class ExtraNames {
        final String[] source;
        final Set<String> names;

        ExtraNames(String[] source) {
            this.source = source;
            this.names = new HashSet<>(java.util.Arrays.asList(source));
        }
    }

    private static volatile ExtraNames extra;

    public static boolean isShield(EntityPlayer player, ItemStack stack) {
        if (stack.getItem().isShield(stack, player)) return true;
        String[] names = ShieldConfig.extraShieldItems;
        if (names == null || names.length == 0 || stack.getItem().getRegistryName() == null) return false;
        ExtraNames cached = extra;
        if (cached == null || !java.util.Arrays.equals(cached.source, names)) {
            cached = new ExtraNames(names.clone());
            extra = cached;
        }
        return cached.names.contains(stack.getItem().getRegistryName().toString());
    }
}
