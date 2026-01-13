package com.hbm.render.tileentity;

import com.hbm.blocks.ModBlocks;
import com.hbm.lib.RefStrings;
import com.hbm.render.item.ItemRenderBase;
import com.hbm.render.loader.HFRWavefrontObject;
import com.hbm.tileentity.machine.TileEntityServerRack;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

public class RenderServerRack extends TileEntitySpecialRenderer implements IItemRendererProvider {

    private static final ResourceLocation TEX = new ResourceLocation(RefStrings.MODID, "textures/models/machines/server_rack.png");
    private static final HFRWavefrontObject MODEL_EMPTY = new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID, "models/machines/server_rack.obj"));
    private static final HFRWavefrontObject MODEL_1 = new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID, "models/machines/server_rack1.obj"));
    private static final HFRWavefrontObject MODEL_2 = new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID, "models/machines/server_rack2.obj"));
    private static final HFRWavefrontObject MODEL_3 = new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID, "models/machines/server_rack3.obj"));

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        if(!(tileEntity instanceof TileEntityServerRack)) return;
        TileEntityServerRack rack = (TileEntityServerRack) tileEntity;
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

        getModelForUnits(rack.compute_unit_number).renderAll();

        GL11.glPopMatrix();
    }

    private HFRWavefrontObject getModelForUnits(int units) {
        if(units >= 3) return MODEL_3;
        if(units == 2) return MODEL_2;
        if(units == 1) return MODEL_1;
        return MODEL_EMPTY;
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.server_rack);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            public void renderInventory() {
                GL11.glTranslated(0, -3, 0);
                GL11.glRotated(-90, 0, 1, 0);
                GL11.glScaled(10.0, 10.0, 10.0);
            }
            public void renderCommon() {
                bindTexture(TEX);
                MODEL_EMPTY.renderAll();
            }
        };
    }
}
