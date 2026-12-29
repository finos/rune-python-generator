/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.expressions;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;

@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
public class RosettaReduceOperationTest {

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    @Test
    public void testReduceIntSum() {
        testUtils.assertBundleContainsExpectedString("""
                func SumInts:
                    inputs: values int (0..*)
                    output: result int (1..1)
                    set result:
                        values reduce a, b [ a + b ]
                """,
                "(lambda _items: functools.reduce(lambda a, b: (lambda _left, _right: None if _left is None or _right is None else _left + _right)(a, b), _items) if _items else None)([x for x in (rune_resolve_attr(self, \"values\") or []) if x is not None])");
    }

    @Test
    public void testReduceIntSubtract() {
        testUtils.assertBundleContainsExpectedString("""
                func SubtractInts:
                    inputs: values int (0..*)
                    output: result int (1..1)
                    set result:
                        values reduce a, b [ a - b ]
                """,
                "(lambda _items: functools.reduce(lambda a, b: (lambda _left, _right: None if _left is None or _right is None else _left - _right)(a, b), _items) if _items else None)([x for x in (rune_resolve_attr(self, \"values\") or []) if x is not None])");
    }

    @Test
    public void testReduceNumberSum() {
        testUtils.assertBundleContainsExpectedString("""
                func SumNumbers:
                    inputs: values number (0..*)
                    output: result number (1..1)
                    set result:
                        values reduce acc, cur [ acc + cur ]
                """,
                "(lambda _items: functools.reduce(lambda acc, cur: (lambda _left, _right: None if _left is None or _right is None else _left + _right)(acc, cur), _items) if _items else None)([x for x in (rune_resolve_attr(self, \"values\") or []) if x is not None])");
    }

    @Test
    public void testReduceInCondition() {
        testUtils.assertBundleContainsExpectedString("""
                type Scores:
                    vals int (0..*)
                    condition TotalPositive:
                        (vals reduce a, b [ a + b ]) > 0
                """,
                "(lambda _items: functools.reduce(lambda a, b: (lambda _left, _right: None if _left is None or _right is None else _left + _right)(a, b), _items) if _items else None)([x for x in (rune_resolve_attr(self, \"vals\") or []) if x is not None])");
    }
}
