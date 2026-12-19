package com.teamwizardry.wizardry.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ClientConfigValues;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.util.ColorUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpCircle;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.Map;
import java.util.WeakHashMap;

/** The halos. The crude one is an item on the head, the others are a ring of light. */
public class RenderHaloEntity<T extends LivingEntity, M extends EntityModel<T> & HeadedModel> extends RenderLayer<T, M> {
	private static final Map<LivingEntity, Integer> LAST_TICK = new WeakHashMap<>();
	private static final Map<LivingEntity, Worn> WORN = new WeakHashMap<>();

	private record Worn(ItemStack halo, int tick) {
	}

	/** Every living entity is asked in every frame, so this only looks once per tick. */
	private static ItemStack getHalo(LivingEntity entity) {
		Worn worn = WORN.get(entity);
		if (worn == null || worn.tick != entity.tickCount) WORN.put(entity, worn = new Worn(BaublesSupport.getShownHalo(entity), entity.tickCount));
		return worn.halo;
	}

	public RenderHaloEntity(RenderLayerParent<T, M> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount, float partialTicks, float age, float headYaw, float headPitch) {
		ItemStack halo = getHalo(entity);
		if (halo.isEmpty()) return;
		// TODO: Remove these once we have a cosmetics system
		if (halo.is(ModItems.FAKE_HALO) && !ClientConfigValues.renderCrudeHalo) return;
		if (halo.is(ModItems.REAL_HALO) && !ClientConfigValues.renderRealHalo) return;
		if (halo.is(ModItems.CREATIVE_HALO) && !ClientConfigValues.renderCreativeHalo) return;

		if (halo.is(ModItems.FAKE_HALO)) {
			pose.pushPose();
			getParentModel().getHead().translateAndRotate(pose);
			CustomHeadLayer.translateToHead(pose, entity instanceof Villager || entity instanceof ZombieVillager);
			Minecraft.getInstance().getItemRenderer().renderStatic(entity, halo, ItemDisplayContext.HEAD, false, pose, buffers, entity.level(), light, OverlayTexture.NO_OVERLAY, entity.getId());
			pose.popPose();
			return;
		}

		Integer last = LAST_TICK.put(entity, entity.tickCount);
		if (entity.isInvisible() || last != null && last == entity.tickCount || partialTicks == 1) return;
		Vec3 start = entity.position();
		double height = entity.getBbHeight() + (entity.isCrouching() ? 0.2 : 0.4);
		boolean creative = halo.is(ModItems.CREATIVE_HALO);
		for (Vec3 origin : new InterpCircle(Vec3.ZERO, new Vec3(0, 1, 0), 0.3f, RandUtil.nextFloat(), RandUtil.nextFloat()).list(12)) {
			ParticleBuilder glitter = new ParticleBuilder(6);
			glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			glitter.disableMotionCalculation();
			glitter.disableRandom();
			glitter.setAlphaFunction(new InterpFloatInOut(0.5f, 0.5f));
			glitter.setScaleFunction(new InterpFloatInOut(0.5f, 0.5f));
			glitter.setColor(ColorUtils.changeColorAlpha(RandUtil.nextInt(10) == 0 ? Color.WHITE : creative ? new Color(0xd600d2) : Color.YELLOW, RandUtil.nextInt(60, 100)));
			// It stays with the head while its wearer moves.
			glitter.setPositionFunction(i -> entity.getPosition(ClientTickHandler.getPartialTicks()).subtract(start));
			ParticleSpawner.spawn(glitter, entity.level(), new StaticInterp<>(start.add(0, height, 0).add(origin)), 1);
		}
	}
}
