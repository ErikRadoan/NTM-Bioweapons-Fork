package com.hbm.tileentity.machine;

import com.hbm.inventory.container.ContainerDNASynthesizer;
import com.hbm.inventory.gui.GUIDNASynthesizer;
import com.hbm.items.ModItems;
import com.hbm.items.special.ItemBloodVial;
import com.hbm.lib.Library;
import com.hbm.tileentity.IGUIProvider;
import com.hbm.tileentity.TileEntityMachineBase;
import api.hbm.energymk2.IEnergyReceiverMK2;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public class TileEntityDNASynthesizer extends TileEntityMachineBase implements IEnergyReceiverMK2, IGUIProvider {

    public long power;
    public static final long maxPower = 50000;
    public int progress;
    public static final int processDuration = 1200; // 60 seconds at 20 ticks per second
    private static final long POWER_PER_TICK = 500;

    public TileEntityDNASynthesizer() {
        super(4); // 4 slots: input1 (sample), input2 (disc), output, battery
    }

    @Override
    public String getName() {
        return "container.dnaSynthesizer";
    }

    @Override
    public void updateEntity() {
        if(!worldObj.isRemote) {
            // Subscribe to energy from back face
            int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            ForgeDirection facing = ForgeDirection.getOrientation(meta);
            ForgeDirection back = facing.getOpposite();
            this.trySubscribe(worldObj, xCoord + back.offsetX, yCoord + back.offsetY, zCoord + back.offsetZ, back);

            // Charge from battery in slot 3
            this.power = Library.chargeTEFromItems(slots, 3, power, maxPower);

            // Check if we can process
            if(canProcess()) {
                progress++;
                power -= POWER_PER_TICK;

                // Cap progress
                if(progress > processDuration) {
                    progress = processDuration;
                }

                if(progress >= processDuration) {
                    process();
                    progress = 0;
                }
            } else {
                // Reset progress if can't process
                if(progress > 0) {
                    progress = 0;
                }
            }

            this.networkPackNT(25);
        }
    }

    private boolean canProcess() {
        if(power < POWER_PER_TICK) return false;

        // Slot 0: sample (full)
        ItemStack sample = slots[0];
        if(sample == null || sample.getItem() != ModItems.sample_full) return false;
        if(ItemBloodVial.getState(sample) != ItemBloodVial.SampleState.FULL) return false;

        // Slot 1: compact disc with pathogen data
        ItemStack disc = slots[1];
        if(disc == null || disc.getItem() != ModItems.compact_disc) return false;
        if(!disc.hasTagCompound()) return false;
        if(!disc.stackTagCompound.hasKey("PathogenId") && !disc.stackTagCompound.hasKey("pathogen_0")) return false;

        // Slot 2: output must be empty or have space
        if(slots[2] != null) {
            if(slots[2].getItem() != ModItems.sample_full) return false;
            if(slots[2].stackSize >= slots[2].getMaxStackSize()) return false;
        }

        return true;
    }

    private void process() {
        ItemStack sample = slots[0];
        ItemStack disc = slots[1];

        if(sample == null || disc == null) return;

        // Create output sample (seed) with pathogen from disc
        ItemStack output = sample.copy();
        ItemBloodVial.setState(output, ItemBloodVial.SampleState.SEED);

        // Copy pathogen data from disc
        if(disc.hasTagCompound()) {
            if(output.stackTagCompound == null) {
                output.stackTagCompound = new NBTTagCompound();
            }
            output.stackTagCompound = (NBTTagCompound)disc.stackTagCompound.copy();
        }

        // Place in output or merge
        if(slots[2] == null) {
            slots[2] = output;
        } else if(slots[2].stackSize < slots[2].getMaxStackSize()) {
            slots[2].stackSize++;
        }

        // Consume input sample (disc is not consumed)
        slots[0].stackSize--;
        if(slots[0].stackSize <= 0) {
            slots[0] = null;
        }

        this.markDirty();
    }

    public int getProgress() {
        return progress;
    }

    public int getProgressScaled(int scale) {
        return progress * scale / processDuration;
    }

    public long getPowerScaled(long scale) {
        return power * scale / maxPower;
    }

    @Override
    public long getPower() {
        return power;
    }

    @Override
    public long getMaxPower() {
        return maxPower;
    }

    @Override
    public void setPower(long power) {
        this.power = power;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        power = nbt.getLong("power");
        progress = nbt.getInteger("progress");
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setLong("power", power);
        nbt.setInteger("progress", progress);
    }

    @Override
    public void serialize(ByteBuf buf) {
        super.serialize(buf);
        buf.writeLong(power);
        buf.writeInt(progress);
    }

    @Override
    public void deserialize(ByteBuf buf) {
        super.deserialize(buf);
        this.power = buf.readLong();
        this.progress = buf.readInt();
    }

    @Override
    public Container provideContainer(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return new ContainerDNASynthesizer(player.inventory, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Object provideGUI(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return new GUIDNASynthesizer(player.inventory, this);
    }
}

