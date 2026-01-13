package com.hbm.items.special;

import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenData;
import com.hbm.extprop.pathogen.PathogenRegistry;
import com.hbm.extprop.pathogen.component.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;

import java.util.List;

public class ItemCompactDisc extends Item {

    public ItemCompactDisc() {
        this.setMaxStackSize(1);
        this.setFull3D();
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        if(stack.hasTagCompound()) {
            // Show disc name if present
            if(stack.stackTagCompound.hasKey("DiscName")) {
                String discName = stack.stackTagCompound.getString("DiscName");
                list.add(EnumChatFormatting.AQUA + discName);
            }

            // Show if disc has pathogen data (but don't display details)
            if(stack.stackTagCompound.hasKey("PathogenId")) {
                list.add(EnumChatFormatting.GRAY + "Contains pathogen data");
                list.add(EnumChatFormatting.DARK_GRAY + "Use HPC to view details");
            }
        } else {
            list.add(EnumChatFormatting.GRAY + "Empty disc");
        }
    }

    /**
     * Gets the appropriate color for biosafety level display
     */
    private EnumChatFormatting getBiosaftyLevelColor(int level) {
        switch(level) {
            case 1: return EnumChatFormatting.GREEN;
            case 2: return EnumChatFormatting.YELLOW;
            case 3: return EnumChatFormatting.GOLD;
            case 4: return EnumChatFormatting.RED;
            case 5: return EnumChatFormatting.DARK_RED;
            default: return EnumChatFormatting.WHITE;
        }
    }
}

