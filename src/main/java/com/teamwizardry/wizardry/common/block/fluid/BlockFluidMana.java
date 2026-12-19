package com.teamwizardry.wizardry.common.block.fluid;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.block.FluidTracker;
import com.teamwizardry.wizardry.api.item.IPotionEffectExplodable;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.common.advancement.ModAdvancements;
import com.teamwizardry.wizardry.common.core.DamageSourceMana;
import com.teamwizardry.wizardry.crafting.mana.FluidRecipe;
import com.teamwizardry.wizardry.crafting.mana.ManaRecipes;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.property.Properties;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;

@EventBusSubscriber(modid = Wizardry.MODID)
public class BlockFluidMana extends LiquidBlock {
	public BlockFluidMana(FlowingFluid fluid, Properties properties) {
		super(fluid, properties);
	}

	@SubscribeEvent
	public static void onEntityUpdate(EntityTickEvent.Pre event) {
		Entity entity = event.getEntity();
		Level world = entity.level();
		BlockPos pos = entity.blockPosition();
		FluidState fluid = world.getFluidState(pos);
		if (fluid.isEmpty() || entity.getY() > pos.getY() + fluid.getHeight(world, pos)) return;

		if (fluid.getFluidType() == ModFluids.MANA.type) inMana(entity, world, pos);

		// Looking for recipes now and then is enough.
		if (!world.isClientSide && entity instanceof ItemEntity item && (entity.tickCount + entity.getId()) % 5 == 0)
			for (FluidRecipe recipe : ManaRecipes.RECIPES)
				if (recipe.fluid().isSame(fluid.getType()) && recipe.input().test(item.getItem()) && !FluidTracker.INSTANCE.isCrafting(world, pos, recipe.id()))
					FluidTracker.INSTANCE.addManaCraft(world, pos, recipe.build());
	}

	private static void inMana(Entity entity, Level world, BlockPos pos) {
		if (world.isClientSide) LibParticles.FIZZING_AMBIENT(world, entity.position());

		if (entity instanceof LivingEntity living) {
			entity.setDeltaMovement(entity.getDeltaMovement().add(0, 0.003, 0));
			if (!world.isClientSide) {
				MobEffectInstance effect = living.getEffect(ModPotions.NULLIFY_GRAVITY);
				if (effect == null || effect.endsWithin(60)) living.addEffect(new MobEffectInstance(ModPotions.NULLIFY_GRAVITY, 100, 0, true, false));
				if (RandUtil.nextInt(50) == 0) living.hurt(DamageSourceMana.of(world), 0.1f);
			}
		}
		if (entity instanceof ServerPlayer player) {
			if (!player.getAbilities().instabuild && RandUtil.nextInt(50) == 0) player.getFoodData().addExhaustion(1);
		}
		if (!world.isClientSide && entity instanceof ItemEntity item && item.getItem().getItem() instanceof IPotionEffectExplodable)
			FluidTracker.INSTANCE.addManaCraft(world, pos, new ManaRecipes.ExplodableCrafter());
	}
}
