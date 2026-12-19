package com.teamwizardry.wizardry.api;

import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.api.spell.ILingeringModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;
import java.util.UUID;
import com.google.common.collect.ImmutableMap;
import com.teamwizardry.wizardry.api.lifetimeobject.LifetimeObject;
import com.teamwizardry.wizardry.api.lifetimeobject.LifetimeObjectManager;
import com.teamwizardry.wizardry.api.spell.IDelayedModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SpellObjectManager {

	private static final ResourceLocation LINGERING = ResourceLocation.fromNamespaceAndPath("wizardry", "lingering");
	private static final ResourceLocation DELAYED = ResourceLocation.fromNamespaceAndPath("wizardry", "delayed");
	private final Level world;
	private static final String NBT_KEY_TYPE = "type";
	private static final String NBT_KEY_DATA = "data";
	private final Map<ResourceLocation, Supplier<SpellObject>> factories;
	public final LifetimeObjectManager<SpellObject> manager = new LifetimeObjectManager<>(new LifetimeObjectManager.Adapter<SpellObject>() {
		@Override
		public void toNbt(final SpellObject object, final Consumer<CompoundTag> consumer) {
			final CompoundTag compound = new CompoundTag();
			compound.putString(NBT_KEY_TYPE, object.getType().toString());
			compound.put(NBT_KEY_DATA, object.serialize());
			consumer.accept(compound);
		}

		@Override
		public void fromNbt(final CompoundTag nbt, final Consumer<SpellObject> consumer) {
			final Supplier<SpellObject> factory = factories.get(ResourceLocation.parse(nbt.getString(NBT_KEY_TYPE)));
			if (factory != null) {
				final SpellObject obj = factory.get();
				obj.deserialize(nbt.getCompound(NBT_KEY_DATA));
				consumer.accept(obj);
			}
		}
	});

	public SpellObjectManager(Level world) {
		this.world = world;
		factories = Map.of(LINGERING, () -> new LingeringObject(world), DELAYED, () -> new DelayedObject(world));
	}

	public void addLingering(final LingeringObject object, final int duration) {
		this.manager.add(object, duration);
	}

	public void addDelayed(final DelayedObject object, final int delay) {
		this.manager.add(object, delay);
	}

	public void tick(Consumer<Boolean> onChange) {
		this.manager.tick(onChange);
	}

	/** A spell that is not over yet. Entity ids change when someone logs in again, so people are remembered by their UUID. */
	private static abstract class SpellObject implements LifetimeObject {
		final Level world;
		@Nullable
		SpellData data;
		@Nullable
		SpellRing ring;
		@Nullable
		private UUID caster;
		@Nullable
		private UUID victim;

		SpellObject(Level world, @Nullable SpellData data, @Nullable SpellRing ring) {
			this.world = world;
			this.data = data;
			this.ring = ring;
			if (data == null) return;
			caster = uuid(data.getCaster(world));
			victim = uuid(data.getVictim(world));
		}

		@Nullable
		private static UUID uuid(@Nullable Entity entity) {
			return entity == null ? null : entity.getUUID();
		}

		@Nullable
		private Entity find(@Nullable UUID id) {
			return id != null && world instanceof ServerLevel level ? level.getEntity(id) : null;
		}

		/** @return false if the caster is not here */
		boolean findCaster() {
			if (data == null) return false;
			if (victim != null) {
				Entity entity = find(victim);
				if (entity != null && data.hasData(SpellData.DefaultKeys.ENTITY_HIT)) data.addData(SpellData.DefaultKeys.ENTITY_HIT, entity.getId());
				victim = null;
			}
			if (caster == null) return !data.hasData(SpellData.DefaultKeys.CASTER);
			Entity entity = data.getCaster(world);
			if (entity != null && entity.getUUID().equals(caster)) return true;
			entity = find(caster);
			if (entity == null) {
				data.removeData(SpellData.DefaultKeys.CASTER);
				return false;
			}
			data.addData(SpellData.DefaultKeys.CASTER, entity.getId());
			data.addData(SpellData.DefaultKeys.CAPABILITY, ManaCapabilityProvider.getCap(entity));
			return true;
		}

		abstract ResourceLocation getType();

		@Override
		public void start() {
		}

		CompoundTag serialize() {
			CompoundTag compound = new CompoundTag();
			if (ring != null) compound.put("spell_ring", ring.serializeNBT());
			if (data != null) compound.put("spell_data", data.serializeNBT());
			if (caster != null) compound.putUUID("caster", caster);
			UUID hit = data == null ? null : uuid(data.getVictim(world));
			if (hit == null) hit = victim;
			if (hit != null) compound.putUUID("victim", hit);
			return compound;
		}

		void deserialize(CompoundTag nbt) {
			if (nbt.contains("spell_ring")) ring = SpellRing.deserializeRing(nbt.getCompound("spell_ring"));
			if (nbt.contains("spell_data")) data = SpellData.deserializeData(nbt.getCompound("spell_data"));
			if (nbt.hasUUID("caster")) caster = nbt.getUUID("caster");
			if (nbt.hasUUID("victim")) victim = nbt.getUUID("victim");
			if (data == null) return;
			// These ids are from before the restart.
			if (data.hasData(SpellData.DefaultKeys.CASTER)) data.addData(SpellData.DefaultKeys.CASTER, -1);
			if (data.hasData(SpellData.DefaultKeys.ENTITY_HIT)) data.addData(SpellData.DefaultKeys.ENTITY_HIT, -1);
		}

		@Override
		public String toString() {
			return getType() + " " + ring;
		}
	}

	public static final class LingeringObject extends SpellObject {
		LingeringObject(Level world) {
			this(world, null, null);
		}

		public LingeringObject(Level world, @Nullable SpellData data, @Nullable SpellRing ring) {
			super(world, data, ring);
		}

		@Override
		ResourceLocation getType() {
			return LINGERING;
		}

		@Override
		public void tick() {
			// Waits while the caster is away, or while nobody is near.
			if (ring == null || !findCaster()) return;
			Vec3 target = data.getTargetWithFallback(world);
			if (target == null || world.isLoaded(BlockPos.containing(target))) ring.continueSpellRing(world, data);
		}

		@Override
		public void stop() {
			if (ring != null && data != null && ring.getModule() != null && ring.getModule().getModuleClass() instanceof ILingeringModule module) module.runOnFinish(world, data, ring);
		}
	}

	public static final class DelayedObject extends SpellObject {
		DelayedObject(Level world) {
			this(world, null, null);
		}

		public DelayedObject(Level world, @Nullable SpellData data, @Nullable SpellRing ring) {
			super(world, data, ring);
		}

		@Override
		ResourceLocation getType() {
			return DELAYED;
		}

		@Override
		public void tick() {
		}

		@Override
		public void stop() {
			if (ring == null || data == null) return;
			findCaster();
			if (ring.getModule() != null && ring.getModule().getModuleClass() instanceof IDelayedModule module) module.runDelayedEffect(world, data, ring);
		}
	}
}
