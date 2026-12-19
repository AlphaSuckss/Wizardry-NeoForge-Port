package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Created by Demoniaque on 6/29/2016.
 */
public class ModSounds {
	public static SoundEvent GLASS_BREAK;
	public static SoundEvent FIZZING_LOOP;
	public static SoundEvent FRYING_SIZZLE;
	public static SoundEvent BUBBLING;
	public static SoundEvent HARP1;
	public static SoundEvent HARP2;
	public static SoundEvent BELL;
	public static SoundEvent HALLOWED_SPIRIT;
	public static SoundEvent EXPLOSION_BOOM;
	public static SoundEvent PROJECTILE_LAUNCH;
	public static SoundEvent BASS_BOOM;
	public static SoundEvent CHAINY_ZAP;
	public static SoundEvent CHORUS_GOOD;
	public static SoundEvent COLD_WIND;
	public static SoundEvent ELECTRIC_BLAST;
	public static SoundEvent ETHEREAL_PASS_BY;
	public static SoundEvent FAIRY;
	public static SoundEvent FIRE;
	public static SoundEvent FIREBALL;
	public static SoundEvent FLY;
	public static SoundEvent FROST_FORM;
	public static SoundEvent HEAL;
	public static SoundEvent LIGHTNING;
	public static SoundEvent SLOW_MOTION_IN;
	public static SoundEvent SLOW_MOTION_OUT;
	public static SoundEvent SMOKE_BLAST;
	public static SoundEvent TELEPORT;
	public static SoundEvent THUNDERBLAST;
	public static SoundEvent WIND;
	public static SoundEvent ZAP;
	public static SoundEvent ELECTRIC_WHITE_NOISE;
	public static SoundEvent SPARKLE;
	public static SoundEvent POP;
	public static SoundEvent BELL_TING;
	public static SoundEvent BUTTON_CLICK_IN;
	public static SoundEvent BUTTON_CLICK_OUT;
	public static SoundEvent ETHEREAL;
	public static SoundEvent WHOOSH;
	public static SoundEvent WING_FLAP;
	public static SoundEvent ZOOM;
	public static SoundEvent GOOD_ETHEREAL_CHILLS;
	public static SoundEvent SCRIBBLING;
	public static SoundEvent SPELL_FAIL;
	public static SoundEvent GAS_LEAK;
	public static SoundEvent GRACE;
	public static SoundEvent SOUND_BOMB;
	public static SoundEvent FIREWORK;
	public static SoundEvent MARBLE_EXPLOSION;
	public static SoundEvent SLIME_SQUISHING;
	public static SoundEvent DARK_SPELL_WHISPERS;
	public static SoundEvent DARK_SUCK_N_BLOW;
	public static SoundEvent ECHOY_HORROR_BREATHE;
	public static SoundEvent ELECTRIC_WHASHOOSH;
	public static SoundEvent ENCHANTED_WHASHOOSH;
	public static SoundEvent FROST_CRACKLE;
	public static SoundEvent HELLFIRE_LIGHT_MATCH;
	public static SoundEvent LARGE_BELL_BOINK;
	public static SoundEvent HIGH_PITCHED_SOLO_BLEEP;
	public static SoundEvent ICE_BREATHE;
	public static SoundEvent MAGIC_GLINT_LIGHT_BREATHE;
	public static SoundEvent NEGATIVELY_PITCHED_BREATHE_PUHH;
	public static SoundEvent POSITIVELY_PITCHED_BREATHE_PUHH;
	public static SoundEvent STUTTERY_ELECTRIC_GRILL;
	public static SoundEvent SUBTLE_MAGIC_BOOK_GLINT;
	public static SoundEvent SUDDEN_ANGELIC_SMOKE;
	public static SoundEvent SUDDEN_DARK_PAFOOF;
	public static SoundEvent TIME_REVERSE;
	public static SoundEvent TINY_BELL;
	public static SoundEvent POSITIVE_LIGHT_TWINKLE;

