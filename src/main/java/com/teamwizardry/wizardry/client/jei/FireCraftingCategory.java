package com.teamwizardry.wizardry.client.jei;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.crafting.SyncedRecipes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

import java.util.Arrays;

/** What an item turns into when it burns. */
public class FireCraftingCategory extends AbstractRecipeCategory<SyncedRecipes.Fire> {
	public static final RecipeType<SyncedRecipes.Fire> TYPE = new RecipeType<>(Wizardry.location("fire"), SyncedRecipes.Fire.class);
	private static final int FLAME_X = 30;
	private static final int FLAME_Y = 14;

	private static final IDrawable FLAME = new IDrawable() {
		@Override
		public int getWidth() {
			return 16;
		}

		@Override
		public int getHeight() {
			return 16;
		}

		@Override
		public void draw(GuiGraphics graphics, int x, int y) {
			graphics.blit(x, y, 0, 16, 16, Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/fire_0")));
		}
	};

	private final IDrawable background;

	public FireCraftingCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("jei.recipe.wizardry:fire"), FLAME, 76, 44);
		background = gui.createDrawable(Wizardry.location("textures/gui/categories.png"), 0, 0, 76, 44);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, SyncedRecipes.Fire recipe, IFocusGroup focuses) {
		// Tags can hold the result too, and that does not burn into itself.
		builder.addInputSlot(1, 14).addItemStacks(Arrays.stream(recipe.input().getItems()).filter(stack -> !stack.is(recipe.output().getItem())).toList());
		builder.addOutputSlot(59, 14).addItemStack(recipe.output());
	}

	@Override
	public void draw(SyncedRecipes.Fire recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		background.draw(graphics);
		FLAME.draw(graphics, FLAME_X, FLAME_Y);
		if (onFlame(mouseX, mouseY)) graphics.fill(FLAME_X, FLAME_Y, FLAME_X + 16, FLAME_Y + 16, 0x80FFFFFF);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, SyncedRecipes.Fire recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
		if (onFlame(mouseX, mouseY)) tooltip.add(Component.translatable("jei.recipe.tooltip.wizardry:fire"));
	}

	private static boolean onFlame(double x, double y) {
		return x >= FLAME_X && x < FLAME_X + 16 && y >= FLAME_Y && y < FLAME_Y + 16;
	}
}
