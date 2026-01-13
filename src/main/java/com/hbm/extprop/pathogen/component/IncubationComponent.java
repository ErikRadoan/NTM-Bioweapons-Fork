package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Component for pathogen incubation time.
 * The incubation period is the time between infection and when symptoms start appearing.
 * After incubation, individual symptoms activate based on their own start times.
 */
public class IncubationComponent implements PathogenComponent, Mutatable {

	private int incubationTime;    // Current incubation time in ticks
	private int minIncubation;     // Minimum through mutation
	private int maxIncubation;     // Maximum through mutation

	/**
	 * Create an incubation component.
	 * @param incubationTime Current incubation time in ticks
	 * @param minIncubation Minimum possible through mutation
	 * @param maxIncubation Maximum possible through mutation
	 */
	public IncubationComponent(int incubationTime, int minIncubation, int maxIncubation) {
		this.incubationTime = clamp(incubationTime, minIncubation, maxIncubation);
		this.minIncubation = minIncubation;
		this.maxIncubation = maxIncubation;
	}

	public int getIncubationTime() {
		return incubationTime;
	}

	public void setIncubationTime(int time) {
		this.incubationTime = clamp(time, minIncubation, maxIncubation);
	}

	public int getMinIncubation() {
		return minIncubation;
	}

	public int getMaxIncubation() {
		return maxIncubation;
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Incubation time can increase or decrease
		// Higher radiation = bigger changes
		float maxChange = ctx.getMaxChange() * 20; // Scale for ticks (larger numbers)
		int delta = (int)((ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange);
		int newTime = this.incubationTime + delta;
		this.incubationTime = clamp(newTime, minIncubation, maxIncubation);
	}

	@Override
	public String getKey() {
		return "incubation";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return IncubationComponent.class;
	}

	@Override
	public PathogenComponent copy() {
		return new IncubationComponent(incubationTime, minIncubation, maxIncubation);
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setInteger("incubationTime", incubationTime);
		nbt.setInteger("minIncubation", minIncubation);
		nbt.setInteger("maxIncubation", maxIncubation);
	}

	public static IncubationComponent load(NBTTagCompound nbt) {
		return new IncubationComponent(
			nbt.getInteger("incubationTime"),
			nbt.getInteger("minIncubation"),
			nbt.getInteger("maxIncubation")
		);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeInt(incubationTime);
		buf.writeInt(minIncubation);
		buf.writeInt(maxIncubation);
	}

	public static IncubationComponent deserialize(ByteBuf buf) {
		return new IncubationComponent(buf.readInt(), buf.readInt(), buf.readInt());
	}

	private static int clamp(int value, int min, int max) {
		if (value < min) return min;
		if (value > max) return max;
		return value;
	}
}

