package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.common.entity.EntityBackupZombie;
import com.teamwizardry.wizardry.common.entity.EntityBomb;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import com.teamwizardry.wizardry.common.entity.EntityHaloInfusionItem;
import com.teamwizardry.wizardry.common.entity.EntityJumpPad;
import com.teamwizardry.wizardry.common.entity.EntitySpiritBlight;
import com.teamwizardry.wizardry.common.entity.EntitySpiritWight;
import com.teamwizardry.wizardry.common.entity.EntityUnicorn;
import com.teamwizardry.wizardry.common.entity.projectile.EntityLightningProjectile;
import com.teamwizardry.wizardry.common.entity.projectile.EntitySpellProjectile;
import com.teamwizardry.wizardry.crafting.burnable.EntityBurnableItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModEntities {
	private static final Map<String, EntityType<?>> TYPES = new LinkedHashMap<>();
	/** Egg colours by mob. The eggs use vanilla's egg picture. */
	public static final Map<EntityType<? extends Mob>, int[]> SPAWN_EGGS = new LinkedHashMap<>();

	public static EntityType<EntityBomb> BOMB;
	public static EntityType<EntityHaloInfusionItem> HALO_INFUSION_ITEM;
	public static EntityType<EntitySpiritBlight> SPIRIT_BLIGHT;
	public static EntityType<EntitySpiritWight> SPIRIT_WIGHT;
	public static EntityType<EntityFairy> FAIRY;
	public static EntityType<EntitySpellProjectile> SPELL_PROJECTILE;
	public static EntityType<EntityLightningProjectile> LIGHTNING_PROJECTILE;
	public static EntityType<EntityJumpPad> JUMP_PAD;
	public static EntityType<EntityUnicorn> UNICORN;
	public static EntityType<EntityBackupZombie> SUMMON_ZOMBIE;
	public static EntityType<EntityBurnableItem> BURNABLE_ITEM;

	private ModEntities() {
	}

	private static <T extends Entity> EntityType<T> add(String name, EntityType.Builder<T> builder) {
		EntityType<T> type = builder.build(Wizardry.MODID + ":" + name);
		TYPES.put(name, type);
		return type;
	}

	/** Runs before items are made, as the spawn eggs need the types. */
	public static void init() {
		if (BOMB != null) return;
		BOMB = add("bomb", EntityType.Builder.<EntityBomb>of(EntityBomb::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(8).updateInterval(1));
		HALO_INFUSION_ITEM = add("halo_infusion_item", EntityType.Builder.<EntityHaloInfusionItem>of(EntityHaloInfusionItem::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(4).updateInterval(20).noSave().fireImmune());
		SPIRIT_BLIGHT = add("spirit_blight", EntityType.Builder.<EntitySpiritBlight>of(EntitySpiritBlight::new, MobCategory.MONSTER).sized(0.6f, 1.95f).fireImmune().clientTrackingRange(8));
		SPIRIT_WIGHT = add("spirit_wight", EntityType.Builder.<EntitySpiritWight>of(EntitySpiritWight::new, MobCategory.MONSTER).sized(0.6f, 1.95f).fireImmune().clientTrackingRange(8));
		FAIRY = add("fairy", EntityType.Builder.<EntityFairy>of(EntityFairy::new, MobCategory.CREATURE).sized(1, 1).clientTrackingRange(8).updateInterval(1));
		SPELL_PROJECTILE = add("spell_projectile", EntityType.Builder.<EntitySpellProjectile>of(EntitySpellProjectile::new, MobCategory.MISC).noSave().sized(0.5f, 0.5f).fireImmune().clientTrackingRange(10).updateInterval(1));
		LIGHTNING_PROJECTILE = add("lightning_projectile", EntityType.Builder.<EntityLightningProjectile>of(EntityLightningProjectile::new, MobCategory.MISC).noSave().sized(0.5f, 0.5f).fireImmune().clientTrackingRange(10).updateInterval(1));
		JUMP_PAD = add("jump_pad", EntityType.Builder.<EntityJumpPad>of(EntityJumpPad::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(4).updateInterval(20));
		UNICORN = add("unicorn", EntityType.Builder.<EntityUnicorn>of(EntityUnicorn::new, MobCategory.CREATURE).sized(1.4f, 1.6f).eyeHeight(1.52f).clientTrackingRange(10));
		SUMMON_ZOMBIE = add("summon_zombie", EntityType.Builder.<EntityBackupZombie>of(EntityBackupZombie::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(8));
		BURNABLE_ITEM = add("burnable_item", EntityType.Builder.<EntityBurnableItem>of(EntityBurnableItem::new, MobCategory.MISC).sized(0.25f, 0.25f).fireImmune().clientTrackingRange(6).updateInterval(20));

		SPAWN_EGGS.put(SPIRIT_BLIGHT, new int[]{0x252020, 0x8C1F1F});
		SPAWN_EGGS.put(SPIRIT_WIGHT, new int[]{0x14141E, 0x7A7A99});
		SPAWN_EGGS.put(FAIRY, new int[]{0xE2C4FF, 0x83F5E4});
		SPAWN_EGGS.put(UNICORN, new int[]{0xFFFFFF, 0xF2B5E6});
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.ENTITY_TYPE, helper -> {
			init();
			TYPES.forEach((name, type) -> helper.register(Wizardry.location(name), type));
		});
	}

	public static String nameOf(EntityType<?> type) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
	}

	public static void attributes(EntityAttributeCreationEvent event) {
		event.put(SPIRIT_BLIGHT, EntitySpiritBlight.createAttributes().build());
		event.put(SPIRIT_WIGHT, EntitySpiritWight.createAttributes().build());
		event.put(FAIRY, EntityFairy.createAttributes().build());
		event.put(UNICORN, EntityUnicorn.createAttributes().build());
		event.put(SUMMON_ZOMBIE, EntityBackupZombie.createAttributes().build());
	}
}
