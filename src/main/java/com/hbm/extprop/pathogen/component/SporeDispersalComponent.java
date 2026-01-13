package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Component for fungal spore dispersal.
 * Used by fungi instead of airborne transmission.
 * Spores work differently from airborne viruses:
 * - Longer range but slower spread
 * - Can settle on surfaces
 * - Affected by humidity and temperature
 */
public class SporeDispersalComponent implements PathogenComponent, Mutatable {

	private float sporeProduction; // 0-100 scale, how many spores produced
	private float sporeRange; // 0-100 scale, how far spores can travel
	private float minProduction;
	private float maxProduction;
	private float minRange;
	private float maxRange;

	public SporeDispersalComponent(float sporeProduction, float sporeRange,
	                               float minProduction, float maxProduction,
	                               float minRange, float maxRange) {
		this.sporeProduction = clamp(sporeProduction, minProduction, maxProduction);
		this.sporeRange = clamp(sporeRange, minRange, maxRange);
		this.minProduction = minProduction;
		this.maxProduction = maxProduction;
		this.minRange = minRange;
		this.maxRange = maxRange;
	}

	public float getSporeProduction() {
		return sporeProduction;
	}

	public float getSporeRange() {
		return sporeRange;
	}

	/**
	 * Calculates the infection probability based on spore production.
	 */
	public float getInfectionProbability() {
		return (float)(Math.log10(sporeProduction + 1.0) / Math.log10(101.0));
	}

	/**
	 * Calculates the actual range in blocks based on spore range value.
	 * Fungi can have much larger ranges than viruses (up to 20 blocks).
	 */
	public double getEffectiveRange() {
		return 2.0 + (sporeRange / 100.0 * 18.0); // 2-20 blocks
	}

	@Override
	public void mutate(MutationContext ctx) {
		float maxChange = ctx.getMaxChange();

		// Mutate production
		float productionDelta = (ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange;
		this.sporeProduction = clamp(this.sporeProduction + productionDelta, minProduction, maxProduction);

		// Mutate range
		float rangeDelta = (ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange;
		this.sporeRange = clamp(this.sporeRange + rangeDelta, minRange, maxRange);
	}

	@Override
	public String getKey() {
		return "spore_dispersal";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return SporeDispersalComponent.class;
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setFloat("sporeProduction", this.sporeProduction);
		nbt.setFloat("sporeRange", this.sporeRange);
		nbt.setFloat("minProduction", this.minProduction);
		nbt.setFloat("maxProduction", this.maxProduction);
		nbt.setFloat("minRange", this.minRange);
		nbt.setFloat("maxRange", this.maxRange);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeFloat(this.sporeProduction);
		buf.writeFloat(this.sporeRange);
		buf.writeFloat(this.minProduction);
		buf.writeFloat(this.maxProduction);
		buf.writeFloat(this.minRange);
		buf.writeFloat(this.maxRange);
	}

	@Override
	public PathogenComponent copy() {
		return new SporeDispersalComponent(this.sporeProduction, this.sporeRange,
			this.minProduction, this.maxProduction, this.minRange, this.maxRange);
	}

	public static SporeDispersalComponent load(NBTTagCompound nbt) {
		return new SporeDispersalComponent(
			nbt.getFloat("sporeProduction"),
			nbt.getFloat("sporeRange"),
			nbt.getFloat("minProduction"),
			nbt.getFloat("maxProduction"),
			nbt.getFloat("minRange"),
			nbt.getFloat("maxRange")
		);
	}

	public static SporeDispersalComponent deserialize(ByteBuf buf) {
		return new SporeDispersalComponent(
			buf.readFloat(), buf.readFloat(),
			buf.readFloat(), buf.readFloat(),
			buf.readFloat(), buf.readFloat()
		);
	}

	private static float clamp(float value, float min, float max) {
		if(value < min) return min;
		if(value > max) return max;
		return value;
	}
}

