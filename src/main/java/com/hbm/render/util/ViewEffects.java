package com.hbm.render.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/**
 * Helper class for rendering screen-space visual effects on the player's camera view.
 * Used for pathogen symptoms, drug effects, radiation sickness, etc.
 */
public class ViewEffects {

	/**
	 * Renders a vignette effect (darkening at edges of screen)
	 * @param intensity How dark the vignette is (0-1)
	 * @param color RGB color of the vignette (e.g., 0x000000 for black, 0x808080 for gray)
	 * @param innerRadius How far from center the effect starts (0-1, 0=center, 1=edge)
	 */
	public static void renderVignette(float intensity, int color, float innerRadius) {
		if (intensity <= 0) return;

		Minecraft mc = Minecraft.getMinecraft();
		ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
		int width = res.getScaledWidth();
		int height = res.getScaledHeight();

		float r = ((color >> 16) & 0xFF) / 255f;
		float g = ((color >> 8) & 0xFF) / 255f;
		float b = (color & 0xFF) / 255f;

		GL11.glPushMatrix();
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glDisable(GL11.GL_ALPHA_TEST);

		Tessellator tess = Tessellator.instance;

		// Draw radial gradient using multiple quads
		int segments = 32;
		float cx = width / 2f;
		float cy = height / 2f;
		float maxRadius = (float) Math.sqrt(cx * cx + cy * cy) * 1.2f;

		for (int i = 0; i < segments; i++) {
			float angle1 = (float) (i * 2 * Math.PI / segments);
			float angle2 = (float) ((i + 1) * 2 * Math.PI / segments);

			float cos1 = (float) Math.cos(angle1);
			float sin1 = (float) Math.sin(angle1);
			float cos2 = (float) Math.cos(angle2);
			float sin2 = (float) Math.sin(angle2);

			// Inner edge (transparent)
			float ix1 = cx + cos1 * maxRadius * innerRadius;
			float iy1 = cy + sin1 * maxRadius * innerRadius;
			float ix2 = cx + cos2 * maxRadius * innerRadius;
			float iy2 = cy + sin2 * maxRadius * innerRadius;

			// Outer edge (colored)
			float ox1 = cx + cos1 * maxRadius;
			float oy1 = cy + sin1 * maxRadius;
			float ox2 = cx + cos2 * maxRadius;
			float oy2 = cy + sin2 * maxRadius;

			tess.startDrawingQuads();
			tess.setColorRGBA_F(r, g, b, 0);
			tess.addVertex(ix1, iy1, 0);
			tess.addVertex(ix2, iy2, 0);
			tess.setColorRGBA_F(r, g, b, intensity);
			tess.addVertex(ox2, oy2, 0);
			tess.addVertex(ox1, oy1, 0);
			tess.draw();
		}

		GL11.glPopAttrib();
		GL11.glPopMatrix();
	}

	/**
	 * Renders a paranoia effect - gray gradient creeping in from edges
	 * @param intensity How strong the effect is (0-1)
	 */
	public static void renderParanoia(float intensity) {
		renderVignette(intensity * 0.7f, 0x404040, 0.3f);
	}

	/**
	 * Renders edge darkening like tunnel vision
	 * @param intensity How strong the effect is (0-1)
	 */
	public static void renderTunnelVision(float intensity) {
		renderVignette(intensity * 0.9f, 0x000000, 0.2f);
	}

	/**
	 * Renders a red blood/damage vignette
	 * @param intensity How strong the effect is (0-1)
	 */
	public static void renderBloodVignette(float intensity) {
		renderVignette(intensity * 0.6f, 0x8B0000, 0.4f);
	}

	/**
	 * Renders a sickly green vignette (for poison/disease)
	 * @param intensity How strong the effect is (0-1)
	 */
	public static void renderSicknessVignette(float intensity) {
		renderVignette(intensity * 0.5f, 0x556B2F, 0.35f);
	}

	/**
	 * Renders a pulsing effect on top of another effect
	 * @param baseIntensity Base intensity
	 * @param pulseAmount How much it pulses (0-1)
	 * @param pulseSpeed Speed of pulse in Hz
	 * @return Pulsed intensity value
	 */
	public static float pulse(float baseIntensity, float pulseAmount, float pulseSpeed) {
		float pulse = (float) Math.sin(System.currentTimeMillis() * 0.001 * pulseSpeed * Math.PI * 2) * 0.5f + 0.5f;
		return baseIntensity * (1 - pulseAmount + pulse * pulseAmount);
	}

	/**
	 * Renders screen tint overlay
	 * @param color RGB color
	 * @param alpha Transparency (0-1)
	 */
	public static void renderScreenTint(int color, float alpha) {
		if (alpha <= 0) return;

		Minecraft mc = Minecraft.getMinecraft();
		ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
		int width = res.getScaledWidth();
		int height = res.getScaledHeight();

		float r = ((color >> 16) & 0xFF) / 255f;
		float g = ((color >> 8) & 0xFF) / 255f;
		float b = (color & 0xFF) / 255f;

		GL11.glPushMatrix();
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glDisable(GL11.GL_DEPTH_TEST);

		Tessellator tess = Tessellator.instance;
		tess.startDrawingQuads();
		tess.setColorRGBA_F(r, g, b, alpha);
		tess.addVertex(0, height, 0);
		tess.addVertex(width, height, 0);
		tess.addVertex(width, 0, 0);
		tess.addVertex(0, 0, 0);
		tess.draw();

		GL11.glPopAttrib();
		GL11.glPopMatrix();
	}

