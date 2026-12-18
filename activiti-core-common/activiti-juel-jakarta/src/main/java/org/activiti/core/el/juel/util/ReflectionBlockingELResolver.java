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

import jakarta.el.ELContext;
import jakarta.el.ELResolver;

/**
 * Wraps a resolver and rejects the {@code class} property, {@code getClass} and any {@link Class},
 * {@link ClassLoader}, {@link Module} or {@code java.lang.reflect} object, as a base or as a result, so expressions
 * cannot obtain a {@link Class} through a property read, a property write or a method call.
 */
public class ReflectionBlockingELResolver extends ReflectionResultCheckingELResolver {

    public ReflectionBlockingELResolver(ELResolver delegate) {
        super(delegate);
    }

    @Override
    public Object getValue(ELContext context, Object base, Object property) {
        ReflectionGuard.rejectBase(base);
        if (base != null) {
            ReflectionGuard.rejectMember(property, "class");
        }
        return super.getValue(context, base, property);
    }

    @Override
    public void setValue(ELContext context, Object base, Object property, Object value) {
        ReflectionGuard.rejectBase(base);
        super.setValue(context, base, property, value);
    }

    @Override
    public Object invoke(ELContext context, Object base, Object method, Class<?>[] paramTypes, Object[] params) {
        ReflectionGuard.rejectBase(base);
        if (base != null) {
            ReflectionGuard.rejectMember(method, "getClass");
        }
        return super.invoke(context, base, method, paramTypes, params);
    }
}
