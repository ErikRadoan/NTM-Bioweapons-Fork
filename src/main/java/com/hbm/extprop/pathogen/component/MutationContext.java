package com.hbm.extprop.pathogen.component;

import java.util.Random;

/**
 * Context object passed to components during mutation.
 * Contains all the information needed to calculate mutations.
 */
public class MutationContext {

	public final int radiationStrength; // 1-10 based on RAD/s
	public final Random random;
	public final float durabilityFactor; // 0.0-1.0, used for death chance and mutation stability

	public MutationContext(int radiationStrength, Random random, float durabilityFactor) {
		this.radiationStrength = radiationStrength;
		this.random = random;
		this.durabilityFactor = durabilityFactor;
	}

	/**
	 * Gets the logarithmic strength factor (0.0-1.0) based on radiation strength.
	 * Uses log10(strength + 1) / log10(11) for smooth scaling.
	 */
	public float getStrengthFactor() {
		return (float)(Math.log10(radiationStrength + 1) / Math.log10(11));
	}

	/**
	 * Calculates the maximum mutation change for a property based on strength and durability.
	 * Stronger radiation = bigger mutations, higher durability = more stability.
	 */
	public float getMaxChange() {
		float strengthFactor = getStrengthFactor();
		return strengthFactor * 15.0F * (1.0F - durabilityFactor * 0.5F);
	}
}

