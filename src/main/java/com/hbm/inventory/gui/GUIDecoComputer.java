package com.hbm.inventory.gui;

import com.hbm.inventory.container.ContainerDecoComputer;
import com.hbm.lib.RefStrings;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.TEHPCCommandPacket;
import com.hbm.tileentity.machine.TileEntityDecoComputer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.List;

public class GUIDecoComputer extends GuiInfoContainer {

    private static ResourceLocation texture = new ResourceLocation(RefStrings.MODID + ":textures/gui/machine/gui_HPC.png");
    private TileEntityDecoComputer computer;
    private String currentInput = "";
    private int cursorBlink = 0;

    public GUIDecoComputer(InventoryPlayer invPlayer, TileEntityDecoComputer tile) {
        super(new ContainerDecoComputer(invPlayer, tile));
        this.computer = tile;

        // GUI dimensions
        this.xSize = 175;
        this.ySize = 240;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.allowUserInput = true;
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    protected void keyTyped(char c, int key) {
        if(key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            // Send command to server
            if(!currentInput.isEmpty()) {
                PacketDispatcher.wrapper.sendToServer(new TEHPCCommandPacket(computer.xCoord, computer.yCoord, computer.zCoord, currentInput));
                currentInput = "";
            }
            return;
        } else if(key == Keyboard.KEY_BACK) {
            // Backspace
            if(currentInput.length() > 0) {
                currentInput = currentInput.substring(0, currentInput.length() - 1);
            }
            return;
        } else if(key == Keyboard.KEY_ESCAPE) {
            super.keyTyped(c, key);
            return;
        }

        // Add character to input
        if(c >= 32 && c < 127 && currentInput.length() < 50) {
            currentInput += c;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float f) {
        super.drawScreen(mouseX, mouseY, f);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String name = "HPC Terminal";
        this.fontRendererObj.drawString(name, this.xSize / 2 - this.fontRendererObj.getStringWidth(name) / 2, 6, 4210752);

        // Draw "Inventory" text above player inventory
        this.fontRendererObj.drawString(I18n.format("container.inventory"), 8, 147, 4210752);

        // Draw console output
        drawConsole();

        // Draw input line with prompt
        drawInputLine();
    }

    private void drawConsole() {
        int consoleX = 9;
        int consoleY = 19;
        int consoleWidth = 158;
        int consoleHeight = 68;

        List<String> lines = computer.consoleLines;
        int lineHeight = 9;
        int maxVisibleLines = consoleHeight / lineHeight;

        // Start from the bottom and work up
        int totalLines = lines.size();
        int startLine = Math.max(0, totalLines - maxVisibleLines);

        int y = consoleY;
        for(int i = startLine; i < totalLines; i++) {
            String line = lines.get(i);

            // Clip text if too long
            int maxWidth = consoleWidth - 2;
            if(this.fontRendererObj.getStringWidth(line) > maxWidth) {
                while(this.fontRendererObj.getStringWidth(line + "...") > maxWidth && line.length() > 0) {
                    line = line.substring(0, line.length() - 1);
                }
                line = line + "...";
            }

            // Color coding
            int color = 0x00FF00;
            if(line.startsWith(">")) {
                color = 0x00FF00;
            } else if(line.startsWith("ERROR") || line.startsWith("MISMATCH")) {
                color = 0xFF0000;
            } else if(line.startsWith("SUCCESS") || line.startsWith("MATCH")) {
                color = 0x00AA00;
            } else if(line.startsWith("===")) {
                color = 0xFFAA00;
            } else {
                color = 0xAAAAAA;
            }

            this.fontRendererObj.drawString(line, consoleX, y, color);
            y += lineHeight;

            if(y >= consoleY + consoleHeight) break;
        }
    }

    private void drawInputLine() {
        // Input line at Y=87 (just below console scrolling area)
        int inputY = 87;
        int inputX = 9;

        // Draw prompt
        this.fontRendererObj.drawString("> ", inputX, inputY, 0x00FF00);

        // Draw current input
        this.fontRendererObj.drawString(currentInput, inputX + 11, inputY, 0x00FF00);

        // Draw blinking cursor (slower blink rate)
        cursorBlink++;
        if((cursorBlink / 20) % 2 == 0) {
            String cursorStr = "_";
            int cursorX = inputX + 11 + this.fontRendererObj.getStringWidth(currentInput);
            this.fontRendererObj.drawString(cursorStr, cursorX, inputY, 0x00FF00);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);

        // Draw everything in one call like Cyclotron does
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
    }
}

