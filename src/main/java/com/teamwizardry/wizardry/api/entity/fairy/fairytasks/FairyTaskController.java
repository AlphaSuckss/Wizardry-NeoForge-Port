package com.teamwizardry.wizardry.api.entity.fairy.fairytasks;

import com.teamwizardry.wizardry.common.entity.EntityFairy;
import net.minecraft.resources.ResourceLocation;


import static com.teamwizardry.wizardry.api.entity.fairy.fairytasks.FairyTaskRegistry.IDLE_TASK;

public class FairyTaskController {

	private ResourceLocation location = IDLE_TASK;

	private FairyTask task = FairyTaskRegistry.createTaskFromResource(location);

	public FairyTaskController() {
	}

	public void tick(EntityFairy fairy) {
		task.onTick(fairy);
	}

	public FairyTask getTask() {
		return task;
	}

	public void setTask(EntityFairy fairy, ResourceLocation location) {
		this.location = location;
		this.task.onEnd(fairy);
		this.task = FairyTaskRegistry.createTaskFromResource(location);
		this.task.onStart(fairy);
	}

	public ResourceLocation getLocation() {
		return location;
	}
}
