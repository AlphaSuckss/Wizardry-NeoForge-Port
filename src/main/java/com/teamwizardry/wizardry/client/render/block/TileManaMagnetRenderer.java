package com.teamwizardry.wizardry.client.render.block;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.tile.TileManaMagnet;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.tesr.TileRenderHandler;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.awt.Color;

public class TileManaMagnetRenderer extends TileRenderHandler<TileManaMagnet> {
	private static final ResourceLocation MANA_ORB = Wizardry.location("textures/blocks/mana_orb_cube.png");

	public TileManaMagnetRenderer(TileManaMagnet tile) {
		super(tile);
	}

	@Override
	public void render(float partialTicks, int destroyStage, float alpha) {
		if (tile.manaOrb == null) return;
		GlStateManager.enableBlend();
		GlStateManager.disableCull();
		GlStateManager.translate(0.5, 0.5 + Mth.sin((ClientTickHandler.getTicks() + partialTicks) / 10) / 8, 0.5);
		GlStateManager.bindTexture(MANA_ORB);
		TileOrbHolderRenderer.renderCube(0.1, Color.WHITE);
	}
}
