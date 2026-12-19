package com.teamwizardry.wizardry.client.core.renderer;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.capability.player.miscdata.IMiscCapability;
import com.teamwizardry.wizardry.api.capability.player.miscdata.MiscCapabilityProvider;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpBezier3D;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpLine;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Shows what depressed fairies look at and where they would go, while a fairy bell is held. */
@EventBusSubscriber(modid = Wizardry.MODID, value = Dist.CLIENT)
public final class FairyBindingRenderer {
	@Nullable
	private static BlockPos pathTarget;
	@Nullable
	private static Path path;

	private FairyBindingRenderer() {
	}

	private static List<EntityFairy> findFairies() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || !mc.player.getMainHandItem().is(ModItems.FAIRY_BELL)) return List.of();
		return mc.level.getEntitiesOfClass(EntityFairy.class, mc.player.getBoundingBox().inflate(64), fairy -> fairy.getDataFairy() != null && fairy.getDataFairy().isDepressed);
	}

	private static Vec3 top(EntityFairy fairy, float partialTicks) {
		return fairy.getPosition(partialTicks).add(0, fairy.getBbHeight(), 0);
	}

	@SubscribeEvent
	public static void clientTick(ClientTickEvent.Post event) {
		pathTarget = null;
		if (ClientTickHandler.getTicks() % 10 != 0) return;
		for (EntityFairy fairy : findFairies()) {
			Vec3 look = fairy.getLookTarget();
			if (look == null) continue;
			ParticleBuilder glitter = new ParticleBuilder(10);
			glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			glitter.setColor(Color.ORANGE);
			glitter.setCollision(true);
			glitter.disableRandom();
			glitter.disableMotionCalculation();
			ParticleSpawner.spawn(glitter, fairy.level(), new StaticInterp<>(top(fairy, 1)), 1, 0, (i, build) -> {
				build.setScaleFunction(new InterpFloatInOut(0, 1f));
				build.setAlphaFunction(new InterpFloatInOut(0.3f, 1f));
				build.setScale(RandUtil.nextFloat(0.2f, 0.5f));
				build.setLifetime(RandUtil.nextInt(10, 20));
				build.setPositionFunction(new InterpLine(Vec3.ZERO, look));
			});
		}
	}

	@SubscribeEvent
	public static void render(RenderLevelStageEvent event) {
		GlStateManager.inWorld(event, () -> draw(event.getPartialTick().getGameTimeDeltaPartialTick(false)));
	}

	private static void draw(float partialTicks) {
		Minecraft mc = Minecraft.getInstance();
		List<EntityFairy> fairies = findFairies();
		if (fairies.isEmpty() || mc.hitResult == null) return;
		IMiscCapability cap = MiscCapabilityProvider.getCap(mc.player);
		if (cap == null) return;
		UUID selected = cap.getSelectedFairyUUID();

		for (EntityFairy fairy : fairies) {
			Vec3 pos = top(fairy, partialTicks);
			boolean isSelected = fairy.getUUID().equals(selected);
			RenderUtils.drawCircle(pos, 0.25, true, false, Color.YELLOW);
			if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == fairy) {
				if (isSelected) RenderUtils.drawCircle(pos, 0.3, true, false, Color.RED);
				else RenderUtils.drawCircle(pos, (Math.sin(ClientTickHandler.getTicks() / 5.0f) + 2.5) / 10.0, true, false);
			}

			Vec3 look = fairy.getLookTarget();
			if (look != null) {
				RenderUtils.drawCircle(pos.add(look), 0.1, true, false, Color.ORANGE);
				RenderUtils.drawLine(List.of(pos.add(look), pos), Color.ORANGE, true);
			}

			if (!isSelected) continue;
			if (!NBTHelper.getBoolean(mc.player.getMainHandItem(), "moving_mode", true)) {
				Vec3 toHit = mc.hitResult.getLocation().subtract(pos);
				Vec3 hit = pos.add(toHit.normalize().scale(Math.min(toHit.length(), 3)));
				RenderUtils.drawCircle(hit, 0.2, true, false, Color.CYAN);
				RenderUtils.drawLine(List.of(hit, pos), Color.GREEN, true);
			} else if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
				drawPath(fairy, hit);
			}
		}
	}

	private static void drawPath(EntityFairy fairy, BlockHitResult hit) {
		RenderUtils.drawCubeOutline(fairy.level(), hit.getBlockPos(), fairy.level().getBlockState(hit.getBlockPos()), Color.CYAN);
		BlockPos target = hit.getBlockPos().relative(hit.getDirection());
		Vec3 end = Vec3.atCenterOf(target);
		RenderUtils.drawCircle(end, 0.25, true, false, Color.CYAN);

		if (!target.equals(pathTarget)) {
			pathTarget = target;
			path = fairy.getNavigation().createPath(target, 0);
		}
		if (path == null) return;
		List<Vec3> line = new ArrayList<>();
		line.add(fairy.position().add(0, fairy.getBbHeight() / 2, 0));
		for (int i = 0; i < path.getNodeCount(); i++) {
			Vec3 point = path.getEntityPosAtNode(fairy, i);
			if (i == 0 || i == path.getNodeCount() - 1) {
				line.add(point);
				continue;
			}
			// Round the corners.
			Vec3 from = point.lerp(path.getEntityPosAtNode(fairy, i - 1), 0.5);
			Vec3 to = point.lerp(path.getEntityPosAtNode(fairy, i + 1), 0.5);
			line.addAll(new InterpBezier3D(from, to, point.subtract(from).normalize().scale(0.4), point.subtract(to).normalize().scale(0.4)).list(20));
		}
		line.add(end);
		RenderUtils.drawLine(line, Color.GREEN, false);
	}
}
