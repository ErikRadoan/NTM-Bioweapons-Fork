package com.hbm.render.util;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.EntityLivingBase;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.List;

/**
 * Texture-based rash renderer. Generates a skin overlay texture and renders it
 * as a second skin layer. Optimized to minimize texture uploads.
 */
public class RashRenderer {

	private static final Map<Long, RashTexture> textureCache = new HashMap<>();
	private static final int TEX_SIZE = 64;

	// Reusable buffer to avoid allocation every frame
	private static ByteBuffer uploadBuffer = null;

	public enum BodyPart {
		HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG
	}

	public static class RashTexture {
		public final long seed;
		public final int glTextureId;
		public final int color1, color2;
		public final int maxSpots;
		private int lastVisibleSpots = -1;
		private BufferedImage image;
		private List<RashSpot> spots;
		private int[] imagePixels; // Cache pixel array

		public RashTexture(long seed, int color1, int color2, int maxSpots) {
			this.seed = seed;
			this.color1 = color1;
			this.color2 = color2;
			this.maxSpots = maxSpots;
			this.glTextureId = GL11.glGenTextures();
			this.image = new BufferedImage(TEX_SIZE, TEX_SIZE, BufferedImage.TYPE_INT_ARGB);
			this.imagePixels = new int[TEX_SIZE * TEX_SIZE];
			this.spots = generateSpots(seed, maxSpots);

			GL11.glBindTexture(GL11.GL_TEXTURE_2D, glTextureId);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);

			// Pre-render full rash once
			renderAllSpots();
			uploadTexture();
		}

		/**
		 * Only re-upload if visible spot count changed significantly
		 */
		public void updateProgress(float progress) {
			int visibleSpots = Math.max(1, (int)(spots.size() * progress));

			// Only update if spot count changed by at least 1
			if (visibleSpots == lastVisibleSpots) return;

			// Only redraw if we need MORE spots (growing)
			// or if we're resetting (visibleSpots much less than last)
			if (visibleSpots > lastVisibleSpots || visibleSpots < lastVisibleSpots - 5) {
				lastVisibleSpots = visibleSpots;
				renderSpotsUpTo(visibleSpots);
				uploadTexture();
			}
		}

		private void renderAllSpots() {
			renderSpotsUpTo(spots.size());
		}

		private void renderSpotsUpTo(int count) {
			// Clear image
			Arrays.fill(imagePixels, 0);

			// Draw spots directly to pixel array (faster than Graphics2D)
			for (int i = 0; i < count && i < spots.size(); i++) {
				RashSpot spot = spots.get(i);
				int color = blendColors(color1, color2, spot.intensity);
				int alpha = (int)(spot.intensity * 220);
				int argb = (alpha << 24) | (color & 0x00FFFFFF);

				drawSpotToArray(spot.uvX, spot.uvY, spot.size, argb);
			}

			// Copy to BufferedImage for upload
			image.setRGB(0, 0, TEX_SIZE, TEX_SIZE, imagePixels, 0, TEX_SIZE);
		}

