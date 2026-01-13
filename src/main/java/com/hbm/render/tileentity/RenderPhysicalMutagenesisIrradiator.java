package com.hbm.render.tileentity;

import org.lwjgl.opengl.GL11;

import com.hbm.main.ResourceManager;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

public class RenderPhysicalMutagenesisIrradiator extends TileEntitySpecialRenderer {

	@Override
	public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float f) {

		GL11.glPushMatrix();
		GL11.glTranslated(x + 0.5, y, z + 0.5);
		GL11.glEnable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_CULL_FACE);

		int meta = tile.getBlockMetadata();
		ForgeDirection facing = ForgeDirection.getOrientation(meta);

		switch(facing) {
		case SOUTH:
			GL11.glRotatef(0, 0F, 1F, 0F);
			break;
		case WEST:
			GL11.glRotatef(90, 0F, 1F, 0F);
			break;
		case NORTH:
			GL11.glRotatef(180, 0F, 1F, 0F);
			break;
		case EAST:
			GL11.glRotatef(270, 0F, 1F, 0F);
			break;
		default:
			break;
		}

		GL11.glShadeModel(GL11.GL_SMOOTH);
		bindTexture(ResourceManager.physical_mutagenesis_irradiator_tex);
		ResourceManager.physical_mutagenesis_irradiator.renderAll();
		GL11.glShadeModel(GL11.GL_FLAT);

		GL11.glEnable(GL11.GL_CULL_FACE);
		GL11.glPopMatrix();
	}
}

