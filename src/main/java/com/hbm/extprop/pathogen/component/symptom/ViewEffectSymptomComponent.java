package com.hbm.extprop.pathogen.component.symptom;

import com.hbm.extprop.pathogen.component.ISymptom;
import com.hbm.extprop.pathogen.component.MutationContext;
import com.hbm.extprop.pathogen.component.Mutatable;
import com.hbm.extprop.pathogen.component.PathogenComponent;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Symptom component for view/camera effects like paranoia, tunnel vision, blindness.
 * Works with ViewEffects helper class to render screen effects.
 */
public class ViewEffectSymptomComponent implements PathogenComponent, ISymptom, Mutatable {

	public enum EffectType {
		PARANOIA,       // Gray vignette from edges
		TUNNEL_VISION,  // Black tunnel vision
		BLINDNESS,      // Progressive screen blackout
		HALLUCINATION,  // Color shifting, static
		FEVER,          // Warm tint + pulse
		BLOOD           // Red damage vignette
	}

	private EffectType effectType;
	private int startTime;
	private int minStartTime;
	private int maxStartTime;
	private int progressionDuration;  // How long to reach full intensity
	private float maxIntensity;       // Maximum intensity (0-1)

	public ViewEffectSymptomComponent(EffectType effectType, int startTime, int minStartTime, int maxStartTime,
									  int progressionDuration, float maxIntensity) {
		this.effectType = effectType;
		this.startTime = clamp(startTime, minStartTime, maxStartTime);
		this.minStartTime = minStartTime;
		this.maxStartTime = maxStartTime;
		this.progressionDuration = progressionDuration;
		this.maxIntensity = Math.min(1.0f, Math.max(0.0f, maxIntensity));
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

	public EffectType getEffectType() {
		return effectType;
	}

	public int getProgressionDuration() {
		return progressionDuration;
	}

	public float getMaxIntensity() {
		return maxIntensity;
	}

	/**
	 * Get the current intensity based on time since active.
	 */
	public float getIntensity(int ticksSinceActive) {
		if (ticksSinceActive <= 0) return 0;
		if (ticksSinceActive >= progressionDuration) return maxIntensity;
		return maxIntensity * ((float) ticksSinceActive / progressionDuration);
	}

	@Override
	public void applySymptom(EntityLivingBase entity, int ticksSinceActive, int infectedTime) {
		// View effects are rendered by the visual system, not applied here
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Mutate start time (can get worse faster)
		float maxChange = ctx.getMaxChange() * 10;
		int delta = (int)((ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange);
		this.startTime = clamp(startTime + delta, minStartTime, maxStartTime);

		// Chance to increase max intensity
		if (ctx.random.nextFloat() < 0.1f * ctx.getStrengthFactor() && maxIntensity < 1.0f) {
			maxIntensity = Math.min(1.0f, maxIntensity + 0.1f);
		}

		// Chance to decrease progression duration (faster onset)
		if (ctx.random.nextFloat() < 0.05f * ctx.getStrengthFactor() && progressionDuration > 20 * 30) {
			progressionDuration = Math.max(20 * 30, progressionDuration - 20 * 15);
		}
	}

	@Override
	public String getKey() {
		return "symptom_view_" + effectType.name().toLowerCase();
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return ViewEffectSymptomComponent.class;
	}

	@Override
	public PathogenComponent copy() {
		return new ViewEffectSymptomComponent(effectType, startTime, minStartTime, maxStartTime,
			progressionDuration, maxIntensity);
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setString("effectType", effectType.name());
		nbt.setInteger("startTime", startTime);
		nbt.setInteger("minStartTime", minStartTime);
		nbt.setInteger("maxStartTime", maxStartTime);
		nbt.setInteger("progressionDuration", progressionDuration);
		nbt.setFloat("maxIntensity", maxIntensity);
	}

	public static ViewEffectSymptomComponent load(NBTTagCompound nbt) {
		return new ViewEffectSymptomComponent(
			EffectType.valueOf(nbt.getString("effectType")),
			nbt.getInteger("startTime"),
			nbt.getInteger("minStartTime"),
			nbt.getInteger("maxStartTime"),
			nbt.getInteger("progressionDuration"),
			nbt.getFloat("maxIntensity")
		);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeInt(effectType.ordinal());
		buf.writeInt(startTime);
		buf.writeInt(minStartTime);
		buf.writeInt(maxStartTime);
		buf.writeInt(progressionDuration);
		buf.writeFloat(maxIntensity);
	}

	public static ViewEffectSymptomComponent deserialize(ByteBuf buf) {
		return new ViewEffectSymptomComponent(
			EffectType.values()[buf.readInt()],
			buf.readInt(), buf.readInt(), buf.readInt(),
			buf.readInt(), buf.readFloat()
		);
	}

	private static int clamp(int value, int min, int max) {
		if (value < min) return min;
		if (value > max) return max;
		return value;
	}

	// Factory methods for common effects

	public static ViewEffectSymptomComponent paranoia(int startTime, int minStart, int maxStart) {
		return new ViewEffectSymptomComponent(EffectType.PARANOIA, startTime, minStart, maxStart,
			20 * 60 * 2, 0.7f);
	}

	public static ViewEffectSymptomComponent tunnelVision(int startTime, int minStart, int maxStart) {
		return new ViewEffectSymptomComponent(EffectType.TUNNEL_VISION, startTime, minStart, maxStart,
			20 * 60 * 3, 0.8f);
	}

	public static ViewEffectSymptomComponent blindness(int startTime, int minStart, int maxStart) {
		return new ViewEffectSymptomComponent(EffectType.BLINDNESS, startTime, minStart, maxStart,
			20 * 60 * 2, 1.0f);
	}

	public static ViewEffectSymptomComponent hallucination(int startTime, int minStart, int maxStart) {
		return new ViewEffectSymptomComponent(EffectType.HALLUCINATION, startTime, minStart, maxStart,
			20 * 60, 0.6f);
	}

	public static ViewEffectSymptomComponent fever(int startTime, int minStart, int maxStart) {
		return new ViewEffectSymptomComponent(EffectType.FEVER, startTime, minStart, maxStart,
			20 * 60, 0.5f);
	}
}

