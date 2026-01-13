package com.hbm.inventory.gui;

import org.apache.commons.lang3.math.NumberUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.hbm.inventory.container.ContainerPhysicalMutagenesisIrradiator;
import com.hbm.lib.RefStrings;
import com.hbm.module.NumberDisplay;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toserver.NBTControlPacket;
import com.hbm.tileentity.machine.TileEntityPhysicalMutagenesisIrradiator;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class GUIPhysicalMutagenesisIrradiator extends GuiInfoContainer {

	private static final ResourceLocation texture = new ResourceLocation(RefStrings.MODID + ":textures/gui/machine/gui_physical_mutagenesis_irradiator.png");
	private TileEntityPhysicalMutagenesisIrradiator irradiator;
	private GuiTextField field;
	private NumberDisplay display;
	byte timer;
	private int beamAnimationTicks = 0;
	private float beamOffset = 0F;

	public GUIPhysicalMutagenesisIrradiator(InventoryPlayer invPlayer, TileEntityPhysicalMutagenesisIrradiator irradiator) {
		super(new ContainerPhysicalMutagenesisIrradiator(invPlayer, irradiator));
		this.irradiator = irradiator;

		this.xSize = 182; // Correct width as per user specification
		this.ySize = 240; // Adjusted for inventory at 158 and hotbar at 216

		// Create NumberDisplay at the text field input area - moved 35px left and 8px up from 164:20
		this.display = new NumberDisplay(this, 129, 12, 0x08FF00).setDigitLength(3);
	}

	@Override
	public void initGui() {
		super.initGui();

		this.guiLeft = (this.width - this.xSize) / 2;
		this.guiTop = (this.height - this.ySize) / 2;

		Keyboard.enableRepeatEvents(true);

		// Text field at 129:12 (moved 35px left, 8px up), size 33x16 like Research Reactor
		this.field = new GuiTextField(this.fontRendererObj, guiLeft + 129, guiTop + 12, 33, 16);
		this.field.setEnableBackgroundDrawing(false);
		this.field.setMaxStringLength(3);

		// Set field to current mutation strength value (after guiLeft/guiTop are set)
		this.field.setText(String.valueOf(irradiator.mutationStrength));
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float f) {
		super.drawScreen(mouseX, mouseY, f);
	}

	@Override
	protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
		this.fontRendererObj.drawString(I18n.format("container.inventory"), 8, 158 - 10, 4210752);

		// Draw "PMI" label at 5:109
		this.fontRendererObj.drawString("PMI", 5, 109, 15066597);

		// Display current mutation strength percentage
		if(irradiator != null) {
			String percentStr = irradiator.mutationStrength + "%";
			this.fontRendererObj.drawString(percentStr, 5, 4, 0x08FF00);

			// Debug: Display base radiation, applied radiation, and calculated mutation strength
			float baseRad = irradiator.getBaseRadiation();
			float appliedRad = irradiator.getCurrentRadiation();
			int mappedStrength = appliedRad > 0 ? (int)Math.min(10, Math.max(1, appliedRad / 10.0F)) : 0;

			this.fontRendererObj.drawString("BASE: " + String.format("%.2f", baseRad), 5, 120, 0xFFFFFF);
			this.fontRendererObj.drawString("RAD: " + String.format("%.2f", appliedRad), 5, 130, 0xFFFFFF);
			this.fontRendererObj.drawString("STR: " + mappedStrength, 5, 140, 0xFFFFFF);
			this.fontRendererObj.drawString("PRG: " + irradiator.getProgress() + "/" + irradiator.maxProgress, 5, 150, 0xFFFFFF);
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		super.mouseClicked(mouseX, mouseY, button);
		this.field.mouseClicked(mouseX, mouseY, button);

		// Enable blinking when clicking on text field
		if(guiLeft + 129 <= mouseX && guiLeft + 129 + 33 > mouseX &&
		   guiTop + 12 < mouseY && guiTop + 12 + 16 >= mouseY) {
			display.setBlinks(true);
		} else {
			display.setBlinks(false);
		}

		// Button at 168:8, size 11x20
		if(guiLeft + 168 <= mouseX && guiLeft + 168 + 11 > mouseX &&
		   guiTop + 8 < mouseY && guiTop + 8 + 20 >= mouseY) {

			int percentage;

			if(NumberUtils.isNumber(field.getText())) {
				percentage = (int)MathHelper.clamp_double(Double.parseDouble(field.getText()), 0, 100);
				field.setText(percentage + "");
			} else {
				return;
			}

			NBTTagCompound control = new NBTTagCompound();
			control.setInteger("mutationStrength", percentage);
			timer = 15;

			PacketDispatcher.wrapper.sendToServer(new NBTControlPacket(control, irradiator.xCoord, irradiator.yCoord, irradiator.zCoord));
			mc.getSoundHandler().playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("random.click"), 1.0F));
		}
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		Minecraft.getMinecraft().getTextureManager().bindTexture(texture);

		drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);

		// Draw button pressed state if timer is active
		if(timer > 0) {
			drawTexturedModalRect(guiLeft + 168, guiTop + 8, 183, 0, 11, 20);
			timer--;
		}

		// Draw the number display
		if(NumberUtils.isDigits(field.getText())) {
			int level = (int)MathHelper.clamp_double(Double.parseDouble(field.getText()), 0, 100);
			field.setText(level + "");
			display.drawNumber(level);
		} else {
			field.setText("0");
			display.drawNumber(0);
		}

		// Draw beam animation only during active mutation (not when complete or idle)
		if(irradiator != null && irradiator.getProgress() > 0 && irradiator.getProgress() < irradiator.maxProgress) {
			drawMutationBeam(partialTicks);
		}
	}

	/**
	 * Draws pixelated radiation particles traveling from radioactive material to sample
	 * Inspired by DNA Synthesizer helix animation
	 */
	private void drawMutationBeam(float partialTicks) {
		// Update animation
		beamAnimationTicks++;
		beamOffset += 0.05F;
		if(beamOffset >= 1.0F) {
			beamOffset = 0F;
		}

		// Start position (radioactive item area): X 83-92, Y 46
		int startX = guiLeft + 87; // Center of range 83-92
		int startY = guiTop + 46;

		// End position (sample area): X 83-92, Y 111
		int endX = guiLeft + 87; // Same X (vertical beam)
		int endY = guiTop + 111;

		int pathHeight = endY - startY; // 65 pixels

		// Setup OpenGL for drawing pixelated particles
		GL11.glPushMatrix();
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

		// Get radiation-based color (green to yellow to red based on radiation level)
		float radiation = irradiator.getCurrentRadiation();
		float colorFactor = Math.min(1.0F, radiation / 100.0F);

		float red = colorFactor;
		float green = 1.0F - (colorFactor * 0.5F);
		float blue = 0.0F;

		// Create multiple particles traveling at different speeds
		int particleCount = 5;
		int segments = 20; // Resolution of sine wave

		for(int p = 0; p < particleCount; p++) {
			// Offset each particle in time
			float particleProgress = ((beamAnimationTicks + p * 4) % 40) / 40.0F;

			// Calculate position along path
			int currentY = startY + (int)(pathHeight * particleProgress);

			// Add sine wave oscillation (amplitude of 4 pixels)
			float sineOffset = (float)Math.sin((particleProgress + beamOffset + p * 0.2F) * Math.PI * 6) * 4.0F;
			int currentX = startX + (int)sineOffset;

			// Fade alpha based on position (fade out near end)
			float alpha = 0.9F - (particleProgress * 0.3F);

			// Draw pixelated particle (3x3 pixels with glow - 1 pixel wider than before)
			int particleColor = (int)(alpha * 255) << 24 | (int)(red * 255) << 16 | (int)(green * 255) << 8;

			// Core particle (3x3 instead of 2x2)
			drawRect(currentX - 1, currentY - 1, currentX + 2, currentY + 2, particleColor | 0xFF000000);

			// Glow effect (5x5 with reduced alpha instead of 4x4)
			int glowColor = (int)(alpha * 128) << 24 | (int)(red * 255) << 16 | (int)(green * 255) << 8;
			drawRect(currentX - 2, currentY - 2, currentX - 1, currentY - 1, glowColor);
			drawRect(currentX + 2, currentY - 2, currentX + 3, currentY - 1, glowColor);
			drawRect(currentX - 2, currentY + 2, currentX - 1, currentY + 3, glowColor);
			drawRect(currentX + 2, currentY + 2, currentX + 3, currentY + 3, glowColor);

			// Draw trail behind particle
			for(int i = 1; i <= 3; i++) {
				float trailProgress = particleProgress - (i * 0.05F);
				if(trailProgress >= 0) {
					int trailY = startY + (int)(pathHeight * trailProgress);
					float trailSineOffset = (float)Math.sin((trailProgress + beamOffset + p * 0.2F) * Math.PI * 6) * 4.0F;
					int trailX = startX + (int)trailSineOffset;

					float trailAlpha = alpha * (1.0F - i * 0.25F);
					int trailColor = (int)(trailAlpha * 255) << 24 | (int)(red * 200) << 16 | (int)(green * 200) << 8;

					// Single pixel trail
					drawRect(trailX, trailY, trailX + 1, trailY + 1, trailColor | 0xFF000000);
				}
			}
		}

		GL11.glDisable(GL11.GL_BLEND);
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glPopMatrix();
	}

	@Override
	protected void keyTyped(char c, int i) {
		if(this.field.textboxKeyTyped(c, i))
			return;

		if(i == 1 || i == this.mc.gameSettings.keyBindInventory.getKeyCode()) {
			this.mc.thePlayer.closeScreen();
			return;
		}

		super.keyTyped(c, i);
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}
}

