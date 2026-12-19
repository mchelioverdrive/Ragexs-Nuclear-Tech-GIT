package com.hbm.blocks.network;

import com.hbm.tileentity.network.TileEntityRupturedOilDuct;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

public class RupturedOilDuct extends BlockContainer {
    public RupturedOilDuct() {
        super(Material.iron);
        setBlockBounds(0.25F, 0, 0.25F, 0.75F, 0.75F, 0.75F);
    }

    @Override
    public boolean isOpaqueCube() { return false; }

    @Override
    public boolean renderAsNormalBlock() { return false; }

    @Override
    public int quantityDropped(java.util.Random random) { return 0; }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityRupturedOilDuct();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if(!player.isSneaking() || player.getHeldItem() != null) return false;
        if(world.isRemote) return true;
        if(!player.canPlayerEdit(x, y, z, side, null)) return false;
        TileEntity tile = world.getTileEntity(x, y, z);
        if(!(tile instanceof TileEntityRupturedOilDuct)) return false;
        ((TileEntityRupturedOilDuct) tile).cap();
        player.addChatMessage(new ChatComponentTranslation("chat.oilfire.shutoff"));
        return true;
    }
}
