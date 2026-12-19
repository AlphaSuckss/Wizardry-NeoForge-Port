package com.teamwizardry.wizardry.api.spell;

import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import java.util.ArrayList;
import java.util.List;
import com.teamwizardry.wizardry.lib.features.math.Vec2d;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceModifier;
import com.teamwizardry.wizardry.api.spell.module.ModuleRegistry;
import net.minecraft.nbt.CompoundTag;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Objects;

/**
 * Server-friendly serializable worktable-convertable module data objects.
 */
public class CommonWorktableModule implements NBTSerializable<CompoundTag> {

	public ModuleInstance module;
	public Vec2d pos;
	@Nullable
	public CommonWorktableModule linksTo = null;
	public HashMap<ModuleInstanceModifier, Integer> modifiers = new HashMap<>();
	public int hash = -1;

	public CommonWorktableModule(int hash, ModuleInstance module, Vec2d pos, @Nullable CommonWorktableModule linksTo, HashMap<ModuleInstanceModifier, Integer> modifiers) {
		this.hash = hash;
		this.module = module;
		this.pos = pos;
		this.linksTo = linksTo;
		this.modifiers = modifiers;
	}

	private CommonWorktableModule() {
	}

	public static CommonWorktableModule deserailize(CompoundTag compound) {
		CommonWorktableModule worktableModule = new CommonWorktableModule();
		worktableModule.deserializeNBT(compound);
		return worktableModule;
	}

	/** Whether it can be shown. Modules may be gone since it was saved, and clients can send anything. */
	public boolean isValid() {
		return module != null && pos != null && (linksTo == null || linksTo.isValid());
	}

	/** Reads a list and leaves out what is not valid. */
	public static List<CommonWorktableModule> readList(@Nullable ListTag list) {
		List<CommonWorktableModule> modules = new ArrayList<>();
		if (list == null) return modules;
		for (Tag base : list) {
			if (!(base instanceof CompoundTag compound)) continue;
			CommonWorktableModule module = deserailize(compound);
			if (module.isValid()) modules.add(module);
		}
		return modules;
	}

	/** The same list with only valid modules, for what clients send. Empty when it is far too long. */
	public static ListTag clean(@Nullable ListTag list) {
		ListTag clean = new ListTag();
		if (list != null && list.size() <= 256) for (CommonWorktableModule module : readList(list)) clean.add(module.serializeNBT());
		return clean;
	}

	public void addModifier(ModuleInstanceModifier moduleModifier, int count) {
		modifiers.put(moduleModifier, count);
	}

	public void setLinksTo(@Nullable CommonWorktableModule linksTo) {
		this.linksTo = linksTo;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		CommonWorktableModule that = (CommonWorktableModule) o;
		return Objects.equals(hash, that.hash);
	}

	@Override
	public int hashCode() {
		return Objects.hash(hash);
	}

	@Override
	public CompoundTag serializeNBT() {
		CompoundTag compound = new CompoundTag();

		if (hash != -1) {
			compound.putInt("hash", hash);
		}

		if (module != null)
			compound.putString("module", module.getNBTKey());

		if (pos != null) {
			compound.putDouble("x", pos.getX());
			compound.putDouble("y", pos.getY());
		}
		if (linksTo != null)
			compound.put("linksTo", linksTo.serializeNBT());

		CompoundTag modifierNBT = new CompoundTag();
		for (ModuleInstanceModifier modifier : modifiers.keySet()) {
			int count = modifiers.get(modifier);
			modifierNBT.putInt(modifier.getNBTKey(), count);
		}
		compound.put("modifiers", modifierNBT);

		return compound;
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		if (nbt.contains("module")) {
			module = ModuleInstance.deserialize(nbt.getString("module"));
		}
		if (nbt.contains("x") && nbt.contains("y")) {
			pos = new Vec2d(nbt.getDouble("x"), nbt.getDouble("y"));
		}
		if (nbt.contains("linksTo")) {
			linksTo = deserailize(nbt.getCompound("linksTo"));
		}
		if (nbt.contains("modifiers")) {
			modifiers = new HashMap<>();
			for (String base : nbt.getCompound("modifiers").getAllKeys()) {
				ModuleInstance module = ModuleRegistry.INSTANCE.getModule(base);
				if (!(module instanceof ModuleInstanceModifier)) continue;
				int count = nbt.getCompound("modifiers").getInt(base);

				modifiers.put((ModuleInstanceModifier) module, count);
			}
		}

		if (nbt.contains("hash")) {
			hash = nbt.getInt("hash");
		}

	}
}
