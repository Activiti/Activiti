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

import jakarta.el.ValueExpression;
import org.activiti.core.el.juel.ExpressionFactoryImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SimpleResolverReflectionTest {

    private final ExpressionFactoryImpl factory = new ExpressionFactoryImpl();

    private Object eval(String expression) {
        SimpleContext context = new SimpleContext(new SimpleResolver());
        context.setVariable("x", factory.createValueExpression("s", String.class));
        context.setVariable("y", factory.createValueExpression("class", String.class));
        ValueExpression ve = factory.createValueExpression(context, expression, Object.class);
        return ve.getValue(context);
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "${x[\"class\"]}",
            "${x.class}",
            "${x[y]}",
            "${x.getClass()}",
            "${x[\"class\"].forName(\"java.util.ArrayList\").newInstance()}",
            "#{x[\"class\"]}",
        }
    )
    void should_rejectClassAccess(String expression) {
        assertThatThrownBy(() -> eval(expression)).hasMessageContaining("Reflection");
    }

    @Test
    void should_stillResolveNormalBeanAccess() {
        assertThat(eval("${x.length()}")).isEqualTo(1);
    }
}
