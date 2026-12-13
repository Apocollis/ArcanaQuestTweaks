package com.apocollis.aqtweaks.harvest;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.Loader;

/**
 * {@code /aqharvest dump}: writes {@code config/arcanaquesttweaks/harvest_audit.md} (and a {@code .tsv} twin) listing the
 * loaded tool and armor materials, tool harvest levels and the harvest requirement of mineable blocks. Read-only.
 */
public final class CommandAqHarvest extends CommandBase {

    @Override
    public String getName() {
        return "aqharvest";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/aqharvest dump";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "dump") : Collections.emptyList();
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1 || !"dump".equalsIgnoreCase(args[0])) {
            throw new WrongUsageException(getUsage(sender));
        }
        File dir = new File(Loader.instance().getConfigDir(), "arcanaquesttweaks");
        try {
            HarvestAudit.Result result = HarvestAudit.write(server.getWorld(0), dir);
            sender.sendMessage(new TextComponentString("Harvest audit written: " + result.summary + ". " + result.markdown.getPath()));
        } catch (IOException e) {
            throw new CommandException("Could not write the harvest audit: " + e.getMessage());
        }
    }
}
