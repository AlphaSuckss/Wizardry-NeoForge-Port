package com.teamwizardry.wizardry.lib.features.gui.components;

import com.teamwizardry.wizardry.lib.features.gui.Option;
import com.teamwizardry.wizardry.lib.features.gui.component.GuiComponent;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.features.utilities.client.TooltipHelper;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import com.teamwizardry.wizardry.lib.gl.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ComponentStack extends GuiComponent {
	private final Option<ComponentStack, ItemStack> stack = new Option<>(ItemStack.EMPTY);

	public ComponentStack(int x, int y) {
		super(x, y, 16, 16);
		render.getTooltip().func(component -> {
			ItemStack shown = stack.getValue(this);
			if (shown.isEmpty()) return null;
			List<String> lines = new ArrayList<>();
			for (Component line : Screen.getTooltipFromItem(Minecraft.getInstance(), shown)) lines.add(TooltipHelper.toLegacy(line));
			return lines;
		});
	}

	public Option<ComponentStack, ItemStack> getStack() {
		return stack;
	}

	@Override
	public void drawComponent(Vec2d mousePos, float partialTicks) {
		ItemStack shown = stack.getValue(this);
		if (shown.isEmpty()) return;
		GlStateManager.pushMatrix();
		GlStateManager.scale(getSize().x / 16, getSize().y / 16, 1);
		Text.item(shown, 0, 0);
		GlStateManager.popMatrix();
	}
}
