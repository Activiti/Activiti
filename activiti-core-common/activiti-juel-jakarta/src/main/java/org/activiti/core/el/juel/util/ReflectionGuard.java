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
package org.activiti.core.el.juel.util;

import java.lang.reflect.Method;

/**
 * Shared checks that keep expressions away from {@link Class}, {@link ClassLoader}, {@link Module} and
 * {@code java.lang.reflect} objects.
 */
public final class ReflectionGuard {

    public static final String MESSAGE = "Illegal use of Reflection in a JUEL Expression";
    private static final String JAVA_REFLECTION_PACKAGE = "java.lang.reflect";

    private ReflectionGuard() {
        // Not intended to be instantiated
    }

    public static boolean isReflectionType(Object o) {
        return (
            o instanceof Class<?> ||
            o instanceof ClassLoader ||
            o instanceof Module ||
            JAVA_REFLECTION_PACKAGE.equals(o.getClass().getPackageName())
        );
    }

    public static void rejectMethod(Method method) {
        Class<?> declaring = method.getDeclaringClass();
        if (
            Class.class.equals(declaring) ||
            ClassLoader.class.isAssignableFrom(declaring) ||
            Module.class.equals(declaring) ||
            JAVA_REFLECTION_PACKAGE.equals(declaring.getPackageName())
        ) {
            throw new IllegalArgumentException(MESSAGE);
        }
    }

    public static void rejectBase(Object base) {
        if (base != null && isReflectionType(base)) {
            throw new IllegalArgumentException(MESSAGE);
        }
    }

    public static <T> T rejectResult(T result) {
        if (result != null && isReflectionType(result)) {
            throw new IllegalArgumentException(MESSAGE);
        }
        return result;
    }

    public static void rejectMember(Object member, String blockedName) {
        if (blockedName.equals(member)) {
            throw new IllegalArgumentException(MESSAGE);
        }
    }
}
