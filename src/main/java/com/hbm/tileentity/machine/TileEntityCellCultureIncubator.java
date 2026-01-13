package com.hbm.tileentity.machine;

import java.util.Random;

import com.hbm.inventory.container.ContainerCellCultureIncubator;
import com.hbm.inventory.gui.GUICellCultureIncubator;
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

public class TileEntityCellCultureIncubator extends TileEntityMachineBase implements IEnergyReceiverMK2, IGUIProvider {

    // Processing timers for each slot (in ticks)
    private int[] processingTimers = new int[9];
    private static final int PROCESSING_TIME = 1200; // 60 seconds (20 ticks per second)

    // Power system
    public long power;
    public static final long maxPower = 50000;
    private static final long POWER_PER_TICK = 100;

    // Infection spread timer
    private int infectionTimer = 0;
    private static final int INFECTION_CHECK_TIME = 1200; // 60 seconds average
    private Random rand = new Random();

    public TileEntityCellCultureIncubator() {
        super(10); // 9 sample slots + 1 battery slot
    }

    @Override
    public String getName() {
        return "container.cellCultureIncubator";
    }

    @Override
    public void updateEntity() {
        if(!worldObj.isRemote) {
            // Subscribe to energy from back face
            int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            ForgeDirection facing = ForgeDirection.getOrientation(meta);
            ForgeDirection back = facing.getOpposite();
            this.trySubscribe(worldObj, xCoord + back.offsetX, yCoord + back.offsetY, zCoord + back.offsetZ, back);

            // Charge from battery in slot 9
            this.power = Library.chargeTEFromItems(slots, 9, power, maxPower);

            // Only process if we have power
            if(power >= POWER_PER_TICK) {
                power -= POWER_PER_TICK;

                boolean needsUpdate = false;

                // Process SEED -> INFECTED conversion
                for(int i = 0; i < 9; i++) {
                    ItemStack stack = slots[i];

                    if(stack != null && stack.getItem() == ModItems.sample_full) {
                        ItemBloodVial.SampleState state = ItemBloodVial.getState(stack);

                        if(state == ItemBloodVial.SampleState.SEED) {
                            processingTimers[i]++;

                            if(processingTimers[i] >= PROCESSING_TIME) {
                                ItemBloodVial.setState(stack, ItemBloodVial.SampleState.INFECTED);
                                processingTimers[i] = 0;
                                needsUpdate = true;
                            }
                        } else {
                            processingTimers[i] = 0;
                        }
                    } else {
                        processingTimers[i] = 0;
                    }
                }

                // Infection spread: INFECTED -> SEED conversion (with randomization)
                infectionTimer++;
                int checkTime = INFECTION_CHECK_TIME + rand.nextInt(400) - 200; // ±10 seconds
                if(infectionTimer >= checkTime) {
                    infectionTimer = 0;

                    // Find INFECTED samples
                    boolean hasInfected = false;
                    for(int i = 0; i < 9; i++) {
                        ItemStack stack = slots[i];
                        if(stack != null && stack.getItem() == ModItems.sample_full) {
                            if(ItemBloodVial.getState(stack) == ItemBloodVial.SampleState.INFECTED) {
                                hasInfected = true;
                                break;
                            }
                        }
                    }

                    // If we have infected samples, try to spread to a FULL sample
                    if(hasInfected) {
                        for(int i = 0; i < 9; i++) {
                            ItemStack stack = slots[i];
                            if(stack != null && stack.getItem() == ModItems.sample_full) {
                                if(ItemBloodVial.getState(stack) == ItemBloodVial.SampleState.FULL) {
                                    // Copy pathogen data from an infected sample FIRST
                                    for(int j = 0; j < 9; j++) {
                                        ItemStack infectedStack = slots[j];
                                        if(infectedStack != null && infectedStack.getItem() == ModItems.sample_full) {
                                            if(ItemBloodVial.getState(infectedStack) == ItemBloodVial.SampleState.INFECTED) {
                                                if(infectedStack.hasTagCompound()) {
                                                    if(stack.stackTagCompound == null) {
                                                        stack.stackTagCompound = new NBTTagCompound();
                                                    }
                                                    // Copy pathogen data
                                                    stack.stackTagCompound = (NBTTagCompound)infectedStack.stackTagCompound.copy();
                                                }
                                                break;
                                            }
                                        }
                                    }

                                    // THEN set state to SEED (after copying, so it doesn't get overwritten)
                                    ItemBloodVial.setState(stack, ItemBloodVial.SampleState.SEED);

                                    needsUpdate = true;
                                    break; // Only infect one per cycle
                                }
                            }
                        }
                    }
                }

                if(needsUpdate) {
                    this.markDirty();
                }
            }

            this.networkPackNT(25);
        }
    }

    public long getPowerScaled(long scale) {
        return power * scale / maxPower;
    }

    /**
     * Check if any slot has an item
     */
    public boolean hasItems() {
        for(int i = 0; i < slots.length; i++) {
            if(slots[i] != null) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);

        power = nbt.getLong("power");
        infectionTimer = nbt.getInteger("infectionTimer");

        // Load processing timers
        for(int i = 0; i < 9; i++) {
            processingTimers[i] = nbt.getInteger("timer_" + i);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);

        nbt.setLong("power", power);
        nbt.setInteger("infectionTimer", infectionTimer);

        // Save processing timers
        for(int i = 0; i < 9; i++) {
            nbt.setInteger("timer_" + i, processingTimers[i]);
        }
    }

    @Override
    public void serialize(ByteBuf buf) {
        super.serialize(buf);
        buf.writeLong(power);
        buf.writeBoolean(hasItems());
    }

    @Override
    public void deserialize(ByteBuf buf) {
        super.deserialize(buf);
        this.power = buf.readLong();
        buf.readBoolean(); // Read hasItems state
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
    public Container provideContainer(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return new ContainerCellCultureIncubator(player.inventory, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Object provideGUI(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return new GUICellCultureIncubator(player.inventory, this);
    }
}

