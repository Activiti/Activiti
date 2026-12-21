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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ELResolverReflectionBlockerDecoratorTest {

    @Test
    void should_resolveExpressionCorrectly_when_noReflectionOrNativeMethodsAreUsed() {
        //given
        Map<String, Object> availableVariables = Map.of("name", "jon doe");
        String expressionString = "${name.toString()}";
        ExpressionResolver expressionResolver = new JuelExpressionResolver();

        //when
        String value = expressionResolver.resolveExpression(expressionString, availableVariables, String.class);

        //then
        assertThat(value).isEqualTo("jon doe");
    }

    @Test
    void should_throwException_when_nativeMethodIsUsed() {
        //given
        Map<String, Object> availableVariables = Map.of("name", "jon doe");
        String expressionString = "${name.getClass().getName()}";
        ExpressionResolver expressionResolver = new JuelExpressionResolver();

        //then
        assertThatExceptionOfType(IllegalArgumentException.class)
            .as("Using Native Method: getClass in an expression")
            .isThrownBy(() -> expressionResolver.resolveExpression(expressionString, availableVariables, Object.class))
            .withMessage("Illegal use of Native Method in a JUEL Expression");
    }

    @Test
    void should_throwException_when_reflectionIsUsed() {
        //given
        Map<String, Object> availableVariables = Map.of("class", String.class);
        String expressionString = "${class.forName(\"java.lang.Runtime\").getMethods()[6].invoke()}";
        ExpressionResolver expressionResolver = new JuelExpressionResolver();

        //then
        assertThatExceptionOfType(IllegalArgumentException.class)
            .as("Using Reflection in an expression")
            .isThrownBy(() -> expressionResolver.resolveExpression(expressionString, availableVariables, Object.class))
            .withMessage("Illegal use of Reflection in a JUEL Expression");
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
            "${x[\"class\"]}",
            "${x['class']}",
            "${x.class}",
            "${x[y]}",
            "${x[\"class\"].name}",
            "${x[\"class\"].forName(\"java.util.ArrayList\").newInstance()}",
            "${x.getClass()}",
            "#{x[\"class\"]}",
        }
    )
    void should_throwException_when_classIsReadAsProperty(String expression) {
        Map<String, Object> variables = Map.of("x", "s", "y", "class");
        ExpressionResolver expressionResolver = new JuelExpressionResolver();

        assertThatExceptionOfType(RuntimeException.class).isThrownBy(() ->
            expressionResolver.resolveExpression(expression, variables, Object.class)
        );
    }

    @Test
    void should_returnMapEntry_when_mapHasKeyNamedClass() {
        ExpressionResolver expressionResolver = new JuelExpressionResolver();

        Object value = expressionResolver.resolveExpression(
            "${x[\"class\"]}",
            Map.of("x", Map.of("class", "A")),
            Object.class
        );

        assertThat(value).isEqualTo("A");
    }

    @Test
    void should_resolveBeanProperty_when_propertyIsNotClass() {
        ExpressionResolver expressionResolver = new JuelExpressionResolver();

        Object value = expressionResolver.resolveExpression(
            "${x.message}",
            Map.of("x", new IllegalStateException("boom")),
            Object.class
        );

        assertThat(value).isEqualTo("boom");
    }

    @ParameterizedTest
    @ValueSource(strings = { "${m['type']}", "#{m['type']}", "${l[0]}" })
    void should_throwException_when_classIsStoredInMapOrList(String expression) {
        Map<String, Object> variables = Map.of("m", Map.of("type", String.class), "l", java.util.List.of(String.class));
        ExpressionResolver expressionResolver = new JuelExpressionResolver();

        assertThatExceptionOfType(RuntimeException.class)
            .isThrownBy(() -> expressionResolver.resolveExpression(expression, variables, Object.class))
            .withMessageContaining("Reflection");
    }

    @Test
    void should_throwException_when_writingPropertyOfReflectionObject() {
        ELResolverReflectionBlockerDecorator decorator = new ELResolverReflectionBlockerDecorator(
            new jakarta.el.BeanELResolver()
        );

        assertThatExceptionOfType(IllegalArgumentException.class)
            .isThrownBy(() -> decorator.setValue(null, String.class, "x", true))
            .withMessage("Illegal use of Reflection in a JUEL Expression");
    }
}