		private void drawSpotToArray(int cx, int cy, float size, int color) {
			int radius = Math.max(1, (int)(size * 2));
			int alpha = (color >> 24) & 0xFF;

			// Draw main spot
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (dx * dx + dy * dy <= radius * radius) {
						int px = cx + dx;
						int py = cy + dy;
						if (px >= 0 && px < TEX_SIZE && py >= 0 && py < TEX_SIZE) {
							imagePixels[py * TEX_SIZE + px] = color;
						}
					}
				}
			}

			// Draw halo (weaker)
			int haloAlpha = alpha / 3;
			int haloColor = (haloAlpha << 24) | (color & 0x00FFFFFF);
			int haloRadius = radius + 1;
			for (int dy = -haloRadius; dy <= haloRadius; dy++) {
				for (int dx = -haloRadius; dx <= haloRadius; dx++) {
					int distSq = dx * dx + dy * dy;
					if (distSq > radius * radius && distSq <= haloRadius * haloRadius) {
						int px = cx + dx;
						int py = cy + dy;
						if (px >= 0 && px < TEX_SIZE && py >= 0 && py < TEX_SIZE) {
							if (imagePixels[py * TEX_SIZE + px] == 0) {
								imagePixels[py * TEX_SIZE + px] = haloColor;
							}
						}
					}
				}
			}
		}

		private void uploadTexture() {
			if (uploadBuffer == null) {
				uploadBuffer = ByteBuffer.allocateDirect(TEX_SIZE * TEX_SIZE * 4);
			}
			uploadBuffer.clear();

			for (int pixel : imagePixels) {
				uploadBuffer.put((byte)((pixel >> 16) & 0xFF));
				uploadBuffer.put((byte)((pixel >> 8) & 0xFF));
				uploadBuffer.put((byte)(pixel & 0xFF));
				uploadBuffer.put((byte)((pixel >> 24) & 0xFF));
			}
			uploadBuffer.flip();

			GL11.glBindTexture(GL11.GL_TEXTURE_2D, glTextureId);
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, TEX_SIZE, TEX_SIZE, 0,
				GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, uploadBuffer);
		}

		public void delete() {
			GL11.glDeleteTextures(glTextureId);
		}
	}

	private static class RashSpot {
		final int uvX, uvY;
		final float size;
		final float intensity;

		RashSpot(int uvX, int uvY, float size, float intensity) {
			this.uvX = uvX;
			this.uvY = uvY;
			this.size = size;
			this.intensity = intensity;
		}
	}

	// UV regions: {startX, startY, width, height}
	// Face order: 0=Right, 1=Left, 2=Top, 3=Bottom, 4=Front, 5=Back

	private static final int[][] HEAD_UVS = {
		{0, 8, 8, 8}, {16, 8, 8, 8}, {8, 0, 8, 8}, {16, 0, 8, 8}, {8, 8, 8, 8}, {24, 8, 8, 8}
	};
	private static final int[][] BODY_UVS = {
		{16, 20, 4, 12}, {28, 20, 4, 12}, {20, 16, 8, 4}, {28, 16, 8, 4}, {20, 20, 8, 12}, {32, 20, 8, 12}
	};
	private static final int[][] RIGHT_ARM_UVS = {
		{40, 20, 4, 12}, {48, 20, 4, 12}, {44, 16, 4, 4}, {48, 16, 4, 4}, {44, 20, 4, 12}, {52, 20, 4, 12}
	};
	private static final int[][] LEFT_ARM_UVS = {
		{32, 52, 4, 12}, {40, 52, 4, 12}, {36, 48, 4, 4}, {40, 48, 4, 4}, {36, 52, 4, 12}, {44, 52, 4, 12}
	};
	private static final int[][] RIGHT_LEG_UVS = {
		{0, 20, 4, 12}, {8, 20, 4, 12}, {4, 16, 4, 4}, {8, 16, 4, 4}, {4, 20, 4, 12}, {12, 20, 4, 12}
	};
	private static final int[][] LEFT_LEG_UVS = {
		{16, 52, 4, 12}, {24, 52, 4, 12}, {20, 48, 4, 4}, {24, 48, 4, 4}, {20, 52, 4, 12}, {28, 52, 4, 12}
	};

	private static final int[][] BODY_PART_CONNECTIONS = {
		{0, 1, 3, 2, 0, 0}, {1, 0, 2, 3, 0, 0},
		{1, 2, 0, 1, 0, 0}, {2, 1, 1, 0, 0, 0},
		{1, 3, 1, 0, 0, 0}, {3, 1, 0, 1, 0, 0},
		{1, 4, 3, 2, 0, 0}, {1, 5, 3, 2, 0, 0},
		{4, 1, 2, 3, 0, 0}, {5, 1, 2, 3, 0, 0},
	};

	private static List<RashSpot> generateSpots(long seed, int maxSpots) {
		Random rand = new Random(seed);
		List<RashSpot> spots = new ArrayList<>();

		int[][][] allUVs = {HEAD_UVS, BODY_UVS, RIGHT_ARM_UVS, LEFT_ARM_UVS, RIGHT_LEG_UVS, LEFT_LEG_UVS};

		// Random starting body part and face
		int startPart = rand.nextInt(allUVs.length);
		int startFace = rand.nextInt(6);

		int[] startRegion = allUVs[startPart][startFace];
		int startX = startRegion[0] + rand.nextInt(Math.max(1, startRegion[2]));
		int startY = startRegion[1] + rand.nextInt(Math.max(1, startRegion[3]));

		spots.add(new RashSpot(startX, startY, 1.0f + rand.nextFloat() * 0.5f, 1.0f));

		List<int[]> frontier = new ArrayList<>();
		frontier.add(new int[]{startX, startY, startPart});

		Set<Long> visited = new HashSet<>();
		visited.add(packCoord(startX, startY));

		while (spots.size() < maxSpots && !frontier.isEmpty()) {
			int idx = rand.nextInt(frontier.size());
			int[] current = frontier.remove(idx);
			int cx = current[0], cy = current[1], cpart = current[2];

			for (int i = 0; i < 8; i++) {
				if (spots.size() >= maxSpots) break;

				int dx = rand.nextInt(5) - 2;
				int dy = rand.nextInt(5) - 2;
				if (dx == 0 && dy == 0) continue;

				int nx = cx + dx;
				int ny = cy + dy;
				int npart = cpart;

				if (!isInPartUV(nx, ny, allUVs[cpart])) {
					int[] newPos = tryJumpToPart(cx, cy, nx, ny, cpart, allUVs, rand);
					if (newPos != null) {
						nx = newPos[0];
						ny = newPos[1];
						npart = newPos[2];
					} else {
						continue;
					}
				}

				long key = packCoord(nx, ny);
				if (visited.contains(key)) continue;
				visited.add(key);

				if (rand.nextFloat() < 0.55f) {
					float dist = (float)Math.sqrt((nx - startX) * (nx - startX) + (ny - startY) * (ny - startY));
					float intensity = Math.max(0.3f, 1.0f - dist / 35f);
					intensity += (rand.nextFloat() - 0.5f) * 0.2f;
					intensity = Math.max(0.3f, Math.min(1.0f, intensity));

					float size = 0.5f + rand.nextFloat();
					spots.add(new RashSpot(nx, ny, size, intensity));
					frontier.add(new int[]{nx, ny, npart});
				}
			}
		}

		return spots;
	}

	private static boolean isInPartUV(int x, int y, int[][] partUVs) {
		for (int[] region : partUVs) {
			if (x >= region[0] && x < region[0] + region[2] &&
				y >= region[1] && y < region[1] + region[3]) {
				return true;
			}
		}
		return false;
	}

	private static int[] tryJumpToPart(int oldX, int oldY, int newX, int newY, int currentPart, int[][][] allUVs, Random rand) {
		for (int[] conn : BODY_PART_CONNECTIONS) {
			if (conn[0] != currentPart) continue;

			int fromFace = conn[2];
			int toFace = conn[3];
			int toPart = conn[1];

			int[] fromRegion = allUVs[currentPart][fromFace];
			int[] toRegion = allUVs[toPart][toFace];

			if (oldX >= fromRegion[0] && oldX < fromRegion[0] + fromRegion[2] &&
				oldY >= fromRegion[1] && oldY < fromRegion[1] + fromRegion[3]) {

				float relX = (float)(oldX - fromRegion[0]) / fromRegion[2];
				float relY = (float)(oldY - fromRegion[1]) / fromRegion[3];

				int mappedX = toRegion[0] + (int)(relX * toRegion[2]);
				int mappedY = toRegion[1] + (int)(relY * toRegion[3]);

				mappedX += rand.nextInt(3) - 1;
				mappedY += rand.nextInt(3) - 1;

				mappedX = Math.max(toRegion[0], Math.min(toRegion[0] + toRegion[2] - 1, mappedX));
				mappedY = Math.max(toRegion[1], Math.min(toRegion[1] + toRegion[3] - 1, mappedY));

				return new int[]{mappedX, mappedY, toPart};
			}
		}
		return null;
	}

	private static long packCoord(int x, int y) {
		return ((long)x << 32) | (y & 0xFFFFFFFFL);
	}

	private static int blendColors(int c1, int c2, float t) {
		int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
		int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
		int r = (int)(r1 * t + r2 * (1 - t));
		int g = (int)(g1 * t + g2 * (1 - t));
		int b = (int)(b1 * t + b2 * (1 - t));
		return (r << 16) | (g << 8) | b;
	}

	public static RashTexture getOrCreateRash(long seed, int color1, int color2, int maxSpots) {
		RashTexture existing = textureCache.get(seed);
		if (existing != null) return existing;

		RashTexture texture = new RashTexture(seed, color1, color2, maxSpots);
		textureCache.put(seed, texture);
		return texture;
	}

	public static void renderForPlayer(EntityLivingBase entity, RenderPlayer renderer, RashTexture rash,
			float progress, float alpha, boolean glowing, float partialTicks) {
		if (rash == null || alpha <= 0) return;

		rash.updateProgress(progress);
		ModelBiped model = renderer.modelBipedMain;

		GL11.glPushMatrix();
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		float bodyYaw = entity.prevRenderYawOffset + (entity.renderYawOffset - entity.prevRenderYawOffset) * partialTicks;
		GL11.glRotatef(-bodyYaw, 0, 1, 0);
		GL11.glScalef(1, -1, -1);
		GL11.glTranslatef(0, 0.2f, 0);

		setupRenderState(rash, alpha, glowing);
		renderAllParts(model);

		GL11.glPopAttrib();
		GL11.glPopMatrix();
	}

	public static void renderForEntity(EntityLivingBase entity, ModelBiped model, RashTexture rash,
			float progress, float alpha, boolean glowing, float partialTicks) {
		if (rash == null || model == null || alpha <= 0) return;

		rash.updateProgress(progress);

		GL11.glPushMatrix();
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		float bodyYaw = entity.prevRenderYawOffset + (entity.renderYawOffset - entity.prevRenderYawOffset) * partialTicks;
		GL11.glRotatef(-bodyYaw, 0, 1, 0);
		GL11.glScalef(1, -1, -1);
		GL11.glTranslatef(0, 0.175f, 0);

		setupRenderState(rash, alpha, glowing);
		renderAllParts(model);

		GL11.glPopAttrib();
		GL11.glPopMatrix();
	}

	private static void setupRenderState(RashTexture rash, float alpha, boolean glowing) {
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glDepthMask(false);
		GL11.glDisable(GL11.GL_CULL_FACE);
		GL11.glColor4f(1, 1, 1, alpha);

		if (glowing) {
			GL11.glDisable(GL11.GL_LIGHTING);
			OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
		}

		GL11.glBindTexture(GL11.GL_TEXTURE_2D, rash.glTextureId);
	}

	private static void renderAllParts(ModelBiped model) {
		float scale = 0.0625f;
		float offset = 0.02f;

		renderBodyPart(model.bipedHead, -4, -8, -4, 8, 8, 8, scale, offset, HEAD_UVS);
		renderBodyPart(model.bipedBody, -4, 0, -2, 8, 12, 4, scale, offset, BODY_UVS);
		renderBodyPart(model.bipedRightArm, -3, -2, -2, 4, 12, 4, scale, offset, RIGHT_ARM_UVS);
		renderBodyPart(model.bipedLeftArm, -1, -2, -2, 4, 12, 4, scale, offset, LEFT_ARM_UVS);
		renderBodyPart(model.bipedRightLeg, -2, 0, -2, 4, 12, 4, scale, offset, RIGHT_LEG_UVS);
		renderBodyPart(model.bipedLeftLeg, -2, 0, -2, 4, 12, 4, scale, offset, LEFT_LEG_UVS);
	}

	private static void renderBodyPart(ModelRenderer part, float boxX, float boxY, float boxZ,
			float boxW, float boxH, float boxD, float scale, float offset, int[][] uvs) {
		if (part == null || part.isHidden) return;

		GL11.glPushMatrix();

		GL11.glTranslatef(part.rotationPointX * scale, part.rotationPointY * scale, part.rotationPointZ * scale);
		if (part.rotateAngleZ != 0) GL11.glRotatef(part.rotateAngleZ * 57.2958f, 0, 0, 1);
		if (part.rotateAngleY != 0) GL11.glRotatef(part.rotateAngleY * 57.2958f, 0, 1, 0);
		if (part.rotateAngleX != 0) GL11.glRotatef(part.rotateAngleX * 57.2958f, 1, 0, 0);

		float x1 = (boxX - offset) * scale;
		float y1 = (boxY - offset) * scale;
		float z1 = (boxZ - offset) * scale;
		float x2 = (boxX + boxW + offset) * scale;
		float y2 = (boxY + boxH + offset) * scale;
		float z2 = (boxZ + boxD + offset) * scale;

		Tessellator tess = Tessellator.instance;
		float texScale = 1f / TEX_SIZE;

		// Render all 6 faces
		int[] uv;
		float u1, v1, u2, v2;

		// Face 0: Right (-X)
		uv = uvs[0];
		u1 = uv[0] * texScale; v1 = uv[1] * texScale;
		u2 = (uv[0] + uv[2]) * texScale; v2 = (uv[1] + uv[3]) * texScale;
		tess.startDrawingQuads();
		tess.setNormal(-1, 0, 0);
		tess.addVertexWithUV(x1, y1, z1, u2, v1);
		tess.addVertexWithUV(x1, y2, z1, u2, v2);
		tess.addVertexWithUV(x1, y2, z2, u1, v2);
		tess.addVertexWithUV(x1, y1, z2, u1, v1);
		tess.draw();

		// Face 1: Left (+X)
		uv = uvs[1];
		u1 = uv[0] * texScale; v1 = uv[1] * texScale;
		u2 = (uv[0] + uv[2]) * texScale; v2 = (uv[1] + uv[3]) * texScale;
		tess.startDrawingQuads();
		tess.setNormal(1, 0, 0);
		tess.addVertexWithUV(x2, y1, z2, u2, v1);
		tess.addVertexWithUV(x2, y2, z2, u2, v2);
		tess.addVertexWithUV(x2, y2, z1, u1, v2);
		tess.addVertexWithUV(x2, y1, z1, u1, v1);
		tess.draw();

		// Face 2: Top (-Y)
		uv = uvs[2];
		u1 = uv[0] * texScale; v1 = uv[1] * texScale;
		u2 = (uv[0] + uv[2]) * texScale; v2 = (uv[1] + uv[3]) * texScale;
		tess.startDrawingQuads();
		tess.setNormal(0, -1, 0);
		tess.addVertexWithUV(x1, y1, z2, u1, v2);
		tess.addVertexWithUV(x2, y1, z2, u2, v2);
		tess.addVertexWithUV(x2, y1, z1, u2, v1);
		tess.addVertexWithUV(x1, y1, z1, u1, v1);
		tess.draw();

		// Face 3: Bottom (+Y)
		uv = uvs[3];
		u1 = uv[0] * texScale; v1 = uv[1] * texScale;
		u2 = (uv[0] + uv[2]) * texScale; v2 = (uv[1] + uv[3]) * texScale;
		tess.startDrawingQuads();
		tess.setNormal(0, 1, 0);
		tess.addVertexWithUV(x1, y2, z1, u1, v1);
		tess.addVertexWithUV(x2, y2, z1, u2, v1);
		tess.addVertexWithUV(x2, y2, z2, u2, v2);
		tess.addVertexWithUV(x1, y2, z2, u1, v2);
		tess.draw();

		// Face 4: Front (+Z)
		uv = uvs[4];
		u1 = uv[0] * texScale; v1 = uv[1] * texScale;
		u2 = (uv[0] + uv[2]) * texScale; v2 = (uv[1] + uv[3]) * texScale;
		tess.startDrawingQuads();
		tess.setNormal(0, 0, 1);
		tess.addVertexWithUV(x1, y1, z2, u1, v1);
		tess.addVertexWithUV(x1, y2, z2, u1, v2);
		tess.addVertexWithUV(x2, y2, z2, u2, v2);
		tess.addVertexWithUV(x2, y1, z2, u2, v1);
		tess.draw();

		// Face 5: Back (-Z)
		uv = uvs[5];
		u1 = uv[0] * texScale; v1 = uv[1] * texScale;
		u2 = (uv[0] + uv[2]) * texScale; v2 = (uv[1] + uv[3]) * texScale;
		tess.startDrawingQuads();
		tess.setNormal(0, 0, -1);
		tess.addVertexWithUV(x2, y1, z1, u1, v1);
		tess.addVertexWithUV(x2, y2, z1, u1, v2);
		tess.addVertexWithUV(x1, y2, z1, u2, v2);
		tess.addVertexWithUV(x1, y1, z1, u2, v1);
		tess.draw();

		GL11.glPopMatrix();
	}

	public static void clearCache() {
		for (RashTexture tex : textureCache.values()) {
			tex.delete();
		}
		textureCache.clear();
	}
}

