package com.teamwizardry.wizardry.crafting.burnable;

import com.teamwizardry.wizardry.init.ModEntities;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import javax.annotation.Nullable;
import java.util.Map;

/** An item on the ground that a fire turns into something else instead of destroying it. */
public class EntityBurnableItem extends ItemEntity {
	@Nullable
	private FireRecipe recipe;
	/** Resting items only notice the fire they are in every few ticks. */
	private static final int BURN_TICKS = 5;
	private int burnTicks;

	public EntityBurnableItem(EntityType<? extends EntityBurnableItem> type, Level level) {
		super(type, level);
	}

	public EntityBurnableItem(Level level, double x, double y, double z, ItemStack stack) {
		this(ModEntities.BURNABLE_ITEM, level);
		setPos(x, y, z);
		setItem(stack);
	}

	@Nullable
	private static FireRecipe findRecipe(ItemStack stack) {
		if (stack.isEmpty() || stack.is(Items.REDSTONE) && ModList.get().isLoaded("fluxnetworks")) return null;
		for (Map.Entry<Ingredient, FireRecipe> entry : FireRecipes.RECIPES.entrySet())
			if (entry.getKey().test(stack) && !ItemStack.isSameItem(entry.getValue().output, stack)) return entry.getValue();
		return null;
	}

	public static boolean isBurnable(ItemStack stack) {
		return findRecipe(stack) != null;
	}

	@Override
	public void tick() {
		super.tick();
		if (recipe == null || level().isClientSide) return;
		if (burnTicks <= 0) {
			recipe.reset();
			return;
		}
		burnTicks--;
		recipe.tick(level(), blockPosition());
		if (!recipe.isFinished()) return;
		ItemStack done = recipe.finish(this);
		// A stack of blocks can make more than one stack. Larger ones cannot be saved.
		while (done.getCount() > done.getMaxStackSize()) {
			EntityBurnableItem more = new EntityBurnableItem(level(), getX(), getY(), getZ(), done.split(done.getMaxStackSize()));
			more.setPickUpDelay(5);
			more.setDeltaMovement(random.nextGaussian() * 0.1, 0.8, random.nextGaussian() * 0.1);
			level().addFreshEntity(more);
		}
		setItem(done);
		setPickUpDelay(5);
		setDeltaMovement(getDeltaMovement().x, 0.8, getDeltaMovement().z);
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		if (source.is(DamageTypeTags.IS_FIRE)) {
			burnTicks = BURN_TICKS;
			return true;
		}
		return super.isInvulnerableTo(source);
	}

	@Override
	public void lavaHurt() {
		burnTicks = BURN_TICKS;
	}

	@Override
	public void setItem(ItemStack stack) {
		super.setItem(stack);
		FireRecipe found = findRecipe(stack);
		// Each item burns on its own clock.
		recipe = found == null ? null : found.copy();
	}

	@Override
	public boolean isOnFire() {
		return false;
	}
}
