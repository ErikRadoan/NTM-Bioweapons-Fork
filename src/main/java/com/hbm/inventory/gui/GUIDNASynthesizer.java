package com.hbm.inventory.gui;

import org.lwjgl.opengl.GL11;

import com.hbm.inventory.container.ContainerDNASynthesizer;
import com.hbm.lib.RefStrings;
import com.hbm.tileentity.machine.TileEntityDNASynthesizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

public class GUIDNASynthesizer extends GuiInfoContainer {

    private static final ResourceLocation texture = new ResourceLocation(RefStrings.MODID + ":textures/gui/machine/gui_DNA_synthesizer.png");
    private TileEntityDNASynthesizer synthesizer;

    public GUIDNASynthesizer(InventoryPlayer invPlayer, TileEntityDNASynthesizer synthesizer) {
        super(new ContainerDNASynthesizer(invPlayer, synthesizer));
        this.synthesizer = synthesizer;

        this.xSize = 176;
        this.ySize = 222; // Player inv at 140, hotbar at 198
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float f) {
        super.drawScreen(mouseX, mouseY, f);

        // Draw power tooltip - energy bar: left top (8,18) to bottom right (24,106) - 1px wider and 1px longer
        this.drawElectricityInfo(this, mouseX, mouseY, guiLeft + 8, guiTop + 18, 16, 88, synthesizer.power, synthesizer.maxPower);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String name = I18n.format("container.dnaSynthesizer");
        this.fontRendererObj.drawString(name, this.xSize / 2 - this.fontRendererObj.getStringWidth(name) / 2, 6, 4210752);
        this.fontRendererObj.drawString(I18n.format("container.inventory"), 8, 129, 4210752);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);

        // Draw main GUI
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);

        // Draw energy bar fill (fills bottom-up) - 1px wider (16) and 1px longer (88)
        // Energy bar fill texture: from (176,0) to (192,88)
        int powerFill = (int) synthesizer.getPowerScaled(88);
        if(powerFill > 0) {
            drawTexturedModalRect(
                guiLeft + 8,
                guiTop + 18 + (88 - powerFill),
                176,
                88 - powerFill,
                16,
                powerFill
            );
        }

        // Draw the sick horizontal DNA helix animation if processing
        if(synthesizer.getProgress() > 0) {
            drawHorizontalHelix(partialTicks);
        }
    }

    /**
     * Draw a pixelated dual-colored horizontal double helix that builds from left to right as progress
     * Animation boundary: 65:60 to 130:81 (65 pixels wide, 21 pixels tall)
     * Cyan and magenta strands for visual distinction
     */
    private void drawHorizontalHelix(float partialTicks) {
        int startX = guiLeft + 65;
        int startY = guiTop + 60;
        int width = 65; // 130 - 65
        int height = 21; // 81 - 60

        // Calculate how much of the helix to draw based on progress
        float progressPercent = (float)(synthesizer.getProgress() + partialTicks) / (float)synthesizer.processDuration;
        if(progressPercent > 1.0F) progressPercent = 1.0F;

        // Setup OpenGL for drawing
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // Helix parameters (horizontal orientation) - INCREASED AMPLITUDE
        int centerY = height / 2;
        int amplitude = 9; // Increased from 8 to 9 for taller helix
        int segments = 50;
        int helixCycles = 3; // Number of complete rotations

        // Create TWO separate pixel buffers - one for each strand color
        boolean[][] cyanPixels = new boolean[width][height];
        boolean[][] magentaPixels = new boolean[width][height];

        // Calculate FIRST strand (cyan) and mark pixels
        float strandOffset1 = 0;
        for(int i = 0; i < segments; i++) {
            float t = (float)i / (float)(segments - 1);
            if(t > progressPercent) break;

            int x = (int)(t * width);
            float angle = strandOffset1 + (t * helixCycles * 360);
            int y = (int)(centerY + Math.sin(Math.toRadians(angle)) * amplitude);

            // Mark pixels in a 3x3 area for thickness
            for(int dx = -1; dx <= 1; dx++) {
                for(int dy = -1; dy <= 1; dy++) {
                    int px = x + dx;
                    int py = y + dy;
                    if(px >= 0 && px < width && py >= 0 && py < height) {
                        cyanPixels[px][py] = true;
                    }
                }
            }
        }

        // Calculate SECOND strand (magenta) and mark pixels
        float strandOffset2 = 180;
        for(int i = 0; i < segments; i++) {
            float t = (float)i / (float)(segments - 1);
            if(t > progressPercent) break;

            int x = (int)(t * width);
            float angle = strandOffset2 + (t * helixCycles * 360);
            int y = (int)(centerY + Math.sin(Math.toRadians(angle)) * amplitude);

            // Mark pixels in a 3x3 area for thickness
            for(int dx = -1; dx <= 1; dx++) {
                for(int dy = -1; dy <= 1; dy++) {
                    int px = x + dx;
                    int py = y + dy;
                    if(px >= 0 && px < width && py >= 0 && py < height) {
                        magentaPixels[px][py] = true;
                    }
                }
            }
        }

        // Draw connectors between strands (gray/white)
        boolean[][] connectorPixels = new boolean[width][height];
        for(int i = 0; i < segments; i += 4) {
            float t = (float)i / (float)(segments - 1);
            if(t > progressPercent) break;

            int x = (int)(t * width);

            float angle1 = (t * helixCycles * 360);
            float angle2 = 180 + (t * helixCycles * 360);

            int y1 = (int)(centerY + Math.sin(Math.toRadians(angle1)) * amplitude);
            int y2 = (int)(centerY + Math.sin(Math.toRadians(angle2)) * amplitude);

            // Draw line between points
            int steps = Math.abs(y2 - y1);
            if(steps > 0) {
                for(int step = 0; step <= steps; step++) {
                    float lineT = (float)step / (float)steps;
                    int py = (int)(y1 + (y2 - y1) * lineT);

                    // Mark pixel and neighbors for thickness
                    for(int dx = -1; dx <= 1; dx++) {
                        for(int dy = -1; dy <= 1; dy++) {
                            int ppx = x + dx;
                            int ppy = py + dy;
                            if(ppx >= 0 && ppx < width && ppy >= 0 && ppy < height) {
                                connectorPixels[ppx][ppy] = true;
                            }
                        }
                    }
                }
            }
        }

        // Draw CYAN strand first
        for(int x = 0; x < width; x++) {
            for(int y = 0; y < height; y++) {
                if(cyanPixels[x][y]) {
                    int screenX = startX + x;
                    int screenY = startY + y;
                    drawRect(screenX, screenY, screenX + 1, screenY + 1, 0xFF00FFFF); // Cyan
                }
            }
        }

        // Draw MAGENTA strand
        for(int x = 0; x < width; x++) {
            for(int y = 0; y < height; y++) {
                if(magentaPixels[x][y]) {
                    int screenX = startX + x;
                    int screenY = startY + y;
                    drawRect(screenX, screenY, screenX + 1, screenY + 1, 0xFFFF00FF); // Magenta
                }
            }
        }

        // Draw CONNECTORS (gray/white)
        for(int x = 0; x < width; x++) {
            for(int y = 0; y < height; y++) {
                if(connectorPixels[x][y]) {
                    int screenX = startX + x;
                    int screenY = startY + y;
                    drawRect(screenX, screenY, screenX + 1, screenY + 1, 0xFFAAAAAA); // Gray
                }
            }
        }

        // Restore OpenGL state
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }
}

