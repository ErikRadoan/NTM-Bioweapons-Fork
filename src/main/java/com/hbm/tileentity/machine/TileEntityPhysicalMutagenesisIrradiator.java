package com.hbm.tileentity.machine;

import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenData;
import com.hbm.extprop.pathogen.PathogenRegistry;
import com.hbm.hazard.HazardRegistry;
import com.hbm.hazard.HazardSystem;
import com.hbm.interfaces.IControlReceiver;
import com.hbm.inventory.container.ContainerPhysicalMutagenesisIrradiator;
import com.hbm.inventory.gui.GUIPhysicalMutagenesisIrradiator;
import com.hbm.items.ModItems;
import com.hbm.items.special.ItemBloodVial;
import com.hbm.tileentity.IGUIProvider;
import com.hbm.tileentity.TileEntityMachineBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public class TileEntityPhysicalMutagenesisIrradiator extends TileEntityMachineBase implements IGUIProvider, IControlReceiver {

	public int progress;
	public int maxProgress = 200; // Progress duration
	public int mutationStrength = 0; // 0-100 percentage set by GUI
	private float currentRadiation = 0; // Current radiation (after percentage applied)
	private float baseRadiation = 0; // Base radiation from item (before percentage)

	public TileEntityPhysicalMutagenesisIrradiator() {
		super(2); // 2 slots: radioactive input, infected sample
	}

	@Override
	public String getName() {
		return "container.physicalMutagenesisIrradiator";
	}

	@Override
	public void updateEntity() {
		if(!worldObj.isRemote) {
			boolean wasProcessing = progress > 0;

			// Get radiation from slot 0
			ItemStack radioactiveItem = slots[0];
			if(radioactiveItem != null) {
				// Get radiation per second from the item (multiply by stack size)
				baseRadiation = HazardSystem.getHazardLevelFromStack(radioactiveItem, HazardRegistry.RADIATION) * radioactiveItem.stackSize;
				// Apply percentage multiplier
				currentRadiation = baseRadiation * (mutationStrength / 100.0F);
			} else {
				baseRadiation = 0;
				currentRadiation = 0;
			}

			// Check if we can process
			ItemStack sample = slots[1];
			boolean canProcess = sample != null && sample.getItem() == ModItems.sample_full
					&& ItemBloodVial.getState(sample) == ItemBloodVial.SampleState.INFECTED
					&& currentRadiation > 0;

			if(canProcess) {
				// Calculate max progress based on radiation
				// 10 RAD/s -> 200 ticks (10 seconds)
				// 100 RAD/s -> 60 ticks (3 seconds)
				// Formula: maxProgress = 200 - (radiation * 1.4)
				// Clamped between 60 and 200 ticks
				maxProgress = (int)Math.max(60, 200 - (currentRadiation * 1.4F));

				progress++;

				if(progress >= maxProgress) {
					// Perform mutation
					if(sample.hasTagCompound() && sample.getTagCompound().hasKey("PathogenId")) {
						String pathogenId = sample.getTagCompound().getString("PathogenId");
						Pathogen pathogen = PathogenRegistry.createPathogen(pathogenId);

						if(pathogen != null) {
							// Load existing data from pathogen_0
							if(sample.getTagCompound().hasKey("pathogen_0")) {
								NBTTagCompound pathogenData = sample.getTagCompound().getCompoundTag("pathogen_0");

								// Load the pathogen data
								if(pathogenData.hasKey("infectedTime")) {
									pathogen.setInfectedTime(pathogenData.getInteger("infectedTime"));
								}
								if(pathogenData.hasKey("asymptomatic")) {
									pathogen.setAsymptomatic(pathogenData.getBoolean("asymptomatic"));
								}
								if(pathogenData.hasKey("data")) {
									NBTTagCompound dataTag = pathogenData.getCompoundTag("data");
									pathogen.setData(PathogenData.load(dataTag));
								}
							}

							// Map radiation to mutation strength (0-10 scale)
							// 0-10 RAD/s -> strength 1
							// 10-50 RAD/s -> strength 2-5
							// 50-100 RAD/s -> strength 6-10
							int mappedStrength = (int)Math.min(10, Math.max(1, currentRadiation / 10.0F));

							// Attempt mutation (now includes durability-based death chance)
							boolean survived = pathogen.getData().mutate(mappedStrength);

							if(survived) {
								// Update the pathogen_0 tag with mutated data
								NBTTagCompound pathogenData = new NBTTagCompound();
								pathogenData.setString("id", pathogen.getPathogenId());
								pathogenData.setInteger("infectedTime", pathogen.getInfectedTime());
								pathogenData.setBoolean("asymptomatic", pathogen.isAsymptomatic());

								// Save mutated data
								NBTTagCompound dataTag = new NBTTagCompound();
								pathogen.getData().save(dataTag);
								pathogenData.setTag("data", dataTag);

								// Update the sample's pathogen_0 tag
								sample.getTagCompound().setTag("pathogen_0", pathogenData);

								// Mark the sample as dirty to ensure NBT is saved
								this.markDirty();
							} else {
								// Pathogen died - destroy sample
								slots[1] = null;
								this.markDirty();
							}
						}
					}

					progress = 0;
				}
			} else {
				progress = 0;
			}

			if(wasProcessing != (progress > 0)) {
				this.markDirty();
			}

			this.networkPackNT(25);
		}
	}

	@Override
	public void receiveControl(EntityPlayer player, NBTTagCompound nbt) {
		// Called first, can check permissions here
	}

	@Override
	public void receiveControl(NBTTagCompound nbt) {
		if(nbt.hasKey("mutationStrength")) {
			this.mutationStrength = nbt.getInteger("mutationStrength");
			this.markDirty();
			// Force immediate sync to clients
			this.networkPackNT(5);
		}
	}

	@Override
	public boolean hasPermission(EntityPlayer player) {
		return true; // Allow all players to control
	}

	public int getProgress() {
		return progress;
	}

	public int getProgressScaled(int scale) {
		if(maxProgress == 0) return 0;
		return progress * scale / maxProgress;
	}

	public float getCurrentRadiation() {
		return currentRadiation;
	}

	public float getBaseRadiation() {
		return baseRadiation;
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		super.readFromNBT(nbt);
		progress = nbt.getInteger("progress");
		mutationStrength = nbt.getInteger("mutationStrength");
		maxProgress = nbt.getInteger("maxProgress");
		currentRadiation = nbt.getFloat("currentRadiation");
		baseRadiation = nbt.getFloat("baseRadiation");
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
		super.writeToNBT(nbt);
		nbt.setInteger("progress", progress);
		nbt.setInteger("mutationStrength", mutationStrength);
		nbt.setInteger("maxProgress", maxProgress);
		nbt.setFloat("currentRadiation", currentRadiation);
		nbt.setFloat("baseRadiation", baseRadiation);
	}

	@Override
	public void serialize(ByteBuf buf) {
		super.serialize(buf);
		buf.writeInt(progress);
		buf.writeInt(mutationStrength);
		buf.writeInt(maxProgress);
		buf.writeFloat(currentRadiation);
		buf.writeFloat(baseRadiation);
	}

	@Override
	public void deserialize(ByteBuf buf) {
		super.deserialize(buf);
		this.progress = buf.readInt();
		this.mutationStrength = buf.readInt();
		this.maxProgress = buf.readInt();
		this.currentRadiation = buf.readFloat();
		this.baseRadiation = buf.readFloat();
	}

	@Override
	public Container provideContainer(int ID, EntityPlayer player, World world, int x, int y, int z) {
		return new ContainerPhysicalMutagenesisIrradiator(player.inventory, this);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public Object provideGUI(int ID, EntityPlayer player, World world, int x, int y, int z) {
		return new GUIPhysicalMutagenesisIrradiator(player.inventory, this);
	}
}


