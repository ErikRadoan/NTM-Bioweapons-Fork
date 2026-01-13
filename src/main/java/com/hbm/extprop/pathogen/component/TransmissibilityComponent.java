package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Component for transmissibility (contact transmission) properties.
 * Used by most pathogen types.
 */
public class TransmissibilityComponent implements PathogenComponent, Mutatable {

	private float transmissibility; // 0-100 scale
	private float minTransmissibility;
	private float maxTransmissibility;

	public TransmissibilityComponent(float transmissibility, float minTransmissibility, float maxTransmissibility) {
		this.transmissibility = clamp(transmissibility, minTransmissibility, maxTransmissibility);
		this.minTransmissibility = minTransmissibility;
		this.maxTransmissibility = maxTransmissibility;
	}

	public float getTransmissibility() {
		return transmissibility;
	}

	/**
	 * Converts transmissibility (0-100) to actual probability (0.0-1.0) using logarithmic function.
	 */
	public float getTransmissibilityProbability() {
		return (float)(Math.log10(transmissibility + 1.0) / Math.log10(101.0));
	}

	@Override
	public void mutate(MutationContext ctx) {
		float maxChange = ctx.getMaxChange();
		float delta = (ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange;
		float newTransmissibility = this.transmissibility + delta;
		this.transmissibility = clamp(newTransmissibility, minTransmissibility, maxTransmissibility);
	}

	@Override
	public String getKey() {
		return "transmissibility";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return TransmissibilityComponent.class;
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setFloat("transmissibility", this.transmissibility);
		nbt.setFloat("minTransmissibility", this.minTransmissibility);
		nbt.setFloat("maxTransmissibility", this.maxTransmissibility);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeFloat(this.transmissibility);
		buf.writeFloat(this.minTransmissibility);
		buf.writeFloat(this.maxTransmissibility);
	}

	@Override
	public PathogenComponent copy() {
		return new TransmissibilityComponent(this.transmissibility, this.minTransmissibility, this.maxTransmissibility);
	}

	public static TransmissibilityComponent load(NBTTagCompound nbt) {
		float transmissibility = nbt.getFloat("transmissibility");
		float minTransmissibility = nbt.getFloat("minTransmissibility");
		float maxTransmissibility = nbt.getFloat("maxTransmissibility");

		// Backward compatibility: convert old 0-1 scale to 0-100
		if(transmissibility <= 1.0F) transmissibility *= 100.0F;
		if(minTransmissibility <= 1.0F) minTransmissibility *= 100.0F;
		if(maxTransmissibility <= 1.0F) maxTransmissibility *= 100.0F;

		return new TransmissibilityComponent(transmissibility, minTransmissibility, maxTransmissibility);
	}

	public static TransmissibilityComponent deserialize(ByteBuf buf) {
		return new TransmissibilityComponent(buf.readFloat(), buf.readFloat(), buf.readFloat());
	}

	private static float clamp(float value, float min, float max) {
		if(value < min) return min;
		if(value > max) return max;
		return value;
	}
}

