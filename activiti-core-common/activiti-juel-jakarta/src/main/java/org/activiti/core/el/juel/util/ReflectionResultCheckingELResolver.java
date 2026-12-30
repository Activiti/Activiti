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
 * Wraps a resolver and rejects reflection objects ({@link ReflectionGuard}) used as its base or returned from it,
 * so a {@code Class} stored in a map, list or array cannot be handed to an expression. Entries with any other value, including a
 * key named {@code class}, resolve as before.
 */
public class ReflectionResultCheckingELResolver extends ELResolver {

    private final ELResolver delegate;

    public ReflectionResultCheckingELResolver(ELResolver delegate) {
        this.delegate = delegate;
    }

    @Override
    public Object getValue(ELContext context, Object base, Object property) {
        ReflectionGuard.rejectBase(base);
        Object result = delegate.getValue(context, base, property);
        return base == null ? result : ReflectionGuard.rejectResult(result);
    }

    @Override
    public Object invoke(ELContext context, Object base, Object method, Class<?>[] paramTypes, Object[] params) {
        ReflectionGuard.rejectBase(base);
        Object result = delegate.invoke(context, base, method, paramTypes, params);
        return base == null ? result : ReflectionGuard.rejectResult(result);
    }

    @Override
    public Class<?> getType(ELContext context, Object base, Object property) {
        return delegate.getType(context, base, property);
    }

    @Override
    public void setValue(ELContext context, Object base, Object property, Object value) {
        ReflectionGuard.rejectBase(base);
        delegate.setValue(context, base, property, value);
    }

    @Override
    public <T> T convertToType(ELContext context, Object obj, Class<T> targetType) {
        return delegate.convertToType(context, obj, targetType);
    }

    @Override
    public boolean isReadOnly(ELContext context, Object base, Object property) {
        return delegate.isReadOnly(context, base, property);
    }

    @Override
    public Class<?> getCommonPropertyType(ELContext context, Object base) {
        return delegate.getCommonPropertyType(context, base);
    }
}
