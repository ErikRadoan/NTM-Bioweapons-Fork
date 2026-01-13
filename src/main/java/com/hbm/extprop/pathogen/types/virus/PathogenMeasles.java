package com.hbm.extprop.pathogen.types.virus;

import com.hbm.extprop.pathogen.IVisualPathogen;
import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenData;
import com.hbm.extprop.pathogen.component.*;
import com.hbm.extprop.pathogen.component.symptom.*;
import com.hbm.render.util.RashRenderer;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.EntityLivingBase;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Measles - A highly contagious viral infection with characteristic spreading red rash.
 * Uses the component-based symptom system.
 */
public class PathogenMeasles extends Pathogen implements IVisualPathogen {

	// Timing constants
	private static final int INCUBATION_TIME = 20 * 60;      // 1 minute incubation
	private static final int PRODROMAL_START = 0;            // Prodromal symptoms start at incubation end
	private static final int RASH_START = 20 * 60;           // Rash appears 1 minute after incubation

	public PathogenMeasles() {
		super();
	}

	@Override
	protected PathogenData createDefaultData() {
		PathogenData data = new PathogenData();

		// Core components
		data.add(new DNAComponent("AGCTTAGCGCTAGCGATCGAT"));
		data.add(new IncubationComponent(INCUBATION_TIME, 20 * 30, 20 * 60 * 3)); // 30s to 3min
		data.add(new DurabilityComponent(7.5F, 5.0F, 10.0F));
		data.add(new GrowthRateComponent(50.0F, 20.0F, 80.0F));

		// Transmission
		data.add(new TransmissibilityComponent(75.0F, 50.0F, 90.0F));
		data.add(new AirborneComponent(60.0F, 40.0F, 80.0F, PRODROMAL_START, 0, 20 * 60));

		// Symptoms
		// Prodromal phase - weakness, slowness
		data.add(PotionSymptomComponent.weakness(PRODROMAL_START, 0, 20 * 60));
		data.add(PotionSymptomComponent.slowness(PRODROMAL_START + 20 * 20, 0, 20 * 60));

		// Rash
		data.add(RashSymptomComponent.measlesRash(RASH_START, 20 * 30, 20 * 60 * 2));

		return data;
	}

	// ==================== Visual Effects ====================

	@Override
	@SideOnly(Side.CLIENT)
	public RashRenderer.RashTexture getRashTexture(EntityLivingBase entity, int infectedTime) {
		Optional<RashSymptomComponent> rashOpt = data.get(RashSymptomComponent.class);
		if (!rashOpt.isPresent()) return null;

		RashSymptomComponent rash = rashOpt.get();
		long seed = entity.getEntityId() + 12345L;
		return RashRenderer.getOrCreateRash(seed, rash.getColor1(), rash.getColor2(), rash.getMaxSpots());
	}

	@Override
	@SideOnly(Side.CLIENT)
	public float getRashProgress(EntityLivingBase entity, int infectedTime) {
		Optional<RashSymptomComponent> rashOpt = data.get(RashSymptomComponent.class);
		if (!rashOpt.isPresent()) return 0;

		RashSymptomComponent rash = rashOpt.get();
		int incubation = getIncubationTime();

		if (!rash.isActive(infectedTime, incubation)) return 0;

		int ticksSinceActive = rash.getTicksSinceActive(infectedTime, incubation);
		return rash.getRashProgress(ticksSinceActive);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean shouldRenderRash(EntityLivingBase entity, int infectedTime) {
		Optional<RashSymptomComponent> rashOpt = data.get(RashSymptomComponent.class);
		if (!rashOpt.isPresent()) return false;

		return rashOpt.get().isActive(infectedTime, getIncubationTime());
	}

	// ==================== Pathogen Info ====================

	@Override
	public String getPathogenId() {
		return "measles";
	}

	@Override
	public List<String> getNaturalHosts() {
		return Arrays.asList();
	}

	@Override
	public float getSpawnRarity() {
		return 0.0F;
	}

	@Override
	public int getBiosaftyLevel() {
		return 3;
	}

	@Override
	public MicrobialType getMicrobialType() {
		return MicrobialType.VIRUS;
	}
}

