package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Component for fungal growth rate - determines how quickly the fungus grows,
 * reproduces, and spreads within a host. This affects the speed of disease
 * progression, symptom development, and visible effects like rashes.
 *
 * Growth rate is a property primarily relevant to fungi, but could apply to
 * bacteria or other rapidly multiplying organisms.
 */
public class GrowthRateComponent implements PathogenComponent, Mutatable {

	private float growthRate;    // Current growth rate (0-100 scale)
	private float maxGrowthRate;  // Maximum possible growth rate through mutation
	private float minGrowthRate;  // Minimum possible growth rate through mutation

	/**
	 * Create a growth rate component with specified values
	 * @param growthRate Current growth rate (0-100)
	 * @param maxGrowthRate Maximum possible value through mutation
	 * @param minGrowthRate Minimum possible value through mutation
	 */
	public GrowthRateComponent(float growthRate, float maxGrowthRate, float minGrowthRate) {
		this.growthRate = growthRate;
		this.maxGrowthRate = maxGrowthRate;
		this.minGrowthRate = minGrowthRate;
	}

	public float getGrowthRate() {
		return growthRate;
	}

	public void setGrowthRate(float rate) {
		this.growthRate = Math.max(minGrowthRate, Math.min(maxGrowthRate, rate));
	}

	public float getMaxGrowthRate() {
		return maxGrowthRate;
	}

	public float getMinGrowthRate() {
		return minGrowthRate;
	}

	/**
	 * Gets a multiplier for time-based effects based on growth rate.
	 * Higher growth rate = faster progression.
	 * @return Multiplier (e.g., 1.0 = normal speed, 2.0 = twice as fast)
	 */
	public float getProgressionMultiplier() {
		// Map 0-100 growth rate to 0.5x - 2.0x speed
		// 50 (average) = 1.0x, 0 = 0.5x, 100 = 2.0x
		return 0.5F + (growthRate / 100.0F) * 1.5F;
	}

	@Override
	public String getKey() {
		return "growth_rate";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return GrowthRateComponent.class;
	}

	@Override
	public PathogenComponent copy() {
		return new GrowthRateComponent(growthRate, maxGrowthRate, minGrowthRate);
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Mutation can increase or decrease growth rate
		float delta = (float)(ctx.random.nextDouble() * 2.0 - 1.0) * ctx.getStrengthFactor() * 5.0F;
		float newRate = growthRate + delta;

		// Clamp to min/max
		newRate = Math.max(minGrowthRate, Math.min(maxGrowthRate, newRate));

		this.growthRate = newRate;
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setFloat("growthRate", growthRate);
		nbt.setFloat("maxGrowthRate", maxGrowthRate);
		nbt.setFloat("minGrowthRate", minGrowthRate);
	}

	public static GrowthRateComponent load(NBTTagCompound nbt) {
		return new GrowthRateComponent(
			nbt.getFloat("growthRate"),
			nbt.getFloat("maxGrowthRate"),
			nbt.getFloat("minGrowthRate")
		);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeFloat(growthRate);
		buf.writeFloat(maxGrowthRate);
		buf.writeFloat(minGrowthRate);
	}

	public static GrowthRateComponent deserialize(ByteBuf buf) {
		return new GrowthRateComponent(
			buf.readFloat(),
			buf.readFloat(),
			buf.readFloat()
		);
	}
}

