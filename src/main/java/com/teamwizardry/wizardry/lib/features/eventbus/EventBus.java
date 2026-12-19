package com.teamwizardry.wizardry.lib.features.eventbus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** A small event bus that each screen component has. */
public final class EventBus {
	private final Map<Class<?>, List<Consumer<Event>>> hooks = new HashMap<>();

	@SuppressWarnings("unchecked")
	public <E extends Event> void hook(Class<E> type, Consumer<E> hook) {
		hooks.computeIfAbsent(type, t -> new ArrayList<>()).add((Consumer<Event>) (Consumer<?>) hook);
	}

	public <E extends Event> E fire(E event) {
		List<Consumer<Event>> list = hooks.get(event.getClass());
		if (list != null) for (Consumer<Event> hook : List.copyOf(list)) hook.accept(event);
		return event;
	}
}
