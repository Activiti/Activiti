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

import jakarta.el.MethodExpression;
import jakarta.el.ValueExpression;
import java.lang.reflect.Field;
import java.util.List;
import java.util.ListResourceBundle;
import java.util.Map;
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

    private SimpleContext contextWith(String name, Object value) {
        SimpleContext context = new SimpleContext(new SimpleResolver());
        context.setVariable(name, factory.createValueExpression(value, Object.class));
        return context;
    }

    @ParameterizedTest
    @ValueSource(strings = { "${m['type']}", "#{m['type']}", "${m.type}" })
    void should_rejectClassStoredInMap(String expression) {
        SimpleContext context = contextWith("m", Map.of("type", String.class));

        assertThatThrownBy(() ->
            factory.createValueExpression(context, expression, Object.class).getValue(context)
        ).hasMessageContaining("Reflection");
    }

    @Test
    void should_rejectClassStoredInList() {
        SimpleContext context = contextWith("l", List.of(String.class));

        assertThatThrownBy(() ->
            factory.createValueExpression(context, "${l[0]}", Object.class).getValue(context)
        ).hasMessageContaining("Reflection");
    }

    @Test
    void should_stillReturnOrdinaryMapAndListEntries() {
        SimpleContext context = contextWith("m", Map.of("class", "A", "list", List.of("b")));

        assertThat(factory.createValueExpression(context, "${m['class']}", Object.class).getValue(context)).isEqualTo(
            "A"
        );
        assertThat(factory.createValueExpression(context, "${m.list[0]}", Object.class).getValue(context)).isEqualTo(
            "b"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = { "#{x.getClass}", "${x.getClass}" })
    void should_rejectGetClassInMethodExpressionWithoutParentheses(String expression) {
        SimpleContext context = contextWith("x", "s");
        MethodExpression methodExpression = factory.createMethodExpression(
            context,
            expression,
            Object.class,
            new Class<?>[0]
        );

        assertThatThrownBy(() -> methodExpression.invoke(context, new Object[0])).hasMessageContaining("Reflection");
    }

    @Test
    void should_stillInvokeOrdinaryMethodExpressionWithoutParentheses() {
        SimpleContext context = contextWith("x", "s");

        Object result = factory
            .createMethodExpression(context, "#{x.length}", int.class, new Class<?>[0])
            .invoke(context, new Object[0]);

        assertThat(result).isEqualTo(1);
    }

    @Test
    void should_rejectWritingPropertyOfReflectionObject() throws Exception {
        Field field = Holder.class.getDeclaredField("value");
        SimpleContext context = contextWith("fld", field);

        assertThatThrownBy(() ->
            factory.createValueExpression(context, "${fld.accessible}", Object.class).setValue(context, true)
        ).hasMessageContaining("Reflection");
        assertThat(field.isAccessible()).isFalse();
    }

    @Test
    void should_rejectClassStoredInResourceBundle() {
        ListResourceBundle bundle = new ListResourceBundle() {
            @Override
            protected Object[][] getContents() {
                return new Object[][] {
                    { "type", String.class },
                    { "name", "n" },
                };
            }
        };
        SimpleContext context = contextWith("bundle", bundle);

        assertThatThrownBy(() ->
            factory.createValueExpression(context, "${bundle.type}", Object.class).getValue(context)
        ).hasMessageContaining("Reflection");
        assertThat(factory.createValueExpression(context, "${bundle.name}", Object.class).getValue(context)).isEqualTo(
            "n"
        );
    }

    @Test
    void should_rejectReflectionMethodBoundAsVariable() throws Exception {
        SimpleContext context = contextWith("fn", Class.class.getMethod("forName", String.class));
        MethodExpression methodExpression = factory.createMethodExpression(
            context,
            "#{fn}",
            Class.class,
            new Class<?>[] { String.class }
        );

        assertThatThrownBy(() ->
            methodExpression.invoke(context, new Object[] { "java.util.ArrayList" })
        ).hasMessageContaining("Reflection");
    }

    @Test
    void should_stillInvokeOrdinaryStaticMethodBoundAsVariable() throws Exception {
        SimpleContext context = contextWith("fn", Integer.class.getMethod("parseInt", String.class));

        Object result = factory
            .createMethodExpression(context, "#{fn}", int.class, new Class<?>[] { String.class })
            .invoke(context, new Object[] { "42" });

        assertThat(result).isEqualTo(42);
    }

    @Test
    void should_rejectReflectionMethodMappedAsFunction() throws Exception {
        SimpleContext context = new SimpleContext(new SimpleResolver());
        context.setFunction("c", "forName", Class.class.getMethod("forName", String.class));

        assertThatThrownBy(() ->
            factory
                .createValueExpression(context, "${c:forName('java.util.ArrayList')}", Object.class)
                .getValue(context)
        ).hasMessageContaining("Reflection");
    }

    @Test
    void should_stillInvokeOrdinaryMappedFunction() throws Exception {
        SimpleContext context = new SimpleContext(new SimpleResolver());
        context.setFunction("n", "parse", Integer.class.getMethod("parseInt", String.class));

        assertThat(
            factory.createValueExpression(context, "${n:parse('42')}", Object.class).getValue(context)
        ).isEqualTo(42);
    }

    static class Holder {

        private String value;

        String getValue() {
            return value;
        }
    }
}
