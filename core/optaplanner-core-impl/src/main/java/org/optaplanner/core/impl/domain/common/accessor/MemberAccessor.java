package org.optaplanner.core.impl.domain.common.accessor;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.function.Function;

/**
 * Fast and easy access to a {@link Member} of a bean,
 * which is a property (with a getter and optional setter {@link Method}) or a {@link Field}.
 *
 * @see ReflectionBeanPropertyMemberAccessor
 * @see ReflectionFieldMemberAccessor
 * @see ReflectionMethodMemberAccessor
 */
public interface MemberAccessor {

    Class<?> getDeclaringClass();

    String getName();

    Class<?> getType();

    /**
     * As defined by {@link Method#getGenericReturnType()} and {@link Field#getGenericType()}.
     *
     * @return never null
     */
    Type getGenericType();

    Object executeGetter(Object bean);

    /**
     * In order to support node sharing in constraint streams, we need to reference {@link #executeGetter(Object)}
     * in a way so that the method reference stays the same instance.
     * This method returns just such a method reference.
     *
     * @param <Result_>
     * @return never null, a constant reference to {@link #executeGetter(Object)}
     */
    <Fact_, Result_> Function<Fact_, Result_> getGetterFunction();

    boolean supportSetter();

    void executeSetter(Object bean, Object value);

    String getSpeedNote();

    /**
     * As defined in {@link AnnotatedElement#getAnnotation(Class)}.
     */
    <T extends Annotation> T getAnnotation(Class<T> annotationClass);

    <T extends Annotation> T[] getDeclaredAnnotationsByType(Class<T> annotationClass);

    /**
     * Returns the generic type of the getter method's single parameter,
     * or null if this accessor does not accept a parameter.
     * <p>
     * Used for parameterized value range providers where the getter
     * takes the solution as a parameter.
     *
     * @return null if this accessor does not accept a parameter
     */
    default Type getGetterMethodParameterType() {
        return null;
    }

    /**
     * Executes the getter with an optional parameter value.
     * <p>
     * Used for parameterized value range providers where the getter
     * takes the solution as a parameter (e.g., {@code getValueRange(Solution)}).
     *
     * @param bean the bean instance
     * @param value the parameter value to pass to the getter, or null
     * @return the result of the getter
     * @throws UnsupportedOperationException if this accessor does not accept parameters
     */
    default Object executeGetter(Object bean, Object value) {
        throw new UnsupportedOperationException(
                "This member accessor does not accept parameters. Use executeGetter(Object) instead.");
    }

    /**
     * Returns true if this accessor accepts a parameter value.
     * Derived from {@link #getGetterMethodParameterType()} != null.
     *
     * @return true if {@link #executeGetter(Object, Object)} is supported
     */
    default boolean acceptsParameter() {
        return getGetterMethodParameterType() != null;
    }

}
