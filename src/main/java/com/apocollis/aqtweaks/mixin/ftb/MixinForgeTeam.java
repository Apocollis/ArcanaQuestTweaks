package com.apocollis.aqtweaks.mixin.ftb;

import com.apocollis.aqtweaks.ftb.RelationHooks;
import com.feed_the_beast.ftblib.lib.EnumTeamStatus;
import com.feed_the_beast.ftblib.lib.data.ForgePlayer;
import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FTBLib 5.4.7.2. Every status check (isAlly, isEnemy, hasStatus, getHighestStatus, FTBU claims) goes through the private
 * {@code getSetStatus}; one hook on its return makes a team relation count everywhere. {@code setStatus} is hooked to
 * tell the marked player.
 */
@Mixin(value = ForgeTeam.class, remap = false)
public abstract class MixinForgeTeam {

    @Shadow
    @org.spongepowered.asm.mixin.Final
    public Map<ForgePlayer, EnumTeamStatus> players;

    @Unique
    private EnumTeamStatus aqtweaks$before;

    @Inject(method = "getSetStatus", at = @At("RETURN"), cancellable = true)
    private void aqtweaks$relations(ForgePlayer player, CallbackInfoReturnable<EnumTeamStatus> cir) {
        cir.setReturnValue(RelationHooks.adjust((ForgeTeam) (Object) this, player, cir.getReturnValue()));
    }

    @Inject(method = "setStatus", at = @At("HEAD"))
    private void aqtweaks$statusBefore(ForgePlayer player, EnumTeamStatus status, CallbackInfoReturnable<Boolean> cir) {
        EnumTeamStatus current = player == null ? null : players.get(player);
        aqtweaks$before = current == null ? EnumTeamStatus.NONE : current;
    }

    @Inject(method = "setStatus", at = @At("RETURN"))
    private void aqtweaks$statusAfter(ForgePlayer player, EnumTeamStatus status, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue()) && player != null && aqtweaks$before != null) {
            EnumTeamStatus now = players.get(player);
            RelationHooks.playerEntryChanged((ForgeTeam) (Object) this, player, aqtweaks$before,
                    now == null ? EnumTeamStatus.NONE : now);
        }
        aqtweaks$before = null;
    }
}
