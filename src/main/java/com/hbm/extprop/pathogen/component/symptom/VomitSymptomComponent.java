package com.hbm.extprop.pathogen.component.symptom;

import com.hbm.extprop.pathogen.component.ISymptom;
import com.hbm.extprop.pathogen.component.MutationContext;
import com.hbm.extprop.pathogen.component.Mutatable;
import com.hbm.extprop.pathogen.component.PathogenComponent;
import com.hbm.handler.threading.PacketThreading;
import com.hbm.packet.toclient.AuxParticlePacketNT;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/**
 * Symptom component for vomiting effects.
 * Creates vomit particles and applies hunger effect.
 */
public class VomitSymptomComponent implements PathogenComponent, ISymptom, Mutatable {

	private int startTime;
	private int minStartTime;
	private int maxStartTime;
	private int interval;        // Ticks between vomit episodes
	private int vomitDuration;   // How long each vomit episode lasts (ticks)

	public VomitSymptomComponent(int startTime, int minStartTime, int maxStartTime, int interval, int vomitDuration) {
		this.startTime = clamp(startTime, minStartTime, maxStartTime);
		this.minStartTime = minStartTime;
		this.maxStartTime = maxStartTime;
		this.interval = interval;
		this.vomitDuration = vomitDuration;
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

	@Override
	public void applySymptom(EntityLivingBase entity, int ticksSinceActive, int infectedTime) {
		if (entity.worldObj == null) return;

		// Calculate vomit timing with entity-specific offset
		int randomOffset = entity.getEntityId() % interval;
		int cyclePosition = (ticksSinceActive + randomOffset) % interval;

		if (cyclePosition < vomitDuration) {
			// During vomiting
			if (!entity.worldObj.isRemote) {
				// Create vomit particle effect
				NBTTagCompound nbt = new NBTTagCompound();
				nbt.setString("type", "vomit");
				nbt.setString("mode", "normal");
				nbt.setInteger("count", 15);
				nbt.setInteger("entity", entity.getEntityId());
				PacketThreading.createAllAroundThreadedPacket(
					new AuxParticlePacketNT(nbt, 0, 0, 0),
					new TargetPoint(entity.dimension, entity.posX, entity.posY, entity.posZ, 25)
				);

				// Play sound and apply hunger at start of vomit
				if (cyclePosition == 1) {
					entity.worldObj.playSoundEffect(entity.posX, entity.posY, entity.posZ,
						"hbm:player.vomit", 1.0F, 1.0F);
					entity.addPotionEffect(new PotionEffect(Potion.hunger.id, 60, 19));
				}
			}
		}
	}

	@Override
	public void mutate(MutationContext ctx) {
		// Mutate start time
		float maxChange = ctx.getMaxChange() * 10;
		int delta = (int)((ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange);
		this.startTime = clamp(startTime + delta, minStartTime, maxStartTime);

		// Chance to decrease interval (more frequent vomiting)
		if (ctx.random.nextFloat() < 0.1f * ctx.getStrengthFactor() && interval > 50) {
			interval = Math.max(50, interval - 20);
		}
	}

	@Override
	public String getKey() {
		return "symptom_vomit";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return VomitSymptomComponent.class;
	}

	@Override
	public PathogenComponent copy() {
		return new VomitSymptomComponent(startTime, minStartTime, maxStartTime, interval, vomitDuration);
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setInteger("startTime", startTime);
		nbt.setInteger("minStartTime", minStartTime);
		nbt.setInteger("maxStartTime", maxStartTime);
		nbt.setInteger("interval", interval);
		nbt.setInteger("vomitDuration", vomitDuration);
	}

	public static VomitSymptomComponent load(NBTTagCompound nbt) {
		return new VomitSymptomComponent(
			nbt.getInteger("startTime"),
			nbt.getInteger("minStartTime"),
			nbt.getInteger("maxStartTime"),
			nbt.getInteger("interval"),
			nbt.getInteger("vomitDuration")
		);
	}

	@Override
	public void serialize(ByteBuf buf) {
		buf.writeInt(startTime);
		buf.writeInt(minStartTime);
		buf.writeInt(maxStartTime);
		buf.writeInt(interval);
		buf.writeInt(vomitDuration);
	}

	public static VomitSymptomComponent deserialize(ByteBuf buf) {
		return new VomitSymptomComponent(
			buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()
		);
	}

	private static int clamp(int value, int min, int max) {
		if (value < min) return min;
		if (value > max) return max;
		return value;
	}
}