	/**
	 * Renders horizontal blur lines (like static/interference)
	 * @param intensity How visible the lines are (0-1)
	 * @param lineCount Number of lines
	 * @param speed How fast lines move
	 */
	public static void renderStaticLines(float intensity, int lineCount, float speed) {
		if (intensity <= 0) return;

		Minecraft mc = Minecraft.getMinecraft();
		ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
		int width = res.getScaledWidth();
		int height = res.getScaledHeight();

		GL11.glPushMatrix();
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glDisable(GL11.GL_DEPTH_TEST);

		Tessellator tess = Tessellator.instance;

		long time = System.currentTimeMillis();
		float offset = (time * speed * 0.001f) % 1f;

		for (int i = 0; i < lineCount; i++) {
			float y = ((i / (float) lineCount) + offset) % 1f * height;
			float lineAlpha = intensity * (0.3f + (float) Math.random() * 0.7f);

			tess.startDrawingQuads();
			tess.setColorRGBA_F(1, 1, 1, lineAlpha * 0.3f);
			tess.addVertex(0, y, 0);
			tess.addVertex(width, y, 0);
			tess.addVertex(width, y + 2, 0);
			tess.addVertex(0, y + 2, 0);
			tess.draw();
		}

		GL11.glPopAttrib();
		GL11.glPopMatrix();
	}

	/**
	 * Renders a chromatic aberration-like effect at screen edges
	 * Note: True chromatic aberration requires shaders, this is a simple approximation
	 * @param intensity How strong the effect is (0-1)
	 */
	public static void renderEdgeDistortion(float intensity) {
		if (intensity <= 0) return;

		// Render colored vignettes slightly offset to simulate chromatic aberration
		GL11.glPushMatrix();
		GL11.glTranslatef(-2 * intensity, 0, 0);
		renderVignette(intensity * 0.15f, 0xFF0000, 0.6f);
		GL11.glPopMatrix();

		GL11.glPushMatrix();
		GL11.glTranslatef(2 * intensity, 0, 0);
		renderVignette(intensity * 0.15f, 0x0000FF, 0.6f);
		GL11.glPopMatrix();
	}

	/**
	 * Renders a "drunk" wavy border effect
	 * @param intensity Effect strength (0-1)
	 * @param waveSpeed How fast the waves move
	 */
	public static void renderDrunkBorder(float intensity, float waveSpeed) {
		if (intensity <= 0) return;

		Minecraft mc = Minecraft.getMinecraft();
		ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
		int width = res.getScaledWidth();
		int height = res.getScaledHeight();

		GL11.glPushMatrix();
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glDisable(GL11.GL_DEPTH_TEST);

		Tessellator tess = Tessellator.instance;
		float time = System.currentTimeMillis() * 0.001f * waveSpeed;
		int segments = 50;
		float borderWidth = 30 * intensity;

		// Top border
		tess.startDrawingQuads();
		for (int i = 0; i < segments; i++) {
			float x1 = (i / (float) segments) * width;
			float x2 = ((i + 1) / (float) segments) * width;
			float wave1 = (float) Math.sin(time + i * 0.3f) * 10 * intensity;
			float wave2 = (float) Math.sin(time + (i + 1) * 0.3f) * 10 * intensity;

			tess.setColorRGBA_F(0, 0, 0, 0);
			tess.addVertex(x1, borderWidth + wave1, 0);
			tess.addVertex(x2, borderWidth + wave2, 0);
			tess.setColorRGBA_F(0, 0, 0, intensity * 0.7f);
			tess.addVertex(x2, 0, 0);
			tess.addVertex(x1, 0, 0);
		}
		tess.draw();

		// Bottom border
		tess.startDrawingQuads();
		for (int i = 0; i < segments; i++) {
			float x1 = (i / (float) segments) * width;
			float x2 = ((i + 1) / (float) segments) * width;
			float wave1 = (float) Math.sin(time + i * 0.3f + 2) * 10 * intensity;
			float wave2 = (float) Math.sin(time + (i + 1) * 0.3f + 2) * 10 * intensity;

			tess.setColorRGBA_F(0, 0, 0, intensity * 0.7f);
			tess.addVertex(x1, height, 0);
			tess.addVertex(x2, height, 0);
			tess.setColorRGBA_F(0, 0, 0, 0);
			tess.addVertex(x2, height - borderWidth - wave2, 0);
			tess.addVertex(x1, height - borderWidth - wave1, 0);
		}
		tess.draw();

		GL11.glPopAttrib();
		GL11.glPopMatrix();
	}

	/**
	 * Combined effect for fever/sickness - warm tint + slight vignette + pulse
	 * @param severity How sick (0-1)
	 */
	public static void renderFeverEffect(float severity) {
		float pulsed = pulse(severity, 0.3f, 0.5f);
		renderScreenTint(0xFFAA00, pulsed * 0.1f);
		renderVignette(pulsed * 0.4f, 0x331100, 0.4f);
	}

	/**
	 * Effect for hallucinations - edge distortion + color shift + static
	 * @param intensity Effect strength (0-1)
	 */
	public static void renderHallucinationEffect(float intensity) {
		float pulsed = pulse(intensity, 0.5f, 0.3f);
		renderEdgeDistortion(pulsed * 0.5f);
		renderStaticLines(pulsed * 0.2f, 5, 50);

		// Shifting color tint
		float hue = (System.currentTimeMillis() * 0.0001f) % 1f;
		int r = (int) (Math.sin(hue * Math.PI * 2) * 127 + 128);
		int g = (int) (Math.sin(hue * Math.PI * 2 + 2) * 127 + 128);
		int b = (int) (Math.sin(hue * Math.PI * 2 + 4) * 127 + 128);
		int color = (r << 16) | (g << 8) | b;
		renderScreenTint(color, intensity * 0.05f);
	}
}

