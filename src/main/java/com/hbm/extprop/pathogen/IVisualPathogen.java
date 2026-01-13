package com.hbm.extprop.pathogen;

import com.hbm.render.util.RashRenderer;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.EntityLivingBase;

/**
 * Interface for pathogens that render visual effects on the entity's skin/model.
 * Implement this interface to add rashes, lesions, discoloration, or other visual symptoms.
 */
public interface IVisualPathogen {

	/**
	 * Gets the rash texture to render for this pathogen.
	 * The texture is generated once and cached, so this is efficient to call every frame.
	 *
	 * @param entity The infected entity
	 * @param infectedTime The time in ticks the entity has been infected
	 * @return RashTexture to render, or null if no rash should be shown
	 */
	@SideOnly(Side.CLIENT)
	RashRenderer.RashTexture getRashTexture(EntityLivingBase entity, int infectedTime);

	/**
	 * Gets the current growth progress of the rash (0.0 = just started, 1.0 = fully grown)
	 *
	 * @param entity The infected entity
	 * @param infectedTime The time in ticks the entity has been infected
	 * @return Progress value 0-1
	 */
	@SideOnly(Side.CLIENT)
	float getRashProgress(EntityLivingBase entity, int infectedTime);

	/**
	 * Gets the alpha/transparency for the rash
	 *
	 * @param entity The infected entity
	 * @param infectedTime The time in ticks the entity has been infected
	 * @return Alpha value 0-1
	 */
	@SideOnly(Side.CLIENT)
	default float getRashAlpha(EntityLivingBase entity, int infectedTime) {
		return 0.9f;
	}

	/**
	 * Whether the rash should glow (ignore lighting)
	 */
	@SideOnly(Side.CLIENT)
	default boolean isRashGlowing(EntityLivingBase entity, int infectedTime) {
		return false;
	}

	/**
	 * Whether this pathogen's visual effects should be rendered.
	 * Can be used to control when symptoms become visible.
	 *
	 * @param entity The infected entity
	 * @param infectedTime The time in ticks the entity has been infected
	 * @return true if rash should be rendered
	 */
	@SideOnly(Side.CLIENT)
	default boolean shouldRenderRash(EntityLivingBase entity, int infectedTime) {
		return infectedTime > 0;
	}
}
