package com.teamwizardry.wizardry.common.module.effects.phase;

import java.lang.ref.WeakReference;
import com.mojang.blaze3d.systems.RenderSystem;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.gl.BufferBuilder;
import com.teamwizardry.wizardry.lib.gl.DefaultVertexFormats;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Tessellator;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.HashSet;
import java.util.Set;

/**
 * Created by Demoniaque.
 */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public class PhasedBlockRenderer {

	public static final float WARP_TIME_PERIOD = 40f;
	public static final float WARP_SPACE_PERIOD = 2f;
	public static final float WARP_MAGNITUDE = 0;
	public static final int COLOR = 0x28AEB7;
	public static final float ALPHA = 0.75f;
	public static final float BASE_ALPHA = 0.5f;
	private static Set<PhaseObject> phaseObjects = new HashSet<>();

	public static void addPhase(Level world, Set<BlockPos> blocks, int expiry) {
		phaseObjects.add(new PhaseObject(world, blocks, expiry));
	}

	public static BufferBuilder beginRender() {
		GlStateManager.enableBlend();
		GlStateManager.disableTexture2D();
		GlStateManager.enableCull();
		GlStateManager.depthMask(false);
		GlStateManager.enablePolygonOffset();
		GlStateManager.doPolygonOffset(-0.1f, -1000f);

		GlStateManager.color(1, 1, 1, 1);

		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		RenderSystem.blendEquation(GL14.GL_FUNC_SUBTRACT);

		BufferBuilder buffer = Tessellator.getInstance().getBuffer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);

		return buffer;
	}

	public static void finishRender(BufferBuilder buffer) {
		Tessellator.getInstance().draw();

		RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		GlStateManager.depthMask(true);

		GlStateManager.disablePolygonOffset();
		GlStateManager.enableDepth();
		GlStateManager.enableTexture2D();
	}

	public static void render(PhaseObject object, float time, BufferBuilder buffer) {
		float timeAngle = (float) Math.PI / 2 * (time - object.when) / object.expiry;

		float colorWarp = (Mth.cos(timeAngle) * (1 - BASE_ALPHA) + BASE_ALPHA) / 0xFF;

		float colorR = ((COLOR & 0xFF0000) >> 16) * colorWarp;
		float colorG = ((COLOR & 0xFF00) >> 8) * colorWarp;
		float colorB = (COLOR & 0xFF) * colorWarp;

		for (SurfaceFace side : object.surface) renderFace(side, colorR, colorG, colorB, time, buffer);
	}

	public static void renderFace(SurfaceFace face, float r, float g, float b, float time, BufferBuilder buffer) {
		for (float[] vertexData : face.shapeData) {
			float timeAngle = (float) Math.PI * time / WARP_TIME_PERIOD;

			float periodicValue = Mth.sin(timeAngle) * vertexData[6];
			float magnitude = (periodicValue + 1) * WARP_MAGNITUDE + .01f;
			float vectorX = magnitude * vertexData[3];
			float vectorY = magnitude * vertexData[4];
			float vectorZ = magnitude * vertexData[5];

			float x = vertexData[0] + vectorX;
			float y = vertexData[1] + vectorY;
			float z = vertexData[2] + vectorZ;

			buffer.pos((double) face.position.getX() + x, (double) face.position.getY() + y, (double) face.position.getZ() + z).tex(0, 0).color(r, g, b, ALPHA).normal(face.xNormal, face.yNormal, face.zNormal).endVertex();
		}
	}

	@SubscribeEvent
	@OnlyIn(Dist.CLIENT)
	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && !phaseObjects.isEmpty() && Minecraft.getInstance().level != null) GlStateManager.inWorld(event, PhasedBlockRenderer::draw);
	}

	private static void draw() {
		Level level = Minecraft.getInstance().level;
		phaseObjects.removeIf(object -> object.world.get() != level || level.getGameTime() - object.lastWorldTick > object.expiry);

		for (PhaseObject phaseObject : phaseObjects) {
			float time = ClientTickHandler.getTicksInGame() +
					(Minecraft.getInstance().isPaused() ? 0 : ClientTickHandler.getPartialTicks());
			BufferBuilder bufferBuilder = beginRender();
			render(phaseObject, time, bufferBuilder);
			finishRender(bufferBuilder);
		}
	}


	private static class PhaseObject {

		public final WeakReference<Level> world;
		public final long lastWorldTick;
		public final float when;
		public final int expiry;

		private Set<SurfaceFace> surface;

		public PhaseObject(Level world, Set<BlockPos> blocks, int expiry) {
			this.world = new WeakReference<>(world);
			this.surface = SurfaceFace.fromPlaces(blocks);
			this.lastWorldTick = world.getGameTime();
			this.expiry = expiry;
			this.when = ClientTickHandler.getTicksInGame();
		}
	}

	private static class SurfaceFace {
		private static BlockPos.MutableBlockPos VISITOR = new BlockPos.MutableBlockPos();
		public final Direction face;
		public final BlockPos position;
		public final float[][] shapeData = new float[4][7];
		public final float xNormal, yNormal, zNormal;

		public SurfaceFace(Direction face, BlockPos position, Vec3 shapeLocus) {
			this.face = face;
			this.position = position;

			xNormal = -face.getStepX();
			yNormal = -face.getStepY();
			zNormal = -face.getStepZ();

			int direction = -face.getAxisDirection().getStep();
			int renderDirection = face.getAxis().isHorizontal() ? direction : -direction;

			// All of this is relative to the block, as floats are too coarse far from the center of the world.
			float xLocus = (1 - xNormal) / 2;
			float yLocus = (1 - yNormal) / 2;
			float zLocus = (1 - zNormal) / 2;
			float xShear = yNormal - zNormal;
			float yShear = zNormal - xNormal;
			float zShear = xNormal - yNormal;

			float yShearOne = xShear == 0 ? yShear : 0;
			float yShearTwo = xShear != 0 ? yShear : 0;


			int idx = 0;
			for (int shearOne = -renderDirection; shearOne >= -1 && shearOne < 2; shearOne += 2 * renderDirection) {
				for (int shearTwo = shearOne * renderDirection; shearTwo >= -1 && shearTwo < 2; shearTwo -= 2 * shearOne * renderDirection) {

					float directionX = xShear * shearOne;
					float directionY = yShearOne * shearOne + yShearTwo * shearTwo;
					float directionZ = zShear * shearTwo;

					float calculatedX = directionX / 2 + xLocus;
					float calculatedY = directionY / 2 + yLocus;
					float calculatedZ = directionZ / 2 + zLocus;

					float distanceToLocusX = (float) (shapeLocus.x - position.getX()) - calculatedX;
					float distanceToLocusY = (float) (shapeLocus.y - position.getY()) - calculatedY;
					float distanceToLocusZ = (float) (shapeLocus.z - position.getZ()) - calculatedZ;

					// Never 0: one of the corners of a single block is its own middle here.
					float descale = 1e-4f + distanceToLocusX * distanceToLocusX +
							distanceToLocusY * distanceToLocusY +
							distanceToLocusZ * distanceToLocusZ;

					float positionWarp = Mth.sin(((position.getX() + position.getY() + position.getZ()) % 4 + calculatedX + calculatedY + calculatedZ) *
							(float) Math.PI / WARP_SPACE_PERIOD);

					shapeData[idx++] = new float[]{calculatedX, calculatedY, calculatedZ,
							distanceToLocusX / descale, distanceToLocusY / descale, distanceToLocusZ / descale, positionWarp};
				}
			}
		}

		public static Set<SurfaceFace> fromPlaces(Set<BlockPos> places) {
			Set<SurfaceFace> faces = new HashSet<>();

			if (places.isEmpty())
				return faces;

			double total = places.size();
			long xLocus = 0, yLocus = 0, zLocus = 0;

			for (BlockPos pos : places) {
				xLocus += pos.getX();
				yLocus += pos.getY();
				zLocus += pos.getZ();
			}

			Vec3 locus = new Vec3(xLocus / total, yLocus / total, zLocus / total);

			for (BlockPos pos : places) {
				for (Direction facing : Direction.values()) {
					VISITOR.set(pos.getX() + facing.getStepX(),
							pos.getY() + facing.getStepY(),
							pos.getZ() + facing.getStepZ());

					if (!places.contains(VISITOR))
						faces.add(new SurfaceFace(facing, pos, locus));
				}
			}

			return faces;
		}
	}
}
