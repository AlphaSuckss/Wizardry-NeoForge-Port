package com.teamwizardry.wizardry.lib.features.gui;



import javax.annotation.Nullable;
import java.util.function.Function;

/** A value that can be replaced by a function. */
public class Option<P, T> {
	private T value;
	@Nullable
	private Function<P, T> callback;

	public Option(T value) {
		this.value = value;
	}

	public T getValue(P param) {
		T result = callback == null ? null : callback.apply(param);
		return result == null ? value : result;
	}

	public void setValue(T value) {
		this.value = value;
	}

	public void func(@Nullable Function<P, T> callback) {
		this.callback = callback;
	}
}
