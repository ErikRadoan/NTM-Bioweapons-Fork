package com.hbm.extprop.pathogen;

/**
 * Visual Effects Library for Pathogen Symptoms
 *
 * This document lists all available visual effects in the HBM mod that can be used
 * to create pathogen symptoms. Effects are spawned using AuxParticlePacketNT.
 *
 * ========================================
 * BASIC USAGE PATTERN
 * ========================================
 *
 * ```java
 * NBTTagCompound nbt = new NBTTagCompound();
 * nbt.setString("type", "effectType");
 * // ... set additional parameters ...
 * PacketThreading.createAllAroundThreadedPacket(
 *     new AuxParticlePacketNT(nbt, x, y, z),
 *     new TargetPoint(dimension, x, y, z, range)
 * );
 * ```
 *
 * ========================================
 * VOMIT EFFECTS
 * ========================================
 *
 * Standard vomit (green/brown particles)
 * --------------------------------------
 * nbt.setString("type", "vomit");
 * nbt.setString("mode", "normal");
 * nbt.setInteger("count", 15);
 * nbt.setInteger("entity", entity.getEntityId());
 *
 * Example: Flu, food poisoning, nausea
 *
 * Blood vomit (red particles)
 * ---------------------------
 * nbt.setString("type", "vomit");
 * nbt.setString("mode", "blood");
 * nbt.setInteger("count", 25);
 * nbt.setInteger("entity", entity.getEntityId());
 *
 * Example: Severe infections, internal bleeding, hemorrhagic fever
 *
 * Smoke cough (black smoke particles)
 * -----------------------------------
 * nbt.setString("type", "vomit");
 * nbt.setString("mode", "smoke");
 * nbt.setInteger("count", 50);
 * nbt.setInteger("entity", entity.getEntityId());
 *
 * Example: Lung disease, black lung, smoke inhalation
 *
 * Complete Example - Flu Vomiting:
 * --------------------------------
 * if(infectedTime >= VOMIT_START_TIME && canVomit(entity)) {
 *     int vomitTime = infectedTime - VOMIT_START_TIME;
 *     int vomitPeriod = 200;
 *     int randomOffset = entity.getEntityId() % 200;
 *
 *     if((vomitTime + randomOffset) % vomitPeriod < 20) {
 *         NBTTagCompound nbt = new NBTTagCompound();
 *         nbt.setString("type", "vomit");
 *         nbt.setString("mode", "normal");
 *         nbt.setInteger("count", 15);
 *         nbt.setInteger("entity", entity.getEntityId());
 *         PacketThreading.createAllAroundThreadedPacket(
 *             new AuxParticlePacketNT(nbt, 0, 0, 0),
 *             new TargetPoint(entity.dimension, entity.posX, entity.posY, entity.posZ, 25)
 *         );
 *
 *         if((vomitTime + randomOffset) % vomitPeriod == 1) {
 *             world.playSoundEffect(entity.posX, entity.posY, entity.posZ, "hbm:player.vomit", 1.0F, 1.0F);
 *             entity.addPotionEffect(new PotionEffect(Potion.hunger.id, 60, 19));
 *         }
 *     }
 * }
 *
 * ========================================
 * BLOODVOMIT (Knife Attack Effect)
 * ========================================
 *
 * nbt.setString("type", "bloodvomit");
 * nbt.setInteger("entity", entity.getEntityId());
 *
 * Example: Traumatic injuries, stabbing, severe blood loss
 * Note: This is the special effect used when stabbed with a knife
 *
 * ========================================
 * SWEAT EFFECTS
 * ========================================
 *
 * Generic sweat/particle emission from entity
 * -------------------------------------------
 * nbt.setString("type", "sweat");
 * nbt.setInteger("count", 1);
 * nbt.setInteger("block", Block.getIdFromBlock(Blocks.redstone_block));
 * nbt.setInteger("entity", entity.getEntityId());
 * nbt.setInteger("meta", 0); // Optional block metadata
 *
 * Block types commonly used:
 * - Blocks.redstone_block: Red particles (fever, radiation poisoning)
 * - Blocks.coal_block: Black particles (oil exposure, tar)
 * - Blocks.soul_sand: Gray particles (death, decay, necrosis)
 *
 * Examples:
 * - High fever: redstone_block particles
 * - Radiation sickness: redstone_block particles (see radiation effect below)
 * - Necrosis/decay: soul_sand particles
 * - Tar/oil exposure: coal_block particles
 *
 * Complete Example - Fever Sweat:
 * -------------------------------
 * if(entity.ticksExisted % 10 == 0) { // Every 0.5 seconds
 *     NBTTagCompound nbt = new NBTTagCompound();
 *     nbt.setString("type", "sweat");
 *     nbt.setInteger("count", 1);
 *     nbt.setInteger("block", Block.getIdFromBlock(Blocks.redstone_block));
 *     nbt.setInteger("entity", entity.getEntityId());
 *     PacketThreading.createAllAroundThreadedPacket(
 *         new AuxParticlePacketNT(nbt, 0, 0, 0),
 *         new TargetPoint(entity.dimension, entity.posX, entity.posY, entity.posZ, 25)
 *     );
 * }
 *
 * ========================================
 * RADIATION EFFECT (Player Only)
 * ========================================
 *
 * nbt.setString("type", "radiation");
 * nbt.setInteger("count", 4); // 1-4 based on severity
 *
 * Spawns cyan glowing particles around the player's view
 * Example: Radiation poisoning visual distortion
 * Note: Only works for EntityPlayer, uses client-side MainRegistry.proxy.effectNT()
 *
 * Usage:
 * if(entity instanceof EntityPlayer && radiation > 600) {
 *     NBTTagCompound nbt = new NBTTagCompound();
 *     nbt.setString("type", "radiation");
 *     nbt.setInteger("count", radiation > 900 ? 4 : radiation > 800 ? 2 : 1);
 *     MainRegistry.proxy.effectNT(nbt);
 * }
 *
 * ========================================
 * VANILLA PARTICLE EFFECTS
 * ========================================
 *
 * Extended vanilla particles (customizable)
 * -----------------------------------------
 * nbt.setString("type", "vanillaExt");
 * nbt.setString("name", "particleName"); // e.g., "reddust", "smoke", "flame"
 * nbt.setDouble("mX", motionX);
 * nbt.setDouble("mY", motionY);
 * nbt.setDouble("mZ", motionZ);
 *
 * Common particle names:
 * - "reddust": Red dust particles
 * - "smoke": Smoke particles
 * - "largesmoke": Large smoke
 * - "flame": Fire particles
 * - "portal": Purple portal particles
 * - "bubble": Water bubbles
 *
 * ========================================
 * ADVANCED VISUAL EFFECTS
 * ========================================
 *
 * Cooling Tower Smoke (Large plume effect)
 * ----------------------------------------
 * nbt.setString("type", "tower");
 * nbt.setFloat("lift", 0.05F); // Upward velocity
 * nbt.setFloat("base", 2.0F); // Starting scale
 * nbt.setFloat("max", 8.0F); // Maximum scale
 * nbt.setInteger("life", 200); // Duration in ticks
 * nbt.setInteger("color", 0xFFFFFF); // RGB color
 *
 * Example: Severe respiratory distress, chemical exposure
 *
 * Splash Effect (Liquid particles)
 * --------------------------------
 * nbt.setString("type", "splash");
 * nbt.setInteger("color", 0xFF0000); // RGB color
 *
 * Example: Bloody discharge, fluid expulsion
 *
 * Haze/Fog Effect
 * ---------------
 * nbt.setString("type", "haze");
 * // Creates mystical fog around location
 *
 * Example: Hallucinations, vision impairment
 *
 * Schrabidium Fog (Cyan glow)
 * ---------------------------
 * nbt.setString("type", "schrabfog");
 * // Cyan glowing fog effect
 *
 * Example: Exotic radiation, mutagenic exposure
 *
 * ========================================
 * SOUND EFFECTS
 * ========================================
 *
 * Vomit Sound
 * -----------
 * world.playSoundEffect(entity.posX, entity.posY, entity.posZ, "hbm:player.vomit", 1.0F, 1.0F);
 *
 * Cough Sound
 * -----------
 * world.playSoundEffect(entity.posX, entity.posY, entity.posZ, "hbm:player.cough", 1.0F, 1.0F);
 *
 * ========================================
 * POTION EFFECTS (Non-Visual)
 * ========================================
 *
 * These are used in conjunction with visual effects:
 *
 * Common effects:
 * - Potion.hunger: Hunger (used with vomiting)
 * - Potion.confusion: Nausea, disorientation
 * - Potion.weakness: Physical weakness
 * - Potion.moveSlowdown: Movement impairment
 * - Potion.poison: Poison damage
 * - Potion.blindness: Vision impairment
 * - Potion.wither: Wither effect (black hearts)
 *
 * Usage:
 * entity.addPotionEffect(new PotionEffect(Potion.hunger.id, duration, amplifier));
 *
 * ========================================
 * HELPER FUNCTIONS
 * ========================================
 *
 * Check if entity can vomit:
 * --------------------------
 * private boolean canVomit(EntityLivingBase entity) {
 *     return entity.worldObj != null && !entity.worldObj.isRemote;
 * }
 *
 * Periodic effect timing:
 * -----------------------
 * int randomOffset = entity.getEntityId() % period;
 * if((entity.ticksExisted + randomOffset) % period < duration) {
 *     // Effect active
 * }
 *
 * ========================================
 * EXAMPLE PATHOGEN IMPLEMENTATIONS
 * ========================================
 *
 * Hemorrhagic Fever:
 * ------------------
 * - Blood vomit (mode: "blood")
 * - Red sweat particles (redstone_block)
 * - Internal bleeding damage
 * - Sound: vomit
 *
 * Respiratory Disease:
 * -------------------
 * - Smoke cough (mode: "smoke")
 * - Large smoke plumes (type: "tower")
 * - Weakness and slowness
 * - Sound: cough
 *
 * Fungal Infection:
 * -----------------
 * - Gray sweat particles (soul_sand)
 * - Haze effect for spore dispersal
 * - Slow progressive damage
 * - No sound (silent growth)
 *
 * Radiation Sickness:
 * ------------------
 * - Red sweat particles (redstone_block)
 * - Radiation effect (cyan glow, player only)
 * - Vomit with blood at high levels
 * - Progressive damage
 *
 * Necrotic Infection:
 * ------------------
 * - Soul sand sweat particles
 * - Wither effect
 * - Bloodvomit
 * - Progressive tissue damage
 *
 * ========================================
 * PERFORMANCE CONSIDERATIONS
 * ========================================
 *
 * - Use particle counts wisely (5-25 typically)
 * - Space out periodic effects (200-600 tick intervals)
 * - Use randomOffset to desynchronize multiple entities
 * - Consider particle settings (particleSetting variable)
 * - Limit range for packet sending (25-50 blocks typical)
 * - Only spawn particles on server side (!world.isRemote)
 *
 * ========================================
 * BEST PRACTICES
 * ========================================
 *
 * 1. Always check !world.isRemote before spawning particles
 * 2. Use entity.getEntityId() for randomization to keep consistent per-entity
 * 3. Combine visual effects with sounds and potion effects
 * 4. Use periodic timing with randomOffset to avoid synchronization
 * 5. Scale effect intensity with disease progression
 * 6. Match particle colors to symptom type (red=blood, black=smoke, etc.)
 * 7. Test performance with multiple infected entities
 *
 */
public class VisualEffectsLibrary {
	// This is a documentation-only class
	// See examples above for usage
}

