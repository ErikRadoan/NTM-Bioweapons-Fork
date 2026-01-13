package com.hbm.render.tileentity;

import com.hbm.blocks.ModBlocks;
import com.hbm.lib.RefStrings;
import com.hbm.main.ResourceManager;
import com.hbm.render.item.ItemRenderBase;
import com.hbm.tileentity.machine.TileEntityCellCultureIncubator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

public class RenderCellCultureIncubator extends TileEntitySpecialRenderer implements IItemRendererProvider {

    private static final ResourceLocation TEX = new ResourceLocation(RefStrings.MODID, "textures/models/machines/cell_culture_incubator.png");

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        if(!(tileEntity instanceof TileEntityCellCultureIncubator)) return;
        TileEntityCellCultureIncubator incubator = (TileEntityCellCultureIncubator) tileEntity;
        int meta = tileEntity.getBlockMetadata();

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);

        float rotation = 0;
        switch(meta) {
            case 2: rotation = 0; break;    // North
            case 3: rotation = 180; break;  // South
            case 4: rotation = 90; break;   // West
            case 5: rotation = 270; break;  // East
        }
        GL11.glRotatef(rotation, 0, 1, 0);

        bindTexture(TEX);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);

        // Choose model based on whether incubator has items
        if(incubator.hasItems()) {
            ResourceManager.cell_culture_incubator_full.renderAll();
        } else {
            ResourceManager.cell_culture_incubator.renderAll();
        }

        GL11.glPopMatrix();
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.cell_culture_incubator);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            public void renderInventory() {
                GL11.glTranslated(0, -3, 0);
                GL11.glRotated(-90, 0, 1, 0);
                GL11.glScaled(10, 10, 10);
            }
            public void renderCommon() {
                bindTexture(TEX);
                ResourceManager.cell_culture_incubator.renderAll();
            }
        };
    }
}

