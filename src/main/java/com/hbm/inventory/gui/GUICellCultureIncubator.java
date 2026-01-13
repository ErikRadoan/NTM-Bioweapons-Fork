package com.hbm.inventory.gui;

import org.lwjgl.opengl.GL11;

import com.hbm.inventory.container.ContainerCellCultureIncubator;
import com.hbm.lib.RefStrings;
import com.hbm.tileentity.machine.TileEntityCellCultureIncubator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

public class GUICellCultureIncubator extends GuiInfoContainer {

    private static final ResourceLocation texture = new ResourceLocation(RefStrings.MODID + ":textures/gui/machine/gui_cell_culture_incubator.png");
    private TileEntityCellCultureIncubator incubator;

    public GUICellCultureIncubator(InventoryPlayer invPlayer, TileEntityCellCultureIncubator incubator) {
        super(new ContainerCellCultureIncubator(invPlayer, incubator));
        this.incubator = incubator;

        this.xSize = 176;
        this.ySize = 185; // Player inventory at 103, hotbar at 161
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float f) {
        super.drawScreen(mouseX, mouseY, f);

        // Draw power tooltip - energy bar: left top (129,4) to bottom right (144,55)
        this.drawElectricityInfo(this, mouseX, mouseY, guiLeft + 129, guiTop + 4, 15, 51, incubator.power, incubator.maxPower);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String name = I18n.format("container.cellCultureIncubator");
        this.fontRendererObj.drawString(name, 66, 6, 4210752);
        this.fontRendererObj.drawString(I18n.format("container.inventory"), 8, 92, 4210752);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);

        // Draw main GUI
        drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);

        // Draw energy bar fill (fills bottom-up)
        // Energy slider: 129:4 to 144:55 = 15 pixels wide, 51 pixels tall
        // Energy slider fill: 176:0 to 191:51 = 15 pixels wide, 51 pixels tall
        int powerFill = (int) incubator.getPowerScaled(51);
        if(powerFill > 0) {
            drawTexturedModalRect(
                guiLeft + 129,
                guiTop + 4 + (51 - powerFill),
                176,
                0 + (51 - powerFill),
                15,
                powerFill
            );
        }
    }
}

