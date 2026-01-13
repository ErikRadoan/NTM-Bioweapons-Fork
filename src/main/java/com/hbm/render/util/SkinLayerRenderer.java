package com.hbm.render.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Helper class for rendering custom overlays on player skins.
 * This is used to render visual pathogen symptoms like rashes, lesions, discoloration, etc.
 */
public class SkinLayerRenderer {

	/**
	 * Represents a single overlay that can be rendered on the player model
	 */
	public static class SkinOverlay {
		private final ResourceLocation texture;
		private final float alpha;
		private final int color; // RGB color to tint the overlay
		private final boolean glowing; // Whether this overlay should glow in the dark
		private final EnumBodyPart[] affectedParts; // Which body parts to render on

		public SkinOverlay(ResourceLocation texture, float alpha, int color, boolean glowing, EnumBodyPart... parts) {
			this.texture = texture;
			this.alpha = Math.max(0.0F, Math.min(1.0F, alpha));
			this.color = color;
			this.glowing = glowing;
			this.affectedParts = parts;
		}

		public SkinOverlay(ResourceLocation texture, float alpha, EnumBodyPart... parts) {
			this(texture, alpha, 0xFFFFFF, false, parts);
		}

		public ResourceLocation getTexture() {
			return texture;
		}

		public float getAlpha() {
			return alpha;
		}

		public int getColor() {
			return color;
		}

		public boolean isGlowing() {
			return glowing;
		}

		public EnumBodyPart[] getAffectedParts() {
			return affectedParts;
		}

		public boolean affectsPart(EnumBodyPart part) {
			for(EnumBodyPart p : affectedParts) {
				if(p == part) return true;
			}
			return false;
		}
	}

	/**
	 * Body parts that can have overlays rendered on them
	 */
	public enum EnumBodyPart {
		HEAD,
		BODY,
		RIGHT_ARM,
		LEFT_ARM,
		RIGHT_LEG,
		LEFT_LEG,
		ALL; // Special value meaning all parts

		public static EnumBodyPart[] getAllParts() {
			return new EnumBodyPart[]{HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG};
		}
	}

	/**
	 * Renders a list of overlays on the player model
	 * @param entity The entity to render on
	 * @param renderer The player renderer
	 * @param overlays List of overlays to render
	 * @param partialTicks Partial tick time for smooth animations
	 */
	public static void renderOverlays(EntityLivingBase entity, RenderPlayer renderer, List<SkinOverlay> overlays, float partialTicks) {
		if(overlays == null || overlays.isEmpty()) return;
		if(!(entity instanceof AbstractClientPlayer)) return;

		AbstractClientPlayer player = (AbstractClientPlayer) entity;
		ModelBiped model = renderer.modelBipedMain;

		for(SkinOverlay overlay : overlays) {
			renderOverlay(player, renderer, model, overlay, partialTicks);
		}
	}

	/**
	 * Renders a single overlay on the player model
	 */
	private static void renderOverlay(AbstractClientPlayer player, RenderPlayer renderer, ModelBiped model, SkinOverlay overlay, float partialTicks) {
		GL11.glPushMatrix();

		// Enable blending for transparency
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

		// Set up lighting based on whether the overlay should glow
		if(overlay.isGlowing()) {
			GL11.glDisable(GL11.GL_LIGHTING);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
		}

		// Bind the overlay texture
		Minecraft.getMinecraft().getTextureManager().bindTexture(overlay.getTexture());

		// Apply color tint
		float r = ((overlay.getColor() >> 16) & 0xFF) / 255.0F;
		float g = ((overlay.getColor() >> 8) & 0xFF) / 255.0F;
		float b = (overlay.getColor() & 0xFF) / 255.0F;
		GL11.glColor4f(r, g, b, overlay.getAlpha());

		// Render each affected body part
		for(EnumBodyPart part : EnumBodyPart.getAllParts()) {
			if(overlay.affectsPart(part) || overlay.affectsPart(EnumBodyPart.ALL)) {
				renderBodyPart(model, part);
			}
		}

		// Restore rendering state
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		if(overlay.isGlowing()) {
			GL11.glEnable(GL11.GL_LIGHTING);
		}
		GL11.glDisable(GL11.GL_BLEND);

		GL11.glPopMatrix();
	}

	/**
	 * Renders a specific body part of the model
	 */
	private static void renderBodyPart(ModelBiped model, EnumBodyPart part) {
		float scale = 0.0625F; // Standard Minecraft model scale

		switch(part) {
			case HEAD:
				model.bipedHead.render(scale);
				model.bipedHeadwear.render(scale);
				break;
			case BODY:
				model.bipedBody.render(scale);
				break;
			case RIGHT_ARM:
				model.bipedRightArm.render(scale);
				break;
			case LEFT_ARM:
				model.bipedLeftArm.render(scale);
				break;
			case RIGHT_LEG:
				model.bipedRightLeg.render(scale);
				break;
			case LEFT_LEG:
				model.bipedLeftLeg.render(scale);
				break;
		}
	}

	/**
	 * Helper class for generating procedural rash patterns
	 */
	public static class RashPattern {
		private final Random random;
		private final List<RashSpot> spots = new ArrayList<>();

		public RashPattern(long seed, int spotCount, EnumBodyPart... parts) {
			this.random = new Random(seed);
			generatePattern(spotCount, parts);
		}

		private void generatePattern(int spotCount, EnumBodyPart[] parts) {
			for(int i = 0; i < spotCount; i++) {
				EnumBodyPart part = parts[random.nextInt(parts.length)];
				float x = random.nextFloat();
				float y = random.nextFloat();
				float size = 0.1F + random.nextFloat() * 0.2F;
				spots.add(new RashSpot(part, x, y, size));
			}
		}

		public List<RashSpot> getSpots() {
			return spots;
		}

		public static class RashSpot {
			public final EnumBodyPart part;
			public final float x; // 0-1 normalized coordinates
			public final float y;
			public final float size;

			public RashSpot(EnumBodyPart part, float x, float y, float size) {
				this.part = part;
				this.x = x;
				this.y = y;
				this.size = size;
			}
		}
	}
}

