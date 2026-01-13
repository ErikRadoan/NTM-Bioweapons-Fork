package com.hbm.inventory.gui;

import org.lwjgl.opengl.GL11;

import com.hbm.inventory.container.ContainerIlluminaSequencer;
import com.hbm.lib.RefStrings;
import com.hbm.tileentity.machine.TileEntityIlluminaSequencer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

public class GUIIlluminaSequencer extends GuiInfoContainer {

	private static ResourceLocation texture = new ResourceLocation(RefStrings.MODID + ":textures/gui/machine/gui_illumina_sequencer.png");
	private TileEntityIlluminaSequencer sequencer;

	public GUIIlluminaSequencer(InventoryPlayer invPlayer, TileEntityIlluminaSequencer tile) {
		super(new ContainerIlluminaSequencer(invPlayer, tile));
		sequencer = tile;

		this.xSize = 189; // GUI width (0 to 189)
		this.ySize = 213; // GUI height including player inventory (112 + hotbar offset)
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float f) {
		super.drawScreen(mouseX, mouseY, f);

		// Draw power tooltip - energy bar: left top (168,6) to bottom right (184,69)
		// Bar is 16px wide (184-168) and 63px tall (69-6)
		this.drawElectricityInfo(this, mouseX, mouseY, guiLeft + 168, guiTop + 6, 16, 63, sequencer.power, sequencer.maxPower);
	}

	@Override
	protected void drawGuiContainerForegroundLayer(int i, int j) {
		String name = this.sequencer.hasCustomInventoryName() ? this.sequencer.getInventoryName() : I18n.format(this.sequencer.getInventoryName());

		// Machine name at top
		this.fontRendererObj.drawString(name, this.xSize / 2 - this.fontRendererObj.getStringWidth(name) / 2 - 7, 6, 4210752);

		// "Inventory" text above player inventory (standard position: 8px from left, 94px from bottom)
		this.fontRendererObj.drawString(I18n.format("container.inventory"), 8, 119, 4210752);

		// Display pathogen type if available
		// Middle box: top left (59,30) to bottom right (98,69) - moved 27px down
		String pathogenType = sequencer.getPathogenType();
		if(pathogenType != null && !pathogenType.isEmpty()) {
			int color = 0x00FF00; // Green color
			int textWidth = this.fontRendererObj.getStringWidth(pathogenType);
			// Center horizontally in the box: 59 + (98-59)/2 = 78.5
			// Moved down 27 pixels: 50 + 27 = 77
			this.fontRendererObj.drawString(pathogenType, 79 - textWidth / 2, 77, color);
		}
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float interp, int x, int y) {
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		Minecraft.getMinecraft().getTextureManager().bindTexture(texture);

		// Draw main GUI
		drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);

		// Draw power bar fill (fills bottom-up)
		int powerFill = (int) sequencer.getPowerScaled(63);
		if(powerFill > 0) {
			drawTexturedModalRect(
				guiLeft + 168,
				guiTop + 6 + (63 - powerFill),
				190,
				63 - powerFill,
				16,
				powerFill
			);
		}

