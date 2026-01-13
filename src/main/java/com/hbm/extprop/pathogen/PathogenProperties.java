package com.hbm.extprop.pathogen;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Random;

/**
 * Properties subclass for pathogens that can be mutated.
 * Contains DNA sequence, transmissibility, airborne rate, and durability with min/max ranges.
 * All values are on 0-100 scale, with non-linear conversion to actual probabilities.
 */
public class PathogenProperties {

	private String dna;
	private float transmissibility; // 0-100 scale
	private float airborneRate; // 0-100 scale
	private float durability; // 0-100 scale

	// Min/Max ranges for mutations (pathogen-specific, 0-100 scale)
	private float minTransmissibility;
	private float maxTransmissibility;
	private float minAirborneRate;
	private float maxAirborneRate;
	private float minDurability;
	private float maxDurability;

	private static final Random rand = new Random();

	public PathogenProperties(String dna, float transmissibility, float airborneRate, float durability,
	                          float minTransmissibility, float maxTransmissibility,
	                          float minAirborneRate, float maxAirborneRate,
	                          float minDurability, float maxDurability) {
		this.dna = dna;
		this.transmissibility = clamp(transmissibility, minTransmissibility, maxTransmissibility);
		this.airborneRate = clamp(airborneRate, minAirborneRate, maxAirborneRate);
		this.durability = clamp(durability, minDurability, maxDurability);

		this.minTransmissibility = minTransmissibility;
		this.maxTransmissibility = maxTransmissibility;
		this.minAirborneRate = minAirborneRate;
		this.maxAirborneRate = maxAirborneRate;
		this.minDurability = minDurability;
		this.maxDurability = maxDurability;
	}

	/**
	 * Gets the DNA sequence
	 */
	public String getDna() {
		return dna;
	}

	/**
	 * Gets the raw transmissibility value (0-100 scale)
	 */
	public float getTransmissibility() {
		return transmissibility;
	}

	/**
	 * Converts transmissibility (0-100) to actual probability (0.0-1.0) using logarithmic function.
	 * This allows values above 10 to still be meaningful with diminishing returns.
	 * Formula: probability = log10(value + 1) / log10(101)
	 */
	public float getTransmissibilityProbability() {
		return (float)(Math.log10(transmissibility + 1.0) / Math.log10(101.0));
	}

	/**
	 * Gets the raw airborne rate value (0-100 scale)
	 */
	public float getAirborneRate() {
		return airborneRate;
	}

	/**
	 * Converts airborne rate (0-100) to actual probability (0.0-1.0) using logarithmic function.
	 * This allows values above 10 to still be meaningful with diminishing returns.
	 * Formula: probability = log10(value + 1) / log10(101)
	 */
	public float getAirborneRateProbability() {
		return (float)(Math.log10(airborneRate + 1.0) / Math.log10(101.0));
	}

	/**
	 * Gets the raw durability value (0-100 scale)
	 */
	public float getDurability() {
		return durability;
	}

	/**
	 * Calculates the airborne transmission range in blocks based on durability.
	 * Range: 1 block at durability 0, 10 blocks at durability 100
	 */
	public double getAirborneRange() {
		return 1.0 + (durability / 100.0 * 9.0);
	}

