package com.hbm.extprop.pathogen.types.parasite;

import com.hbm.extprop.pathogen.IVisualPathogen;
import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenData;
import com.hbm.extprop.pathogen.component.*;
import com.hbm.extprop.pathogen.component.symptom.*;
import com.hbm.render.util.RashRenderer;
import com.hbm.render.util.ViewEffects;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import java.util.*;

/**
 * Brain parasite that causes paranoia, hallucinations, and eventual blindness.
 * Uses the component-based symptom system with ViewEffects for visual symptoms.
 */
public class PathogenBrainParasite extends Pathogen implements IVisualPathogen {

	// Timing constants
	private static final int INCUBATION_TIME = 20 * 30;       // 30 seconds incubation
	private static final int PARANOIA_START = 0;              // Paranoia starts at incubation end
	private static final int HALLUCINATION_START = 20 * 60;   // 1 minute after incubation
	private static final int TUNNEL_START = 20 * 60 * 2;      // 2 minutes after incubation
	private static final int BLINDNESS_START = 20 * 60 * 4;   // 4 minutes after incubation

	// Track infected players for view effects
	private static final Map<Integer, PathogenBrainParasite> infectedPlayers = new HashMap<>();
	private static boolean eventRegistered = false;

	public PathogenBrainParasite() {
		super();
		registerEventHandler();
	}

	private static synchronized void registerEventHandler() {
		if (!eventRegistered) {
			MinecraftForge.EVENT_BUS.register(new ViewEffectHandler());
			eventRegistered = true;
		}
	}

	@Override
	protected PathogenData createDefaultData() {
		PathogenData data = new PathogenData();

		// Core components
		data.add(new DNAComponent("GCTAGCTAGCTAGCTAGCTA"));
		data.add(new IncubationComponent(INCUBATION_TIME, 20 * 15, 20 * 60 * 2)); // 15s to 2min
		data.add(new DurabilityComponent(9.0F, 7.0F, 10.0F));
		data.add(new GrowthRateComponent(40.0F, 30.0F, 60.0F));

		// Transmission - hard to transmit
		data.add(new TransmissibilityComponent(30.0F, 20.0F, 50.0F));

		// Potion symptoms
		data.add(PotionSymptomComponent.nausea(PARANOIA_START, 0, 20 * 60));
		data.add(PotionSymptomComponent.weakness(HALLUCINATION_START, 0, 20 * 60 * 2));
		data.add(PotionSymptomComponent.slowness(TUNNEL_START, 0, 20 * 60 * 3));

		// View effect symptoms
		data.add(ViewEffectSymptomComponent.paranoia(PARANOIA_START, 0, 20 * 60));
		data.add(ViewEffectSymptomComponent.hallucination(HALLUCINATION_START, 20 * 30, 20 * 60 * 2));
		data.add(ViewEffectSymptomComponent.tunnelVision(TUNNEL_START, 20 * 60, 20 * 60 * 3));
		data.add(ViewEffectSymptomComponent.blindness(BLINDNESS_START, 20 * 60 * 2, 20 * 60 * 5));

		return data;
	}

	@Override
	public void applySymptoms(EntityLivingBase entity) {
		super.applySymptoms(entity);

		// Track for view effects
		if (entity instanceof EntityPlayer && entity.worldObj.isRemote) {
			infectedPlayers.put(entity.getEntityId(), this);
		}
	}

	@Override
	public void onRemoved(EntityLivingBase entity) {
		super.onRemoved(entity);
		if (entity instanceof EntityPlayer) {
			infectedPlayers.remove(entity.getEntityId());
		}
	}

	// ==================== Visual Effects ====================

	@Override
	@SideOnly(Side.CLIENT)
	public RashRenderer.RashTexture getRashTexture(EntityLivingBase entity, int infectedTime) {
		return null; // No rash
	}

	@Override
	@SideOnly(Side.CLIENT)
	public float getRashProgress(EntityLivingBase entity, int infectedTime) {
		return 0;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean shouldRenderRash(EntityLivingBase entity, int infectedTime) {
		return false;
	}

	/**
	 * Gets the intensity of a view effect type for this pathogen.
	 */
	@SideOnly(Side.CLIENT)
	public float getViewEffectIntensity(ViewEffectSymptomComponent.EffectType type) {
		int incubation = getIncubationTime();

		for (PathogenComponent comp : data.getAllComponents()) {
			if (comp instanceof ViewEffectSymptomComponent) {
				ViewEffectSymptomComponent view = (ViewEffectSymptomComponent) comp;
				if (view.getEffectType() == type && view.isActive(infectedTime, incubation)) {
					int ticksSinceActive = view.getTicksSinceActive(infectedTime, incubation);
					return view.getIntensity(ticksSinceActive);
				}
			}
		}
		return 0;
	}

	// ==================== Event Handler ====================

	@SideOnly(Side.CLIENT)
	public static class ViewEffectHandler {

		@SubscribeEvent
		public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
			if (event.type != RenderGameOverlayEvent.ElementType.HELMET) return;

			Minecraft mc = Minecraft.getMinecraft();
			EntityPlayer player = mc.thePlayer;
			if (player == null) return;

			PathogenBrainParasite parasite = infectedPlayers.get(player.getEntityId());
			if (parasite == null) return;

			// Paranoia
			float paranoia = parasite.getViewEffectIntensity(ViewEffectSymptomComponent.EffectType.PARANOIA);
			if (paranoia > 0) {
				float pulsed = ViewEffects.pulse(paranoia, 0.2f, 0.3f);
				ViewEffects.renderParanoia(pulsed);
			}

			// Hallucination
			float hallucination = parasite.getViewEffectIntensity(ViewEffectSymptomComponent.EffectType.HALLUCINATION);
			if (hallucination > 0) {
				if (System.currentTimeMillis() % 3000 < 200) {
					ViewEffects.renderStaticLines(hallucination * 0.5f, 8, 100);
				}
				ViewEffects.renderEdgeDistortion(hallucination * 0.3f);
			}

			// Tunnel vision
			float tunnel = parasite.getViewEffectIntensity(ViewEffectSymptomComponent.EffectType.TUNNEL_VISION);
			if (tunnel > 0) {
				float pulsed = ViewEffects.pulse(tunnel, 0.15f, 0.5f);
				ViewEffects.renderTunnelVision(pulsed);
			}

			// Blindness
			float blindness = parasite.getViewEffectIntensity(ViewEffectSymptomComponent.EffectType.BLINDNESS);
			if (blindness > 0) {
				ViewEffects.renderScreenTint(0x000000, blindness * 0.95f);
				if (blindness > 0.3f) {
					ViewEffects.renderStaticLines(blindness * 0.3f, 15, 200);
				}
			}
		}
	}

	// ==================== Pathogen Info ====================

	@Override
	public String getPathogenId() {
		return "brain_parasite";
	}

	@Override
	public List<String> getNaturalHosts() {
		return Arrays.asList("zombie", "skeleton");
	}

	@Override
	public float getSpawnRarity() {
		return 0.0F;
	}

	@Override
	public int getBiosaftyLevel() {
		return 4;
	}

	@Override
	public MicrobialType getMicrobialType() {
		return MicrobialType.PARASITE;
	}
}

