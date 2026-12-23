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
 * shield; {@code MixinEntityPlayerArmorWear} calls {@link #onArmorWear} when vanilla wears the armor for that hit.
 */
public final class PassiveShield {

    private static final boolean RESKILLABLE = Loader.isModLoaded("reskillable");
    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();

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
    }

    /** Called from the armor wear mixin: wears the shield and returns the scaled amount for the armor. */
    public static float onArmorWear(EntityPlayer player, float damage) {
        Pending p = PENDING.get();
        if (p == null || p.player != player) return damage;
        PENDING.remove();
        if (p.shield.isEmpty()) return damage;
        p.shield.damageItem(PassiveShieldMath.shieldWear(damage, ShieldConfig.armorDivisor), player);
        return damage * PassiveShieldMath.armorWearScale(ShieldConfig.armorDivisor);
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

    private static Set<String> extra;
    private static int extraHash;

    public static boolean isShield(EntityPlayer player, ItemStack stack) {
        if (stack.getItem().isShield(stack, player)) return true;
        String[] names = ShieldConfig.extraShieldItems;
        if (names == null || names.length == 0 || stack.getItem().getRegistryName() == null) return false;
        int h = java.util.Arrays.hashCode(names);
        if (extra == null || h != extraHash) {
            extra = new HashSet<>(java.util.Arrays.asList(names));
            extraHash = h;
        }
        return extra.contains(stack.getItem().getRegistryName().toString());
    }
}
