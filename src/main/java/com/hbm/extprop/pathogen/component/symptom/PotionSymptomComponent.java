package com.hbm.extprop.pathogen.component.symptom;

import com.hbm.extprop.pathogen.component.ISymptom;
import com.hbm.extprop.pathogen.component.MutationContext;
import com.hbm.extprop.pathogen.component.Mutatable;
import com.hbm.extprop.pathogen.component.PathogenComponent;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/**
 * Symptom component that applies a potion effect periodically.
 * Can be configured for different potions, durations, amplifiers, and intervals.
 */
public class PotionSymptomComponent implements PathogenComponent, ISymptom, Mutatable {

	private final int potionId;
	private final String symptomKey;
	private int startTime;
	private int minStartTime;
	private int maxStartTime;
	private int duration;         // Effect duration in ticks
	private int amplifier;        // Effect level (0 = I, 1 = II, etc.)
	private int interval;         // How often to apply (in ticks)
	private int maxAmplifier;     // Maximum amplifier through mutation

	public PotionSymptomComponent(String symptomKey, int potionId, int startTime, int minStartTime, int maxStartTime,
								  int duration, int amplifier, int maxAmplifier, int interval) {
		this.symptomKey = symptomKey;
		this.potionId = potionId;
		this.startTime = clamp(startTime, minStartTime, maxStartTime);
		this.minStartTime = minStartTime;
		this.maxStartTime = maxStartTime;
		this.duration = duration;
		this.amplifier = amplifier;
		this.maxAmplifier = maxAmplifier;
		this.interval = interval;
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

	public int getPotionId() {
		return potionId;
	}

	public int getDuration() {
		return duration;
	}

	public int getAmplifier() {
		return amplifier;
	}

	public int getInterval() {
		return interval;
	}

	@Override
	public void applySymptom(EntityLivingBase entity, int ticksSinceActive, int infectedTime) {
		if (entity.worldObj.isRemote) return;

		if (ticksSinceActive % interval == 0) {
			entity.addPotionEffect(new PotionEffect(potionId, duration, amplifier));
		}
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Mutate start time
		float maxChange = ctx.getMaxChange() * 10; // Scale for ticks
		int delta = (int)((ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange);
		this.startTime = clamp(startTime + delta, minStartTime, maxStartTime);

		// Small chance to increase amplifier
		if (ctx.random.nextFloat() < 0.1f * ctx.getStrengthFactor() && amplifier < maxAmplifier) {
			amplifier++;
		}

		// Small chance to decrease interval (more frequent)
		if (ctx.random.nextFloat() < 0.05f * ctx.getStrengthFactor() && interval > 10) {
			interval = Math.max(10, interval - 5);
		}
	}

	@Override
	public String getKey() {
		return symptomKey;
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return this.getClass();
	}

	@Override
	public PathogenComponent copy() {
		return new PotionSymptomComponent(symptomKey, potionId, startTime, minStartTime, maxStartTime,
			duration, amplifier, maxAmplifier, interval);
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setString("symptomKey", symptomKey);
		nbt.setInteger("potionId", potionId);
		nbt.setInteger("startTime", startTime);
		nbt.setInteger("minStartTime", minStartTime);
		nbt.setInteger("maxStartTime", maxStartTime);
		nbt.setInteger("duration", duration);
		nbt.setInteger("amplifier", amplifier);
		nbt.setInteger("maxAmplifier", maxAmplifier);
		nbt.setInteger("interval", interval);
	}

	public static PotionSymptomComponent load(NBTTagCompound nbt) {
		return new PotionSymptomComponent(
			nbt.getString("symptomKey"),
			nbt.getInteger("potionId"),
			nbt.getInteger("startTime"),
			nbt.getInteger("minStartTime"),
			nbt.getInteger("maxStartTime"),
			nbt.getInteger("duration"),
			nbt.getInteger("amplifier"),
			nbt.getInteger("maxAmplifier"),
			nbt.getInteger("interval")
		);
	}

	@Override
	public void serialize(ByteBuf buf) {
		byte[] keyBytes = symptomKey.getBytes();
		buf.writeInt(keyBytes.length);
		buf.writeBytes(keyBytes);
		buf.writeInt(potionId);
		buf.writeInt(startTime);
		buf.writeInt(minStartTime);
		buf.writeInt(maxStartTime);
		buf.writeInt(duration);
		buf.writeInt(amplifier);
		buf.writeInt(maxAmplifier);
		buf.writeInt(interval);
	}

	public static PotionSymptomComponent deserialize(ByteBuf buf) {
		int keyLen = buf.readInt();
		byte[] keyBytes = new byte[keyLen];
		buf.readBytes(keyBytes);
		String key = new String(keyBytes);
		return new PotionSymptomComponent(
			key,
			buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(),
			buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()
		);
	}

	private static int clamp(int value, int min, int max) {
		if (value < min) return min;
		if (value > max) return max;
		return value;
	}

	// ==================== Factory methods for common symptoms ====================

	public static PotionSymptomComponent slowness(int startTime, int minStart, int maxStart) {
		return new PotionSymptomComponent("symptom_slowness", Potion.moveSlowdown.id,
			startTime, minStart, maxStart, 60, 0, 2, 40);
	}

	public static PotionSymptomComponent weakness(int startTime, int minStart, int maxStart) {
		return new PotionSymptomComponent("symptom_weakness", Potion.weakness.id,
			startTime, minStart, maxStart, 60, 0, 2, 40);
	}

	public static PotionSymptomComponent nausea(int startTime, int minStart, int maxStart) {
		return new PotionSymptomComponent("symptom_nausea", Potion.confusion.id,
			startTime, minStart, maxStart, 100, 0, 0, 100);
	}

	public static PotionSymptomComponent hunger(int startTime, int minStart, int maxStart) {
		return new PotionSymptomComponent("symptom_hunger", Potion.hunger.id,
			startTime, minStart, maxStart, 80, 0, 2, 60);
	}

	public static PotionSymptomComponent blindness(int startTime, int minStart, int maxStart) {
		return new PotionSymptomComponent("symptom_blindness", Potion.blindness.id,
			startTime, minStart, maxStart, 60, 0, 0, 40);
	}

	public static PotionSymptomComponent poison(int startTime, int minStart, int maxStart) {
		return new PotionSymptomComponent("symptom_poison", Potion.poison.id,
			startTime, minStart, maxStart, 40, 0, 1, 60);
	}

	public static PotionSymptomComponent wither(int startTime, int minStart, int maxStart) {
		return new PotionSymptomComponent("symptom_wither", Potion.wither.id,
			startTime, minStart, maxStart, 40, 0, 1, 80);
	}
}

