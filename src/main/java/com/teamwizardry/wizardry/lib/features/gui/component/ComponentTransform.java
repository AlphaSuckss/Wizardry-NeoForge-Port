package com.teamwizardry.wizardry.lib.features.gui.component;

import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.lib.gl.GlStateManager;

public final class ComponentTransform {
	Vec2d translate = Vec2d.ZERO;
	private double translateZ;
	private double rotate;
	private double scale = 1;

	public void setTranslateZ(double translateZ) {
		this.translateZ = translateZ;
	}

	public double getTranslateZ() {
		return translateZ;
	}

	/** Angle in radians. */
	public void setRotate(double rotate) {
		this.rotate = rotate;
	}

	public void setScale(double scale) {
		this.scale = scale;
	}

	public double getScale() {
		return scale;
	}

	private static Vec2d rotate(Vec2d vec, double angle) {
		if (angle == 0) return vec;
		double sin = Math.sin(angle);
		double cos = Math.cos(angle);
		return new Vec2d(vec.x * cos - vec.y * sin, vec.x * sin + vec.y * cos);
	}

	Vec2d apply(Vec2d vec) {
		return rotate(vec.mul(scale), rotate).add(translate);
	}

	Vec2d applyInverse(Vec2d vec) {
		return rotate(vec.sub(translate), -rotate).divide(scale);
	}

	void glApply() {
		GlStateManager.translate(translate.x, translate.y, translateZ);
		if (rotate != 0) GlStateManager.rotate(Math.toDegrees(rotate), 0, 0, 1);
		GlStateManager.scale(scale, scale, 1);
	}
}
