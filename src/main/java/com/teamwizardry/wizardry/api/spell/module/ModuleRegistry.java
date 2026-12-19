package com.teamwizardry.wizardry.api.spell.module;

import net.minecraft.locale.Language;
import java.util.EnumMap;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterOverrideDefaults;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeModifier;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRange;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry.Attribute;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.attribute.Operation;
import com.teamwizardry.wizardry.api.spell.module.ModuleOverrideHandler.OverrideMethod;
import com.teamwizardry.wizardry.api.util.DefaultHashMap;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.AnnotationHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.commons.io.FileUtils;

import javax.annotation.Nullable;
import java.awt.Color;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Created by Demoniaque.
 */
public class ModuleRegistry {

	public final static ModuleRegistry INSTANCE = new ModuleRegistry();

	public ArrayList<ModuleInstance> modules = new ArrayList<>();
	public HashMap<String, ModuleFactory> IDtoModuleFactory = new HashMap<>();
	public HashMap<String, OverrideDefaultMethod> IDtoOverrideDefaultMethod = new HashMap<>();
	public Multimap<String, ModuleInstance> tagMap = HashMultimap.create();
	public Multimap<String, ModuleInstance> hiddenTagMap = HashMultimap.create();

	private final Map<String, ModuleInstance> byKey = new HashMap<>();
	private final Map<ModuleType, List<ModuleInstance>> byType = new EnumMap<>(ModuleType.class);
	/** The order of {@link #byType} depends on the language. */
	private Language sortedFor;

	private ModuleRegistry() {
	}

	public ModuleInstance getModule(String id) {
		return byKey.get(id);
	}

	@Nullable
	public ModuleInstance getModule(ItemStack itemStack) {
		for (ModuleInstance module : modules)
			if (itemStack.is(module.getItemStack().getItem()) && ItemMod.getVariant(itemStack) == ItemMod.getVariant(module.getItemStack())) {
				return module;
			}
		return null;
	}

	/** All modules of a type, sorted by name. */
	public synchronized List<ModuleInstance> getModules(ModuleType type) {
		if (sortedFor != Language.getInstance()) {
			sortedFor = Language.getInstance();
			byType.clear();
		}
		return byType.computeIfAbsent(type, key -> modules.stream().filter(module -> module.getModuleType() == key).sorted(Comparator.comparing(ModuleInstance::getReadableName)).toList());
	}

	@SuppressWarnings("unchecked")
	public void loadUnprocessedModules() {
		IDtoModuleFactory.clear();
		AnnotationHelper.findAnnotatedClasses(RegisterModule.class, (type, info) -> {
			try {
				String id = (String) info.get("ID");
				if (IModule.class.isAssignableFrom(type)) IDtoModuleFactory.put(id, new ModuleFactory(id, (Class<? extends IModule>) type));
			} catch (ModuleInitException e) {
				Wizardry.LOGGER.error("Error occurred while registering a module class '{}'.", type, e);
			}
		});
	}

	public void loadOverrideDefaults() {
		IDtoOverrideDefaultMethod.clear();
		AnnotationHelper.findAnnotatedClasses(RegisterOverrideDefaults.class, (type, info) -> {
			try {
				registerOverrideDefaults(type, type.getConstructor().newInstance());
			} catch (ModuleInitException | ReflectiveOperationException e) {
				Wizardry.LOGGER.error("Error occurred while registering an override generics '{}'.", type, e);
			}
		});
	}

	private void registerOverrideDefaults(Class<?> clazz, Object obj) throws ModuleInitException {
		HashMap<String, OverrideMethod> overrides = ModuleOverrideHandler.getOverrideMethodsFromClass(clazz, false);

		for (Entry<String, OverrideMethod> override : overrides.entrySet()) {
			// Throw error if another method with same override name is already existing
			OverrideDefaultMethod methodEntry = IDtoOverrideDefaultMethod.get(override.getKey());
			if (methodEntry != null)
				throw new ModuleInitException("Override '" + override.getKey() + "' is already existing at '" + methodEntry.obj.getClass() + "'. Duplicate entry found in '" + clazz + "'.");

			// Register at ID table
			methodEntry = new OverrideDefaultMethod(override.getKey(), override.getValue(), obj);
			IDtoOverrideDefaultMethod.put(override.getKey(), methodEntry);
		}
	}