	/**
	 * Mutates the pathogen properties based on radiation strength.
	 * Uses logarithmic scaling for more realistic mutation behavior.
	 * Min/Max values act as hard caps - mutations are clamped to these boundaries.
	 * All property values are on 0-100 scale.
	 * @param strength The mutation strength from radiation (1-10, based on RAD/s)
	 * @return true if the pathogen survived mutation, false if it died
	 */
	public boolean mutate(int strength) {
		// Logarithmic scaling for mutation strength (1-10 -> 0.1 to 1.0)
		// log10(strength + 1) / log10(11) gives smooth curve from 0 to 1
		float strengthFactor = (float)(Math.log10(strength + 1) / Math.log10(11));

		// Logarithmic durability factor for death chance (0-100 scale)
		// Higher durability = exponentially lower death chance
		// log10((durability / 100) * 9 + 1) / log10(10) creates smooth survival curve
		float normalizedDurability = durability / 100.0F; // Convert to 0-1 range
		float durabilityFactor = (float)(Math.log10(normalizedDurability * 9.0 + 1.0) / Math.log10(10));

		// Calculate death chance based on durability:
		// Base: 5% to 60% based on radiation strength (logarithmic)
		// Durability reduces this exponentially
		float baseDeathChance = 0.05F + (strengthFactor * 0.55F);
		float durabilityReduction = durabilityFactor; // 0.0 at dur 0, 1.0 at dur 100
		float finalDeathChance = baseDeathChance * (1.0F - durabilityReduction);

		if(rand.nextFloat() < finalDeathChance) {
			return false; // Pathogen died during mutation
		}

		// Calculate mutation change based ONLY on radiation strength and durability
		// Not influenced by min/max values - those are just hard caps
		// Stronger radiation = bigger mutations (logarithmic)
		// Higher durability = more stable (less mutation)
		float maxChange = strengthFactor * 15.0F * (1.0F - durabilityFactor * 0.5F);
		// At max strength (10), low durability (0): up to 15 points change
		// At max strength (10), high durability (100): up to 7.5 points change

		// Mutate transmissibility - clamp to min/max as hard caps
		float transmissibilityChange = (rand.nextFloat() * 2.0F - 1.0F) * maxChange;
		float newTransmissibility = this.transmissibility + transmissibilityChange;
		this.transmissibility = clamp(newTransmissibility, minTransmissibility, maxTransmissibility);

		// Mutate airborne rate - clamp to min/max as hard caps
		float airborneChange = (rand.nextFloat() * 2.0F - 1.0F) * maxChange;
		float newAirborne = this.airborneRate + airborneChange;
		this.airborneRate = clamp(newAirborne, minAirborneRate, maxAirborneRate);

		// Mutate durability - clamp to min/max as hard caps
		float durabilityChange = (rand.nextFloat() * 2.0F - 1.0F) * maxChange;
		float newDurability = this.durability + durabilityChange;
		this.durability = clamp(newDurability, minDurability, maxDurability);

		// Mutate DNA (change random characters)
		// More strength = more DNA mutations (logarithmic)
		if(dna != null && !dna.isEmpty()) {
			int mutationCount = Math.max(1, (int)(strengthFactor * 5)); // 1 to 5 mutations
			StringBuilder mutatedDNA = new StringBuilder(dna);

			for(int i = 0; i < mutationCount; i++) {
				int pos = rand.nextInt(dna.length());
				char[] bases = {'A', 'T', 'G', 'C'};
				mutatedDNA.setCharAt(pos, bases[rand.nextInt(bases.length)]);
			}

			this.dna = mutatedDNA.toString();
		}

		return true; // Pathogen survived
	}

	/**
	 * Clamps a value between min and max
	 */
	private static float clamp(float value, float min, float max) {
		if(value < min) return min;
		if(value > max) return max;
		return value;
	}

	/**
	 * Serialize properties to NBT
	 */
	public void save(NBTTagCompound nbt) {
		nbt.setString("dna", this.dna);
		nbt.setFloat("transmissibility", this.transmissibility);
		nbt.setFloat("airborneRate", this.airborneRate);
		nbt.setFloat("durability", this.durability);

		// Save min/max ranges
		nbt.setFloat("minTransmissibility", this.minTransmissibility);
		nbt.setFloat("maxTransmissibility", this.maxTransmissibility);
		nbt.setFloat("minAirborneRate", this.minAirborneRate);
		nbt.setFloat("maxAirborneRate", this.maxAirborneRate);
		nbt.setFloat("minDurability", this.minDurability);
		nbt.setFloat("maxDurability", this.maxDurability);
	}

