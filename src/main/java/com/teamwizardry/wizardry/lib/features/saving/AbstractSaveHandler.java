package com.teamwizardry.wizardry.lib.features.saving;

import com.teamwizardry.wizardry.lib.features.helpers.RegistryHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.awt.Color;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Writes and reads the {@link Save} fields and {@link SaveMethodGetter} methods of an object. */
public final class AbstractSaveHandler {
	private static final Map<Class<?>, List<Field>> FIELDS = new ConcurrentHashMap<>();
	private static final Map<Class<?>, Map<String, Method[]>> METHODS = new ConcurrentHashMap<>();

	private AbstractSaveHandler() {
	}

	private static List<Class<?>> hierarchy(Class<?> type) {
		List<Class<?>> classes = new ArrayList<>();
		for (Class<?> c = type; c != null && c.getName().startsWith("com.teamwizardry."); c = c.getSuperclass()) classes.add(c);
		return classes;
	}

	private static List<Field> fields(Class<?> type) {
		return FIELDS.computeIfAbsent(type, t -> {
			List<Field> list = new ArrayList<>();
			for (Class<?> c : hierarchy(t))
				for (Field field : c.getDeclaredFields())
					if (field.isAnnotationPresent(Save.class)) {
						field.setAccessible(true);
						list.add(field);
					}
			return list;
		});
	}

	private static Map<String, Method[]> methods(Class<?> type) {
		return METHODS.computeIfAbsent(type, t -> {
			Map<String, Method[]> map = new HashMap<>();
			for (Class<?> c : hierarchy(t))
				for (Method method : c.getDeclaredMethods()) {
					SaveMethodGetter getter = method.getAnnotation(SaveMethodGetter.class);
					SaveMethodSetter setter = method.getAnnotation(SaveMethodSetter.class);
					if (getter == null && setter == null) continue;
					method.setAccessible(true);
					map.computeIfAbsent(getter != null ? getter.saveName() : setter.saveName(), k -> new Method[2])[getter != null ? 0 : 1] = method;
				}
			return map;
		});
	}

	public static CompoundTag writeAutoNBT(Object object, boolean sync) {
		CompoundTag tag = new CompoundTag();
		try {
			for (Field field : fields(object.getClass())) {
				Tag value = write(field.get(object));
				if (value != null) tag.put(field.getName(), value);
			}
			for (Map.Entry<String, Method[]> entry : methods(object.getClass()).entrySet()) {
				Tag value = write(entry.getValue()[0].invoke(object));
				if (value != null) tag.put(entry.getKey(), value);
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not save " + object.getClass(), e);
		}
		return tag;
	}

	public static void readAutoNBT(Object object, @Nullable Tag nbt, boolean sync) {
		if (!(nbt instanceof CompoundTag tag)) return;
		try {
			for (Field field : fields(object.getClass())) {
				Tag value = tag.get(field.getName());
				if (value != null) field.set(object, read(value, field.getType(), field.get(object)));
					// Nothing was written for a null field, so a sync has to clear it again.
				else if (sync && !field.getType().isPrimitive()) field.set(object, null);
			}
			for (Map.Entry<String, Method[]> entry : methods(object.getClass()).entrySet()) {
				Tag value = tag.get(entry.getKey());
				Method setter = entry.getValue()[1];
				if (value != null) setter.invoke(object, read(value, setter.getParameterTypes()[0], null));
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not load " + object.getClass(), e);
		}
	}

	@Nullable
	private static Tag write(@Nullable Object o) {
		if (o == null) return null;
		if (o instanceof Tag v) return v.copy();
		if (o instanceof Integer v) return IntTag.valueOf(v);
		if (o instanceof Long v) return LongTag.valueOf(v);
		if (o instanceof Float v) return FloatTag.valueOf(v);
		if (o instanceof Double v) return DoubleTag.valueOf(v);
		if (o instanceof Boolean v) return ByteTag.valueOf(v);
		if (o instanceof String v) return StringTag.valueOf(v);
		if (o instanceof Enum<?> v) return StringTag.valueOf(v.name());
		if (o instanceof BlockPos v) return LongTag.valueOf(v.asLong());
		if (o instanceof Color v) return IntTag.valueOf(v.getRGB());
		if (o instanceof UUID v) return NbtUtils.createUUID(v);
		if (o instanceof ResourceLocation v) return StringTag.valueOf(v.toString());
		if (o instanceof ItemStack v) return RegistryHelper.writeStack(v);
		if (o instanceof Vec3 v) {
			ListTag list = new ListTag();
			list.add(DoubleTag.valueOf(v.x));
			list.add(DoubleTag.valueOf(v.y));
			list.add(DoubleTag.valueOf(v.z));
			return list;
		}
		if (o instanceof NBTSerializable<?> v) return v.serializeNBT();
		if (o instanceof Collection<?> v) {
			ListTag list = new ListTag();
			for (Object element : v) list.add(write(element));
			return list;
		}
		if (o.getClass().isAnnotationPresent(Savable.class)) return writeAutoNBT(o, false);
		throw new IllegalArgumentException("Cannot save a " + o.getClass());
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static Object read(Tag tag, Class<?> type, @Nullable Object current) throws ReflectiveOperationException {
		if (Tag.class.isAssignableFrom(type)) return tag.copy();
		if (tag instanceof NumericTag n) {
			if (type == int.class || type == Integer.class) return n.getAsInt();
			if (type == long.class || type == Long.class) return n.getAsLong();
			if (type == float.class || type == Float.class) return n.getAsFloat();
			if (type == double.class || type == Double.class) return n.getAsDouble();
			if (type == boolean.class || type == Boolean.class) return n.getAsByte() != 0;
			if (type == BlockPos.class) return BlockPos.of(n.getAsLong());
			if (type == Color.class) return new Color(n.getAsInt(), true);
		}
		if (type == String.class) return tag.getAsString();
		if (type.isEnum()) return Enum.valueOf((Class<Enum>) type, tag.getAsString());
		if (type == UUID.class) return NbtUtils.loadUUID(tag);
		if (type == ResourceLocation.class) return ResourceLocation.parse(tag.getAsString());
		if (type == ItemStack.class) return RegistryHelper.readStack((CompoundTag) tag);
		if (type == Vec3.class) {
			ListTag list = (ListTag) tag;
			return new Vec3(list.getDouble(0), list.getDouble(1), list.getDouble(2));
		}
		Object target = current;
		if (target == null) {
			Constructor<?> constructor = type.getDeclaredConstructor();
			constructor.setAccessible(true);
			target = constructor.newInstance();
		}
		if (target instanceof NBTSerializable serializable) serializable.deserializeNBT(tag);
		else if (type.isAnnotationPresent(Savable.class)) readAutoNBT(target, tag, false);
		else throw new IllegalArgumentException("Cannot load a " + type);
		return target;
	}
}
