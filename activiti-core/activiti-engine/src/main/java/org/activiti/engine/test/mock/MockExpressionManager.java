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
package org.activiti.engine.test.mock;

import jakarta.el.ArrayELResolver;
import jakarta.el.BeanELResolver;
import jakarta.el.CompositeELResolver;
import jakarta.el.ELResolver;
import jakarta.el.ListELResolver;
import jakarta.el.MapELResolver;
import org.activiti.core.el.ELResolverReflectionBlockerDecorator;
import org.activiti.core.el.juel.util.ReflectionResultCheckingELResolver;
import org.activiti.engine.delegate.VariableScope;
import org.activiti.engine.impl.el.ExpressionManager;
import org.activiti.engine.impl.el.VariableScopeElResolver;

public class MockExpressionManager extends ExpressionManager {

    @Override
    protected ELResolver createElResolver(VariableScope variableScope) {
        CompositeELResolver compositeElResolver = new CompositeELResolver();
        compositeElResolver.add(new VariableScopeElResolver(variableScope));
        compositeElResolver.add(new MockElResolver());
        compositeElResolver.add(new ReflectionResultCheckingELResolver(new ArrayELResolver()));
        compositeElResolver.add(new ReflectionResultCheckingELResolver(new ListELResolver()));
        compositeElResolver.add(new ReflectionResultCheckingELResolver(new MapELResolver()));
        compositeElResolver.add(new ELResolverReflectionBlockerDecorator(new BeanELResolver()));
        return compositeElResolver;
    }
}
