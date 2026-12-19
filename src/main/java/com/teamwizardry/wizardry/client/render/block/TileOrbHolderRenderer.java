package com.teamwizardry.wizardry.client.render.block;

import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.common.tile.TileOrbHolder;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.tesr.TileRenderHandler;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.awt.Color;

public class TileOrbHolderRenderer extends TileRenderHandler<TileOrbHolder> {
	private static final ResourceLocation MANA_ORB = Wizardry.location("textures/blocks/mana_orb_cube.png");
	private static final ResourceLocation GLASS_ORB = Wizardry.location("textures/blocks/glass_orb_cube.png");
	private static final double TX = 0.25;
	private int lastSearch = -100;
	/** The way from a mana battery nearby, which pulls at the orb. */
	@Nullable
	private Vec3 pull;

	public TileOrbHolderRenderer(TileOrbHolder tile) {
		super(tile);
	}

	private void findBattery() {
		if (ClientTickHandler.getTicks() - lastSearch < 100) return;
		// Not all of them in the same tick.
		lastSearch = ClientTickHandler.getTicks() - RandUtil.nextInt(20);
		pull = null;
		BlockPos center = tile.getBlockPos();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-6, -6, -6), center.offset(5, 5, 5)))
			if (tile.getLevel().getBlockState(pos).is(ModBlocks.MANA_BATTERY)) {
				pull = Vec3.atLowerCornerOf(center.subtract(pos)).normalize();
				return;
			}
	}

	@Override
	public void render(float partialTicks, int destroyStage, float alpha) {
		if (!tile.containsCell()) return;
		findBattery();
		float ticks = ClientTickHandler.getTicks() + partialTicks;
		double sin = Math.sin((ticks + (tile.getBlockPos().hashCode() & 1023)) / 10.0);
		GlStateManager.enableBlend();
		GlStateManager.disableCull();
		GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		GlStateManager.translate(0.5, 0.5, 0.5);
		if (pull != null) GlStateManager.translate(sin * pull.x / 5, sin * pull.y / 5, sin * pull.z / 5);
		else GlStateManager.translate(0, sin / 10, 0);
		GlStateManager.rotate(ticks * 4, 0, 1, 0);
		GlStateManager.translate(0, 0.6, 0);
		GlStateManager.rotate(45, 1, 0, 1);

		float fill = (float) (ManaManager.getMana(tile.getWizardryCap()) / Math.max(1, ManaManager.getMaxMana(tile.getWizardryCap())));
		GlStateManager.bindTexture(MANA_ORB);
		renderCube(0.13, new Color(1f, 1f, 1f, Mth.clamp(fill, 0, 1)));
		GlStateManager.bindTexture(GLASS_ORB);
		renderCube(0.135, new Color(1f, 1f, 1f, 0.8f));
	}

	private static void side(BufferBuilder buffer, double scale, Color color, Direction facing, double u, double v) {
		for (int corner = 0; corner <= 0b11; corner++) {
			// Around the side, not from one row to the next.
			int vertex = corner ^ corner >> 1;
			int vertexU = vertex & 0b1;
			int vertexV = (vertex & 0b10) >> 1;
			int crossU = 1 - 2 * vertexU;
			int crossV = 1 - 2 * vertexV;
			int x = facing.getStepX() == 0 ? crossU : facing.getStepX();
			int z = facing.getStepZ() == 0 ? crossV : facing.getStepZ();
			int y = facing.getStepY() == 0 ? facing.getStepX() != 0 ? crossU : crossV : facing.getStepY();
			buffer.pos(scale * x, scale * y, scale * z).tex((u + vertexU) * TX, (v + vertexV) * TX).color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()).endVertex();
		}
	}

	public static void renderCube(double scale, Color color) {
		Tessellator tessellator = Tessellator.getInstance();
		BufferBuilder buffer = tessellator.getBuffer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		side(buffer, scale, color, Direction.DOWN, 2, 0);
		side(buffer, scale, color, Direction.UP, 1, 0);
		side(buffer, scale, color, Direction.NORTH, 1, 1);
		side(buffer, scale, color, Direction.SOUTH, 3, 1);
		side(buffer, scale, color, Direction.WEST, 2, 1);
		side(buffer, scale, color, Direction.EAST, 0, 1);
		tessellator.draw();
	}
}
