package com.hbm.entity.mob.clover;

import com.hbm.config.CloverConfig;
import com.hbm.entity.mob.clover.CloverPose.Region;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

/** Bounded contact sampling. Regions are visited in rotation even when several bosses share a budget. */
final class CloverTerrain {
    private static final Region[] REGIONS=Region.values();
    private final EntityClover boss;
    private int cursor;

    CloverTerrain(EntityClover boss) { this.boss=boss; }

    void tick(CloverPose pose) {
        World world=boss.worldObj;
        if(!CloverConfig.terrain || !world.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        CloverEvents.Ledger ledger=CloverEvents.Ledger.get(world);
        int limit=CloverConfig.blocksPerTick;
        for(int i=0;i<limit && ledger.spend(world.getTotalWorldTime());i++) {
            Region r=REGIONS[cursor++%REGIONS.length];
            if(cursor==Integer.MAX_VALUE) cursor=0;
            double radius=r.radius*boss.getCreatureScale();
            double t=world.rand.nextDouble(), dx,dy,dz;
            // A uniform point within a sphere around the region's centerline.
            do {
                dx=world.rand.nextDouble()*2-1; dy=world.rand.nextDouble()*2-1; dz=world.rand.nextDouble()*2-1;
            } while(dx*dx+dy*dy+dz*dz>1D);
            double ax=pose.worldX(boss,r.start),ay=pose.worldY(boss,r.start),az=pose.worldZ(boss,r.start);
            int x=MathHelper.floor_double(ax+(pose.worldX(boss,r.end)-ax)*t+dx*radius);
            int y=MathHelper.floor_double(ay+(pose.worldY(boss,r.end)-ay)*t+dy*radius);
            int z=MathHelper.floor_double(az+(pose.worldZ(boss,r.end)-az)*t+dz*radius);
            if(y<Math.max(1,MathHelper.floor_double(boss.posY)-1) || y>254 || !CloverEvents.loaded(world,x,z)) continue;
            Block block=world.getBlock(x,y,z); int metadata=world.getBlockMetadata(x,y,z);
            if(block==Blocks.air || block==Blocks.bedrock || block==Blocks.command_block || block==Blocks.portal
                || block==Blocks.end_portal || block==Blocks.end_portal_frame || block.getMaterial().isLiquid()
                || block.hasTileEntity(metadata) || world.getTileEntity(x,y,z)!=null
                || CloverConfig.protectedBlocks.contains(Block.blockRegistry.getNameForObject(block))
                || block.getBlockHardness(world,x,y,z)<0F || block.getBlockHardness(world,x,y,z)>20F
                || block.getExplosionResistance(boss)>60F || !block.canEntityDestroy(world,x,y,z,boss)) continue;
            EntityPlayerMP actor=FakePlayerFactory.getMinecraft((WorldServer)world);
            if(MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x,y,z,world,block,metadata,actor))) continue;
            if(world.getBlock(x,y,z)==block && world.getBlockMetadata(x,y,z)==metadata && world.getTileEntity(x,y,z)==null)
                world.func_147480_a(x,y,z,false);
        }
    }
}
