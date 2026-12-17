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

import jakarta.el.BeanELResolver;
import jakarta.el.ELContext;

/**
 * {@link BeanELResolver} that rejects the {@code class} property and any {@link Class}, {@link ClassLoader},
 * {@link Module} or {@code java.lang.reflect} object, as a base or as a result, so expressions cannot reach
 * {@code Class.forName(..)} through e.g. {@code x["class"]}.
 * Setting the system property {@code activiti.el.allowClassAccess} to {@code true} disables the guard.
 */
class ReflectionBlockingELResolver extends BeanELResolver {

    private static final String ALLOW_CLASS_ACCESS_PROPERTY = "activiti.el.allowClassAccess";
    private static final String MESSAGE = "Illegal use of Reflection in a JUEL Expression";

    ReflectionBlockingELResolver(boolean readOnly) {
        super(readOnly);
    }

    @Override
    public Object getValue(ELContext context, Object base, Object property) {
        if (base == null || Boolean.getBoolean(ALLOW_CLASS_ACCESS_PROPERTY)) {
            return super.getValue(context, base, property);
        }
        rejectIf(isReflectionType(base) || "class".equals(property));
        return checkResult(super.getValue(context, base, property));
    }

    @Override
    public Object invoke(ELContext context, Object base, Object method, Class<?>[] paramTypes, Object[] params) {
        if (base == null || Boolean.getBoolean(ALLOW_CLASS_ACCESS_PROPERTY)) {
            return super.invoke(context, base, method, paramTypes, params);
        }
        rejectIf(isReflectionType(base) || "getClass".equals(method));
        return checkResult(super.invoke(context, base, method, paramTypes, params));
    }

    private static Object checkResult(Object result) {
        rejectIf(result != null && isReflectionType(result));
        return result;
    }

    private static void rejectIf(boolean condition) {
        if (condition) {
            throw new IllegalArgumentException(MESSAGE);
        }
    }

    private static boolean isReflectionType(Object o) {
        return (
            o instanceof Class<?> ||
            o instanceof ClassLoader ||
            o instanceof Module ||
            "java.lang.reflect".equals(o.getClass().getPackageName())
        );
    }
}
