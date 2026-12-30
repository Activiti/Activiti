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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.el.BeanELResolver;
import jakarta.el.ELContext;
import jakarta.el.ELResolver;
import java.util.ArrayList;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReflectionResultCheckingELResolverTest {

    private final ELContext context = new SimpleContext();

    @Test
    void should_forwardConvertToTypeToDelegate() {
        ELResolver delegate = new BeanELResolver() {
            @Override
            public <T> T convertToType(ELContext elContext, Object obj, Class<T> targetType) {
                return targetType.cast("converted");
            }
        };

        String result = new ReflectionResultCheckingELResolver(delegate).convertToType(context, 1, String.class);

        assertThat(result).isEqualTo("converted");
    }

    @Test
    void should_rejectReflectionBaseBeforeDelegating() {
        ReflectionResultCheckingELResolver resolver = new ReflectionResultCheckingELResolver(new BeanELResolver());

        assertThatThrownBy(() -> resolver.getValue(context, ArrayList.class, "name")).hasMessageContaining(
            "Reflection"
        );
        assertThatThrownBy(() -> resolver.setValue(context, ArrayList.class, "name", "x")).hasMessageContaining(
            "Reflection"
        );
        assertThatThrownBy(() ->
            resolver.invoke(context, ArrayList.class, "newInstance", new Class<?>[0], new Object[0])
        ).hasMessageContaining("Reflection");
    }

    @Test
    void should_stillResolveMapEntryNamedClass() {
        ReflectionResultCheckingELResolver resolver = new ReflectionResultCheckingELResolver(
            new jakarta.el.MapELResolver()
        );

        assertThat(resolver.getValue(context, Map.of("class", "A"), "class")).isEqualTo("A");
    }
}
