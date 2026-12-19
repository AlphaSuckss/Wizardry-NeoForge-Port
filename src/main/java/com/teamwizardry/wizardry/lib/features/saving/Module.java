package com.teamwizardry.wizardry.lib.features.saving;



import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a block entity field that holds an {@link com.teamwizardry.wizardry.lib.features.base.block.tile.module.ITileModule}. */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD})
public @interface Module {
}
