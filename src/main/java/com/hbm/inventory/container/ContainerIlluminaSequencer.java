package com.hbm.inventory.container;

import com.hbm.tileentity.machine.TileEntityIlluminaSequencer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerIlluminaSequencer extends Container {

	private TileEntityIlluminaSequencer sequencer;

	public ContainerIlluminaSequencer(InventoryPlayer invPlayer, TileEntityIlluminaSequencer tile) {
		this.sequencer = tile;

		// Battery slot (slot 0) - coordinates: 168, 71
		this.addSlotToContainer(new Slot(tile, 0, 168, 71));

		// Sample slot (slot 1) - coordinates: 71, 42
		this.addSlotToContainer(new Slot(tile, 1, 71, 42));

		// Upgrade slot (slot 2) - coordinates: 168, 91 (moved 1px right and 1px down)
		this.addSlotToContainer(new Slot(tile, 2, 168, 91));

		// Player inventory - starts at Y: 133
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 9; j++) {
				this.addSlotToContainer(new Slot(invPlayer, j + i * 9 + 9, 15 + j * 18, 133 + i * 18));
			}
		}

		// Player hotbar - starts at Y: 191
		for (int i = 0; i < 9; i++) {
			this.addSlotToContainer(new Slot(invPlayer, i, 15 + i * 18, 191));
		}
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		ItemStack stack = null;
		Slot slot = (Slot) this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack original = slot.getStack();
			stack = original.copy();

			// Clicking on machine slots (0–1)
			if (index < 2) {
				if (!this.mergeItemStack(original, 2, inventorySlots.size(), true)) {
					return null;
				}
			}
			// Clicking on player inventory/hotbar
			else {
				// Try to shift-click into battery or sample slot
				if (!this.mergeItemStack(original, 0, 2, false)) {
					return null;
				}
			}

			if (original.stackSize == 0) {
				slot.putStack(null);
			} else {
				slot.onSlotChanged();
			}

			if (original.stackSize == stack.stackSize) {
				return null;
			}
			slot.onPickupFromSlot(player, original);
		}

		return stack;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player) {
		return sequencer.isUseableByPlayer(player);
	}
}
