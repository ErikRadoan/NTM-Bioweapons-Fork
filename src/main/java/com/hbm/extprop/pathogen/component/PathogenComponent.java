package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Base interface for all pathogen components.
 * Components are modular traits that can be attached to pathogens (e.g., airborne, durability).
 * This allows different pathogen types to have different sets of properties.
 */
public interface PathogenComponent {

	/**
	 * Gets the unique key for this component type.
	 * Used for serialization and registration.
	 * @return Stable string key (e.g., "airborne", "durability", "dna")
	 */
	String getKey();

	/**
	 * Gets the class type of this component.
	 * Used as a map key for fast lookup.
	 * @return Component class
	 */
	Class<? extends PathogenComponent> getType();

	/**
	 * Saves this component's data to NBT.
	 * @param nbt NBT tag to write to
	 */
	void save(NBTTagCompound nbt);

	/**
	 * Serializes this component's data to a ByteBuf for network sync.
	 * @param buf Buffer to write to
	 */
	void serialize(ByteBuf buf);

	/**
	 * Creates a copy of this component.
	 * @return Deep copy of this component
	 */
	PathogenComponent copy();
}

