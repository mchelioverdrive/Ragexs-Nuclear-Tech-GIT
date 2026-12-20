package com.hbm.world.labyrinth;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

public final class LabyrinthMarker extends Block {
    public static final int ENTRY = 0;
    static final int THRESHOLD = 1, SEAL = 2, REFUGE = 3;

    LabyrinthMarker() {
        super(Material.rock);
        setBlockName("labyrinth_marker");
        setBlockUnbreakable();
        setResistance(6000000F);
        setStepSound(soundTypeStone);
    }

    @Override public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
            int side, float hitX, float hitY, float hitZ) {
        if(!WorldProviderLabyrinth.inside(world)) return false;
        if(player instanceof EntityPlayerMP && !(player instanceof FakePlayer))
            LabyrinthJourney.activate((EntityPlayerMP) player, world.getBlockMetadata(x, y, z));
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override public void registerBlockIcons(IIconRegister registry) { }

    @SideOnly(Side.CLIENT)
    @Override public IIcon getIcon(int side, int meta) {
        switch(meta) {
            case THRESHOLD: return Blocks.lapis_block.getIcon(side, 0);
            case SEAL: return Blocks.gold_block.getIcon(side, 0);
            case REFUGE: return Blocks.hay_block.getIcon(side, 0);
            default: return Blocks.stonebrick.getIcon(side, 3);
        }
    }
}
