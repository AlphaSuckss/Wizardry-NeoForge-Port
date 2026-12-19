package com.teamwizardry.wizardry.lib.features.animator.animations;

import com.teamwizardry.wizardry.lib.features.animator.AnimatableProperty;
import com.teamwizardry.wizardry.lib.features.animator.Animation;

import java.util.Arrays;
import java.util.Comparator;

/** Moves a property through a series of values. */
public final class KeyframeAnimation<T> extends Animation<T> {
	private final AnimatableProperty property;
	private Keyframe[] keyframes = {};

	public KeyframeAnimation(T target, String property) {
		super(target);
		this.property = new AnimatableProperty(property);
	}

	public void setKeyframes(Keyframe[] keyframes) {
		this.keyframes = keyframes.clone();
		Arrays.sort(this.keyframes, Comparator.comparingDouble(Keyframe::time));
	}

	@Override
	protected void update(float progress) {
		Keyframe previous = null;
		Keyframe next = null;
		for (Keyframe frame : keyframes) {
			if (frame.time() <= progress) previous = frame;
			if (next == null && frame.time() >= progress) next = frame;
		}
		if (previous != null && next != null && next.time() > previous.time())
			property.set(target, AnimatableProperty.lerp(previous.value(), next.value(), next.easing().invoke((progress - previous.time()) / (next.time() - previous.time()))));
		else if (next != null) property.set(target, next.value());
		else if (previous != null) property.set(target, previous.value());
	}
}
