package com.teamwizardry.wizardry.api.structure;

import com.teamwizardry.wizardry.lib.gl.GlStateManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class StructureManager {
	private final Map<ResourceLocation, WizardryStructure> structures = new HashMap<>();

	public WizardryStructure getStructure(ResourceLocation location) {
		WizardryStructure structure = structures.get(location);
		if (structure == null) throw new IllegalArgumentException("Unknown structure " + location);
		return structure;
	}

	public void addStructure(ResourceLocation location, BlockPos origin) {
		structures.put(location, new WizardryStructure(location, origin));
	}

	/** Draws see-through blocks where the structure around the current block is wrong. */
	@OnlyIn(Dist.CLIENT)
	public void draw(ResourceLocation location, BlockPos center, Set<BlockPos> errors, float alpha) {
		for (WizardryStructure.Part part : getStructure(location).getParts())
			if (errors.contains(center.offset(part.pos()))) {
				GlStateManager.pushMatrix();
				GlStateManager.translate(part.pos().getX(), part.pos().getY(), part.pos().getZ());
				GlStateManager.renderGhostBlock(part.state(), alpha);
				GlStateManager.popMatrix();
			}
	}
}
