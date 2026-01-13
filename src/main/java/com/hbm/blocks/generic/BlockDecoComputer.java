package com.hbm.blocks.generic;

import com.hbm.tileentity.machine.TileEntityDecoComputer;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockDecoComputer extends BlockContainer {

    private float mnX = 0.125F;
    private float mnY = 0.0F;
    private float mnZ = 0.0F;
    private float mxX = 0.875F;
    private float mxY = 0.875F;
    private float mxZ = 0.625F;

    public static int renderID = RenderingRegistry.getNextAvailableRenderId();

    public BlockDecoComputer(Material material) {
        super(material);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        System.out.println("[DEBUG] createNewTileEntity called for deco_computer");
        return new TileEntityDecoComputer();
    }

    @Override
    public int getRenderType() {
        return renderID;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase player, ItemStack stack) {
        int i = MathHelper.floor_double(player.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        int meta;

        if((i & 1) != 1)
            meta = i >> 1;
        else {
            if(i == 3)
                meta = 2;
            else
                meta = 3;
        }

        world.setBlockMetadataWithNotify(x, y, z, meta << 2, 2);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);

        if(!world.isRemote) {
            System.out.println("[DEBUG] IBM PC added at " + x + "," + y + "," + z);
            TileEntity te = world.getTileEntity(x, y, z);
            System.out.println("[DEBUG] TileEntity: " + (te != null ? te.getClass().getSimpleName() : "NULL"));
            if(te instanceof TileEntityDecoComputer) {
                System.out.println("[DEBUG] Scanning for server racks...");
                ((TileEntityDecoComputer) te).scanAndRegisterServerRacks();
            } else {
                System.out.println("[DEBUG] ERROR: TileEntity is not TileEntityDecoComputer!");
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        System.out.println("[DEBUG] onBlockActivated called! Remote: " + world.isRemote);
        if(world.isRemote) return true;

        TileEntity te = world.getTileEntity(x, y, z);
        System.out.println("[DEBUG] TileEntity on click: " + (te != null ? te.getClass().getSimpleName() : "NULL"));

        if(te instanceof TileEntityDecoComputer) {
            TileEntityDecoComputer computer = (TileEntityDecoComputer) te;

            // If sneaking, show compute power
            if(player.isSneaking()) {
                System.out.println("[DEBUG] Displaying compute power...");
                computer.updateComputePower();
                computer.displayComputePower(player);
                return true;
            }

            // If not sneaking, open GUI
            player.openGui(com.hbm.main.MainRegistry.instance, 0, world, x, y, z);
            return true;
        }

        System.out.println("[DEBUG] ERROR: TileEntity is not TileEntityDecoComputer on click!");
        return false;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z) >> 2;
        switch(meta) {
            case 0: // North
                this.setBlockBounds(1 - mxX, mnY, 1 - mxZ, 1 - mnX, mxY, 1 - mnZ);
                break;
            case 1: // South
                this.setBlockBounds(mnX, mnY, mnZ, mxX, mxY, mxZ);
                break;
            case 2: // West
                this.setBlockBounds(1 - mxZ, mnY, mnX, 1 - mnZ, mxY, mxX);
                break;
            case 3: // East
                this.setBlockBounds(mnZ, mnY, 1 - mxX, mxZ, mxY, 1 - mnX);
                break;
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        this.setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB.getBoundingBox(x + this.minX, y + this.minY, z + this.minZ, x + this.maxX, y + this.maxY, z + this.maxZ);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if(te instanceof TileEntityDecoComputer) {
            ((TileEntityDecoComputer) te).invalidate();
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}

