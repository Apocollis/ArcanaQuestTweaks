package com.apocollis.aqtweaks.ftb;

import com.feed_the_beast.ftblib.lib.config.ConfigGroup;
import com.feed_the_beast.ftblib.lib.config.ConfigString;
import com.feed_the_beast.ftblib.lib.config.ConfigValueInstance;
import com.feed_the_beast.ftblib.lib.config.IConfigCallback;
import com.feed_the_beast.ftblib.lib.data.Action;
import com.feed_the_beast.ftblib.lib.data.FTBLibAPI;
import com.feed_the_beast.ftblib.lib.data.ForgePlayer;
import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import com.feed_the_beast.ftblib.lib.data.TeamAction;
import com.feed_the_beast.ftblib.lib.data.Universe;
import com.feed_the_beast.ftblib.lib.EnumTeamStatus;
import com.feed_the_beast.ftblib.lib.gui.GuiIcons;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

/**
 * The team action "Relations": FTBLib's own config screen with one row per other team (None, Ally, Enemy; read-only
 * for players below the team's change level) and, under it, how other teams relate to the viewer.
 */
public final class RelationsAction extends TeamAction {

    public RelationsAction() {
        super("aqtweaks", "relations", GuiIcons.SHIELD, 25);
    }

    @Override
    public Action.Type getType(ForgePlayer player, NBTTagCompound data) {
        return Action.Type.fromBoolean(RelationHooks.relationsOn() && player.hasTeam() && player.team.isMember(player));
    }

    @Override
    public void onAction(ForgePlayer player, NBTTagCompound data) {
        EntityPlayerMP online = player.getNullablePlayer();
        ForgeTeam team = player.team;
        AqTeamData mine = AqTeamData.of(team);
        if (online == null || mine == null || !RelationHooks.relationsOn() || !team.isMember(player)) {
            return;
        }
        boolean mayChange = RelationHooks.mayChange(team, player);
        Universe universe = team.universe;
        ConfigGroup root = ConfigGroup.newGroup("aqtweaks_relations");
        root.setDisplayName(new TextComponentTranslation("aqtweaks.teams.relations.title"));
        ConfigGroup outgoing = root.getGroup("outgoing");
        outgoing.setDisplayName(new TextComponentTranslation("aqtweaks.teams.relations.outgoing"));
        ConfigGroup incoming = root.getGroup("incoming");
        incoming.setDisplayName(new TextComponentTranslation("aqtweaks.teams.relations.incoming"));

        for (ForgeTeam other : universe.getTeams()) {
            if (other == team || !other.isValid() || !other.type.isPlayer) {
                continue;
            }
            short uid = other.getUID();
            RelationRules.State state = RelationHooks.state(team, other);
            ConfigValueInstance row = outgoing.addEnum("t" + uid, () -> mine.relation(uid),
                    level -> {
                        if (RelationHooks.mayChange(team, player)) {
                            RelationHooks.setRelation(team, other, level);
                        }
                    }, TeamLevels.RELATION);
            row.setDisplayName(titled(other, new TextComponentTranslation("aqtweaks.teams.state." + state.name().toLowerCase())));
            row.setInfo(new TextComponentTranslation("aqtweaks.teams.relations.tip"));
            row.setCanEdit(mayChange);

            // How the other team sees this one: its team relation, and its hand-made entry for the viewer himself.
            AqTeamData theirs = AqTeamData.of(other);
            RelationRules.Level theirLevel = theirs == null ? RelationRules.Level.NONE : theirs.relation(team.getUID());
            if (theirLevel != RelationRules.Level.NONE) {
                String text = theirLevel == RelationRules.Level.ENEMY ? "enemy_by_them"
                        : state == RelationRules.State.ALLIED ? "allied" : "ally_received";
                addInfoRow(incoming, "t" + uid, other, text);
            }
            EnumTeamStatus entry = other.players.get(player);
            if (entry == EnumTeamStatus.ALLY || entry == EnumTeamStatus.ENEMY) {
                addInfoRow(incoming, "p" + uid, other, entry == EnumTeamStatus.ALLY ? "player_ally" : "player_enemy");
            }
        }
        FTBLibAPI.editServerConfig(online, root, IConfigCallback.DEFAULT);
    }

    private static void addInfoRow(ConfigGroup group, String key, ForgeTeam other, String stateKey) {
        ConfigValueInstance row = group.add(key, new ConfigString(""), new ConfigString(""));
        row.setDisplayName(titled(other, new TextComponentTranslation("aqtweaks.teams.incoming." + stateKey)));
        row.setCanEdit(false);
    }

    private static ITextComponent titled(ForgeTeam team, ITextComponent state) {
        ITextComponent out = new TextComponentString("");
        out.appendSibling(team.getTitle().createCopy());
        ITextComponent tail = new TextComponentString("  ");
        tail.appendSibling(state);
        tail.getStyle().setColor(TextFormatting.GRAY);
        out.appendSibling(tail);
        return out;
    }
}