	public static void init() {
		SPELL_FAIL = sound("spell_fail");
		SCRIBBLING = sound("scribbling");
		GOOD_ETHEREAL_CHILLS = sound("good_ethereal_chills");
		ZOOM = sound("zoom");
		WING_FLAP = sound("wing_flap");
		WHOOSH = sound("whoosh");
		ETHEREAL = sound("ethereal");
		BUTTON_CLICK_OUT = sound("button_click_out");
		BUTTON_CLICK_IN = sound("button_click_in");
		BELL_TING = sound("bell_ting");
		POP = sound("pop");
		GLASS_BREAK = sound("glassbreak");
		FIZZING_LOOP = sound("fizzingloop");
		FRYING_SIZZLE = sound("firesizzleloop");
		HARP1 = sound("harp1");
		HARP2 = sound("harp2");
		BELL = sound("bell");
		BUBBLING = sound("bubbling");
		HALLOWED_SPIRIT = sound("hallowed_spirit_shriek");
		EXPLOSION_BOOM = sound("expl_boom");
		PROJECTILE_LAUNCH = sound("proj_launch");
		BASS_BOOM = sound("bass_boom");
		CHAINY_ZAP = sound("chainy_zap");
		CHORUS_GOOD = sound("chorus_good");
		COLD_WIND = sound("cold_wind");
		ELECTRIC_BLAST = sound("electric_blast");
		ETHEREAL_PASS_BY = sound("ethereal_pass_by");
		FAIRY = sound("fairy_1");
		FIRE = sound("fire");
		FIREBALL = sound("fireball");
		FLY = sound("fly");
		FROST_FORM = sound("frost_form");
		HEAL = sound("heal");
		LIGHTNING = sound("lightning");
		SLOW_MOTION_IN = sound("slow_motion_in");
		SLOW_MOTION_OUT = sound("slow_motion_out");
		SMOKE_BLAST = sound("smoke_blast");
		TELEPORT = sound("teleport");
		THUNDERBLAST = sound("thunder_blast");
		WIND = sound("wind");
		ZAP = sound("zap");
		ELECTRIC_WHITE_NOISE = sound("electric_white_noise");
		SPARKLE = sound("sparkle");
		GAS_LEAK = sound("gas_leak");
		GRACE = sound("grace");
		SOUND_BOMB = sound("sound_bomb");
		FIREWORK = sound("firework");
		MARBLE_EXPLOSION = sound("marble_explosion");
		SLIME_SQUISHING = sound("slime_squishing");

		DARK_SPELL_WHISPERS = sound("dark_spell_whispers");
		DARK_SUCK_N_BLOW = sound("dark_suck_n_blow");
		ECHOY_HORROR_BREATHE = sound("echoy_horror_breathe");
		ELECTRIC_WHASHOOSH = sound("electric_whashoosh");
		ENCHANTED_WHASHOOSH = sound("enchanted_whashoosh");
		FROST_CRACKLE = sound("frost_crackle");
		HELLFIRE_LIGHT_MATCH = sound("hellfire_light_match");
		LARGE_BELL_BOINK = sound("large_bell_boink");
		HIGH_PITCHED_SOLO_BLEEP = sound("high_pitched_solo_bleep");
		ICE_BREATHE = sound("ice_breathe");
		MAGIC_GLINT_LIGHT_BREATHE = sound("magic_glint_light_breathe");
		NEGATIVELY_PITCHED_BREATHE_PUHH = sound("negatively_pitched_breathe_puhh");
		POSITIVELY_PITCHED_BREATHE_PUHH = sound("positively_pitched_breathe_puhh");
		STUTTERY_ELECTRIC_GRILL = sound("stuttery_electric_grill");
		SUBTLE_MAGIC_BOOK_GLINT = sound("subtle_magic_book_glint");
		SUDDEN_ANGELIC_SMOKE = sound("sudden_angelic_smoke");
		SUDDEN_DARK_PAFOOF = sound("sudden_dark_pafoof");
		TIME_REVERSE = sound("time_reverse");
		TINY_BELL = sound("tiny_bell");
		POSITIVE_LIGHT_TWINKLE = sound("positive_light_twinkle");
	}

	private static final Map<ResourceLocation, SoundEvent> SOUNDS = new LinkedHashMap<>();

	private static SoundEvent sound(String name) {
		return SOUNDS.computeIfAbsent(Wizardry.location(name), SoundEvent::createVariableRangeEvent);
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.SOUND_EVENT, registry -> {
			init();
			SOUNDS.forEach(registry::register);
		});
	}
}
