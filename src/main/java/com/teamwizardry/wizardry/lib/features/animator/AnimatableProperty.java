package com.teamwizardry.wizardry.lib.features.animator;

import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.StringUtils;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.Nullable;

/** A property of an object by path, such as {@code pos.y} or {@code radii[2]}. Uses getters and setters, or else fields. */
public final class AnimatableProperty {
	private final String[] path;

	public AnimatableProperty(String path) {
		this.path = path.split("\\.");
	}

	public Object get(Object target) {
		Object value = target;
		for (String name : path) value = get(value, name);
		return value;
	}

	public void set(Object target, Object value) {
		set(target, 0, value);
	}

	private void set(Object target, int index, Object value) {
		String name = path[index];
		Object old = get(target, name);
		if (index == path.length - 1) {
			assign(target, name, convert(value, old));
			return;
		}
		if (old instanceof Vec2d vec) {
			// Vectors cannot change, so put a new one in their place.
			double number = ((Number) value).doubleValue();
			assign(target, name, path[index + 1].equals("x") ? new Vec2d(number, vec.y) : new Vec2d(vec.x, number));
		} else set(old, index + 1, value);
	}

	private static Object convert(Object value, Object old) {
		if (!(value instanceof Number number)) return value;
		if (old instanceof Float) return number.floatValue();
		if (old instanceof Double) return number.doubleValue();
		if (old instanceof Integer) return number.intValue();
		return value;
	}

	private static Object get(Object target, String name) {
		try {
			int bracket = name.indexOf('[');
			if (bracket >= 0) return Array.get(get(target, name.substring(0, bracket)), Integer.parseInt(name.substring(bracket + 1, name.length() - 1)));
			Access access = access(target, name);
			return access.getter != null ? access.getter.invoke(target) : access.field.get(target);
		} catch (ReflectiveOperationException e) {
			throw new IllegalArgumentException("Cannot read " + name + " of " + target.getClass(), e);
		}
	}

	private static void assign(Object target, String name, Object value) {
		try {
			int bracket = name.indexOf('[');
			if (bracket >= 0) {
				Array.set(get(target, name.substring(0, bracket)), Integer.parseInt(name.substring(bracket + 1, name.length() - 1)), value);
				return;
			}
			Access access = access(target, name);
			if (access.setter != null) access.setter.invoke(target, value);
			else access.field.set(target, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalArgumentException("Cannot set " + name + " of " + target.getClass(), e);
		}
	}

	private record Key(Class<?> type, String name) {
	}

	/** How to read and write a property. Looking this up is slow, and animations need it in every frame. */
	private record Access(@Nullable Method getter, @Nullable Method setter, @Nullable Field field) {
	}

	private static final Map<Key, Access> ACCESS = new ConcurrentHashMap<>();

	private static Access access(Object target, String name) throws NoSuchFieldException {
		Access access = ACCESS.computeIfAbsent(new Key(target.getClass(), name), AnimatableProperty::find);
		if (access.field == null && (access.getter == null || access.setter == null)) throw new NoSuchFieldException(name);
		return access;
	}

	private static Access find(Key key) {
		String suffix = StringUtils.capitalize(key.name);
		Method getter = null;
		Method setter = null;
		for (Method method : key.type.getMethods()) {
			if (method.getParameterCount() == 0 && method.getName().equals("get" + suffix) && !method.isBridge()) getter = method;
			if (method.getParameterCount() == 1 && method.getName().equals("set" + suffix) && setter == null) setter = method;
		}
		for (Class<?> type = key.type; type != null; type = type.getSuperclass())
			for (Field field : type.getDeclaredFields())
				if (field.getName().equals(key.name)) {
					if (getter == null || setter == null) field.setAccessible(true);
					return new Access(getter, setter, field);
				}
		return new Access(getter, setter, null);
	}

	public static Object lerp(Object from, Object to, float progress) {
		if (from instanceof Vec2d a && to instanceof Vec2d b) return a.add(b.sub(a).mul(progress));
		if (from instanceof Vec3 a && to instanceof Vec3 b) return a.lerp(b, progress);
		double a = ((Number) from).doubleValue();
		return a + (((Number) to).doubleValue() - a) * progress;
	}
}