		// Draw helix and progress bar if processing (helix masks itself)
		if(sequencer.getProgress() > 0) {
			drawSpinningHelix(interp);
			drawProgressBar();
		}
	}

	/**
	 * Draw a pixelated green double helix horizontally from x=1 to x=154 at y=50
	 * Mask out the middle section (x=59 to x=98)
	 */
	private void drawSpinningHelix(float partialTicks) {
		// Calculate rotation
		float rotation = ((sequencer.getProgress() + partialTicks) * 10) % 360;

		// Helix parameters - horizontal from x=1 to x=154
		int startX = 1;
		int endX = 154;
		int helixWidth = endX - startX; // 153 pixels
		int helixY = 50; // Fixed Y position

		// Middle section mask bounds (relative to GUI left)
		int maskStartX = 59;
		int maskEndX = 98;

		int radius = 7;

		// Disable texture for pixel drawing
		GL11.glPushMatrix();
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

		// Create a pixel buffer for the helix
		int bufferHeight = 40; // ±20 pixels from center
		int bufferStartY = helixY - 20;
		boolean[][] pixels = new boolean[helixWidth][bufferHeight];

		// Calculate helix strands and mark pixels
		int segments = 100;
		for(int strand = 0; strand < 2; strand++) {
			float strandOffset = strand * 180;

			for(int i = 0; i < segments; i++) {
				float t = (float)i / (float)(segments - 1);
				float angle = rotation + strandOffset + (t * 720); // 2 full rotations

				int x = (int)(t * helixWidth);
				int y = (int)(helixY + Math.sin(Math.toRadians(angle)) * radius);

				// Mark pixels in a 3x3 area for thickness
				for(int dx = -1; dx <= 1; dx++) {
					for(int dy = -1; dy <= 1; dy++) {
						int px = x + dx;
						int py = y + dy - bufferStartY;
						if(px >= 0 && px < helixWidth && py >= 0 && py < bufferHeight) {
							pixels[px][py] = true;
						}
					}
				}
			}
		}

		// Draw connectors between strands
		for(int i = 0; i < segments; i += 3) {
			float t = (float)i / (float)(segments - 1);
			float angle1 = rotation + (t * 720);
			float angle2 = rotation + 180 + (t * 720);

			int x = (int)(t * helixWidth);
			int y1 = (int)(helixY + Math.sin(Math.toRadians(angle1)) * radius);
			int y2 = (int)(helixY + Math.sin(Math.toRadians(angle2)) * radius);

			// Draw line between points
			int steps = Math.abs(y2 - y1);
			for(int step = 0; step <= steps; step++) {
				float lineT = (float)step / (float)steps;
				int py = (int)(y1 + (y2 - y1) * lineT);

				// Mark pixel and neighbors for thickness
				for(int dx = -1; dx <= 1; dx++) {
					for(int dy = -1; dy <= 1; dy++) {
						int ppx = x + dx;
						int ppy = py + dy - bufferStartY;
						if(ppx >= 0 && ppx < helixWidth && ppy >= 0 && ppy < bufferHeight) {
							pixels[ppx][ppy] = true;
						}
					}
				}
			}
		}

		// Draw all marked pixels in bright green, BUT skip the masked middle section
		GL11.glColor4f(0.0F, 1.0F, 0.0F, 1.0F);
		for(int x = 0; x < helixWidth; x++) {
			int screenX = guiLeft + startX + x;

			// Skip pixels in the masked middle section
			if(screenX >= guiLeft + maskStartX && screenX <= guiLeft + maskEndX) {
				continue; // Don't draw in masked area
			}

			for(int y = 0; y < bufferHeight; y++) {
				if(pixels[x][y]) {
					int screenY = guiTop + bufferStartY + y;
					drawRect(screenX, screenY, screenX + 1, screenY + 1, 0xFF00FF00);
				}
			}
		}

		// Restore state
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glPopMatrix();
	}

	/**
	 * Draw progress bar at position 1,95 (moved 14px left)
	 */
	private void drawProgressBar() {
		// Progress bar position (moved 14px left from 15 to 1)
		int barX = guiLeft + 4;
		int barY = guiTop + 95;
		int barWidth = 149;
		int barHeight = 8;

		// Disable texture for colored rectangles
		GL11.glDisable(GL11.GL_TEXTURE_2D);

		// Draw background (dark gray)
		drawRect(barX, barY, barX + barWidth, barY + barHeight, 0xFF333333);

		// Draw progress fill (green) - clamped to barWidth
		int progress = Math.min(sequencer.getProgressScaled(barWidth), barWidth);
		if(progress > 0) {
			drawRect(barX, barY, barX + progress, barY + barHeight, 0xFF00FF00);
		}

		// Draw border (medium gray)
		drawRect(barX, barY, barX + barWidth, barY + 1, 0xFF808080); // Top
		drawRect(barX, barY + barHeight - 1, barX + barWidth, barY + barHeight, 0xFF808080); // Bottom
		drawRect(barX, barY, barX + 1, barY + barHeight, 0xFF808080); // Left
		drawRect(barX + barWidth - 1, barY, barX + barWidth, barY + barHeight, 0xFF808080); // Right

		// Re-enable texture
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}
}
