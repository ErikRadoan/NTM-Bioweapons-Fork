package com.hbm.tileentity.machine;

import com.hbm.inventory.container.ContainerIlluminaSequencer;
import com.hbm.inventory.gui.GUIIlluminaSequencer;
import com.hbm.inventory.UpgradeManagerNT;
import com.hbm.items.machine.ItemMachineUpgrade.UpgradeType;
import com.hbm.lib.Library;
import com.hbm.tileentity.IGUIProvider;
import com.hbm.tileentity.TileEntityMachineBase;
import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenRegistry;

import api.hbm.energymk2.IEnergyReceiverMK2;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.hbm.items.ModItems;
import com.hbm.items.special.ItemBloodVial;

public class TileEntityIlluminaSequencer extends TileEntityMachineBase implements IEnergyReceiverMK2, IGUIProvider {

	public long power;
	public static final long maxPower = 50000;
	public int progress;
	public static final int processDuration = 2400; // 100 seconds at 20 ticks per second

	// Display text for pathogen type (shown after processing)
	public String pathogenType = "";

	// Upgrade manager
	public UpgradeManagerNT upgradeManager = new UpgradeManagerNT();

	public TileEntityIlluminaSequencer() {
		super(3); // 3 inventory slots: battery, sample, upgrade
	}

	@Override
	public String getName() {
		return "container.illuminaSequencer";
	}

	@Override
	public void updateEntity() {
		if(!worldObj.isRemote) {

			// Subscribe to energy connections from the back face only
			int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
			ForgeDirection facing = ForgeDirection.getOrientation(meta);
			this.trySubscribe(worldObj, xCoord + facing.offsetX, yCoord + facing.offsetY, zCoord + facing.offsetZ, facing);

			// Charge from battery items in slot 0
			this.power = Library.chargeTEFromItems(slots, 0, power, maxPower);

			// Check upgrade slots (slot 2 is upgrade slot)
			upgradeManager.checkSlots(this, slots, 2, 2);

			// Clear pathogen type if slot is empty
			if(slots[1] == null && !pathogenType.isEmpty()) {
				pathogenType = "";
				progress = 0; // Reset progress when sample is removed
				this.markDirty();
			}

			// Check if we can process
			if(canProcess()) {
				// Calculate speed multiplier from upgrades
				// Mk.1 = 25% faster (1.25x), Mk.2 = 50% faster (1.5x), Mk.3 = 100% faster (2x)
				int speedLevel = upgradeManager.getLevel(UpgradeType.SPEED);
				float speedMultiplier = 1.0F;

				if(speedLevel == 1) {
					speedMultiplier = 1.25F; // Mk.1: 25% faster
				} else if(speedLevel == 2) {
					speedMultiplier = 1.5F; // Mk.2: 50% faster
				} else if(speedLevel >= 3) {
					speedMultiplier = 2.0F; // Mk.3: 100% faster (2x speed)
				}

				// Increment progress by speed multiplier
				progress += (int)(speedMultiplier * 1);

				// Cap progress at processDuration to prevent overflow
				if(progress > processDuration) {
					progress = processDuration;
				}

				power -= (long)(50 * speedMultiplier); // Consume more power when faster

				if(progress >= processDuration) {
					// Analysis complete - process the sample
					if(!pathogenType.isEmpty()) {
						// Already processed, don't process again
					} else {
						process();
					}
				}
			} else {
				// Reset progress if we can't process anymore (but not if we just finished)
				if(progress > 0 && progress < processDuration && pathogenType.isEmpty()) {
					progress = 0;
				}
			}

			this.networkPackNT(25);
		}
	}

	private boolean canProcess() {
		if(power < 100) return false;

		ItemStack input = slots[1];
		if(input == null) return false;

		// Only process sample(infected)
		if(input.getItem() != ModItems.sample_full) return false;
		if(ItemBloodVial.getState(input) != ItemBloodVial.SampleState.INFECTED) return false;
		if(input.stackSize != 1) return false;

		// Can only process if we haven't already analyzed it (pathogenType is empty)
		return pathogenType.isEmpty();
	}

	private void process() {
		ItemStack input = slots[1];
		if(input == null) return;

		// Default to SAFE if no pathogen found
		pathogenType = "SAFE";
		boolean hasPathogen = false;

		// Read pathogen data and extract type
		if(input.hasTagCompound()) {
			// Try to get the pathogen type
			if(input.stackTagCompound.hasKey("pathogen_0")) {
				NBTTagCompound pathogenData = input.stackTagCompound.getCompoundTag("pathogen_0");
				if(pathogenData.hasKey("id")) {
					String pathogenId = pathogenData.getString("id");
					Pathogen pathogen = PathogenRegistry.createPathogen(pathogenId);
					if(pathogen != null) {
						Pathogen.MicrobialType type = pathogen.getMicrobialType();
						pathogenType = type.name();
						hasPathogen = true;
					} else {
						pathogenType = "UNKNOWN";
						hasPathogen = true;
					}
				}
			} else if(input.stackTagCompound.hasKey("PathogenId")) {
				String pathogenId = input.stackTagCompound.getString("PathogenId");
				Pathogen pathogen = PathogenRegistry.createPathogen(pathogenId);
				if(pathogen != null) {
					Pathogen.MicrobialType type = pathogen.getMicrobialType();
					pathogenType = type.name();
					hasPathogen = true;
				} else {
					pathogenType = "UNKNOWN";
					hasPathogen = true;
				}
			}

			// Mark sample as analyzed so tooltip shows info
			input.stackTagCompound.setBoolean("analyzed", true);
		}

		// If SAFE (no pathogen), convert INFECTED sample back to FULL
		if(!hasPathogen && pathogenType.equals("SAFE")) {
			ItemBloodVial.setState(input, ItemBloodVial.SampleState.FULL);
		}

		// Don't change the sample - keep it in the slot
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

	public String getPathogenType() {
		return pathogenType;
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		super.readFromNBT(nbt);
		power = nbt.getLong("power");
		progress = nbt.getInteger("progress");
		pathogenType = nbt.getString("pathogenType");
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
		super.writeToNBT(nbt);
		nbt.setLong("power", power);
		nbt.setInteger("progress", progress);
		nbt.setString("pathogenType", pathogenType);
	}

	@Override
	public void serialize(ByteBuf buf) {
		super.serialize(buf);
		buf.writeLong(power);
		buf.writeInt(progress);
		// Write pathogen type string
		byte[] bytes = pathogenType.getBytes();
		buf.writeInt(bytes.length);
		buf.writeBytes(bytes);
	}

	@Override
	public void deserialize(ByteBuf buf) {
		super.deserialize(buf);
		power = buf.readLong();
		progress = buf.readInt();
		// Read pathogen type string
		int length = buf.readInt();
		byte[] bytes = new byte[length];
		buf.readBytes(bytes);
		pathogenType = new String(bytes);
	}

	// Energy system
	@Override
	public void setPower(long power) {
		this.power = power;
	}

	@Override
	public long getPower() {
		return power;
	}

	@Override
	public long getMaxPower() {
		return maxPower;
	}

	// GUI Provider
	@Override
	public Container provideContainer(int ID, EntityPlayer player, World world, int x, int y, int z) {
		return new ContainerIlluminaSequencer(player.inventory, this);
	}

	@Override
	public Object provideGUI(int ID, EntityPlayer player, World world, int x, int y, int z) {
		return new GUIIlluminaSequencer(player.inventory, this);
	}
}
