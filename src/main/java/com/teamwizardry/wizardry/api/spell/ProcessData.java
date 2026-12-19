package com.teamwizardry.wizardry.api.spell;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterDataType;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.helpers.AnnotationHelper;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;

/**
 * Created by Demoniaque.
 */
public class ProcessData {
	public static final ProcessData INSTANCE = new ProcessData();
	
	private HashMap<String, DatatypeEntry<?,?>> datatypeRegistry = new HashMap<>();
	
	private ProcessData() {}

	public <T extends Tag, E> void registerDataType(Class<E> type, Class<T> storageType, Process<T, E> process) throws DataInitException {
		String dataTypeName = type.getName();
		if( datatypeRegistry.containsKey(dataTypeName) )
			throw new DataInitException("Datatype '" + dataTypeName + "' is already registered.");
		
		DatatypeEntry<T,E> entry = new DatatypeEntry<>(dataTypeName, type, storageType, process);
		datatypeRegistry.put(dataTypeName, entry);
	}
	
	@SuppressWarnings("unchecked")
	public <E> DataType getDataType(Class<E> type) {
		String dataTypeName = type.getName();
		DatatypeEntry<?, ?> entry = datatypeRegistry.get(dataTypeName);
		if( entry == null )
			throw new DataSerializationException("Datatype '" + dataTypeName + "' is not existing.");
		if( !isClassEqual(entry.getDataTypeClazz(), type) )  // NOTE: Keep it as IllegalStateException
			throw new IllegalStateException("Datatype '" + entry.getDataTypeName() + "' is not compatible with class '" + type + "'.");

		return entry;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public void registerAnnotatedDataTypes() {
		AnnotationHelper.findAnnotatedClasses(RegisterDataType.class, (type, info) -> {
			try {
				Class<?> storageType = Class.forName((String) info.get("storageType"));
				Class<?> dataType = Class.forName((String) info.get("dataType"));
				registerDataType(dataType, (Class) storageType, (Process) type.getConstructor().newInstance());
			} catch (ReflectiveOperationException | DataInitException e) {
				Wizardry.LOGGER.error("Something went wrong when creating instance of '{}'.", type, e);
			}
		});
	}

	public interface DataType {
		Tag serialize(@Nullable Object object);

		Object deserialize(Tag object);
	}

	////////////////

	public static boolean isClassEqual(Class<?> clsA, Class<?> clsB) {
		return clsA.isAssignableFrom(clsB) && clsB.isAssignableFrom(clsA);
	}

	////////////////

	public interface Process<T extends Tag, E> {
		T serialize(@Nullable E object);

		@Nullable
		E deserialize(T object);
	}
	
	public static class DatatypeEntry<T extends Tag, E> implements DataType {

		private final String dataTypeName;
		private final Class<E> dataTypeClazz;
		private final Class<T> storageTypeClazz;
		private final Process<T, E> ioProcess;

		public DatatypeEntry(String dataTypeName, Class<E> dataTypeClazz, Class<T> storageTypeClazz, Process<T, E> ioProcess) {
			this.dataTypeName = dataTypeName;
			this.dataTypeClazz = dataTypeClazz;
			this.storageTypeClazz = storageTypeClazz;
			this.ioProcess = ioProcess;
		}

		public String getDataTypeName() {
			return dataTypeName;
		}

		public Class<E> getDataTypeClazz() {
			return dataTypeClazz;
		}

		public Class<T> getStorageTypeClazz() {
			return storageTypeClazz;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Tag serialize(@Nullable Object object) {
			if( object != null ) {
				if( !dataTypeClazz.isAssignableFrom(object.getClass()) )
					throw new DataSerializationException("Object to serialize must be at least of class '" + dataTypeClazz + "'");
			}
			return ioProcess.serialize((E)object);
		}

		@Override
		@SuppressWarnings("unchecked")
		public Object deserialize(Tag object) {
			if( !isClassEqual(storageTypeClazz, object.getClass()) )
				throw new DataSerializationException("Storage object to deserialize must be of class '" + storageTypeClazz + "'");
			E obj = ioProcess.deserialize((T) object);
			if( obj != null ) {
				if( !dataTypeClazz.isInstance(obj) )
					throw new DataSerializationException("Deserialized object must be of class '" + dataTypeClazz + "', but is actually of '" + obj.getClass() + "'");
			}
//WORKAROUND			else
//WORKAROUND				throw new DataSerializationException("Deserialized object is null.");
			return obj;
		}
	}
}

