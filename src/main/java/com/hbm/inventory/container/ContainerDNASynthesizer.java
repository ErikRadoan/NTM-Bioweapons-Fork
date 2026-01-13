package com.hbm.inventory.container;

import com.hbm.tileentity.machine.TileEntityDNASynthesizer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerDNASynthesizer extends Container {

    private TileEntityDNASynthesizer synthesizer;

    public ContainerDNASynthesizer(InventoryPlayer invPlayer, TileEntityDNASynthesizer synthesizer) {
        this.synthesizer = synthesizer;

        // Input slot 1 at 44:63 (sample full only)
        this.addSlotToContainer(new Slot(synthesizer, 0, 44, 63));

        // Input slot 2 at 85:26 (compact disc only)
        this.addSlotToContainer(new Slot(synthesizer, 1, 85, 26));

        // Output slot at 134:63
        this.addSlotToContainer(new Slot(synthesizer, 2, 134, 63));

        // Battery slot at 8:108
        this.addSlotToContainer(new Slot(synthesizer, 3, 8, 108));

        // Player inventory - starts at Y: 140
        for(int i = 0; i < 3; i++) {
            for(int j = 0; j < 9; j++) {
                this.addSlotToContainer(new Slot(invPlayer, j + i * 9 + 9, 8 + j * 18, 140 + i * 18));
            }
        }

        // Player hotbar - starts at Y: 198
        for(int i = 0; i < 9; i++) {
            this.addSlotToContainer(new Slot(invPlayer, i, 8 + i * 18, 198));
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack originalStack = null;
        Slot slot = (Slot) this.inventorySlots.get(index);

        if(slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            originalStack = stack.copy();

            if(index < 4) {
                // From synthesizer to player inventory
                if(!this.mergeItemStack(stack, 4, this.inventorySlots.size(), true)) {
                    return null;
                }
            } else {
                // From player inventory to synthesizer
                if(!this.mergeItemStack(stack, 0, 4, false)) {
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

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return synthesizer.isUseableByPlayer(player);
    }
}

