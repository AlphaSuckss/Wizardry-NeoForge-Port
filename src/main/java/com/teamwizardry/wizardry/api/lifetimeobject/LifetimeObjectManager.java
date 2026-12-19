package com.teamwizardry.wizardry.api.lifetimeobject;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.nbt.Tag;

public final class LifetimeObjectManager<T extends LifetimeObject> {
	private static final String NBT_KEY_TICK = "tick";
	private static final String NBT_KEY_ENTRIES = "entries";
	private static final String NBT_KEY_ENTRY_OBJECT = "object";
	private static final String NBT_KEY_ENTRY_TICK = "tick";
	private final Adapter<T> adapter;
	private final List<Entry> entries = new ArrayList<>();
	private final Deque<Entry> adds = new ArrayDeque<>();
	private long tick;

	public LifetimeObjectManager(final Adapter<T> adapter) {
		this.adapter = adapter;
	}

	public void add(final T object, final long lifespan) {
		this.adds.addLast(new Entry(object, lifespan));
	}

	public void tick(Consumer<Boolean> onChange) {
		for (Entry entry; ((entry = this.adds.pollFirst()) != null); ) {
			onChange.accept(true);
			this.entries.add(entry);
			try {
				entry.object.start();
			} catch (RuntimeException e) {
				broken(entry, e);
			}
		}
		for (final Iterator<Entry> it = this.entries.iterator(); it.hasNext(); ) {
			final Entry entry = it.next();
			try {
				if (--entry.tick > 0) {
					entry.object.tick();
					continue;
				}
				entry.object.stop();
			} catch (RuntimeException e) {
				broken(entry, e);
			}
			it.remove();
			onChange.accept(true);
		}
		this.tick++;
	}

	/** These are saved with the level, so one that fails would otherwise crash the game again on every start. */
	private void broken(Entry entry, RuntimeException e) {
		Wizardry.LOGGER.error("Removed a broken spell: {}", entry.object, e);
	}

	public CompoundTag toNbt() {
		final CompoundTag compound = new CompoundTag();
		compound.putLong(NBT_KEY_TICK, this.tick);
		final ListTag entries = new ListTag();
		final List<Entry> all = new ArrayList<>(this.entries);
		all.addAll(this.adds);
		for (final Entry e : all) {
			this.adapter.toNbt(e.object, nbt -> {
				final CompoundTag entry = new CompoundTag();
				entry.put(NBT_KEY_ENTRY_OBJECT, nbt);
				entry.putLong(NBT_KEY_ENTRY_TICK, e.tick);
				entries.add(entry);
			});
		}
		compound.put(NBT_KEY_ENTRIES, entries);
		return compound;
	}

	public void fromNbt(final CompoundTag compound) {
		this.tick = compound.getLong(NBT_KEY_TICK);
		this.entries.clear();
		this.adds.clear();
		final ListTag entries = compound.getList(NBT_KEY_ENTRIES, Tag.TAG_COMPOUND);
		for (int i = 0; i < entries.size(); i++) {
			final CompoundTag entry = entries.getCompound(i);
			this.adapter.fromNbt(entry.getCompound(NBT_KEY_ENTRY_OBJECT), obj ->
					this.entries.add(new Entry(obj, entry.getLong(NBT_KEY_ENTRY_TICK)))
			);
		}
	}

	public interface Adapter<T extends LifetimeObject> {
		void toNbt(final T object, final Consumer<CompoundTag> consumer);

		void fromNbt(final CompoundTag nbt, final Consumer<T> consumer);
	}

	private final class Entry {
		private final T object;

		private long tick;

		Entry(final T object, final long tick) {
			this.object = object;
			this.tick = tick;
		}
	}
}