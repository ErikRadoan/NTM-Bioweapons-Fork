package com.hbm.inventory.container;

import com.hbm.tileentity.machine.TileEntityPhysicalMutagenesisIrradiator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerPhysicalMutagenesisIrradiator extends Container {

	private TileEntityPhysicalMutagenesisIrradiator irradiator;

	public ContainerPhysicalMutagenesisIrradiator(InventoryPlayer invPlayer, TileEntityPhysicalMutagenesisIrradiator irradiator) {
		this.irradiator = irradiator;

		// Input slot (slot 0) at 80:11
		this.addSlotToContainer(new Slot(irradiator, 0, 80, 11));

		// Output slot (slot 1) at 80:112
		this.addSlotToContainer(new Slot(irradiator, 1, 80, 112));

		// Player inventory at 8:158
		for(int i = 0; i < 3; i++) {
			for(int j = 0; j < 9; j++) {
				this.addSlotToContainer(new Slot(invPlayer, j + i * 9 + 9, 8 + j * 18, 158 + i * 18));
			}
		}

		// Player hotbar at 8:216
		for(int i = 0; i < 9; i++) {
			this.addSlotToContainer(new Slot(invPlayer, i, 8 + i * 18, 216));
		}
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		ItemStack var3 = null;
		Slot slot = (Slot) this.inventorySlots.get(index);

		if (slot != null && slot.getHasStack()) {
			ItemStack stack = slot.getStack();
			var3 = stack.copy();

			if (index <= 1) {
				if (!this.mergeItemStack(stack, 2, this.inventorySlots.size(), true)) {
					return null;
				}
			} else {
				// Try to merge into appropriate slots
				if (!this.mergeItemStack(stack, 0, 2, false)) {
					return null;
				}
			}

			if (stack.stackSize == 0) {
				slot.putStack((ItemStack) null);
			} else {
				slot.onSlotChanged();
			}
		}

		return var3;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player) {
		return irradiator.isUseableByPlayer(player);
	}
}

