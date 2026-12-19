package com.hbm.blocks.machine;

import api.hbm.block.IToolable;
import com.hbm.blocks.BlockDummyable;
import com.hbm.tileentity.IRepairable;
import com.hbm.tileentity.machine.oil.TileEntityOilDrillBase;
import com.hbm.util.CompatExternal;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

public abstract class BlockOilDrill extends BlockDummyable implements IToolable {
    protected BlockOilDrill() {
        super(Material.iron);
    }

    @Override
    public boolean canDropFromExplosion(Explosion explosion) {
        return false;
    }

    protected boolean breachOilSystem(World world, int x, int y, int z, Explosion explosion) {
        TileEntity tile = CompatExternal.getCoreFromPos(world, x, y, z);
        return tile instanceof TileEntityOilDrillBase && ((TileEntityOilDrillBase) tile).damageOilSystem(explosion);
    }

    protected void tryEmergencyShutoff(World world, int x, int y, int z, EntityPlayer player, int side) {
        if(player.getHeldItem() != null || !player.canPlayerEdit(x, y, z, side, null)) return;
        TileEntity tile = CompatExternal.getCoreFromPos(world, x, y, z);
        if(tile instanceof TileEntityOilDrillBase && ((TileEntityOilDrillBase) tile).isDamaged()) {
            ((TileEntityOilDrillBase) tile).stopOilFire();
            player.addChatMessage(new ChatComponentTranslation("chat.oilfire.shutoff"));
        }
    }

    @Override
    public boolean onScrew(World world, EntityPlayer player, int x, int y, int z, int side, float hitX, float hitY, float hitZ, ToolType tool) {
        return tool == ToolType.TORCH && IRepairable.tryRepairMultiblock(world, x, y, z, this, player);
    }
}
