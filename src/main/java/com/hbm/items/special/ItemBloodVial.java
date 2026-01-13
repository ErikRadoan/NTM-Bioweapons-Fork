package com.hbm.items.special;

import com.hbm.config.WeaponConfig;
import com.hbm.extprop.HbmLivingProps;
import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenRegistry;
import com.hbm.items.ModItems;
import com.hbm.lib.RefStrings;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import java.util.List;

public class ItemBloodVial extends ItemDrop {

    @SideOnly(Side.CLIENT)
    private IIcon iconFull;

    /**
     * Enum representing the 3 states of a full blood sample
     * (EMPTY is now a separate item: sample_empty)
     */
    public enum SampleState {
        SEED(1, "Seed"),
        FULL(2, "Full"),
        INFECTED(3, "Infected");

        private final int id;
        private final String displayName;

        SampleState(int id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }

        public int getId() {
            return id;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static SampleState fromId(int id) {
            for(SampleState state : values()) {
                if(state.id == id) return state;
            }
            return FULL; // Default to FULL if unknown
        }
    }

    public ItemBloodVial() {
        this.setMaxStackSize(1);
        this.setFull3D();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        this.iconFull = register.registerIcon(RefStrings.MODID + ":sample_full");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        // Always use full icon
        return this.iconFull;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        // Always use full icon (no empty state for this item)
        return this.iconFull;
    }

    /**
     * Get the current state of the sample
     */
    public static SampleState getState(ItemStack stack) {
        if(stack == null || !stack.hasTagCompound()) {
            return SampleState.FULL; // Default to FULL
        }
        int stateId = stack.getTagCompound().getInteger("SampleState");
        return SampleState.fromId(stateId);
    }

    /**
     * Set the state of the sample
     */
    public static void setState(ItemStack stack, SampleState state) {
        if(stack == null) return;
        if(!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setInteger("SampleState", state.getId());
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem entityItem) {
        // Handle dangerous drop behavior
        if(entityItem != null && entityItem.onGround && WeaponConfig.dropSample) {
            ItemStack stack = entityItem.getEntityItem();

            if(stack != null && stack.getItem() == ModItems.sample_full) {
                SampleState state = getState(stack);

                // Only dangerous if infected
                if(state == SampleState.INFECTED && !entityItem.worldObj.isRemote) {
                    // Check if the sample has pathogen data
                    if(stack.hasTagCompound() && stack.stackTagCompound.hasKey("PathogenId")) {
                        String pathogenId = stack.stackTagCompound.getString("PathogenId");
                        Pathogen pathogen = PathogenRegistry.createPathogen(pathogenId);

                        if(pathogen != null) {
                            // Load data if it exists
                            if(stack.stackTagCompound.hasKey("pathogen_0")) {
                                NBTTagCompound pathogenData = stack.stackTagCompound.getCompoundTag("pathogen_0");
                                if(pathogenData.hasKey("data")) {
                                    NBTTagCompound dataTag = pathogenData.getCompoundTag("data");
                                    pathogen.setData(com.hbm.extprop.pathogen.PathogenData.load(dataTag));
                                }
                            }

                            // Check if pathogen has airborne transmission
                            float airborneRate = pathogen.getAirborneRate();
                            if(airborneRate > 0) {
                                // Apply airborne effect with 2x probability
                                float enhancedRate = Math.min(1.0F, airborneRate * 2.0F);
                                double range = pathogen.getAirborneRange();

                                // Find nearby entities
                                AxisAlignedBB aabb = AxisAlignedBB.getBoundingBox(
                                    entityItem.posX - range, entityItem.posY - range, entityItem.posZ - range,
                                    entityItem.posX + range, entityItem.posY + range, entityItem.posZ + range
                                );

                                List<EntityLivingBase> nearbyEntities = entityItem.worldObj.getEntitiesWithinAABB(
                                    EntityLivingBase.class, aabb
                                );

                                // Try to infect nearby entities
                                for(EntityLivingBase entity : nearbyEntities) {
                                    if(entityItem.worldObj.rand.nextFloat() < enhancedRate) {
                                        HbmLivingProps.tryInfect(entity, pathogen);
                                    }
                                }
                            }
                        }
                    }

                    // Destroy the sample
                    entityItem.setDead();
                    return true;
                }
            }
        }

        // Call parent implementation for other items
        return super.onEntityItemUpdate(entityItem);
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        SampleState state = getState(stack);

        // Show state
        list.add(EnumChatFormatting.GRAY + "State: " + EnumChatFormatting.WHITE + state.getDisplayName());

        // Show pathogen info only if it has been analyzed (has "analyzed" flag in NBT)
        if(state == SampleState.INFECTED && stack.hasTagCompound()) {
            // Only show info if the sample has been analyzed
            boolean analyzed = stack.stackTagCompound.getBoolean("analyzed");
            if(analyzed && stack.stackTagCompound.hasKey("PathogenId")) {
                String id = stack.stackTagCompound.getString("PathogenId");
                Pathogen pathogen = PathogenRegistry.createPathogen(id);
                list.add(EnumChatFormatting.GRAY + "Pathogen Info:");
                if(pathogen != null) {
                    Pathogen.MicrobialType type = pathogen.getMicrobialType();
                    list.add(EnumChatFormatting.DARK_GRAY + " - Type: " + EnumChatFormatting.WHITE + type.name());
                } else {
                    list.add(EnumChatFormatting.DARK_GRAY + " - Unknown");
                }
            } else {
                list.add(EnumChatFormatting.DARK_GRAY + "Unknown pathogen - analyze to identify");
            }
        } else if(state == SampleState.FULL || state == SampleState.SEED) {
            list.add(EnumChatFormatting.DARK_GRAY + "Contains biological sample");
        }

        // Add dangerous drop warning only for infected samples
        if(state == SampleState.INFECTED) {
            list.add(EnumChatFormatting.RED + "[Dangerous Drop]");
        }
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        SampleState state = getState(stack);
        String baseName = super.getItemStackDisplayName(stack);

        // Always add state name since this item only handles FULL, SEED, INFECTED
        return baseName + " (" + state.getDisplayName() + ")";
    }
}
