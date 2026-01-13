package com.hbm.extprop.pathogen.component;

import net.minecraft.entity.EntityLivingBase;

/**
 * Interface for components that represent symptoms of a pathogen.
 * Symptoms are effects that manifest after the incubation period plus their own start time.
 *
 * Examples of symptoms:
 * - Potion effects (slowness, weakness, nausea)
 * - Damage over time
 * - Vomiting/particles
 * - Airborne transmission (spreads when symptomatic)
 * - Visual effects (rash, view distortion)
 *
 * Non-symptoms (don't implement this):
 * - Durability (environmental persistence)
 * - DNA (genetic material)
 * - Transmissibility (contact spread - happens regardless of symptoms)
 */
public interface ISymptom {

	/**
	 * Gets the start time offset for this symptom in ticks.
	 * The symptom activates at: incubation_time + start_time
	 * @return Start time offset in ticks (can be 0 for immediate after incubation)
	 */
	int getStartTime();

	/**
	 * Sets the start time offset for this symptom.
	 * @param startTime New start time in ticks
	 */
	void setStartTime(int startTime);

	/**
	 * Gets the minimum start time this symptom can mutate to.
	 */
	int getMinStartTime();

	/**
	 * Gets the maximum start time this symptom can mutate to.
	 */
	int getMaxStartTime();

	/**
	 * Applies this symptom's effects to the entity.
	 * Called every tick when the symptom is active (after incubation + start time).
	 *
	 * @param entity The infected entity
	 * @param ticksSinceActive How many ticks since this symptom became active
	 * @param infectedTime Total infection time
	 */
	void applySymptom(EntityLivingBase entity, int ticksSinceActive, int infectedTime);

	/**
	 * Checks if this symptom should be active at the given time.
	 * Default implementation checks if infectedTime >= incubationTime + startTime
	 *
	 * @param infectedTime Total ticks since infection
	 * @param incubationTime The pathogen's incubation time
	 * @return true if symptom should be applied
	 */
	default boolean isActive(int infectedTime, int incubationTime) {
		return infectedTime >= incubationTime + getStartTime();
	}

	/**
	 * Gets how many ticks this symptom has been active.
	 * @param infectedTime Total infection time
	 * @param incubationTime Pathogen incubation time
	 * @return Ticks since active, or 0 if not active
	 */
	default int getTicksSinceActive(int infectedTime, int incubationTime) {
		if (!isActive(infectedTime, incubationTime)) return 0;
		return infectedTime - (incubationTime + getStartTime());
	}
}

