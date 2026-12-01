package net.optifine.reflect;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.optifine.util.UnsafeUtils;

public class ReflectorField implements IResolvable {
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();
    private static final Access MISSING = new Access(null, null, null);
    private static final Access DEACTIVATED = new Access(null, null, null);
    private final IFieldLocator fieldLocator;
    private volatile Access access;

    public ReflectorField(ReflectorClass reflectorClass, String targetFieldName) {
        this(new FieldLocatorName(reflectorClass, targetFieldName));
    }

    public ReflectorField(ReflectorClass reflectorClass, Class targetFieldType) {
        this(reflectorClass, targetFieldType, 0);
    }

    public ReflectorField(ReflectorClass reflectorClass, Class targetFieldType, int targetFieldIndex) {
        this(new FieldLocatorType(reflectorClass, targetFieldType, targetFieldIndex));
    }

    public ReflectorField(Field field) {
        this(new FieldLocatorFixed(field));
    }

    public ReflectorField(IFieldLocator fieldLocator) {
        this.fieldLocator = fieldLocator;
        ReflectorResolver.register(this);
    }

    public Field getTargetField() {
        return this.getAccess().field();
    }

    Access getAccess() {
        Access current = this.access;
        return current == null ? this.resolveAccess() : current;
    }

    private Access resolveAccess() {
        Access resolved = MISSING;
        try {
            Field field = this.fieldLocator.getField();
            if (field != null) {
                field.trySetAccessible();
                resolved = new Access(field, makeGetter(field), makeSetter(field));
            }
        } finally {
            synchronized (this) {
                if (this.access == null || (this.access == MISSING && resolved != MISSING)) {
                    this.access = resolved;
                }
            }
        }

        return this.access;
    }

    private static MethodHandle makeGetter(Field field) {
        try {
            MethodHandle getter = withReceiver(LOOKUP.unreflectGetter(field), field);
            Class<?> fieldType = field.getType();
            return getter.asType(MethodType.methodType(fieldType.isPrimitive() ? fieldType : Object.class, Object.class));
        } catch (IllegalAccessException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static MethodHandle makeSetter(Field field) {
        if (Modifier.isFinal(field.getModifiers())) {
            return null;
        }

        try {
            MethodHandle setter = withReceiver(LOOKUP.unreflectSetter(field), field);
            return setter.asType(MethodType.methodType(void.class, Object.class, field.getType()));
        } catch (IllegalAccessException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static MethodHandle withReceiver(MethodHandle handle, Field field) {
        return Modifier.isStatic(field.getModifiers()) ? MethodHandles.dropArguments(handle, 0, Object.class) : handle;
    }

    public synchronized void deactivate() {
        this.access = DEACTIVATED;
    }

    public Object getValue() {
        return Reflector.getFieldValue(null, this);
    }

    public Object getValue(Object obj) {
        return Reflector.getFieldValue(obj, this);
    }

    public void setValue(Object value) {
        Reflector.setFieldValue(null, this, value);
    }

    public void setValue(Object obj, Object value) {
        Reflector.setFieldValue(obj, this, value);
    }

    public void setStaticIntUnsafe(int value) {
        Field field = this.getTargetField();
        if (field != null && field.getType() == int.class && Modifier.isStatic(field.getModifiers())) {
            UnsafeUtils.setStaticInt(field, value);
        }
    }

    record Access(Field field, MethodHandle getter, MethodHandle setter) {
        Object get(Object receiver) throws Throwable {
            return this.getter == null ? this.field.get(receiver) : (Object)this.getter.invoke(receiver);
        }

        boolean getBoolean(Object receiver) throws Throwable {
            return this.getter == null || this.field.getType() != boolean.class
                ? this.field.getBoolean(receiver) : (boolean)this.getter.invokeExact(receiver);
        }

        float getFloat(Object receiver) throws Throwable {
            return this.hasPrimitiveGetter() ? (float)this.getter.invoke(receiver) : this.field.getFloat(receiver);
        }

        int getInt(Object receiver) throws Throwable {
            return this.hasPrimitiveGetter() ? (int)this.getter.invoke(receiver) : this.field.getInt(receiver);
        }

        long getLong(Object receiver) throws Throwable {
            return this.hasPrimitiveGetter() ? (long)this.getter.invoke(receiver) : this.field.getLong(receiver);
        }

        void set(Object receiver, Object value) throws Throwable {
            if (this.setter == null) {
                this.field.set(receiver, value);
            } else {
                this.setter.invoke(receiver, value);
            }
        }

        void setInt(Object receiver, int value) throws Throwable {
            if (this.setter == null || !this.field.getType().isPrimitive()) {
                this.field.setInt(receiver, value);
            } else {
                this.setter.invoke(receiver, value);
            }
        }

        private boolean hasPrimitiveGetter() {
            return this.getter != null && this.field.getType().isPrimitive();
        }
    }

    public boolean exists() {
        return this.getTargetField() != null;
    }

    @Override
    public void resolve() {
        Field f = this.getTargetField();
    }
}
