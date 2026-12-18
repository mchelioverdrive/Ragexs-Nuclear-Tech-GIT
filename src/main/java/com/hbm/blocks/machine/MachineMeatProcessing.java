package com.hbm.blocks.machine;

import com.hbm.lib.RefStrings;
import com.hbm.tileentity.machine.TileEntityMeatProcessing;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

public final class MachineMeatProcessing extends BlockMachineBase {
    @SideOnly(Side.CLIENT)
    private IIcon front;

    public MachineMeatProcessing() {
        super(Material.iron, 0);
        rotatable = true;
    }

    @Override public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMeatProcessing();
    }

    @Override @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        super.registerBlockIcons(register);
        front = register.registerIcon(RefStrings.MODID + ":machine_meat_processing_front");
    }

    @Override @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return side == (metadata >= 2 && metadata <= 5 ? metadata : 3) ? front : blockIcon;
    }
}
