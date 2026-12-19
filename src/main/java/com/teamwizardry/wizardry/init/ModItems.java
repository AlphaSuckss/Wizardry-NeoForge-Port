package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.item.ItemBomb;
import com.teamwizardry.wizardry.common.item.ItemBook;
import com.teamwizardry.wizardry.common.item.ItemCape;
import com.teamwizardry.wizardry.common.item.ItemFairy;
import com.teamwizardry.wizardry.common.item.ItemFairyBell;
import com.teamwizardry.wizardry.common.item.ItemFairyImbuedApple;
import com.teamwizardry.wizardry.common.item.ItemHalo;
import com.teamwizardry.wizardry.common.item.ItemJar;
import com.teamwizardry.wizardry.common.item.ItemLevitationOrb;
import com.teamwizardry.wizardry.common.item.ItemMagicWand;
import com.teamwizardry.wizardry.common.item.ItemOrb;
import com.teamwizardry.wizardry.common.item.ItemRing;
import com.teamwizardry.wizardry.common.item.ItemStaff;
import com.teamwizardry.wizardry.common.item.ItemSyringe;
import com.teamwizardry.wizardry.common.item.NacrePearlSpell;
import com.teamwizardry.wizardry.common.item.dusts.ItemDevilDust;
import com.teamwizardry.wizardry.common.item.dusts.ItemFairyDust;
import com.teamwizardry.wizardry.common.item.pearlbelt.ItemPearlBelt;
import com.teamwizardry.wizardry.common.item.tools.ItemUnicornDagger;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ModItems {
	private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

	public static ItemOrb ORB;
	public static ItemLevitationOrb LEVITATION_ORB;
	public static NacrePearlSpell PEARL_NACRE;
	public static ItemStaff STAFF;
	public static ItemRing RING;
	public static ItemBook BOOK;
	public static ItemSyringe SYRINGE;
	public static ItemBomb BOMB;
	public static ItemJar JAR_ITEM;
	public static Item UNICORN_HORN;
	public static Item BLACKENED_SPIRIT;
	public static Item CAPE;
	public static ItemFairyBell FAIRY_BELL;
	public static ItemFairy FAIRY_ITEM;
	public static Item FAIRY_WINGS;
	public static ItemFairyImbuedApple FAIRY_IMBUED_APPLE;
	public static ItemFairyDust FAIRY_DUST;
	public static ItemDevilDust DEVIL_DUST;
	public static Item SKY_DUST;
	public static ItemHalo FAKE_HALO;
	public static ItemHalo REAL_HALO;
	public static ItemHalo CREATIVE_HALO;
	public static ItemPearlBelt PEARL_BELT;
	public static ItemUnicornDagger UNICORN_DAGGER;
	public static ItemMagicWand MAGIC_WAND;
	public static Item WISDOM_STICK;

	private ModItems() {
	}

	private static <T extends Item> T add(T item) {
		ITEMS.put(((ItemMod) item).getName(), item);
		return item;
	}

	private static Item simple(String name, Item.Properties properties) {
		return add(new ItemMod(name, properties));
	}

	private static void init() {
		ORB = add(new ItemOrb());
		LEVITATION_ORB = add(new ItemLevitationOrb());
		PEARL_NACRE = add(new NacrePearlSpell());
		RING = add(new ItemRing());
		BOOK = add(new ItemBook());
		MAGIC_WAND = add(new ItemMagicWand());
		SYRINGE = add(new ItemSyringe());
		BOMB = add(new ItemBomb());
		BLACKENED_SPIRIT = simple("blackened_spirit", new Item.Properties().rarity(Rarity.UNCOMMON));
		JAR_ITEM = add(new ItemJar());
		FAIRY_ITEM = add(new ItemFairy());
		FAIRY_BELL = add(new ItemFairyBell());
		STAFF = add(new ItemStaff());
		FAIRY_WINGS = simple("fairy_wings", new Item.Properties().stacksTo(16));
		FAIRY_IMBUED_APPLE = add(new ItemFairyImbuedApple());
		FAIRY_DUST = add(new ItemFairyDust());
		DEVIL_DUST = add(new ItemDevilDust());
		SKY_DUST = simple("sky_dust", new Item.Properties());
		UNICORN_HORN = simple("unicorn_horn", new Item.Properties());
		ITEMS.put("unicorn_dagger", UNICORN_DAGGER = new ItemUnicornDagger());
		WISDOM_STICK = simple("wisdom_stick", new Item.Properties());
		PEARL_BELT = add(new ItemPearlBelt());
		CAPE = add(new ItemCape());
		FAKE_HALO = add(new ItemHalo("halo_fake", Rarity.UNCOMMON, ItemHalo.Kind.FAKE));
		REAL_HALO = add(new ItemHalo("halo_real", Rarity.RARE, ItemHalo.Kind.REAL));
		CREATIVE_HALO = add(new ItemHalo("halo_creative", Rarity.EPIC, ItemHalo.Kind.CREATIVE));
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.ITEM, helper -> {
			init();
			ITEMS.forEach((name, item) -> {
				helper.register(Wizardry.location(name), item);
				ModTab.add(item);
			});
			for (EntityType<? extends Mob> type : ModEntities.SPAWN_EGGS.keySet()) {
				int[] colors = ModEntities.SPAWN_EGGS.get(type);
				Item egg = new DeferredSpawnEggItem(() -> type, colors[0], colors[1], new Item.Properties());
				helper.register(Wizardry.location(ModEntities.nameOf(type) + "_spawn_egg"), egg);
				ModTab.add(egg);
			}
		});
	}

	public static Collection<Item> all() {
		return Collections.unmodifiableCollection(ITEMS.values());
	}
}
