package com.hbm.items.special;

import net.minecraft.item.Item;

/**
 * Empty sample vial - simple item with no NBT data
 */
public class ItemSampleEmpty extends Item {

    public ItemSampleEmpty() {
        this.setMaxStackSize(16); // Can stack empty vials
        this.setFull3D();
    }
}

