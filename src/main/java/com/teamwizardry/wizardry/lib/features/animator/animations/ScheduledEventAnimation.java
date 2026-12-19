package com.teamwizardry.wizardry.lib.features.animator.animations;

import com.teamwizardry.wizardry.lib.features.animator.Animation;

/** Runs something once after a delay. */
public final class ScheduledEventAnimation extends Animation<Object> {
	public ScheduledEventAnimation(float time, Runnable callback) {
		super(null);
		setStart(time);
		setCompletion(callback);
	}

	@Override
	protected void update(float progress) {
	}
}
