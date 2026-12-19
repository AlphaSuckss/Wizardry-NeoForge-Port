package com.teamwizardry.wizardry.client.jei;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.crafting.mana.FluidRecipe;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;

import java.util.Arrays;
import java.util.List;

/** What items turn into in a pool of mana or another fluid. */
public class FluidCraftingCategory extends AbstractRecipeCategory<FluidRecipe> {
	public static final RecipeType<FluidRecipe> TYPE = new RecipeType<>(Wizardry.location("fluid"), FluidRecipe.class);
	private static final int BUCKET = 1000;
	private static final int INFO_X = 64;
	private static final int INFO_Y = 3;

	private final IDrawable background;
	private final IDrawable row;
	private final IDrawable info;

	public FluidCraftingCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("jei.recipe.wizardry:fluid"), gui.createDrawableItemStack(ItemMod.stack(ModItems.ORB, 1, 1)), 76, 100);
		ResourceLocation texture = Wizardry.location("textures/gui/categories.png");
		background = gui.createDrawable(texture, 0, 0, 76, 100);
		row = gui.createDrawable(texture, 0, 128, 54, 18);
		info = gui.drawableBuilder(ResourceLocation.fromNamespaceAndPath("jei", "textures/jei/atlas/gui/icons/info.png"), 0, 0, 16, 16).setTextureSize(16, 16).build();
	}

	private static void addInput(IRecipeSlotBuilder slot, Ingredient input, FluidRecipe recipe) {
		slot.addItemStacks(Arrays.stream(input.getItems()).filter(stack -> recipe.output().isEmpty() || !ItemStack.isSameItemSameComponents(stack, recipe.output())).toList());
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, FluidRecipe recipe, IFocusGroup focuses) {
		addInput(builder.addInputSlot(1, 14), recipe.input(), recipe);
		builder.addInputSlot(30, 14).addFluidStack(recipe.fluid(), BUCKET);
		List<Ingredient> extra = recipe.extraInputs();
		for (int i = 0; i < Math.min(9, extra.size()); i++) addInput(builder.addInputSlot(12 + i % 3 * 18, 47 + i / 3 * 18), extra.get(i), recipe);

		IRecipeSlotBuilder output = builder.addOutputSlot(59, 14);
		if (recipe.block() == null) {
			output.addItemStack(recipe.output());
			return;
		}
		Fluid made = recipe.block().getFluidState().getType();
		if (recipe.block().getFluidState().isEmpty()) output.addItemStack(new ItemStack(recipe.block().getBlock()));
		else output.addFluidStack(made, BUCKET);
	}

	private static boolean hasInfo(FluidRecipe recipe) {
		return recipe.block() != null || recipe.consume() || recipe.required() > 1;
	}

	@Override
	public void draw(FluidRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		background.draw(graphics);
		for (int i = 0; i < Math.min(3, (recipe.extraInputs().size() + 2) / 3); i++) row.draw(graphics, 11, 46 + 18 * i);
		if (!hasInfo(recipe)) return;
		graphics.pose().pushPose();
		graphics.pose().translate(INFO_X, INFO_Y, 0);
		graphics.pose().scale(0.5f, 0.5f, 1);
		info.draw(graphics);
		graphics.pose().popPose();
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, FluidRecipe recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
		if (!hasInfo(recipe) || mouseX < INFO_X || mouseX >= INFO_X + 8 || mouseY < INFO_Y || mouseY >= INFO_Y + 8) return;
		if (recipe.block() != null) tooltip.add(Component.translatable("jei.recipe.block.wizardry:fluid"));
		if (recipe.consume() && (recipe.block() == null || recipe.required() > 1)) tooltip.add(Component.translatable("jei.recipe.consumes.wizardry:fluid"));
		if (recipe.required() > 1) tooltip.add(Component.translatable("jei.recipe.requires.wizardry:fluid", recipe.required()));
	}

	@Override
	public ResourceLocation getRegistryName(FluidRecipe recipe) {
		return recipe.id();
	}
}
