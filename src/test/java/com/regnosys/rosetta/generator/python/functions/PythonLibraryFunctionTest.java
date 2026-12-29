/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.functions;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;

/**
 * Rune declares its library functions without a body, so the generator supplies them. They give
 * the same results as the Java implementations in rune-runtime, including for an absent argument
 * (#381).
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
public class PythonLibraryFunctionTest {

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    private String generate(String call, String outputType) {
        return testUtils.generatePythonFromString("""
                func Call:
                    inputs:
                        x int (0..1)
                        y int (0..1)
                    output:
                        result %s (0..1)
                    set result: %s
                """.formatted(outputType, call))
                .get("src/com/rosetta/test/model/functions/Call.py").toString();
    }

    @Test
    public void testMaxGivesTheOtherArgumentWhenOneIsAbsent() {
        testUtils.assertGeneratedContainsExpectedString(generate("Max(x, y)", "int"),
                "result = rune_call_unchecked((lambda x, y: y if x is None else x if y is None else _builtins.max(x, y)), "
                        + "rune_resolve_attr(self, \"x\"), rune_resolve_attr(self, \"y\"))");
    }

    @Test
    public void testMinGivesTheOtherArgumentWhenOneIsAbsent() {
        testUtils.assertGeneratedContainsExpectedString(generate("Min(x, y)", "int"),
                "result = rune_call_unchecked((lambda x, y: y if x is None else x if y is None else _builtins.min(x, y)), "
                        + "rune_resolve_attr(self, \"x\"), rune_resolve_attr(self, \"y\"))");
    }

    @Test
    public void testIsLeapYearIsGeneratedInline() {
        String generated = generate("IsLeapYear(x)", "boolean");
        testUtils.assertGeneratedContainsExpectedString(generated,
                "result = rune_call_unchecked((lambda year: None if year is None else "
                        + "(lambda y: y % 4 == 0 and (y % 100 != 0 or y % 400 == 0))(_builtins.int(year))), "
                        + "rune_resolve_attr(self, \"x\"))");
        testUtils.assertGeneratedDoesNotContain(generated, "com_rosetta_model_IsLeapYear");
    }

    @Test
    public void testFunctionOfTheModelWithALibraryFunctionNameIsCalled() {
        String generated = testUtils.generatePythonFromString("""
                func Max:
                    inputs:
                        a int (1..1)
                        b int (1..1)
                    output:
                        result int (1..1)
                    set result: a + b

                func Call:
                    inputs:
                        x int (1..1)
                        y int (1..1)
                    output:
                        result int (1..1)
                    set result: Max(x, y)
                """).get("src/com/rosetta/test/model/functions/Call.py").toString();
        testUtils.assertImportAppearsExactlyOnce(generated, "from com.rosetta.test.model.functions.Max import Max");
        testUtils.assertGeneratedContainsExpectedString(generated,
                "result = rune_call_unchecked(Max, rune_resolve_attr(self, \"x\"), rune_resolve_attr(self, \"y\"))");
    }
}
