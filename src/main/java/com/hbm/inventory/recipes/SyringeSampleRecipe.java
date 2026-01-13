package com.hbm.inventory.recipes;

import com.hbm.items.ModItems;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.items.special.ItemBloodVial;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Custom recipe for transferring pathogens between syringes and samples
 */
public class SyringeSampleRecipe implements IRecipe {

	public enum RecipeType {
		BLOOD_TO_FULL,        // Syringe(blood) + Sample(empty) = Sample(full) + Syringe(empty)
		INFECTED_TO_SEED,     // Syringe(infected) + Sample(full) = Sample(seed) + Syringe(infected) [chooses random pathogen]
		FULL_TO_BLOOD         // Syringe(empty) + Sample(full) = Syringe(blood) + Sample(empty)
	}

	private RecipeType type;

	public SyringeSampleRecipe(RecipeType type) {
		this.type = type;
	}

	@Override
	public boolean matches(InventoryCrafting inv, World world) {
		ItemStack syringe = null;
		ItemStack sample = null;

		// Find syringe and sample in crafting grid
		for(int i = 0; i < inv.getSizeInventory(); i++) {
			ItemStack stack = inv.getStackInSlot(i);
			if(stack != null) {
				if(stack.getItem() == ModItems.syringe_empty) {
					if(syringe != null) return false; // Multiple syringes
					syringe = stack;
				} else if(stack.getItem() == ModItems.sample_empty || stack.getItem() == ModItems.sample_full) {
					if(sample != null) return false; // Multiple samples
					sample = stack;
				} else {
					return false; // Invalid item
				}
			}
		}

		if(syringe == null || sample == null) return false;

		// Check recipe type matches
		switch(type) {
			case BLOOD_TO_FULL:
				// Syringe must have blood, sample must be empty
				return syringe.getItemDamage() == Fluids.BLOOD.getID() &&
				       sample.getItem() == ModItems.sample_empty;

			case INFECTED_TO_SEED:
				// Syringe must have infected blood, sample must be full
				return syringe.getItemDamage() == Fluids.INFECTED_BLOOD.getID() &&
				       sample.getItem() == ModItems.sample_full &&
				       ItemBloodVial.getState(sample) == ItemBloodVial.SampleState.FULL;

			case FULL_TO_BLOOD:
				// Syringe must be empty, sample must be full
				return syringe.getItemDamage() == 0 &&
				       sample.getItem() == ModItems.sample_full &&
				       ItemBloodVial.getState(sample) == ItemBloodVial.SampleState.FULL;

			default:
				return false;
		}
	}

	@Override
	public ItemStack getCraftingResult(InventoryCrafting inv) {
		ItemStack syringe = null;
		ItemStack sample = null;

		// Find syringe and sample
		for(int i = 0; i < inv.getSizeInventory(); i++) {
			ItemStack stack = inv.getStackInSlot(i);
			if(stack != null) {
				if(stack.getItem() == ModItems.syringe_empty) {
					syringe = stack;
				} else if(stack.getItem() == ModItems.sample_empty || stack.getItem() == ModItems.sample_full) {
					sample = stack;
				}
			}
		}

		if(syringe == null || sample == null) return null;

		// Return the primary output based on recipe type
		switch(type) {
			case BLOOD_TO_FULL:
				// Output: Sample(full)
				ItemStack fullSample = new ItemStack(ModItems.sample_full);
				fullSample.setTagCompound(new NBTTagCompound());
				ItemBloodVial.setState(fullSample, ItemBloodVial.SampleState.FULL);
				return fullSample;

			case INFECTED_TO_SEED:
				// Output: Sample(seed) with random pathogen from syringe
				ItemStack seedSample = new ItemStack(ModItems.sample_full);
				seedSample.setTagCompound(new NBTTagCompound());
				ItemBloodVial.setState(seedSample, ItemBloodVial.SampleState.SEED);

				// Copy one random pathogen from syringe to sample
				if(syringe.hasTagCompound()) {
					int pathogenCount = syringe.getTagCompound().getInteger("pathogenCount");
					if(pathogenCount > 0) {
						Random rand = new Random();
						int selectedIndex = rand.nextInt(pathogenCount);

						// Copy the selected pathogen's NBT data
						NBTTagCompound syringeNBT = syringe.getTagCompound();
						NBTTagCompound sampleNBT = seedSample.getTagCompound();

						if(syringeNBT.hasKey("pathogen_" + selectedIndex)) {
							NBTTagCompound pathogenData = syringeNBT.getCompoundTag("pathogen_" + selectedIndex);
							// Make a copy to avoid reference issues
							NBTTagCompound pathogenCopy = (NBTTagCompound) pathogenData.copy();
							sampleNBT.setTag("pathogen_0", pathogenCopy);
							sampleNBT.setInteger("pathogenCount", 1);

							// Set PathogenId at root level from the id inside pathogen data
							if(pathogenCopy.hasKey("id")) {
								String pathogenId = pathogenCopy.getString("id");
								sampleNBT.setString("PathogenId", pathogenId);
							}
						}
					}
				}
				return seedSample;

			case FULL_TO_BLOOD:
				// Output: Syringe(blood)
				ItemStack bloodSyringe = new ItemStack(ModItems.syringe_empty, 1, Fluids.BLOOD.getID());
				return bloodSyringe;

			default:
				return null;
		}
	}

	@Override
	public int getRecipeSize() {
		return 2; // 2 items
	}

	@Override
	public ItemStack getRecipeOutput() {
		return null; // Dynamic output
	}

	// Get the secondary output (what goes in the other slot)
	public ItemStack getSecondaryOutput(InventoryCrafting inv) {
		switch(type) {
			case BLOOD_TO_FULL:
				// Secondary: Syringe(empty)
				return new ItemStack(ModItems.syringe_empty, 1, 0);

			case INFECTED_TO_SEED:
				// Secondary: Syringe(infected) - keep it
				ItemStack syringe = null;
				for(int i = 0; i < inv.getSizeInventory(); i++) {
					ItemStack stack = inv.getStackInSlot(i);
					if(stack != null && stack.getItem() == ModItems.syringe_empty) {
						syringe = stack;
						break;
					}
				}
				if(syringe != null) {
					ItemStack copy = syringe.copy();
					copy.stackSize = 1;
					return copy;
				}
				return null;

			case FULL_TO_BLOOD:
				// Secondary: Sample(empty)
				return new ItemStack(ModItems.sample_empty);

			default:
				return null;
		}
	}
}

