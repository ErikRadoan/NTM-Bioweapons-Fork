package com.hbm.inventory.container;

import com.hbm.tileentity.machine.TileEntityCellCultureIncubator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerCellCultureIncubator extends Container {

    private TileEntityCellCultureIncubator incubator;

    public ContainerCellCultureIncubator(InventoryPlayer invPlayer, TileEntityCellCultureIncubator incubator) {
        this.incubator = incubator;

        // Add 3x3 grid of slots for the incubator
        for(int i = 0; i < 3; i++) {
            for(int j = 0; j < 3; j++) {
                this.addSlotToContainer(new Slot(incubator, j + i * 3, 62 + j * 18, 17 + i * 18));
            }
        }

        // Battery slot (slot 9) at 129:58
        this.addSlotToContainer(new Slot(incubator, 9, 129, 58));

        // Player inventory - starts at Y: 103
        for(int i = 0; i < 3; i++) {
            for(int j = 0; j < 9; j++) {
                this.addSlotToContainer(new Slot(invPlayer, j + i * 9 + 9, 8 + j * 18, 103 + i * 18));
            }
        }

        // Player hotbar - starts at Y: 161
        for(int i = 0; i < 9; i++) {
            this.addSlotToContainer(new Slot(invPlayer, i, 8 + i * 18, 161));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return incubator.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack originalStack = null;
        Slot slot = (Slot) this.inventorySlots.get(index);

        if(slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            originalStack = stack.copy();

            if(index < 10) {
                // From incubator to player inventory
                if(!this.mergeItemStack(stack, 10, this.inventorySlots.size(), true)) {
                    return null;
                }
            } else {
                // From player inventory to incubator
                if(!this.mergeItemStack(stack, 0, 10, false)) {
                    return null;
                }
            }

            if(stack.stackSize == 0) {
                slot.putStack(null);
            } else {
                slot.onSlotChanged();
            }
        }

        return originalStack;
    }
}

