package com.hbm.extprop.pathogen;

import com.hbm.extprop.HbmLivingProps;
import com.hbm.extprop.pathogen.types.virus.PathogenFluModular;
import com.hbm.extprop.pathogen.types.virus.PathogenMeasles;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Registry for all pathogen types.
 * Allows pathogens to be created by their ID string.
 */
public class PathogenRegistry {

	private static final Map<String, Supplier<Pathogen>> PATHOGEN_FACTORIES = new HashMap<>();
	private static final Random rand = new Random();

	/**
	 * Register a pathogen type with its factory
	 */
	public static void register(String id, Supplier<Pathogen> factory) {
		PATHOGEN_FACTORIES.put(id, factory);
	}

	/**
	 * Create a pathogen instance from its ID
	 */
	public static Pathogen createPathogen(String id) {
		Supplier<Pathogen> factory = PATHOGEN_FACTORIES.get(id);
		return factory != null ? factory.get() : null;
	}

	/**
	 * Get all registered pathogen IDs
	 */
	public static java.util.Set<String> getAllPathogenIds() {
		return PATHOGEN_FACTORIES.keySet();
	}

	/**
	 * Check if a pathogen ID is registered
	 */
	public static boolean isRegistered(String id) {
		return PATHOGEN_FACTORIES.containsKey(id);
	}

	/**
	 * Initialize all pathogen types
	 */
	public static void init() {
		register("flu", PathogenFluModular::new);
		register("measles", PathogenMeasles::new);
		// Register more pathogens here as needed
	}

	/**
	 * Try to infect an entity when it spawns naturally.
	 * Checks all registered pathogens to see if this entity is a natural host.
	 */
	public static void tryInfectOnSpawn(EntityLivingBase entity) {
		String entityClassName = entity.getClass().getName();

		for(Supplier<Pathogen> factory : PATHOGEN_FACTORIES.values()) {
			Pathogen pathogen = factory.get();

			// Check if this entity is a natural host
			if(pathogen.getNaturalHosts().contains(entityClassName)) {
				// Roll for spawn infection based on rarity
				if(rand.nextFloat() < pathogen.getSpawnRarity()) {
					Pathogen newPathogen = factory.get();
					newPathogen.setAsymptomatic(true);
					HbmLivingProps.addPathogen(entity, newPathogen);
				}
			}
		}
	}

	/**
	 * Try contact transmission from attacker to victim
	 */
	public static void tryContactTransmission(EntityLivingBase attacker, EntityLivingBase victim) {
		List<Pathogen> pathogens = HbmLivingProps.getPathogens(attacker);

		for(Pathogen pathogen : pathogens) {
			// Roll for transmission
			if(rand.nextFloat() < pathogen.getTransmissibility()) {
				HbmLivingProps.tryInfect(victim, pathogen);
			}
		}
	}

	/**
	 * Try airborne transmission from infected entity to nearby entities
	 */
	public static void tryAirborneTransmission(EntityLivingBase infected) {
		List<Pathogen> pathogens = HbmLivingProps.getPathogens(infected);

		if(pathogens.isEmpty()) return;

		// For each pathogen, check transmission with its specific range
		for(Pathogen pathogen : pathogens) {
			// Get range based on pathogen durability (1-10 blocks)
			double range = pathogen.getAirborneRange();

			AxisAlignedBB aabb = AxisAlignedBB.getBoundingBox(
				infected.posX - range, infected.posY - range, infected.posZ - range,
				infected.posX + range, infected.posY + range, infected.posZ + range
			);

			List<EntityLivingBase> nearbyEntities = infected.worldObj.getEntitiesWithinAABB(
				EntityLivingBase.class, aabb
			);

			for(EntityLivingBase nearby : nearbyEntities) {
				if(nearby == infected) continue; // Don't infect self

				// Roll for airborne transmission
				if(rand.nextFloat() < pathogen.getAirborneRate()) {
					HbmLivingProps.tryInfect(nearby, pathogen);
				}
			}
		}
	}
}

