package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Component for airborne transmission properties.
 * Implements ISymptom because airborne transmission only activates after incubation.
 * Typically used by viruses and bacteria.
 */
public class AirborneComponent implements PathogenComponent, ISymptom, Mutatable {

	private float airborneRate; // 0-100 scale
	private float minRate;
	private float maxRate;
	private int startTime;      // When airborne transmission starts (after incubation)
	private int minStartTime;
	private int maxStartTime;

	public AirborneComponent(float airborneRate, float minRate, float maxRate) {
		this(airborneRate, minRate, maxRate, 0, 0, 20 * 60); // Default: starts immediately, can delay up to 1 min
	}

	public AirborneComponent(float airborneRate, float minRate, float maxRate,
							 int startTime, int minStartTime, int maxStartTime) {
		this.airborneRate = clamp(airborneRate, minRate, maxRate);
		this.minRate = minRate;
		this.maxRate = maxRate;
		this.startTime = clampInt(startTime, minStartTime, maxStartTime);
		this.minStartTime = minStartTime;
		this.maxStartTime = maxStartTime;
	}

	public float getAirborneRate() {
		return airborneRate;
	}

	/**
	 * Converts airborne rate (0-100) to actual probability (0.0-1.0) using logarithmic function.
	 */
	public float getAirborneRateProbability() {
		return (float)(Math.log10(airborneRate + 1.0) / Math.log10(101.0));
	}

	@Override
	public int getStartTime() {
		return startTime;
	}

	@Override
	public void setStartTime(int startTime) {
		this.startTime = clampInt(startTime, minStartTime, maxStartTime);
	}

	@Override
	public int getMinStartTime() {
		return minStartTime;
	}

	@Override
	public int getMaxStartTime() {
		return maxStartTime;
	}

	@Override
	public void applySymptom(EntityLivingBase entity, int ticksSinceActive, int infectedTime) {
		// Airborne transmission is handled by the transmission system, not here
		// This method exists for ISymptom interface compliance
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Mutate airborne rate
		float maxChange = ctx.getMaxChange();
		float delta = (ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange;
		float newRate = this.airborneRate + delta;
		this.airborneRate = clamp(newRate, minRate, maxRate);

		// Mutate start time
		float timeChange = ctx.getMaxChange() * 10;
		int timeDelta = (int)((ctx.random.nextFloat() * 2.0F - 1.0F) * timeChange);
		this.startTime = clampInt(startTime + timeDelta, minStartTime, maxStartTime);
	}

	@Override
	public String getKey() {
		return "airborne";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return AirborneComponent.class;
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setFloat("airborneRate", this.airborneRate);
		nbt.setFloat("minRate", this.minRate);
		nbt.setFloat("maxRate", this.maxRate);
		nbt.setInteger("startTime", this.startTime);
		nbt.setInteger("minStartTime", this.minStartTime);
		nbt.setInteger("maxStartTime", this.maxStartTime);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeFloat(this.airborneRate);
		buf.writeFloat(this.minRate);
		buf.writeFloat(this.maxRate);
		buf.writeInt(this.startTime);
		buf.writeInt(this.minStartTime);
		buf.writeInt(this.maxStartTime);
	}

	@Override
	public PathogenComponent copy() {
		return new AirborneComponent(this.airborneRate, this.minRate, this.maxRate,
			this.startTime, this.minStartTime, this.maxStartTime);
	}

	public static AirborneComponent load(NBTTagCompound nbt) {
		float airborneRate = nbt.getFloat("airborneRate");
		float minRate = nbt.getFloat("minRate");
		float maxRate = nbt.getFloat("maxRate");

		// Backward compatibility: convert old 0-1 scale to 0-100
		if(airborneRate <= 1.0F && airborneRate > 0) airborneRate *= 100.0F;
		if(minRate <= 1.0F && minRate > 0) minRate *= 100.0F;
		if(maxRate <= 1.0F && maxRate > 0) maxRate *= 100.0F;

		int startTime = nbt.hasKey("startTime") ? nbt.getInteger("startTime") : 0;
		int minStartTime = nbt.hasKey("minStartTime") ? nbt.getInteger("minStartTime") : 0;
		int maxStartTime = nbt.hasKey("maxStartTime") ? nbt.getInteger("maxStartTime") : 20 * 60;

		return new AirborneComponent(airborneRate, minRate, maxRate, startTime, minStartTime, maxStartTime);
	}

	public static AirborneComponent deserialize(ByteBuf buf) {
		return new AirborneComponent(
			buf.readFloat(), buf.readFloat(), buf.readFloat(),
			buf.readInt(), buf.readInt(), buf.readInt()
		);
	}

	private static float clamp(float value, float min, float max) {
		if(value < min) return min;
		if(value > max) return max;
		return value;
	}

	private static int clampInt(int value, int min, int max) {
		if(value < min) return min;
		if(value > max) return max;
		return value;
	}
}

