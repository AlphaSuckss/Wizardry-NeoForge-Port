package com.teamwizardry.wizardry.lib.features.helpers;

import org.objectweb.asm.Type;
import com.teamwizardry.wizardry.Wizardry;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.ModFileScanData;

import java.lang.annotation.ElementType;
import java.util.Map;
import java.util.function.BiConsumer;

/** Finds annotated classes in all mods. */
public final class AnnotationHelper {
	private AnnotationHelper() {
	}

	public static void findAnnotatedClasses(Class<?> annotation, BiConsumer<Class<?>, Map<String, Object>> action) {
		Type type = Type.getType(annotation);
		for (ModFileScanData data : ModList.get().getAllScanData())
			for (ModFileScanData.AnnotationData found : data.getAnnotations()) {
				if (!found.annotationType().equals(type) || found.targetType() != ElementType.TYPE) continue;
				try {
					action.accept(Class.forName(found.clazz().getClassName()), found.annotationData());
				} catch (ClassNotFoundException e) {
					Wizardry.LOGGER.error("Could not load {}", found.clazz(), e);
				}
			}
	}
}
