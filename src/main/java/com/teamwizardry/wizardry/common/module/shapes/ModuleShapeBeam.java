package com.teamwizardry.wizardry.common.module.shapes;

import java.util.UUID;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.spell.IContinuousModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.ContextSuper;
import com.teamwizardry.wizardry.api.spell.annotation.ModuleOverride;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleShape;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceShape;
import com.teamwizardry.wizardry.api.spell.module.ModuleOverrideSuper;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RayTrace;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.LOOK;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="shape_beam")
public class ModuleShapeBeam implements IModuleShape, IContinuousModule {

	public static final String BEAM_OFFSET = "beam offset";
	public static final String BEAM_CAST = "beam cast";

	/** By staff, and by the ring in it. */
	private static final Map<ItemStack, Map<UUID, BeamTicker>> beamTickMap = new WeakHashMap<>();

	/** The staff can be in either hand. */
	private static ItemStack getStaff(LivingEntity caster) {
		return caster.isUsingItem() ? caster.getUseItem() : caster.getMainHandItem();
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_range", "modifier_increase_potency"};
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean ignoreResultsForRendering() {
		return true;
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean shouldRunChildren() {
		return false;
	}

	/**
	 * {@inheritDoc}
	 */
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean run(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		Vec3 look = spell.getData(LOOK);
		Vec3 position = spell.getOrigin(world);
		Entity caster = spell.getCaster(world);

		if (look == null || position == null || !(caster instanceof LivingEntity)) return false;
		ItemStack stack = getStaff((LivingEntity) caster);
		if (stack.isEmpty()) return true;
		BeamTicker ticker = beamTickMap.computeIfAbsent(stack, key -> new HashMap<>()).computeIfAbsent(spellRing.getUUID(), key -> new BeamTicker());

		double range = spellRing.getAttributeValue(world, AttributeRegistry.RANGE, spell);
		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);

		double beamOffset = ticker.ticks + potency;

		if (beamOffset >= ConfigValues.beamTimer) {
			beamOffset %= ConfigValues.beamTimer;
			if (!spellRing.taxCaster(world, spell, true)) {
				ticker.ticks = beamOffset;
				return false;
			}

			IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
			overrides.onRunBeam(world, spell, spellRing);

			HitResult trace = new RayTrace(world, look, position, range)
					.setEntityFilter(input -> input != caster)
					.setReturnLastUncollidableBlock(true)
					.setIgnoreBlocksWithoutBoundingBoxes(true)
					.trace();

			spell.processTrace(trace, look.scale(range));

			if (spellRing.getChildRing() != null)
				spellRing.getChildRing().runSpellRing(world, spell, true);
		}

		ticker.ticks = beamOffset;
		return true;
	}

	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceShape instance, SpellData data, SpellRing ring, float partialTicks) {

		Vec3 look = data.getData(LOOK);
		Vec3 position = data.getOrigin(world);
		Entity caster = data.getCaster(world);

		if (look == null || position == null || !(caster instanceof LivingEntity)) return data;

		double range = ring.getAttributeValue(world, AttributeRegistry.RANGE, data);

		double interpPosX = caster.xOld + (caster.getX() - caster.xOld) * partialTicks;
		double interpPosY = caster.yOld + (caster.getY() - caster.yOld) * partialTicks;
		double interpPosZ = caster.zOld + (caster.getZ() - caster.zOld) * partialTicks;

		HitResult result = new RayTrace(world, look, new Vec3(interpPosX, interpPosY + caster.getEyeHeight(), interpPosZ), range)
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(true)
				.trace();

		data.processTrace(result, look.scale(range));

		Vec3 target = data.getTarget(world);
		if (target == null) return data;

		RenderUtils.drawCircle(target, 0.3, true, false);
		return data;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceShape instance, SpellData spell, SpellRing spellRing) {
		IShapeOverrides overrides = spellRing.getOverrideHandler().getConsumerInterface(IShapeOverrides.class);
		if (overrides.onRenderBeam(world, spell, spellRing))
			return;

		Vec3 look = spell.getData(LOOK);
		Vec3 position = spell.getOrigin(world);
		Entity caster = spell.getCaster(world);

		if (look == null || position == null || !(caster instanceof LivingEntity)) return;
		ItemStack stack = getStaff((LivingEntity) caster);
		if (stack.isEmpty()) return;

		double range = spellRing.getAttributeValue(world, AttributeRegistry.RANGE, spell);

		HitResult trace = new RayTrace(world, look, position, range)
				.setEntityFilter(input -> input != caster)
				.setReturnLastUncollidableBlock(true)
				.setIgnoreBlocksWithoutBoundingBoxes(true)
				.trace();

		Vec3 target = trace.getLocation();

		if (target == null) return;

		LibParticles.SHAPE_BEAM(world, target, spell.getOriginHand(world), RandUtil.nextBoolean() ? spellRing.getPrimaryColor() : spellRing.getSecondaryColor());
	}

	public static class BeamTicker {

		double ticks = 0;

		BeamTicker() {
		}
	}
	
	///////////
	
	@ModuleOverride("shape_beam_render")
	public boolean onRenderBeam(Level world, SpellData data, SpellRing shape) {
		// Default implementation
		return false;
	}
	
	@ModuleOverride("shape_beam_run")
	public void onRunBeam(Level world, @ContextSuper ModuleOverrideSuper ovdSuper, SpellData data, SpellRing shape) {
		// Default implementation
	}
}
