package com.hbm.extprop.pathogen.component.symptom;

import com.hbm.extprop.pathogen.component.ISymptom;
import com.hbm.extprop.pathogen.component.MutationContext;
import com.hbm.extprop.pathogen.component.Mutatable;
import com.hbm.extprop.pathogen.component.PathogenComponent;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;

/**
 * Symptom component for damage over time.
 */
public class DamageSymptomComponent implements PathogenComponent, ISymptom, Mutatable {

	private int startTime;
	private int minStartTime;
	private int maxStartTime;
	private float damage;        // Damage per hit
	private float maxDamage;     // Max damage through mutation
	private int interval;        // Ticks between damage

	public DamageSymptomComponent(int startTime, int minStartTime, int maxStartTime,
								  float damage, float maxDamage, int interval) {
		this.startTime = clamp(startTime, minStartTime, maxStartTime);
		this.minStartTime = minStartTime;
		this.maxStartTime = maxStartTime;
		this.damage = damage;
		this.maxDamage = maxDamage;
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

	public float getDamage() {
		return damage;
	}

	public int getInterval() {
		return interval;
	}

	@Override
	public void applySymptom(EntityLivingBase entity, int ticksSinceActive, int infectedTime) {
		if (entity.worldObj.isRemote) return;

		if (ticksSinceActive % interval == 0) {
			entity.attackEntityFrom(DamageSource.magic, damage);
		}
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Mutate start time
		float maxChange = ctx.getMaxChange() * 10;
		int delta = (int)((ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange);
		this.startTime = clamp(startTime + delta, minStartTime, maxStartTime);

		// Chance to increase damage
		if (ctx.random.nextFloat() < 0.1f * ctx.getStrengthFactor() && damage < maxDamage) {
			damage = Math.min(maxDamage, damage + 0.5f);
		}

		// Chance to decrease interval
		if (ctx.random.nextFloat() < 0.05f * ctx.getStrengthFactor() && interval > 10) {
			interval = Math.max(10, interval - 5);
		}
	}

	@Override
	public String getKey() {
		return "symptom_damage";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return DamageSymptomComponent.class;
	}

	@Override
	public PathogenComponent copy() {
		return new DamageSymptomComponent(startTime, minStartTime, maxStartTime, damage, maxDamage, interval);
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setInteger("startTime", startTime);
		nbt.setInteger("minStartTime", minStartTime);
		nbt.setInteger("maxStartTime", maxStartTime);
		nbt.setFloat("damage", damage);
		nbt.setFloat("maxDamage", maxDamage);
		nbt.setInteger("interval", interval);
	}

	public static DamageSymptomComponent load(NBTTagCompound nbt) {
		return new DamageSymptomComponent(
			nbt.getInteger("startTime"),
			nbt.getInteger("minStartTime"),
			nbt.getInteger("maxStartTime"),
			nbt.getFloat("damage"),
			nbt.getFloat("maxDamage"),
			nbt.getInteger("interval")
		);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeInt(startTime);
		buf.writeInt(minStartTime);
		buf.writeInt(maxStartTime);
		buf.writeFloat(damage);
		buf.writeFloat(maxDamage);
		buf.writeInt(interval);
	}

	public static DamageSymptomComponent deserialize(ByteBuf buf) {
		return new DamageSymptomComponent(
			buf.readInt(), buf.readInt(), buf.readInt(),
			buf.readFloat(), buf.readFloat(), buf.readInt()
		);
	}

	private static int clamp(int value, int min, int max) {
		if (value < min) return min;
		if (value > max) return max;
		return value;
	}
}

