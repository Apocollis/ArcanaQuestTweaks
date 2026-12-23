package com.apocollis.aqtweaks.dualwield;

import com.oblivioussp.spartanweaponry.item.IBlockingWeapon;
import net.minecraft.item.Item;
import net.minecraftforge.fml.common.Loader;

/** Spartan Weaponry blocking weapons (parrying daggers). Only touches Spartan types when the mod is loaded. */
public final class SpartanBlocking {
    private static final boolean LOADED = Loader.isModLoaded("spartanweaponry");

    private SpartanBlocking() {}

    /** True for an item that parries (implements {@code IBlockingWeapon}) and parries melee. */
    public static boolean parries(Item item) {
        return LOADED && Check.parries(item);
    }

    private static final class Check {
        static boolean parries(Item item) {
            return item instanceof IBlockingWeapon && ((IBlockingWeapon) item).canBlockMelee();
        }
    }
}
