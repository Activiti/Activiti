/*
 * Copyright 2010-2026 Hyland Software, Inc. and its affiliates.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.activiti.core.el;

import jakarta.el.ELContext;
import jakarta.el.ELResolver;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * {@link ELResolverDecorator} that blocks reflection and native calls in expressions.
 * <p>
 * Both property reads ({@code x["class"]}) and method calls ({@code x.getClass()}) are guarded:
 * <ul>
 *   <li>only {@code toString}, {@code equals} and {@code hashCode} are allowed from {@link Object};
 *       the {@code class} property and the other {@link Object} methods are rejected;</li>
 *   <li>a base or a result that is a {@link Class}, {@link ClassLoader}, {@link Module} or a
 *       {@code java.lang.reflect} type is rejected.</li>
 * </ul>
 * Setting the system property {@value #ALLOW_CLASS_ACCESS_PROPERTY} to {@code true} restores the former behavior
 * for property reads (escape hatch for existing models; not recommended).
 */
public class ELResolverReflectionBlockerDecorator extends ELResolverDecorator {

    public static final String ALLOW_CLASS_ACCESS_PROPERTY = "activiti.el.allowClassAccess";

    private static final String JAVA_REFLECTION_PACKAGE = "java.lang.reflect";
    private static final String CLASS_PROPERTY = "class";
    private static final Predicate<Method> IS_FINAL = method -> Modifier.isFinal(method.getModifiers());
    private static final Predicate<Method> IS_NATIVE = method -> Modifier.isNative(method.getModifiers());
    private static final Set<String> NATIVE_METHODS = Arrays.stream(Object.class.getMethods())
        .filter(IS_FINAL.or(IS_NATIVE))
        .map(Method::getName)
        .collect(Collectors.toSet());

    public ELResolverReflectionBlockerDecorator(ELResolver resolver) {
        super(resolver);
    }

    @Override
    public Object getValue(ELContext context, Object base, Object property) {
        if (base == null || Boolean.getBoolean(ALLOW_CLASS_ACCESS_PROPERTY)) {
            return super.getValue(context, base, property);
        }
        rejectReflectionBase(base);
        if (CLASS_PROPERTY.equals(property)) {
            throw new IllegalArgumentException("Illegal use of Reflection in a JUEL Expression");
        }
        return rejectReflectionResult(super.getValue(context, base, property));
    }

    @Override
    public Object invoke(ELContext context, Object base, Object method, Class<?>[] paramTypes, Object[] params) {
        if (base == null) {
            return super.invoke(context, base, method, paramTypes, params);
        }
        rejectReflectionBase(base);

        if (NATIVE_METHODS.contains(method)) {
            throw new IllegalArgumentException("Illegal use of Native Method in a JUEL Expression");
        }
        return rejectReflectionResult(super.invoke(context, base, method, paramTypes, params));
    }

    private static void rejectReflectionBase(Object base) {
        if (isReflectionType(base)) {
            throw new IllegalArgumentException("Illegal use of Reflection in a JUEL Expression");
        }
    }

    private static Object rejectReflectionResult(Object result) {
        if (result != null && isReflectionType(result)) {
            throw new IllegalArgumentException("Illegal use of Reflection in a JUEL Expression");
        }
        return result;
    }

    private static boolean isReflectionType(Object o) {
        return (
            o instanceof Class<?> ||
            o instanceof ClassLoader ||
            o instanceof Module ||
            JAVA_REFLECTION_PACKAGE.equals(o.getClass().getPackageName())
        );
    }
}
