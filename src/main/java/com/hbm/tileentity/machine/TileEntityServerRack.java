package com.hbm.tileentity.machine;

import api.hbm.energymk2.IEnergyReceiverMK2;
import api.hbm.tile.IInfoProviderEC;
import com.hbm.tileentity.TileEntityLoadedBase;
import com.hbm.util.CompatEnergyControl;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.common.util.ForgeDirection;

public class TileEntityServerRack extends TileEntityLoadedBase implements IEnergyReceiverMK2, IInfoProviderEC {

    public static final int MAX_COMPUTE_UNITS = 3;
    public static final long MAX_POWER = 300_000; // 300kHE
    public static final long POWER_PER_UNIT = 30_000; // 30kHE per compute unit

    public int compute_unit_number = 0;
    public ChunkCoordinates accessUnit;
    public long power;

    public void setAccessUnit(ChunkCoordinates coords) {
        this.accessUnit = coords;
        markDirty();
    }

    public void setComputeUnits(int value) {
        this.compute_unit_number = Math.max(0, Math.min(MAX_COMPUTE_UNITS, value));
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        this.compute_unit_number = Math.min(MAX_COMPUTE_UNITS, nbt.getInteger("compute_unit_number"));
        this.power = nbt.getLong("power");
        if(nbt.getBoolean("hasAccessUnit")) {
            this.accessUnit = new ChunkCoordinates(nbt.getInteger("auX"), nbt.getInteger("auY"), nbt.getInteger("auZ"));
        } else {
            this.accessUnit = null;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger("compute_unit_number", this.compute_unit_number);
        nbt.setLong("power", this.power);
        nbt.setBoolean("hasAccessUnit", this.accessUnit != null);
        if(this.accessUnit != null) {
            nbt.setInteger("auX", this.accessUnit.posX);
            nbt.setInteger("auY", this.accessUnit.posY);
            nbt.setInteger("auZ", this.accessUnit.posZ);
        }
    }

    @Override
    public void serialize(ByteBuf buf) {
        super.serialize(buf);
        buf.writeInt(compute_unit_number);
        buf.writeLong(power);
        buf.writeBoolean(accessUnit != null);
        if(accessUnit != null) {
            buf.writeInt(accessUnit.posX);
            buf.writeInt(accessUnit.posY);
            buf.writeInt(accessUnit.posZ);
        }
    }

    @Override
    public void deserialize(ByteBuf buf) {
        super.deserialize(buf);
        this.compute_unit_number = Math.min(MAX_COMPUTE_UNITS, buf.readInt());
        this.power = buf.readLong();
        if(buf.readBoolean()) {
            this.accessUnit = new ChunkCoordinates(buf.readInt(), buf.readInt(), buf.readInt());
        } else {
            this.accessUnit = null;
        }
    }

    @Override
    public void updateEntity() {
        if(!worldObj.isRemote) {
            // Subscribe to energy from all directions every 20 ticks
            if(worldObj.getTotalWorldTime() % 20 == 0) {
                for(ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                    this.trySubscribe(worldObj, xCoord + dir.offsetX, yCoord + dir.offsetY, zCoord + dir.offsetZ, dir);
                }
            }

            this.networkPackNT(25);
        }
    }


    /**
     * Try to consume power for compute units
     * @param requestedUnits number of compute units to power
     * @return number of units that could be powered
     */
    public int consumePowerForCompute(int requestedUnits) {
        int unitsToPower = Math.min(requestedUnits, compute_unit_number);
        long powerNeeded = unitsToPower * POWER_PER_UNIT;

        int poweredUnits = 0;
        for(int i = 0; i < unitsToPower; i++) {
            if(power >= POWER_PER_UNIT) {
                power -= POWER_PER_UNIT;
                poweredUnits++;
            } else {
                break;
            }
        }

        this.markDirty();
        return poweredUnits;
    }

    public void notifyAccessUnit() {
        notifyAccessUnit(this.accessUnit);
    }

    public void notifyAccessUnit(ChunkCoordinates coord) {
        if(worldObj == null || worldObj.isRemote || coord == null) return;
        TileEntity te = worldObj.getTileEntity(coord.posX, coord.posY, coord.posZ);
        if(te instanceof TileEntityDecoComputer) {
            TileEntityDecoComputer computer = (TileEntityDecoComputer) te;
            computer.updateComputePower();
            worldObj.markBlockForUpdate(coord.posX, coord.posY, coord.posZ);
        }
    }

    @Override
    public long getPower() {
        return this.power;
    }

    @Override
    public void setPower(long power) {
        this.power = power;
    }

    @Override
    public long getMaxPower() {
        return MAX_POWER;
    }

    @Override
    public void provideExtraInfo(NBTTagCompound data) {
        data.setInteger("computeUnits", this.compute_unit_number);
        data.setInteger("maxComputeUnits", MAX_COMPUTE_UNITS);
        data.setLong("powerPerUnit", POWER_PER_UNIT);
    }
}
