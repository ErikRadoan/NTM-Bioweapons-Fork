package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Component for durability properties.
 * Affects airborne range and mutation survival rate.
 */
public class DurabilityComponent implements PathogenComponent, Mutatable {

	private float durability; // 0-100 scale
	private float minDurability;
	private float maxDurability;

	public DurabilityComponent(float durability, float minDurability, float maxDurability) {
		this.durability = clamp(durability, minDurability, maxDurability);
		this.minDurability = minDurability;
		this.maxDurability = maxDurability;
	}

	public float getDurability() {
		return durability;
	}

	/**
	 * Gets the normalized durability factor (0.0-1.0) using logarithmic scaling.
	 * Used for calculating mutation death chance and stability.
	 */
	public float getDurabilityFactor() {
		float normalized = durability / 100.0F;
		return (float)(Math.log10(normalized * 9.0 + 1.0) / Math.log10(10));
	}

	/**
	 * Calculates the airborne transmission range in blocks based on durability.
	 * Range: 1 block at durability 0, 10 blocks at durability 100
	 */
	public double getAirborneRange() {
		return 1.0 + (durability / 100.0 * 9.0);
	}

	@Override
	public void mutate(MutationContext ctx) {
		float maxChange = ctx.getMaxChange();
		float delta = (ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange;
		float newDurability = this.durability + delta;
		this.durability = clamp(newDurability, minDurability, maxDurability);
	}

	@Override
	public String getKey() {
		return "durability";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return DurabilityComponent.class;
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setFloat("durability", this.durability);
		nbt.setFloat("minDurability", this.minDurability);
		nbt.setFloat("maxDurability", this.maxDurability);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeFloat(this.durability);
		buf.writeFloat(this.minDurability);
		buf.writeFloat(this.maxDurability);
	}

	@Override
	public PathogenComponent copy() {
		return new DurabilityComponent(this.durability, this.minDurability, this.maxDurability);
	}

	public static DurabilityComponent load(NBTTagCompound nbt) {
		float durability = nbt.getFloat("durability");
		float minDurability = nbt.getFloat("minDurability");
		float maxDurability = nbt.getFloat("maxDurability");

		// Backward compatibility: convert old 0-1 scale to 0-100
		if(durability <= 1.0F) durability *= 100.0F;
		if(minDurability <= 1.0F) minDurability *= 100.0F;
		if(maxDurability <= 1.0F) maxDurability *= 100.0F;

		return new DurabilityComponent(durability, minDurability, maxDurability);
	}

	public static DurabilityComponent deserialize(ByteBuf buf) {
		return new DurabilityComponent(buf.readFloat(), buf.readFloat(), buf.readFloat());
	}

	private static float clamp(float value, float min, float max) {
		if(value < min) return min;
		if(value > max) return max;
		return value;
	}
}