	/**
	 * Load properties from NBT
	 */
	public static PathogenProperties load(NBTTagCompound nbt) {
		String dna = nbt.getString("dna");
		float transmissibility = nbt.getFloat("transmissibility");
		float airborneRate = nbt.getFloat("airborneRate");
		float durability = nbt.getFloat("durability");

		// Backward compatibility: if values are in old 0-1 scale, convert to 0-100
		if(transmissibility <= 1.0F && airborneRate <= 1.0F && durability <= 1.0F) {
			transmissibility *= 100.0F;
			airborneRate *= 100.0F;
			durability *= 100.0F;
		}

		// Load min/max ranges (with defaults for backward compatibility)
		float minTransmissibility = nbt.hasKey("minTransmissibility") ? nbt.getFloat("minTransmissibility") : 0.0F;
		float maxTransmissibility = nbt.hasKey("maxTransmissibility") ? nbt.getFloat("maxTransmissibility") : 100.0F;
		float minAirborneRate = nbt.hasKey("minAirborneRate") ? nbt.getFloat("minAirborneRate") : 0.0F;
		float maxAirborneRate = nbt.hasKey("maxAirborneRate") ? nbt.getFloat("maxAirborneRate") : 100.0F;
		float minDurability = nbt.hasKey("minDurability") ? nbt.getFloat("minDurability") : 0.0F;
		float maxDurability = nbt.hasKey("maxDurability") ? nbt.getFloat("maxDurability") : 100.0F;

		// Convert old 0-1 scale min/max to 0-100 if needed
		if(minTransmissibility <= 1.0F && maxTransmissibility <= 1.0F) {
			minTransmissibility *= 100.0F;
			maxTransmissibility *= 100.0F;
		}
		if(minAirborneRate <= 1.0F && maxAirborneRate <= 1.0F) {
			minAirborneRate *= 100.0F;
			maxAirborneRate *= 100.0F;
		}
		if(minDurability <= 1.0F && maxDurability <= 1.0F) {
			minDurability *= 100.0F;
			maxDurability *= 100.0F;
		}

		return new PathogenProperties(dna, transmissibility, airborneRate, durability,
		                              minTransmissibility, maxTransmissibility,
		                              minAirborneRate, maxAirborneRate,
		                              minDurability, maxDurability);
	}

	/**
	 * Serialize properties to ByteBuf
	 */
	public void serialize(ByteBuf buf) {
		byte[] dnaBytes = this.dna.getBytes();
		buf.writeInt(dnaBytes.length);
		buf.writeBytes(dnaBytes);
		buf.writeFloat(this.transmissibility);
		buf.writeFloat(this.airborneRate);
		buf.writeFloat(this.durability);

		// Serialize min/max ranges
		buf.writeFloat(this.minTransmissibility);
		buf.writeFloat(this.maxTransmissibility);
		buf.writeFloat(this.minAirborneRate);
		buf.writeFloat(this.maxAirborneRate);
		buf.writeFloat(this.minDurability);
		buf.writeFloat(this.maxDurability);
	}

	/**
	 * Deserialize properties from ByteBuf
	 */
	public static PathogenProperties deserialize(ByteBuf buf) {
		int dnaLength = buf.readInt();
		byte[] dnaBytes = new byte[dnaLength];
		buf.readBytes(dnaBytes);
		String dna = new String(dnaBytes);
		float transmissibility = buf.readFloat();
		float airborneRate = buf.readFloat();
		float durability = buf.readFloat();

		// Deserialize min/max ranges
		float minTransmissibility = buf.readFloat();
		float maxTransmissibility = buf.readFloat();
		float minAirborneRate = buf.readFloat();
		float maxAirborneRate = buf.readFloat();
		float minDurability = buf.readFloat();
		float maxDurability = buf.readFloat();

		return new PathogenProperties(dna, transmissibility, airborneRate, durability,
		                              minTransmissibility, maxTransmissibility,
		                              minAirborneRate, maxAirborneRate,
		                              minDurability, maxDurability);
	}

	/**
	 * Creates a copy of these properties
	 */
	public PathogenProperties copy() {
		return new PathogenProperties(this.dna, this.transmissibility, this.airborneRate, this.durability,
		                              this.minTransmissibility, this.maxTransmissibility,
		                              this.minAirborneRate, this.maxAirborneRate,
		                              this.minDurability, this.maxDurability);
	}
}

