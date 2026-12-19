package com.teamwizardry.wizardry.lib.features.saving;



import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a field to be stored in NBT and sent over the network. */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD})
public @interface Save {
	String saveName() default "";
}
