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

/**
 * Dedicated tests for the {@code count} operation in generated Python.
 *
 * <p>The count generator emits an inline lambda that uses {@code sum(1 for x in ...
 * if x is not None)}, correctly filtering {@code None} elements.  This class verifies
 * that pattern in several contexts: function body, condition, and chained after map/filter.
 *
 * <p>Mirrors {@code RosettaCountOperationTest} in the rune-dsl Java generator tests.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class PythonCountOperationTest {

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    /**
     * {@code items count} used as a function return value generates the count lambda.
     */
    @Test
    public void testCountOnFunctionInputGeneratesLambda() {
        testUtils.assertBundleContainsExpectedString("""
                func CountItems:
                    inputs: items int (0..*)
                    output: result int (1..1)
                    set result:
                        items count
                """,
                "_builtins.sum(1 for x in (rune_resolve_attr(self, \"items\") or []) if x is not None)");
    }

    /**
     * {@code [1, 2, 3] count} — count on a list literal.
     */
    @Test
    public void testCountOnListLiteralGeneratesLambda() {
        testUtils.assertBundleContainsExpectedString("""
                func CountLiteral:
                    output: result int (1..1)
                    set result:
                        [1, 2, 3] count
                """,
                "_builtins.sum(1 for x in [1, 2, 3] if x is not None)");
    }

    /**
     * {@code items count = 3} in a condition generates an equality comparison
     * wrapped in {@code rune_all_elements}.
     */
    @Test
    public void testCountEqualityInConditionWrapsAllElements() {
        testUtils.assertBundleContainsExpectedString("""
                type Box:
                    values int (0..*)
                    condition ThreeValues:
                        values count = 3
                """,
                "_result = rune_all_elements(_builtins.sum(1 for x in (rune_resolve_attr(self, \"values\") or []) if x is not None), \"=\", 3)");
    }

    /**
     * {@code field1 count > 0} — count with a greater-than comparison.
     */
    @Test
    public void testCountGreaterThanZeroInCondition() {
        testUtils.assertBundleContainsExpectedString("""
                type Holder:
                    tags string (0..*)
                    condition HasTags:
                        tags count > 0
                """,
                "_builtins.sum(1 for x in (rune_resolve_attr(self, \"tags\") or []) if x is not None)");
    }

    /**
     * Count on an extracted attribute path: {@code aValue -> field1 count}.
     * The path resolution is wrapped in the same count lambda.
     */
    @Test
    public void testCountOnAttributePath() {
        testUtils.assertBundleContainsExpectedString("""
                type A:
                    field1 int (0..*)

                type B:
                    a A (1..1)
                    condition FieldCount:
                        a -> field1 count = 2
                """,
                "_builtins.sum(1 for x in (rune_resolve_attr(rune_resolve_attr(self, \"a\"), \"field1\") or []) if x is not None)");
    }

    /**
     * Comparing two count expressions: {@code field1 count <> field2 count}.
     */
    @Test
    public void testCountComparisonBetweenTwoFields() {
        testUtils.assertBundleContainsExpectedString("""
                type Data:
                    field1 int (0..*)
                    field2 int (0..*)
                    condition DifferentLengths:
                        field1 count <> field2 count
                """,
                "_builtins.sum(1 for x in (rune_resolve_attr(self, \"field1\") or []) if x is not None)");
    }
}
