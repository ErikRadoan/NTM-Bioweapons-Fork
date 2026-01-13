package com.hbm.extprop.pathogen;

import com.hbm.extprop.pathogen.component.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import java.util.List;
import java.util.Optional;

/**
 * Abstract base class for all pathogens that can infect living entities.
 * Uses a modular component-based system with symptoms that activate after incubation.
 */
public abstract class Pathogen {

	protected int infectedTime;
	protected boolean asymptomatic;
	protected PathogenData data;

	public Pathogen() {
		this.infectedTime = 0;
		this.asymptomatic = false;
		this.data = createDefaultData();

		if (this.data == null) {
			throw new IllegalStateException("Pathogen " + getClass().getSimpleName() + " must implement createDefaultData()");
		}
	}

	/**
	 * Creates default component data for this pathogen type.
	 * Must include an IncubationComponent for the symptom timing system to work.
	 */
	protected abstract PathogenData createDefaultData();

	public int getInfectedTime() {
		return infectedTime;
	}

	public void setInfectedTime(int time) {
		this.infectedTime = time;
	}

	public boolean isAsymptomatic() {
		return asymptomatic;
	}

	public void setAsymptomatic(boolean asymptomatic) {
		this.asymptomatic = asymptomatic;
	}

	public PathogenData getData() {
		return data;
	}

	public void setData(PathogenData data) {
		this.data = data;
	}

	public <T extends PathogenComponent> Optional<T> getComponent(Class<T> type) {
		return data != null ? data.get(type) : Optional.empty();
	}

	/**
	 * Gets the incubation time for this pathogen.
	 */
	public int getIncubationTime() {
		return data.getIncubationTime();
	}

	/**
	 * Checks if this infection has passed the incubation period.
	 */
	public boolean isPastIncubation() {
		return infectedTime >= getIncubationTime();
	}

	public void tick() {
		this.infectedTime++;
	}

	/**
	 * Apply symptoms to the infected entity based on infection progression.
	 * This default implementation uses the ISymptom component system.
	 * Override for custom behavior.
	 */
	public void applySymptoms(EntityLivingBase entity) {
		if (asymptomatic) return;

		int incubationTime = getIncubationTime();

		// Only apply symptoms after incubation
		if (infectedTime < incubationTime) return;

		// Get all symptom components and apply active ones
		List<ISymptom> symptoms = data.getSymptoms();
		for (ISymptom symptom : symptoms) {
			if (symptom.isActive(infectedTime, incubationTime)) {
				int ticksSinceActive = symptom.getTicksSinceActive(infectedTime, incubationTime);
				symptom.applySymptom(entity, ticksSinceActive, infectedTime);
			}
		}
	}

	/**
	 * Called when the pathogen is removed from an entity (cured, died, etc.)
	 * Override to clean up any state.
	 */
	public void onRemoved(EntityLivingBase entity) {
		// Default: no cleanup needed
	}

	/**
	 * Gets the unique identifier for this pathogen type.
	 */
	public abstract String getPathogenId();

	/**
	 * Gets the list of entity class names that can naturally spawn with this pathogen.
	 */
	public abstract List<String> getNaturalHosts();

	/**
	 * Gets the transmissibility rate for contact transmission.
	 */
	public float getTransmissibility() {
		return data.getTransmissibilityProbability();
	}

	/**
	 * Gets the airborne transmission rate per second.
	 * Only active after incubation + airborne component's start time.
	 */
	public float getAirborneRate() {
		Optional<AirborneComponent> airborne = data.get(AirborneComponent.class);
		if (!airborne.isPresent()) return 0;

		// Check if airborne is active
		int incubation = getIncubationTime();
		if (!airborne.get().isActive(infectedTime, incubation)) {
			return 0;
		}

		return airborne.get().getAirborneRateProbability();
	}

	/**
	 * Gets the airborne transmission range in blocks.
	 */
	public double getAirborneRange() {
		return data.getAirborneRange();
	}

	/**
	 * Gets the spawn rarity (0.0 to 1.0).
	 */
	public abstract float getSpawnRarity();

	/**
	 * Gets the biosafety level (1-5) for this pathogen.
	 */
	public abstract int getBiosaftyLevel();

	public void save(NBTTagCompound nbt, int index) {
		NBTTagCompound pathogenData = new NBTTagCompound();
		pathogenData.setString("id", getPathogenId());
		pathogenData.setInteger("infectedTime", this.infectedTime);
		pathogenData.setBoolean("asymptomatic", this.asymptomatic);

		NBTTagCompound dataTag = new NBTTagCompound();
		this.data.save(dataTag);
		pathogenData.setTag("data", dataTag);

		nbt.setTag("pathogen_" + index, pathogenData);
	}

	public static Pathogen load(NBTTagCompound nbt, int index) {
		NBTTagCompound pathogenData = nbt.getCompoundTag("pathogen_" + index);
		String id = pathogenData.getString("id");
		int infectedTime = pathogenData.getInteger("infectedTime");
		boolean asymptomatic = pathogenData.getBoolean("asymptomatic");

		Pathogen pathogen = PathogenRegistry.createPathogen(id);
		if (pathogen != null) {
			pathogen.setInfectedTime(infectedTime);
			pathogen.setAsymptomatic(asymptomatic);

			if (pathogenData.hasKey("data")) {
				NBTTagCompound dataTag = pathogenData.getCompoundTag("data");
				pathogen.setData(PathogenData.load(dataTag));
			}
		}
		return pathogen;
	}

	public void serialize(ByteBuf buf) {
		byte[] idBytes = getPathogenId().getBytes();
		buf.writeInt(idBytes.length);
		buf.writeBytes(idBytes);
		buf.writeInt(this.infectedTime);
		buf.writeBoolean(this.asymptomatic);
		this.data.serialize(buf);
	}

	public static Pathogen deserialize(ByteBuf buf) {
		int idLength = buf.readInt();
		byte[] idBytes = new byte[idLength];
		buf.readBytes(idBytes);
		String id = new String(idBytes);

		int infectedTime = buf.readInt();
		boolean asymptomatic = buf.readBoolean();

		Pathogen pathogen = PathogenRegistry.createPathogen(id);
		if (pathogen != null) {
			pathogen.setInfectedTime(infectedTime);
			pathogen.setAsymptomatic(asymptomatic);
			pathogen.setData(PathogenData.deserialize(buf));
		}
		return pathogen;
	}

	public enum MicrobialType {
		BACTERIA,
		VIRUS,
		FUNGUS,
		PARASITE,
		PROTOZOA,
		PRIONS
	}

	/**
	 * Gets the microbial type for this pathogen.
	 */
	public abstract MicrobialType getMicrobialType();
}

