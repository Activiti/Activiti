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
import org.activiti.core.el.juel.util.ReflectionGuard;

/**
 * {@link ELResolverDecorator} that blocks reflection and native calls in expressions.
 * <p>
 * Both property reads and method calls are guarded:
 * <ul>
 *   <li>only {@code toString}, {@code equals} and {@code hashCode} are allowed from {@link Object};
 *       the {@code class} property and the other {@link Object} methods are rejected;</li>
 *   <li>a base or a result that is a {@link Class}, {@link ClassLoader}, {@link Module} or a
 *       {@code java.lang.reflect} type is rejected.</li>
 * </ul>
 */
public class ELResolverReflectionBlockerDecorator extends ELResolverDecorator {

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
        if (base == null) {
            return super.getValue(context, base, property);
        }
        ReflectionGuard.rejectBase(base);
        ReflectionGuard.rejectMember(property, CLASS_PROPERTY);
        return ReflectionGuard.rejectResult(super.getValue(context, base, property));
    }

    @Override
    public void setValue(ELContext context, Object base, Object property, Object value) {
        ReflectionGuard.rejectBase(base);
        super.setValue(context, base, property, value);
    }

    @Override
    public Object invoke(ELContext context, Object base, Object method, Class<?>[] paramTypes, Object[] params) {
        if (base == null) {
            return super.invoke(context, base, method, paramTypes, params);
        }
        ReflectionGuard.rejectBase(base);

        if (NATIVE_METHODS.contains(method)) {
            throw new IllegalArgumentException("Illegal use of Native Method in a JUEL Expression");
        }
        return ReflectionGuard.rejectResult(super.invoke(context, base, method, paramTypes, params));
    }
}
