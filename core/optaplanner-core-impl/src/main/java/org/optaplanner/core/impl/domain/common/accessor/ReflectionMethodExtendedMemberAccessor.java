package org.optaplanner.core.impl.domain.common.accessor;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Arrays;

/**
 * A {@link MemberAccessor} based on a read {@link Method} that accepts a single optional parameter.
 * <p>
 * This is used for parameterized value range providers where the getter takes the solution
 * as a parameter, e.g., {@code getValueRange(Solution)}.
 * <p>
 * Unlike {@link ReflectionMethodMemberAccessor}, this accessor:
 * <ul>
 * <li>Requires exactly one parameter on the read method</li>
 * <li>{@link #executeGetter(Object)} throws {@link UnsupportedOperationException}</li>
 * <li>{@link #executeGetter(Object, Object)} performs the actual invocation</li>
 * </ul>
 */
public final class ReflectionMethodExtendedMemberAccessor extends AbstractMemberAccessor {

    private final Class<?> returnType;
    private final String methodName;
    private final Method parameterizedReadMethod;
    private final Type getterMethodParameterType;

    public ReflectionMethodExtendedMemberAccessor(Method parameterizedReadMethod) {
        this.parameterizedReadMethod = parameterizedReadMethod;
        parameterizedReadMethod.setAccessible(true); // Performance hack
        returnType = parameterizedReadMethod.getReturnType();
        methodName = parameterizedReadMethod.getName();
        if (returnType == void.class) {
            throw new IllegalArgumentException("The readMethod (" + parameterizedReadMethod
                    + ") must have a return type.");
        }
        Type[] paramTypes = parameterizedReadMethod.getGenericParameterTypes();
        if (paramTypes.length != 1) {
            throw new IllegalArgumentException("The readMethod (" + parameterizedReadMethod
                    + ") must have exactly one parameter, but has " + paramTypes.length + " ("
                    + Arrays.toString(paramTypes) + ").");
        }
        this.getterMethodParameterType = paramTypes[0];
    }

    public Method getReadMethod() {
        return parameterizedReadMethod;
    }

    @Override
    public Class<?> getDeclaringClass() {
        return parameterizedReadMethod.getDeclaringClass();
    }

    @Override
    public String getName() {
        return methodName;
    }

    @Override
    public Class<?> getType() {
        return returnType;
    }

    @Override
    public Type getGenericType() {
        return parameterizedReadMethod.getGenericReturnType();
    }

    @Override
    public Object executeGetter(Object bean) {
        throw new UnsupportedOperationException(
                "This accessor requires a parameter. Use executeGetter(Object, Object) instead.");
    }

    @Override
    public Type getGetterMethodParameterType() {
        return getterMethodParameterType;
    }

    @Override
    public Object executeGetter(Object bean, Object value) {
        if (bean == null) {
            throw new IllegalArgumentException("Requested readMethod (" + parameterizedReadMethod
                    + ") on a null bean.");
        }
        try {
            return parameterizedReadMethod.invoke(bean, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot call parameterized readMethod (" + parameterizedReadMethod
                    + ") on bean of class (" + bean.getClass() + ").\n"
                    + MemberAccessorFactory.CLASSLOADER_NUDGE_MESSAGE, e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("The parameterized readMethod (" + parameterizedReadMethod
                    + ") on bean of class (" + bean.getClass() + ") throws an exception.",
                    e.getCause());
        }
    }

    @Override
    public boolean supportSetter() {
        return false;
    }

    @Override
    public void executeSetter(Object bean, Object value) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String getSpeedNote() {
        return "slow access with reflection (parameterized)";
    }

    @Override
    public <T extends Annotation> T getAnnotation(Class<T> annotationClass) {
        return parameterizedReadMethod.getAnnotation(annotationClass);
    }

    @Override
    public <T extends Annotation> T[] getDeclaredAnnotationsByType(Class<T> annotationClass) {
        return parameterizedReadMethod.getDeclaredAnnotationsByType(annotationClass);
    }

    @Override
    public String toString() {
        return "method " + methodName + " on " + parameterizedReadMethod.getDeclaringClass();
    }

}
