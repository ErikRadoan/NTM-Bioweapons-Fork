package com.hbm.inventory.container;

import com.hbm.items.ModItems;
import com.hbm.tileentity.machine.TileEntityDecoComputer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerDecoComputer extends Container {

    private TileEntityDecoComputer computer;

    public ContainerDecoComputer(InventoryPlayer invPlayer, TileEntityDecoComputer tile) {
        this.computer = tile;

        // Slot 1 (input): 81, 108
        this.addSlotToContainer(new SlotBloodVial(tile, 0, 81, 108));

        // Slot 2 (output): 152, 108
        this.addSlotToContainer(new Slot(tile, 1, 152, 108));

        // Player inventory - starts at Y: 158
        for(int i = 0; i < 3; i++) {
            for(int j = 0; j < 9; j++) {
                this.addSlotToContainer(new Slot(invPlayer, j + i * 9 + 9, 8 + j * 18, 158 + i * 18));
            }
        }

        // Player hotbar - starts at Y: 216
        for(int i = 0; i < 9; i++) {
            this.addSlotToContainer(new Slot(invPlayer, i, 8 + i * 18, 216));
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack stack = null;
        Slot slot = (Slot) this.inventorySlots.get(index);

        if(slot != null && slot.getHasStack()) {
            ItemStack original = slot.getStack();
            stack = original.copy();

            // Clicking on machine slots (0-1)
            if(index < 2) {
                if(!this.mergeItemStack(original, 2, inventorySlots.size(), true)) {
                    return null;
                }
            }
            // Clicking on player inventory/hotbar
            else {
                // Try to shift-click into input slot
                if(!this.mergeItemStack(original, 0, 1, false)) {
                    return null;
                }
            }

            if(original.stackSize == 0) {
                slot.putStack(null);
            } else {
                slot.onSlotChanged();
            }

            if(original.stackSize == stack.stackSize) {
                return null;
            }
            slot.onPickupFromSlot(player, original);
        }

        return stack;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return computer.isUseableByPlayer(player);
    }

    /**
     * Custom slot that only accepts blood vials
     */
    private static class SlotBloodVial extends Slot {
        public SlotBloodVial(TileEntityDecoComputer tile, int index, int x, int y) {
            super(tile, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return stack != null && stack.getItem() == ModItems.sample_full;
        }
    }
}

