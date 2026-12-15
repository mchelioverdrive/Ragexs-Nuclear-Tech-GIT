package com.hbm.world.underworld;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.util.List;

public final class CommandUnderworld extends CommandBase {
    @Override public String getCommandName() { return "underworld"; }
    @Override public int getRequiredPermissionLevel() { return 2; }
    @Override public String getCommandUsage(ICommandSender sender) { return "commands.underworld.usage"; }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if(args.length != 2 || !args[0].equals("release")) throw new WrongUsageException(getCommandUsage(sender));
        EntityPlayerMP player = getPlayer(sender, args[1]);
        if(!UnderworldEvents.inside(player.worldObj)) throw new CommandException("commands.underworld.outside", args[1]);
        if(!player.isEntityAlive()) throw new CommandException("commands.underworld.dead", args[1]);
        UnderworldEvents.release(player);
        func_152373_a(sender, this, "commands.underworld.released", player.getCommandSenderName());
    }

    @Override public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if(args.length == 1) return getListOfStringsMatchingLastWord(args, "release");
        if(args.length == 2 && args[0].equals("release"))
            return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
        return null;
    }
}
