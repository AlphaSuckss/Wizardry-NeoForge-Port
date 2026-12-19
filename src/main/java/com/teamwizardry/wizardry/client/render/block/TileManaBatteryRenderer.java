package com.teamwizardry.wizardry.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.phys.AABB;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.block.IStructure;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.util.ColorUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.core.renderer.StructureErrorRenderer;
import com.teamwizardry.wizardry.common.tile.TileManaBattery;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.init.ModStructures;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpCircle;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.tesr.TileRenderHandler;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.awt.Color;
import java.util.Set;

@EventBusSubscriber(value = Dist.CLIENT, modid = Wizardry.MODID, bus = EventBusSubscriber.Bus.MOD)
public class TileManaBatteryRenderer extends TileRenderHandler<TileManaBattery> {
	private static final ModelResourceLocation RING = ModelResourceLocation.standalone(Wizardry.location("block/mana_crystal_ring"));
	private static final ModelResourceLocation RING_OUTER = ModelResourceLocation.standalone(Wizardry.location("block/mana_crystal_ring_outer"));
	private static final ModelResourceLocation CRYSTAL = ModelResourceLocation.standalone(Wizardry.location("block/mana_crystal"));
	private Set<BlockPos> errors = Set.of();
	private int lastCheck = -100;

	public TileManaBatteryRenderer(TileManaBattery tile) {
		super(tile);
	}

	@SubscribeEvent
	public static void registerModels(ModelEvent.RegisterAdditional event) {
		event.register(RING);
		event.register(RING_OUTER);
		event.register(CRYSTAL);
	}

	@Override
	public AABB getBounds() {
		// What is wrong with the structure is shown all around it.
		return errors.isEmpty() ? super.getBounds() : AABB.INFINITE;
	}

	@Override
	public void render(float partialTicks, int destroyStage, float alpha) {
		float ticks = ClientTickHandler.getTicks() + partialTicks;
		double max = ManaManager.getMaxMana(tile.getWizardryCap());
		float fill = max <= 0 ? 0 : (float) (ManaManager.getMana(tile.getWizardryCap()) / max) / 40.0f;
		PoseStack pose = new PoseStack();
		pose.translate(0, 0.5 + Math.sin(ticks / 40) / 8, 0);
		pose.pushPose();
		// A full crystal shakes.
		pose.translate(RandUtil.nextDouble(-fill, fill), RandUtil.nextDouble(-fill, fill), RandUtil.nextDouble(-fill, fill));
		GlStateManager.batchModel(CRYSTAL, pose);
		pose.popPose();

		pose.translate(0.5, 0, 0.5);
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(ticks));
		pose.translate(-0.5, 0, -0.5);
		GlStateManager.batchModel(RING, pose);
		pose.popPose();
		pose.mulPose(Axis.YP.rotationDegrees(-ticks));
		pose.translate(-0.5, 0, -0.5);
		GlStateManager.batchModel(RING_OUTER, pose);
		GlStateManager.drawBatch();

		if (!tile.isCreative() && ClientTickHandler.getTicks() - lastCheck >= 20 && tile.getBlockState().getBlock() instanceof IStructure structure) {
			lastCheck = ClientTickHandler.getTicks();
			errors = tile.wasStructureComplete() ? Set.of() : structure.testStructure(tile.getLevel(), tile.getBlockPos());
		}
		if (!errors.isEmpty()) {
			errors.forEach(StructureErrorRenderer::addError);
			if (tile.revealStructure) {
				ModStructures.structureManager.draw(ModStructures.MANA_BATTERY, tile.getBlockPos(), errors, (float) (Math.sin(ticks / 10.0) + 1) / 10.0f + 0.3f);
				return;
			}
		}

		if (!isNewTick()) return;
		Vec3 center = Vec3.atCenterOf(tile.getBlockPos());
		if (tile.getBlockState().is(ModBlocks.CREATIVE_MANA_BATTERY)) {
			double angle = ClientTickHandler.getTicks() / 10.0;
			ParticleBuilder builder = new ParticleBuilder(10);
			builder.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			builder.setCollision(true);
			builder.disableRandom();
			builder.disableMotionCalculation();
			ParticleSpawner.spawn(builder, tile.getLevel(), new InterpCircle(center, new Vec3(Math.cos(angle), Math.cos(angle), Math.sin(angle)), 1.5f), 20, 0, (i, build) -> {
				build.setScale(0.5f);
				build.setColor(new Color(0xd600d2));
				build.setAlphaFunction(new InterpFloatInOut(1, 1));
				build.setLifetime(RandUtil.nextInt(5, 10));
			});
		} else if (ClientTickHandler.getTicks() % 10 == 0 && ManaManager.forObject(tile.getWizardryCap()).isManaFull()) {
			ParticleBuilder helix = new ParticleBuilder(20);
			helix.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			helix.setAlphaFunction(new InterpFloatInOut(0.1f, 0.4f));
			ParticleSpawner.spawn(helix, tile.getLevel(), new StaticInterp<>(center), 4, 0, (i, build) -> {
				double theta = 2 * Math.PI * RandUtil.nextFloat();
				double r = RandUtil.nextFloat();
				build.setColor(ColorUtils.changeColorAlpha(new Color(0x0097FF), RandUtil.nextInt(50, 200)));
				build.setScale(RandUtil.nextFloat(0.5f, 1.2f));
				build.setMotion(new Vec3(r * Math.cos(theta), RandUtil.nextDouble(-1, 1), r * Math.sin(theta)).scale(0.05));
				build.setLifetime(RandUtil.nextInt(20, 40));
			});
		}
	}
}
