package com.hbm.items.machine;

import java.util.List;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

public class ItemFluidSyringe extends Item {

	protected IIcon emptyIcon;
	protected IIcon fullIcon;

	public ItemFluidSyringe() {
		this.setHasSubtypes(true);
		this.setMaxDamage(0);
		this.setMaxStackSize(1);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void getSubItems(Item item, CreativeTabs tabs, List list) {
		// Add empty syringe
		list.add(new ItemStack(item, 1, 0));

		// Add filled syringes for BLOOD and INFECTED_BLOOD
		FluidType[] order = Fluids.getInNiceOrder();
		for(int i = 1; i < order.length; ++i) {
			FluidType type = order[i];

			// Only add syringes for BLOOD and INFECTED_BLOOD
			if(type == Fluids.BLOOD || type == Fluids.INFECTED_BLOOD) {
				int id = type.getID();
				list.add(new ItemStack(item, 1, id));
			}
		}
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		if(stack.getItemDamage() == 0) {
			// Empty syringe - just return "Syringe" without (%s)
			String baseName = StatCollector.translateToLocal(this.getUnlocalizedName() + ".name").trim();
			// Remove (%s) if it exists in the translation
			baseName = baseName.replace(" (%s)", "").replace("(%s)", "");
			return baseName;
		}

		String fluidName = ("" + StatCollector.translateToLocal(Fluids.fromID(stack.getItemDamage()).getConditionalName())).trim();
		String containerName = ("" + StatCollector.translateToLocalFormatted(this.getUnlocalizedName() + ".name", fluidName)).trim();
		return containerName;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerIcons(IIconRegister register) {
		this.emptyIcon = register.registerIcon("hbm:syringe_empty");
		this.fullIcon = register.registerIcon("hbm:syringe_blood");
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIconFromDamage(int damage) {
		return damage == 0 ? this.emptyIcon : this.fullIcon;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public int getColorFromItemStack(ItemStack stack, int pass) {
		// No color tinting - all syringes use their base texture color
		return 16777215; // White (no tint)
	}

	@Override
	public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
		if(stack.getItemDamage() == 0) {
			list.add(EnumChatFormatting.GRAY + "Empty syringe");
		} else {
			FluidType type = Fluids.fromID(stack.getItemDamage());
			list.add(EnumChatFormatting.YELLOW + "Contains: 100mB of " + type.getLocalizedName());

			// Add dangerous warning for infected blood
			if(type == Fluids.INFECTED_BLOOD) {
				list.add(EnumChatFormatting.RED + "[Biohazard]");
			}
		}
	}
}

