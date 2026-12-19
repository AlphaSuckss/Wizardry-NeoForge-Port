package com.teamwizardry.wizardry.lib.features.gui.component;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;

/** Can keep a component from drawing outside of its own box. */
public final class ComponentClippingHandler {
	private static final Deque<int[]> BOXES = new ArrayDeque<>();
	private final GuiComponent component;
	private boolean clipToBounds;

	ComponentClippingHandler(GuiComponent component) {
		this.component = component;
	}

	public void setClipToBounds(boolean clipToBounds) {
		this.clipToBounds = clipToBounds;
	}

	boolean isClipped(Vec2d pos) {
		return clipToBounds && !component.geometry.contains(pos);
	}

	void push() {
		if (!clipToBounds) return;
		Matrix4f matrix = RenderSystem.getModelViewMatrix();
		Vector3f from = matrix.transformPosition(new Vector3f());
		Vector3f to = matrix.transformPosition(new Vector3f(component.getSize().getXf(), component.getSize().getYf(), 0));
		Window window = Minecraft.getInstance().getWindow();
		double scale = window.getGuiScale();
		int[] box = {(int) Math.floor(from.x * scale), (int) Math.floor(from.y * scale), (int) Math.ceil(to.x * scale), (int) Math.ceil(to.y * scale)};
		if (!BOXES.isEmpty()) {
			int[] outer = BOXES.peek();
			box = new int[]{Math.max(box[0], outer[0]), Math.max(box[1], outer[1]), Math.min(box[2], outer[2]), Math.min(box[3], outer[3])};
		}
		BOXES.push(box);
		apply(box, window);
	}

	void pop() {
		if (!clipToBounds) return;
		BOXES.pop();
		if (BOXES.isEmpty()) RenderSystem.disableScissor();
		else apply(BOXES.peek(), Minecraft.getInstance().getWindow());
	}

	private static void apply(int[] box, Window window) {
		RenderSystem.enableScissor(box[0], window.getHeight() - box[3], Math.max(0, box[2] - box[0]), Math.max(0, box[3] - box[1]));
	}
}
