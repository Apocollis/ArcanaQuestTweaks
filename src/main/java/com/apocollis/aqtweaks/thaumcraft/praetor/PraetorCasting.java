package com.apocollis.aqtweaks.thaumcraft.praetor;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.BattlemageConfig;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.PraetorConfig;
import com.apocollis.aqtweaks.thaumcraft.battlemage.AiTuning;
import com.apocollis.aqtweaks.thaumcraft.battlemage.BattlemageAim;
import com.apocollis.aqtweaks.thaumcraft.battlemage.BattlemageFocus;
import com.apocollis.aqtweaks.thaumcraft.battlemage.FocusCooldowns;
import com.apocollis.aqtweaks.thaumcraft.battlemage.FocusLibrary;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumHand;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;

/** Casts a Battlemage library focus for the Praetor: the same aimed package copy, no vis. */
final class PraetorCasting {

    private PraetorCasting() {}

    /** True when the focus exists in the library and can be cast (not an AI-performed one). */
    static boolean usable(String id) {
        BattlemageFocus f = FocusLibrary.resolved(id);
        return f != null && f.template != null;
    }

    /** Casts and returns the cooldown in ticks before the same focus may be cast again, or -1 when it could not be cast. */
    static int cast(EntityLiving caster, String id, EntityLivingBase target, AiTuning ai, double power) {
        BattlemageFocus f = FocusLibrary.resolved(id);
        if (f == null || f.template == null) {
            return -1;
        }
        FocusPackage pkg = f.template.copy(caster);
        double scaled = power * BattlemageConfig.focusDamageScale;
        if (scaled != 1.0D) {
            pkg.multiplyPower((float) scaled);
        }
        BattlemageAim.aim(caster, pkg, target, f.def, ai);
        FocusEngine.castFocusPackage(caster, pkg, true);
        caster.swingArm(EnumHand.MAIN_HAND);
        return FocusCooldowns.effective(f.def.cooldownTicks, f.def.complexity, BattlemageConfig.focusCooldownScale, 1.0D);
    }

    static double power() {
        return PraetorConfig.castPower;
    }
}
