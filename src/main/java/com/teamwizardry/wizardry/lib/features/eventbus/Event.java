package com.teamwizardry.wizardry.lib.features.eventbus;

public class Event {
	private boolean canceled;

	public void cancel() {
		canceled = true;
	}

	public boolean isCanceled() {
		return canceled;
	}
}
