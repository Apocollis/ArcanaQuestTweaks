package com.apocollis.aqtweaks.ftb;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.feed_the_beast.ftblib.events.FTBLibPreInitRegistryEvent;
import com.feed_the_beast.ftblib.events.player.ForgePlayerConfigEvent;
import com.feed_the_beast.ftblib.events.team.ForgeTeamConfigEvent;
import com.feed_the_beast.ftblib.events.team.ForgeTeamDataEvent;
import com.feed_the_beast.ftblib.events.team.ForgeTeamDeletedEvent;
import com.feed_the_beast.ftblib.lib.config.ConfigGroup;
import com.feed_the_beast.ftblib.lib.data.ForgePlayer;
import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import java.util.UUID;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * FTB teams: friendly fire protection, relations between teams and the notices about them (docs/teams.md). Registered
 * only when FTB Library is loaded, before its own pre-init so the team action can still be added.
 */
public final class TeamsModule {

    private TeamsModule() {
    }

    public static void preInit() {
        MinecraftForge.EVENT_BUS.register(new TeamsModule());
        MinecraftForge.EVENT_BUS.register(new FriendlyFireHandler());
        MinecraftForge.EVENT_BUS.register(new NoticeService());
    }

    @SubscribeEvent
    public void onRegistry(FTBLibPreInitRegistryEvent event) {
        event.getRegistry().registerTeamAction(new RelationsAction());
    }

    @SubscribeEvent
    public void onTeamData(ForgeTeamDataEvent event) {
        event.register(new AqTeamData(event.getTeam()));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onTeamConfig(ForgeTeamConfigEvent event) {
        ForgeTeam team = event.getTeam();
        AqTeamData data = AqTeamData.of(team);
        if (data == null) {
            return;
        }
        ConfigGroup group = event.getConfig().getGroup(Loader.isModLoaded("ftbutilities") ? "ftbutilities" : "aqtweaks");
        if (ArcanaQuestTweaksConfig.TeamsConfig.friendlyFireProtection) {
            group.addEnum("damage_players", () -> data.damage, v -> {
                data.damage = v;
                team.markDirty();
            }, TeamLevels.DAMAGE)
                    .setDisplayName(new TextComponentTranslation("aqtweaks.teams.setting.damage_players"))
                    .setInfo(new TextComponentTranslation("aqtweaks.teams.setting.damage_players.tip"));
        }
        if (ArcanaQuestTweaksConfig.TeamsConfig.teamRelations) {
            group.addEnum("change_relations", () -> data.change, v -> {
                data.change = v;
                team.markDirty();
            }, TeamLevels.CHANGE)
                    .setDisplayName(new TextComponentTranslation("aqtweaks.teams.setting.change_relations"))
                    .setInfo(new TextComponentTranslation("aqtweaks.teams.setting.change_relations.tip"));
        }
    }

    @SubscribeEvent
    public void onTeamDeleted(ForgeTeamDeletedEvent event) {
        short uid = event.getTeam().getUID();
        for (ForgeTeam other : event.getTeam().universe.getTeams()) {
            AqTeamData data = AqTeamData.of(other);
            if (data != null) {
                data.purge(uid);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerConfig(ForgePlayerConfigEvent event) {
        ForgePlayer player = event.getPlayer();
        NoticeStore store = NoticeStore.get();
        if (store == null) {
            return;
        }
        UUID id = player.getId();
        ConfigGroup group = event.getConfig().getGroup("aqtweaks");
        group.setDisplayName(new TextComponentString("Arcana Quest Tweaks"));
        if (ArcanaQuestTweaksConfig.TeamsConfig.relationNotices) {
            group.addBool("team_relation_notices", () -> store.showNotices(id), v -> store.setShowNotices(id, v), true)
                    .setDisplayName(new TextComponentTranslation("aqtweaks.teams.player.notices"));
        }
        if (ArcanaQuestTweaksConfig.TeamsConfig.friendlyFireProtection) {
            group.addBool("friendly_fire_messages", () -> store.showFriendlyFire(id),
                    v -> store.setShowFriendlyFire(id, v), true)
                    .setDisplayName(new TextComponentTranslation("aqtweaks.teams.player.friendly_fire"));
        }
    }
}
