package com.teamwizardry.wizardry.api.structure;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** A multiblock. Positions are relative to the block in charge of it. Air is not part of it. */
public class WizardryStructure {
	public record Part(BlockPos pos, BlockState state) {
	}

	private final List<Part> parts = new ArrayList<>();

	/** The file has a list of block states, and a list of x, y, z and index in that list. */
	public WizardryStructure(ResourceLocation location, BlockPos origin) {
		String path = "/data/" + location.getNamespace() + "/schematics/" + location.getPath() + ".json";
		try (InputStream stream = WizardryStructure.class.getResourceAsStream(path)) {
			if (stream == null) throw new IOException("Missing " + path);
			JsonObject json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
			List<BlockState> palette = new ArrayList<>();
			for (JsonElement state : json.getAsJsonArray("palette"))
				palette.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), state.getAsString(), false).blockState());
			for (JsonElement block : json.getAsJsonArray("blocks")) {
				JsonArray values = block.getAsJsonArray();
				BlockPos pos = new BlockPos(values.get(0).getAsInt(), values.get(1).getAsInt(), values.get(2).getAsInt()).subtract(origin);
				parts.add(new Part(pos, palette.get(values.get(3).getAsInt())));
			}
		} catch (IOException | CommandSyntaxException e) {
			throw new IllegalStateException("Could not load the structure " + location, e);
		}
	}

	public List<Part> getParts() {
		return parts;
	}
}
