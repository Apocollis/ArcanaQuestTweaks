package com.apocollis.aqtweaks.dualwield;

import dynamicswordskills.entity.DSSPlayerInfo;
import dynamicswordskills.skills.ILockOnTarget;
import dynamicswordskills.util.TargetUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

/** Dynamic Sword Skills lock-on target for the offhand attack. Only loaded when DSS is present. */
final class DualWieldDssClient {
    private DualWieldDssClient() {}

    /** The locked-on target when it is within reach, else null (the crosshair entity is used then). */
    static Entity lockedTarget(EntityPlayer player) {
        DSSPlayerInfo info = DSSPlayerInfo.get(player);
        if (info == null) return null;
        ILockOnTarget skill = info.getTargetingSkill();
        if (skill == null || !skill.isLockedOn()) return null;
        Entity target = skill.getCurrentTarget();
        return target != null && TargetUtils.canReachTarget(player, target) ? target : null;
    }
}
