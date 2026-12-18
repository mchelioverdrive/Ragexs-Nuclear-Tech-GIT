package com.hbm.world.underworld;

import com.mojang.authlib.GameProfile;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.UsernameCache;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class CommandUnderworld extends CommandBase {
    private static final String[] SUBCOMMANDS = {
            "objective", "enter", "leave", "release", "circle", "ring", "bolgia", "cocytus", "locate", "spawn", "executions", "progress", "greed", "debug"
    };

    @Override public String getCommandName() { return "underworld"; }
    @Override public int getRequiredPermissionLevel() { return 0; }
    @Override public String getCommandUsage(ICommandSender sender) { return "commands.underworld.usage"; }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if(args.length == 0) throw usage(sender);
        if(args[0].equalsIgnoreCase("objective")) {
            length(sender, args, 1);
            EntityPlayerMP player = getCommandSenderAsPlayer(sender);
            if(!UnderworldEvents.inside(player.worldObj)) throw new CommandException("commands.underworld.outside", player.getCommandSenderName());
            UnderworldProgress.showObjective(player);
            return;
        }
        if(!canAdminister(sender)) throw new CommandException("commands.generic.permission");
        switch(args[0].toLowerCase(Locale.ROOT)) {
            case "enter":
                length(sender, args, 1);
                teleport(sender, UnderworldRegion.LEGACY);
                break;
            case "leave":
                if(args.length > 2) throw usage(sender);
                release(sender, args.length == 2 ? getPlayer(sender, args[1]) : getCommandSenderAsPlayer(sender));
                break;
            case "release":
                length(sender, args, 2);
                release(sender, getPlayer(sender, args[1]));
                break;
            case "circle":
                length(sender, args, 2);
                teleport(sender, UnderworldRegion.circle(parseIntBounded(sender, args[1], 1, 9)));
                break;
            case "ring":
                length(sender, args, 2);
                teleport(sender, UnderworldRegion.ring(parseIntBounded(sender, args[1], 1, 3)));
                break;
            case "bolgia":
                length(sender, args, 2);
                teleport(sender, UnderworldRegion.bolgia(parseIntBounded(sender, args[1], 1, 10)));
                break;
            case "cocytus":
                length(sender, args, 2);
                teleport(sender, UnderworldRegion.cocytus(parseIntBounded(sender, args[1], 1, 4)));
                break;
            case "locate":
                length(sender, args, 2);
                ChunkCoordinates location = locate(args[1]);
                reply(sender, args[1] + " at " + location.posX + " " + location.posY + " " + location.posZ
                        + " in Underworld dimension " + requireWorld().provider.dimensionId + ".");
                break;
            case "spawn":
                if(args.length == 3 && args[1].equals("structure")) {
                    if(!UnderworldRegion.generateStructure(requireWorld(), args[2]))
                        throw new CommandException("commands.underworld.unknownStructure", args[2]);
                    reply(sender, "Generated the chunks for " + args[2] + ".");
                    break;
                }
                length(sender, args, 2);
                spawn(sender, args[1].toLowerCase(Locale.ROOT));
                break;
            case "executions":
                executions(sender, args);
                break;
            case "progress":
                progress(sender, args);
                break;
            case "greed":
                clearGreed(sender, args);
                break;
            case "debug":
                length(sender, args, 1);
                debug(sender);
                break;
            default:
                throw usage(sender);
        }
    }

    private void teleport(ICommandSender sender, UnderworldRegion region) {
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        requireLiving(player);
        if(!UnderworldProgress.adminEnter(player, requireWorld(), region))
            throw new CommandException("commands.underworld.transferFailed");
        reply(sender, "Arrived at " + region.name + ".");
    }

    private void release(ICommandSender sender, EntityPlayerMP player) {
        requireLiving(player);
        if(!UnderworldEvents.inside(player.worldObj)) throw new CommandException("commands.underworld.outside", player.getCommandSenderName());
        if(!UnderworldEvents.release(player, false)) throw new CommandException("commands.underworld.noOverworld");
        func_152373_a(sender, this, "commands.underworld.released", player.getCommandSenderName());
    }

    private void executions(ICommandSender sender, String[] args) {
        boolean edit = args.length == 4 && args[1].equals("set");
        if(!edit && args.length != 2) throw usage(sender);
        String who = args[edit ? 2 : 1];
        MinecraftServer server = MinecraftServer.getServer();
        EntityPlayerMP player = server.getConfigurationManager().func_152612_a(who);
        UUID id = player == null ? findProfile(server, who) : player.getUniqueID();
        if(edit) ExecutionLedger.set(id, player, parseIntWithMin(sender, args[3], 0));
        reply(sender, who + " has " + (player == null ? ExecutionLedger.count(id) : ExecutionLedger.count(player)) + " villager executions.");
    }

    private static UUID findProfile(MinecraftServer server, String who) {
        try { return UUID.fromString(who); }
        catch(IllegalArgumentException ignored) {
            if(server.isDedicatedServer() && !server.isServerInOnlineMode()) return offlineProfile(who);
            GameProfile profile = server.func_152358_ax().func_152655_a(who);
            if(profile == null || profile.getId() == null) throw new CommandException("commands.underworld.playerUnknown", who);
            return profile.getId();
        }
    }

    private static UUID offlineProfile(String who) {
        UUID exact = offlineId(who);
        if(who.equals(UsernameCache.getLastKnownUsername(exact))) return exact;
        UUID match = null;
        for(Map.Entry<UUID, String> entry : UsernameCache.getMap().entrySet()) {
            if(!entry.getValue().equalsIgnoreCase(who) || !entry.getKey().equals(offlineId(entry.getValue()))) continue;
            if(match != null) throw new CommandException("commands.underworld.playerAmbiguous", who);
            match = entry.getKey();
        }
        if(match == null) throw new CommandException("commands.underworld.playerUnknown", who);
        return match;
    }

    private static UUID offlineId(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    private void progress(ICommandSender sender, String[] args) {
        boolean reset = args.length == 3 && args[1].equals("reset");
        if(!reset && args.length != 2) throw usage(sender);
        EntityPlayerMP player = getPlayer(sender, args[reset ? 2 : 1]);
        if(reset) {
            requireLiving(player);
            UnderworldProgress.reset(player);
        }
        reply(sender, player.getCommandSenderName() + " — " + UnderworldProgress.describe(player) + ".");
    }

    private void clearGreed(ICommandSender sender, String[] args) {
        if(args.length != 3 || !args[1].equals("clear")) throw usage(sender);
        MinecraftServer server = MinecraftServer.getServer();
        EntityPlayerMP player = server.getConfigurationManager().func_152612_a(args[2]);
        UUID id = player == null ? findProfile(server, args[2]) : player.getUniqueID();
        int cleared = UnderworldGreed.clear(requireWorld(), id);
        func_152373_a(sender, this, "commands.underworld.greed.cleared", cleared, args[2]);
        if(cleared > 0 && player != null && UnderworldEvents.inside(player.worldObj))
            player.addChatMessage(new ChatComponentTranslation("underworld.greed.admin_cleared"));
    }

    private void spawn(ICommandSender sender, String name) {
        WorldServer world = requireWorld();
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        requireLiving(player);
        if(player.worldObj != world) throw new CommandException("commands.underworld.outside", player.getCommandSenderName());
        if(name.equals("charon") || name.equals("phlegyas")) {
            UnderworldFerry.Route route = name.equals("charon") ? UnderworldFerry.Route.ACHERON : UnderworldFerry.Route.STYX;
            world.getChunkFromBlockCoords(MathHelper.floor_double(route.west), UnderworldRegion.ROAD_Z);
            if(UnderworldEvents.ensureFerry(world, route) == null) throw new CommandException("commands.underworld.spawnFailed", name);
        } else {
            int x = MathHelper.floor_double(player.posX + 3), y = MathHelper.floor_double(player.boundingBox.minY);
            int z = MathHelper.floor_double(player.posZ);
            world.getChunkFromBlockCoords(x, z);
            if(name.equals("minotaur_guardian")) {
                if(UnderworldProgress.current(player) != UnderworldRegion.VIOLENCE_OUTER)
                    throw new CommandException("commands.underworld.guardianRegion");
                if(UnderworldEvents.spawnMinotaur(world, locate("minotaur")) == null)
                    throw new CommandException("commands.underworld.spawnFailed", name);
            } else {
                if(!UnderworldPopulation.names().contains(name)) throw new CommandException("commands.underworld.unknownEntity", name);
                if(UnderworldPopulation.spawn(world, name, x, y, z) == null)
                    throw new CommandException("commands.underworld.spawnFailed", name);
            }
        }
        reply(sender, "Summoned " + name + ".");
    }

    private void debug(ICommandSender sender) {
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        if(!UnderworldEvents.inside(player.worldObj)) throw new CommandException("commands.underworld.outside", player.getCommandSenderName());
        if(!UnderworldProgress.allowDiagnostics(player)) return;
        UnderworldRegion region = UnderworldProgress.current(player);
        String biome = player.worldObj.getBiomeGenForCoords(MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posZ)).biomeName;
        reply(sender, "Circle " + region.circle + ", " + region.name + ", biome " + biome + ".");
        reply(sender, "Hazards " + UnderworldHazards.describe(region) + ". Nearby guardians " + UnderworldPopulation.debugGuardians(player) + ".");
        reply(sender, UnderworldProgress.describe(player) + ".");
        reply(sender, UnderworldProgress.diagnostics(player));
        UnderworldProgress.showObjective(player);
    }

    private static ChunkCoordinates locate(String name) {
        ChunkCoordinates location = UnderworldRegion.locate(name);
        if(location == null) throw new CommandException("commands.underworld.unknownStructure", name);
        return location;
    }

    private static WorldServer requireWorld() {
        WorldServer world = UnderworldEvents.world();
        if(world == null) throw new CommandException("commands.underworld.disabled");
        return world;
    }

    private static void requireLiving(EntityPlayerMP player) {
        if(!player.isEntityAlive()) throw new CommandException("commands.underworld.dead", player.getCommandSenderName());
    }

    private void length(ICommandSender sender, String[] args, int expected) {
        if(args.length != expected) throw usage(sender);
    }

    private WrongUsageException usage(ICommandSender sender) { return new WrongUsageException(getCommandUsage(sender)); }
    private static void reply(ICommandSender sender, String message) { sender.addChatMessage(new ChatComponentText(message)); }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if(!canAdminister(sender))
            return args.length == 1 ? getListOfStringsMatchingLastWord(args, "objective") : null;
        if(args.length == 1) return getListOfStringsMatchingLastWord(args, SUBCOMMANDS);
        if(args.length == 2) {
            switch(args[0]) {
                case "greed": return getListOfStringsMatchingLastWord(args, "clear");
                case "locate": return matching(args, UnderworldRegion.structures());
                case "spawn":
                    List<String> entities = new ArrayList<>(UnderworldPopulation.names());
                    java.util.Collections.addAll(entities, "charon", "phlegyas", "minotaur_guardian", "structure");
                    return matching(args, entities);
                case "circle": return getListOfStringsMatchingLastWord(args, "1", "2", "3", "4", "5", "6", "7", "8", "9");
                case "ring": return getListOfStringsMatchingLastWord(args, "1", "2", "3");
                case "bolgia": return getListOfStringsMatchingLastWord(args, "1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
                case "cocytus": return getListOfStringsMatchingLastWord(args, "1", "2", "3", "4");
                case "leave": case "release":
                    return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
                case "progress": case "executions":
                    List<String> players = new ArrayList<>();
                    java.util.Collections.addAll(players, MinecraftServer.getServer().getAllUsernames());
                    players.add(args[0].equals("progress") ? "reset" : "set");
                    return matching(args, players);
                default: return null;
            }
        }
        if(args.length == 3) {
            if(args[0].equals("spawn") && args[1].equals("structure")) return matching(args, UnderworldRegion.buildableStructures());
            if(args[0].equals("executions") && args[1].equals("set") || args[0].equals("progress") && args[1].equals("reset")
                    || args[0].equals("greed") && args[1].equals("clear"))
                return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
        }
        return null;
    }

    private boolean canAdminister(ICommandSender sender) {
        return !UnderworldRestrictions.confined(sender) && sender.canCommandSenderUseCommand(2, getCommandName());
    }

    private static List matching(String[] args, Collection<String> names) {
        return getListOfStringsMatchingLastWord(args, names.toArray(new String[0]));
    }
}
