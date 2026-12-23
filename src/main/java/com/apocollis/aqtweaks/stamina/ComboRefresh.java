package com.apocollis.aqtweaks.stamina;

import net.minecraft.entity.player.EntityPlayer;

/** Implemented on DSS {@code Combo} by {@code MixinCombo}: lets Slip Strike restart the combo timer. */
public interface ComboRefresh {

    /** Restarts the combo timer to DSS's grace (plus the weapon period when that option is on). */
    void aqtweaks$refreshComboTimer(EntityPlayer player);
}
