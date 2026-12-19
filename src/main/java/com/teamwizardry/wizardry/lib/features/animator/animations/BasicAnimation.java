package com.teamwizardry.wizardry.lib.features.animator.animations;

import com.teamwizardry.wizardry.lib.features.animator.AnimatableProperty;
import com.teamwizardry.wizardry.lib.features.animator.Animation;
import com.teamwizardry.wizardry.lib.features.animator.Animator;
import com.teamwizardry.wizardry.lib.features.animator.Easing;

/** Moves a property from one value to another. */
public final class BasicAnimation<T> extends Animation<T> {
	private final AnimatableProperty property;
	private Object from;
	private Object to;
	private Easing easing = Easing.linear;

	public BasicAnimation(T target, String property) {
		super(target);
		this.property = new AnimatableProperty(property);
		from = to = this.property.get(target);
	}

	@Override
	protected void update(float progress) {
		property.set(target, AnimatableProperty.lerp(from, to, easing.invoke(progress)));
	}

	public void setFrom(Object from) {
		this.from = from;
	}

	public void setTo(Object to) {
		this.to = to;
	}

	public void setEasing(Easing easing) {
		this.easing = easing;
	}

	public BasicAnimation<T> from(Object from) {
		setFrom(from);
		return this;
	}

	public BasicAnimation<T> to(Object to) {
		setTo(to);
		return this;
	}

	public BasicAnimation<T> ease(Easing easing) {
		setEasing(easing);
		return this;
	}

	public BasicAnimation<T> start(float start) {
		setStart(start);
		return this;
	}

	public BasicAnimation<T> duration(float duration) {
		setDuration(duration);
		return this;
	}

	public BasicAnimation<T> completion(Runnable completion) {
		setCompletion(completion);
		return this;
	}

	public BasicAnimation<T> addTo(Animator animator) {
		animator.add(this);
		return this;
	}
}
