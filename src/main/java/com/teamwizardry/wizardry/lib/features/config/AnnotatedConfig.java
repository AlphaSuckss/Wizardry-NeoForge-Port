package com.teamwizardry.wizardry.lib.features.config;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Makes a config file from the {@link ConfigProperty} fields of a class, and keeps the fields up to date with it. */
public final class AnnotatedConfig {
	private final Map<Field, ModConfigSpec.ConfigValue<?>> values = new LinkedHashMap<>();
	private final ModConfigSpec spec;

	private AnnotatedConfig(Class<?> type) {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
		Map<String, List<Field>> categories = new LinkedHashMap<>();
		for (Field field : type.getFields()) {
			ConfigProperty property = field.getAnnotation(ConfigProperty.class);
			if (property != null) categories.computeIfAbsent(property.category(), c -> new ArrayList<>()).add(field);
		}
		categories.forEach((category, fields) -> {
			builder.push(category);
			for (Field field : fields) {
				try {
					builder.comment(field.getAnnotation(ConfigProperty.class).comment().split("\n"));
					values.put(field, define(builder, field, field.get(null)));
				} catch (IllegalAccessException e) {
					throw new IllegalStateException(e);
				}
			}
			builder.pop();
		});
		spec = builder.build();
	}

	public static void register(ModContainer container, IEventBus modBus, ModConfig.Type side, Class<?> type) {
		AnnotatedConfig config = new AnnotatedConfig(type);
		container.registerConfig(side, config.spec);
		modBus.addListener(ModConfigEvent.Loading.class, event -> config.read(event.getConfig()));
		modBus.addListener(ModConfigEvent.Reloading.class, event -> config.read(event.getConfig()));
	}

	private static ModConfigSpec.ConfigValue<?> define(ModConfigSpec.Builder builder, Field field, Object fallback) {
		String name = field.getName();
		ConfigIntRange ints = field.getAnnotation(ConfigIntRange.class);
		ConfigDoubleRange doubles = field.getAnnotation(ConfigDoubleRange.class);
		if (fallback instanceof Boolean b) return builder.define(name, b);
		if (fallback instanceof Integer i)
			return builder.defineInRange(name, i, ints != null ? ints.min() : doubles != null ? (int) doubles.min() : Integer.MIN_VALUE, ints != null ? ints.max() : doubles != null ? (int) doubles.max() : Integer.MAX_VALUE);
		if (fallback instanceof Double d)
			return builder.defineInRange(name, d, doubles != null ? doubles.min() : -Double.MAX_VALUE, doubles != null ? doubles.max() : Double.MAX_VALUE);
		if (fallback instanceof String[] s) return builder.defineListAllowEmpty(name, List.of(s), () -> "", o -> o instanceof String);
		throw new IllegalArgumentException("Cannot put " + field + " in a config file");
	}

	private void read(ModConfig config) {
		if (config.getSpec() != spec) return;
		values.forEach((field, value) -> {
			try {
				Object current = value.get();
				field.set(null, current instanceof List<?> list ? list.toArray(new String[0]) : current);
			} catch (IllegalAccessException e) {
				throw new IllegalStateException(e);
			}
		});
	}
}