	/** Loads the modules of all mods, from assets/(mod)/wizmodules. */
	public void loadModules() {
		modules.clear();
		tagMap.clear();
		hiddenTagMap.clear();
		for (IModInfo mod : ModList.get().getMods()) {
			Path directory = mod.getOwningFile().getFile().findResource("assets", mod.getModId(), "wizmodules");
			if (!Files.isDirectory(directory)) continue;
			try (Stream<Path> files = Files.list(directory)) {
				for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
					try (Reader reader = Files.newBufferedReader(file)) {
						modules.add(loadModule(JsonParser.parseReader(reader).getAsJsonObject()));
					} catch (IOException | ModuleInitException | RuntimeException e) {
						Wizardry.LOGGER.error("Could not load the module {}", file, e);
					}
				}
			} catch (IOException e) {
				Wizardry.LOGGER.error("Could not read the modules of {}", mod.getModId(), e);
			}
		}
		modules.sort(Comparator.comparing(ModuleInstance::getNBTKey));
		byKey.clear();
		byType.clear();
		for (ModuleInstance module : modules) byKey.putIfAbsent(module.getNBTKey(), module);
		Wizardry.LOGGER.info("Loaded {} spell modules", modules.size());
	}

	private ModuleInstance loadModule(JsonObject json) throws ModuleInitException {
		String type = GsonHelper.getAsString(json, "reference_module_id");
		String name = GsonHelper.getAsString(json, "sub_module_id");
		ModuleFactory factory = IDtoModuleFactory.get(type);
		if (factory == null) throw new ModuleInitException("Referenced type " + type + " is unknown.");

		HashMap<String, Object> parameters = new HashMap<>();
		if (json.has("parameters")) loadModuleClassParameters(parameters, null, GsonHelper.getAsJsonObject(json, "parameters"));
		parameters.keySet().removeIf(key -> {
			if (factory.hasConfigField(key)) return false;
			Wizardry.LOGGER.warn("Parameter field '{}' is not supported by type '{}'. Field is ignored.", key, type);
			return true;
		});
		IModule moduleClass = json.has("parameters") ? factory.getInstance(parameters) : factory.getInstance();

		ResourceLocation itemId = ResourceLocation.parse(GsonHelper.getAsString(json, "item"));
		Item item = BuiltInRegistries.ITEM.getOptional(itemId).orElseThrow(() -> new ModuleInitException("Item for module " + name + " does not exist '" + itemId + "'"));

		DefaultHashMap<Attribute, AttributeRange> ranges = new DefaultHashMap<>(AttributeRange.BACKUP);
		for (Attribute attribute : List.of(AttributeRegistry.BURNOUT_MULTI, AttributeRegistry.MANA_MULTI, AttributeRegistry.POWER_MULTI)) ranges.put(attribute, new AttributeRange(1, Integer.MAX_VALUE));
		for (Entry<String, JsonElement> entry : json.entrySet()) {
			Attribute attribute = AttributeRegistry.getAttributeFromName(entry.getKey());
			if (attribute == null) continue;
			JsonObject range = entry.getValue().getAsJsonObject();
			float min = Math.max(0, GsonHelper.getAsFloat(range, "min", 0));
			ranges.put(attribute, new AttributeRange(min, Math.max(min, GsonHelper.getAsFloat(range, "max", Integer.MAX_VALUE))));
		}

		ModuleInstance module = ModuleInstance.createInstance(moduleClass, factory, name,
				json.has("icon") ? ResourceLocation.parse(GsonHelper.getAsString(json, "icon")) : null,
				ItemMod.stack(item, 1, GsonHelper.getAsInt(json, "meta", 0)),
				new Color(Integer.parseInt(GsonHelper.getAsString(json, "primary_color", "FFFFFF"), 16)),
				new Color(Integer.parseInt(GsonHelper.getAsString(json, "secondary_color", "FFFFFF"), 16)), ranges);

		for (JsonElement element : GsonHelper.getAsJsonArray(json, "modifiers", new JsonArray())) {
			JsonObject modifier = element.getAsJsonObject();
			Attribute attribute = AttributeRegistry.getAttributeFromName(GsonHelper.getAsString(modifier, "attribute"));
			if (attribute == null) {
				Wizardry.LOGGER.error("Unknown attribute in module {}: {}", name, modifier);
				continue;
			}
			module.addAttribute(new AttributeModifier(attribute, GsonHelper.getAsFloat(modifier, "amount", 0), Operation.valueOf(GsonHelper.getAsString(modifier, "operation").toUpperCase(Locale.ROOT))));
		}
		for (JsonElement tag : GsonHelper.getAsJsonArray(json, "tags", new JsonArray())) tagMap.put(tag.getAsString(), module);
		for (JsonElement tag : GsonHelper.getAsJsonArray(json, "hidden_tags", new JsonArray())) hiddenTagMap.put(tag.getAsString(), module);
		return module;
	}

	private void loadModuleClassParameters(Map<String, Object> parameters, String prefix, JsonObject from) {
		for (Entry<String, JsonElement> entry : from.entrySet()) {
			JsonElement elem = entry.getValue();

			String name;
			if (prefix != null && !prefix.isEmpty())
				name = prefix + "." + entry.getKey();
			else
				name = entry.getKey();

			if (elem.isJsonPrimitive()) {
				// ... add key value
				parameters.put(name, getJsonValue(name, elem.getAsJsonPrimitive()));
			} else if (elem.isJsonObject()) {
				// ... recur into method
				loadModuleClassParameters(parameters, name, elem.getAsJsonObject());
			} else {
				Wizardry.LOGGER.warn("| | |_ WARNING! Ignoring parameter '" + name + "' having an invalid type. It is expected to be either a primitive or an object.");
			}
		}
	}

	private Object getJsonValue(String key, JsonPrimitive elem) {
		// TODO: Move to utils
		if (elem.isString())
			return elem.getAsString();
		else if (elem.isNumber())
			return elem.getAsNumber();
		else if (elem.isBoolean())
			return elem.getAsBoolean();
		// ... TODO: Add more data types.

		String value = elem.getAsString();
		Wizardry.LOGGER.warn("| | |_ WARNING! Using fallback as string for parameter '" + key + "' having value '" + value + "'.");
		return value;
	}

	Map<String, OverrideDefaultMethod> getDefaultOverrides() {
		return Collections.unmodifiableMap(IDtoOverrideDefaultMethod);
	}

	/////////////////

	static class OverrideDefaultMethod {
		private final String overrideName;
		private final OverrideMethod method;
		private final Object obj;

		OverrideDefaultMethod(String overrideName, OverrideMethod method, Object obj) {
			super();
			this.overrideName = overrideName;
			this.method = method;
			this.obj = obj;
		}

		String getOverrideName() {
			return overrideName;
		}

		OverrideMethod getMethod() {
			return method;
		}

		Object getObj() {
			return obj;
		}
	}

}
