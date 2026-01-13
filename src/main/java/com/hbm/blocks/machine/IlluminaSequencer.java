package com.hbm.blocks.machine;

import com.hbm.tileentity.machine.TileEntityIlluminaSequencer;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

public class IlluminaSequencer extends PinkCloudBroadcaster {

    public IlluminaSequencer(Material material) {
        super(material);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityIlluminaSequencer();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return Blocks.iron_block.getIcon(side, 0);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if(world.isRemote) {
            return true;
        } else if(!player.isSneaking()) {
            TileEntity te = world.getTileEntity(x, y, z);
            if(te instanceof TileEntityIlluminaSequencer) {
                player.openGui(com.hbm.main.MainRegistry.instance, 0, world, x, y, z);
            }
            return true;
        }
        return false;
    }
}

