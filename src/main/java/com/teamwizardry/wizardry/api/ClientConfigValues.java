package com.teamwizardry.wizardry.api;

import com.teamwizardry.wizardry.lib.features.config.ConfigProperty;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ClientConfigValues
{
	@ConfigProperty(category = "general", comment = "If enabled, will inform you of new updates to the mod.")
	public static boolean versionCheckerEnabled = true;

	@ConfigProperty(category = "render", comment = "If enabled, the crude halo will render.")
	public static boolean renderCrudeHalo = true;

	@ConfigProperty(category = "render", comment = "If enabled, the real halo will render.")
	public static boolean renderRealHalo = true;

	@ConfigProperty(category = "render", comment = "If enabled, the creative halo will render.")
	public static boolean renderCreativeHalo = true;

	//TODO: Remove once we have a real cosmetics system
	@ConfigProperty(category = "render", comment = "If enabled, the cape will render.")
	public static boolean renderCape = true;
}
