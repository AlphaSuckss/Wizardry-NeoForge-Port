package com.teamwizardry.wizardry.lib.features.animator;

/** Something that runs in an {@link Animator} for a while. Times are in ticks. */
public abstract class Animation<T> {
	protected final T target;
	private float start;
	private float duration;
	private Runnable completion = () -> {
	};
	private boolean finished;
	private boolean added;

	protected Animation(T target) {
		this.target = target;
	}

	protected abstract void update(float progress);

	void add(float time) {
		if (added) throw new IllegalArgumentException("Animation already added to animator");
		added = true;
		start += time;
	}

	/** @return whether the animation is over */
	boolean run(float time) {
		if (time < start) return false;
		update(duration <= 0 ? 1 : Math.min(1, (time - start) / duration));
		if (time <= start + duration) return false;
		finished = true;
		completion.run();
		return true;
	}

	public boolean getFinished() {
		return finished;
	}

	public void setStart(float start) {
		this.start = start;
	}

	public void setDuration(float duration) {
		this.duration = duration;
	}

	public void setCompletion(Runnable completion) {
		this.completion = completion;
	}
}
