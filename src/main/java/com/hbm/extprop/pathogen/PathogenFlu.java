package com.hbm.extprop.pathogen;

import com.hbm.extprop.pathogen.component.*;
import com.hbm.extprop.pathogen.component.symptom.*;
import com.hbm.handler.threading.PacketThreading;
import com.hbm.packet.toclient.AuxParticlePacketNT;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.List;

/**
 * Flu pathogen - causes vomiting and damage after infection progresses.
 * Starts vomiting after 300 ticks (15 seconds) and dealing damage after 400 ticks (20 seconds).
 * Natural hosts: Pigs and Chickens (asymptomatic carriers)
 */
public class PathogenFlu extends Pathogen {

	private static final int VOMIT_START_TIME = 300; // 15 seconds
	private static final int DAMAGE_START_TIME = 400; // 20 seconds
	private static final int DAMAGE_INTERVAL = 20; // 1 second
	private static final float DAMAGE_AMOUNT = 1.0F;

	// Static DNA sequence for flu pathogen
	private static final String FLU_DNA = "ATCGATCGATCGATCGATCG";

	// Timing constants (in ticks)
	private static final int INCUBATION_TIME = 20 * 10;    // 10 seconds incubation
	private static final int VOMIT_START = 20 * 5;         // Vomiting starts 5s after incubation
	private static final int DAMAGE_START = 20 * 10;       // Damage starts 10s after incubation

	public PathogenFlu() {
		super();
	}

	@Override
	protected PathogenData createDefaultData() {
		PathogenData data = new PathogenData();

		// Core components
		data.add(new DNAComponent(FLU_DNA));
		data.add(new IncubationComponent(INCUBATION_TIME, 20 * 5, 20 * 30)); // 5-30 seconds
		data.add(new DurabilityComponent(30.0F, 10.0F, 60.0F));

		// Transmission (transmissibility is always active, airborne is a symptom)
		data.add(new TransmissibilityComponent(5.0F, 2.0F, 50.0F));
		data.add(new AirborneComponent(5.0F, 1.0F, 50.0F, 0, 0, 20 * 60));

		// Symptoms
		data.add(new VomitSymptomComponent(VOMIT_START, 0, 20 * 30, 200, 20));
		data.add(new DamageSymptomComponent(DAMAGE_START, 20 * 5, 20 * 60, 1.0F, 3.0F, 20));

		return data;
	}

	@Override
	public MicrobialType getMicrobialType() {
		return MicrobialType.VIRUS;
	}

	@Override
	public String getPathogenId() {
		return "flu";
	}

	@Override
	public List<String> getNaturalHosts() {
		return Arrays.asList(
			"net.minecraft.entity.passive.EntityPig",
			"net.minecraft.entity.passive.EntityChicken"
		);
	}


	@Override
	public float getSpawnRarity() {
		return 0.05F; // 5% of natural hosts spawn infected
	}

	@Override
	public int getBiosaftyLevel() {
		return 2; // Flu is biosafety level 2 (moderate risk)
	}
}

