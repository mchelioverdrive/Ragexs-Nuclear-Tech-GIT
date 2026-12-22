package com.hbm.commands;

import com.hbm.entity.mob.clover.CloverEvents;
import com.hbm.entity.mob.clover.EntityClover;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class CommandClover extends CommandBase {
    @Override public String getCommandName() { return "rntclover"; }
    @Override public int getRequiredPermissionLevel() { return 2; }
    @Override public String getCommandUsage(ICommandSender sender) { return "/rntclover spawn [x y z] | emerge [x z] | remove <entityID>"; }
    @Override public void processCommand(ICommandSender sender,String[] args) {
        if(args.length==0) throw new WrongUsageException(getCommandUsage(sender));
        World world=sender.getEntityWorld(); ChunkCoordinates p=sender.getPlayerCoordinates();
        if(args[0].equals("remove") && args.length==2) {
            Entity entity=world.getEntityByID(parseInt(sender,args[1]));
            if(!(entity instanceof EntityClover)) throw new CommandException("No loaded Clover with that entity ID.");
            entity.setDead(); return;
        }
        if((args[0].equals("emerge") || args[0].equals("emergence")) && (args.length==1 || args.length==3)) {
            double x=args.length==3?parseDouble(sender,args[1]):p.posX+0.5D;
            double z=args.length==3?parseDouble(sender,args[2]):p.posZ+0.5D;
            if(!valid(x,z) || !CloverEvents.trigger(world,x,z)) throw new CommandException("Choose a loaded ocean location. Only one emergence can be active in this dimension.");
            sender.addChatMessage(new ChatComponentText("Underwater disturbances have begun.")); return;
        }
        if(!args[0].equals("spawn") || args.length!=1 && args.length!=4) throw new WrongUsageException(getCommandUsage(sender));
        double x=args.length==4?parseDouble(sender,args[1]):p.posX+0.5D;
        double y=args.length==4?parseDouble(sender,args[2]):p.posY;
        double z=args.length==4?parseDouble(sender,args[3]):p.posZ+0.5D;
        if(!valid(x,z) || !Double.isFinite(y) || y<1 || y>=256 || !world.getChunkProvider().chunkExists(MathHelper.floor_double(x)>>4,MathHelper.floor_double(z)>>4))
            throw new CommandException("Choose loaded coordinates inside the world.");
        EntityClover boss=new EntityClover(world); boss.setLocationAndAngles(x,y,z,0F,0F);
        if(!world.spawnEntityInWorld(boss)) throw new CommandException("Clover spawning was canceled.");
        sender.addChatMessage(new ChatComponentText("Summoned Clover, entity ID "+boss.getEntityId()));
    }
    private static boolean valid(double x,double z) { return Double.isFinite(x) && Double.isFinite(z) && Math.abs(x)<29999800D && Math.abs(z)<29999800D; }
    @Override public List addTabCompletionOptions(ICommandSender sender,String[] args) {
        return args.length==1?getListOfStringsMatchingLastWord(args,"spawn","emerge","remove"):null;
    }
}
