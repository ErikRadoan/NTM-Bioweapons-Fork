package com.hbm.extprop.pathogen.types.virus;

import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenData;
import com.hbm.extprop.pathogen.component.*;
import com.hbm.extprop.pathogen.component.symptom.*;

import java.util.Arrays;
import java.util.List;

/**
 * Modular flu pathogen using the new component-based symptom system.
 *
 * Symptoms:
 * - Vomiting (starts after incubation)
 * - Damage over time (starts later)
 * - Airborne transmission (active after incubation)
 */
public class PathogenFluModular extends Pathogen {

	private static final String FLU_DNA = "ATCGATCGATCGATCGATCG";

	// Timing constants (in ticks)
	private static final int INCUBATION_TIME = 20 * 10;    // 10 seconds incubation
	private static final int VOMIT_START = 20 * 5;         // Vomiting starts 5s after incubation
	private static final int DAMAGE_START = 20 * 10;       // Damage starts 10s after incubation

	public PathogenFluModular() {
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
	public String getPathogenId() {
		return "flu_modular";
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
		return 0.05F;
	}

	@Override
	public int getBiosaftyLevel() {
		return 2;
	}

	@Override
	public MicrobialType getMicrobialType() {
		return MicrobialType.VIRUS;
	}
}

