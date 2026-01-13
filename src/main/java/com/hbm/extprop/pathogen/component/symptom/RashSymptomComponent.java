package com.hbm.extprop.pathogen.component.symptom;

import com.hbm.extprop.pathogen.component.ISymptom;
import com.hbm.extprop.pathogen.component.MutationContext;
import com.hbm.extprop.pathogen.component.Mutatable;
import com.hbm.extprop.pathogen.component.PathogenComponent;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Symptom component for visible skin rash.
 * Works with the RashRenderer to display visual rash effects.
 */
public class RashSymptomComponent implements PathogenComponent, ISymptom, Mutatable {

	private int startTime;
	private int minStartTime;
	private int maxStartTime;
	private int spreadDuration;  // How long for rash to fully spread (ticks)
	private int color1;          // Primary rash color
	private int color2;          // Secondary rash color
	private int maxSpots;        // Maximum number of spots

	public RashSymptomComponent(int startTime, int minStartTime, int maxStartTime,
								int spreadDuration, int color1, int color2, int maxSpots) {
		this.startTime = clamp(startTime, minStartTime, maxStartTime);
		this.minStartTime = minStartTime;
		this.maxStartTime = maxStartTime;
		this.spreadDuration = spreadDuration;
		this.color1 = color1;
		this.color2 = color2;
		this.maxSpots = maxSpots;
	}

	@Override
	public int getStartTime() {
		return startTime;
	}

	@Override
	public void setStartTime(int startTime) {
		this.startTime = clamp(startTime, minStartTime, maxStartTime);
	}

	@Override
	public int getMinStartTime() {
		return minStartTime;
	}

	@Override
	public int getMaxStartTime() {
		return maxStartTime;
	}

	public int getSpreadDuration() {
		return spreadDuration;
	}

	public int getColor1() {
		return color1;
	}

	public int getColor2() {
		return color2;
	}

	public int getMaxSpots() {
		return maxSpots;
	}

	/**
	 * Get the rash progress (0-1) based on time since active.
	 */
	public float getRashProgress(int ticksSinceActive) {
		if (ticksSinceActive <= 0) return 0;
		if (ticksSinceActive >= spreadDuration) return 1;
		return (float) ticksSinceActive / spreadDuration;
	}

	@Override
	public void applySymptom(EntityLivingBase entity, int ticksSinceActive, int infectedTime) {
		// Rash rendering is handled by the visual system, not here
		// This component is queried by IVisualPathogen implementations
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Mutate start time
		float maxChange = ctx.getMaxChange() * 10;
		int delta = (int)((ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange);
		this.startTime = clamp(startTime + delta, minStartTime, maxStartTime);

		// Chance to increase severity (more spots, faster spread)
		if (ctx.random.nextFloat() < 0.1f * ctx.getStrengthFactor()) {
			maxSpots = Math.min(150, maxSpots + 10);
			spreadDuration = Math.max(20 * 30, spreadDuration - 20 * 10);
		}
	}

	@Override
	public String getKey() {
		return "symptom_rash";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return RashSymptomComponent.class;
	}

	@Override
	public PathogenComponent copy() {
		return new RashSymptomComponent(startTime, minStartTime, maxStartTime,
			spreadDuration, color1, color2, maxSpots);
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setInteger("startTime", startTime);
		nbt.setInteger("minStartTime", minStartTime);
		nbt.setInteger("maxStartTime", maxStartTime);
		nbt.setInteger("spreadDuration", spreadDuration);
		nbt.setInteger("color1", color1);
		nbt.setInteger("color2", color2);
		nbt.setInteger("maxSpots", maxSpots);
	}

	public static RashSymptomComponent load(NBTTagCompound nbt) {
		return new RashSymptomComponent(
			nbt.getInteger("startTime"),
			nbt.getInteger("minStartTime"),
			nbt.getInteger("maxStartTime"),
			nbt.getInteger("spreadDuration"),
			nbt.getInteger("color1"),
			nbt.getInteger("color2"),
			nbt.getInteger("maxSpots")
		);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeInt(startTime);
		buf.writeInt(minStartTime);
		buf.writeInt(maxStartTime);
		buf.writeInt(spreadDuration);
		buf.writeInt(color1);
		buf.writeInt(color2);
		buf.writeInt(maxSpots);
	}

	public static RashSymptomComponent deserialize(ByteBuf buf) {
		return new RashSymptomComponent(
			buf.readInt(), buf.readInt(), buf.readInt(),
			buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()
		);
	}

	private static int clamp(int value, int min, int max) {
		if (value < min) return min;
		if (value > max) return max;
		return value;
	}

	// Factory methods for common rash types

	public static RashSymptomComponent measlesRash(int startTime, int minStart, int maxStart) {
		return new RashSymptomComponent(startTime, minStart, maxStart,
			20 * 60 * 2, 0xFF6B6B, 0xCC3333, 100); // Red/pink, 2 min spread
	}

	public static RashSymptomComponent chickenpoxRash(int startTime, int minStart, int maxStart) {
		return new RashSymptomComponent(startTime, minStart, maxStart,
			20 * 60 * 3, 0xFFAAAA, 0xFF8888, 150); // Pink, 3 min spread
	}

	public static RashSymptomComponent plagueRash(int startTime, int minStart, int maxStart) {
		return new RashSymptomComponent(startTime, minStart, maxStart,
			20 * 60, 0x4B0082, 0x000000, 80); // Purple/black, 1 min spread
	}
}

