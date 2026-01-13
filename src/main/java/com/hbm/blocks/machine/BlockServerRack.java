package com.hbm.blocks.machine;

import com.hbm.blocks.ILookOverlay;
import com.hbm.items.ModItems;
import com.hbm.tileentity.machine.TileEntityServerRack;
import com.hbm.util.i18n.I18nUtil;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent.Pre;

import java.util.ArrayList;
import java.util.List;

public class BlockServerRack extends BlockContainer implements ILookOverlay {


    public BlockServerRack(Material material) {
        super(material);
    }

    @Override
    public int getRenderType() {
        return -1; // TESR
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
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return Blocks.iron_block.getIcon(side, 0);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityServerRack();
    }


    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase player, ItemStack itemStack) {
        int facing = MathHelper.floor_double(player.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        if(facing == 0) world.setBlockMetadataWithNotify(x, y, z, 2, 2); // North
        if(facing == 1) world.setBlockMetadataWithNotify(x, y, z, 5, 2); // East
        if(facing == 2) world.setBlockMetadataWithNotify(x, y, z, 3, 2); // South
        if(facing == 3) world.setBlockMetadataWithNotify(x, y, z, 4, 2); // West
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);

        if(!world.isRemote) {
            // Check if any neighboring server rack has an access unit
            TileEntity te = world.getTileEntity(x, y, z);
            if(!(te instanceof TileEntityServerRack)) return;

            TileEntityServerRack newRack = (TileEntityServerRack) te;
            int[][] offsets = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};

            for(int[] off : offsets) {
                int nx = x + off[0];
                int ny = y + off[1];
                int nz = z + off[2];

                if(world.getBlock(nx, ny, nz) == this) {
                    TileEntity neighborTe = world.getTileEntity(nx, ny, nz);
                    if(neighborTe instanceof TileEntityServerRack) {
                        TileEntityServerRack neighborRack = (TileEntityServerRack) neighborTe;
                        if(neighborRack.accessUnit != null) {
                            // Found a connected rack, connect this one to the same computer
                            newRack.setAccessUnit(neighborRack.accessUnit);

                            // Notify the computer to update
                            TileEntity computerTe = world.getTileEntity(
                                neighborRack.accessUnit.posX,
                                neighborRack.accessUnit.posY,
                                neighborRack.accessUnit.posZ
                            );
                            if(computerTe instanceof com.hbm.tileentity.machine.TileEntityDecoComputer) {
                                com.hbm.tileentity.machine.TileEntityDecoComputer computer =
                                    (com.hbm.tileentity.machine.TileEntityDecoComputer) computerTe;
                                computer.scanAndRegisterServerRacks();
                            }
                            return;
                        }
                    }
                }
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if(world.isRemote) return true;

        TileEntity te = world.getTileEntity(x, y, z);
        if(!(te instanceof TileEntityServerRack)) return false;

        TileEntityServerRack rack = (TileEntityServerRack) te;
        ItemStack held = player.getHeldItem();

        if(held != null && held.getItem() == ModItems.compute_unit) {
            if(rack.compute_unit_number < TileEntityServerRack.MAX_COMPUTE_UNITS) {
                rack.setComputeUnits(rack.compute_unit_number + 1);
                if(!player.capabilities.isCreativeMode) {
                    held.stackSize--;
                    if(held.stackSize <= 0) {
                        player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                    }
                }
                rack.notifyAccessUnit();
                world.markBlockForUpdate(x, y, z);
                world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "dig.stone", 0.5F, 2.0F);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        if(world.isRemote) return;
        TileEntity te = world.getTileEntity(x, y, z);
        if(!(te instanceof TileEntityServerRack)) return;

        TileEntityServerRack rack = (TileEntityServerRack) te;
        if(rack.compute_unit_number > 0) {
            rack.setComputeUnits(rack.compute_unit_number - 1);
            EntityItem entityitem = new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, new ItemStack(ModItems.compute_unit));
            entityitem.delayBeforeCanPickup = 10;
            world.spawnEntityInWorld(entityitem);
            rack.notifyAccessUnit();
            world.markBlockForUpdate(x, y, z);
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "dig.stone", 0.5F, 1.8F);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if(te instanceof TileEntityServerRack) {
            TileEntityServerRack rack = (TileEntityServerRack) te;
            for(int i = 0; i < rack.compute_unit_number; i++) {
                float f = world.rand.nextFloat() * 0.8F + 0.1F;
                float f1 = world.rand.nextFloat() * 0.8F + 0.1F;
                float f2 = world.rand.nextFloat() * 0.8F + 0.1F;
                EntityItem entityitem = new EntityItem(world, x + f, y + f1, z + f2, new ItemStack(ModItems.compute_unit));
                float f3 = 0.05F;
                entityitem.motionX = (float) world.rand.nextGaussian() * f3;
                entityitem.motionY = (float) world.rand.nextGaussian() * f3 + 0.2F;
                entityitem.motionZ = (float) world.rand.nextGaussian() * f3;
                world.spawnEntityInWorld(entityitem);
            }
            ChunkCoordinates access = rack.accessUnit;
            rack.accessUnit = null;
            rack.markDirty();
            rack.notifyAccessUnit(access);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public void printHook(Pre event, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if(!(te instanceof TileEntityServerRack)) return;

        TileEntityServerRack rack = (TileEntityServerRack) te;
        List<String> text = new ArrayList();

        // Energy display
        text.add(EnumChatFormatting.GREEN + "-> " + EnumChatFormatting.RESET + "Energy: " +
                 rack.getPower() + " / " + rack.getMaxPower() + " HE");

        // Compute units display
        text.add(EnumChatFormatting.YELLOW + "-> " + EnumChatFormatting.RESET + "Compute Units: " +
                 rack.compute_unit_number + " / " + TileEntityServerRack.MAX_COMPUTE_UNITS);

        // Connection status
        if(rack.accessUnit != null) {
            text.add(EnumChatFormatting.LIGHT_PURPLE + "-> " + EnumChatFormatting.RESET + "Connected to Computer at: " +
                     rack.accessUnit.posX + ", " + rack.accessUnit.posY + ", " + rack.accessUnit.posZ);
        } else {
            text.add(EnumChatFormatting.RED + "-> " + EnumChatFormatting.RESET + "Not connected to Computer");
        }

        ILookOverlay.printGeneric(event, I18nUtil.resolveKey(getUnlocalizedName() + ".name"), 0x00ffff, 0x003f3f, text);
    }
}
