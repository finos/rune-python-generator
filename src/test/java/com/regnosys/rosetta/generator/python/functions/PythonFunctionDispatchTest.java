/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.functions;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;
import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import jakarta.inject.Inject;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Merge of: PythonFunctionOverloadingTest + PythonFunctionOrderTest
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class PythonFunctionDispatchTest {

    /**
     * Test utils for generating Python code.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    // -------------------------------------------------------------------------
    // From PythonFunctionOverloadingTest
    // -------------------------------------------------------------------------

    /**
     * Test case for function with meta.
     */
    @Test
    public void testFunctionDispatcher() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            namespace com.test

            enum DayCountFractionEnum:
                ACT_360
                ACT_365

            func DayCountBasis: <"Return the day count basis (the denominator of the day count fraction) for the day count fraction.">
                [codeImplementation]
                [calculation]
                inputs:
                    dcf DayCountFractionEnum (1..1) <"Day count fraction.">
                output:
                    basis int (1..1) <"The corresponding basis, typically 360 or 365.">

            func DayCountBasis(dcf: DayCountFractionEnum -> ACT_360):
                set basis: 360

            func DayCountBasis(dcf: DayCountFractionEnum -> ACT_365):
                set basis: 365
            """);
        String generatedPython = gf.get("src/com/test/functions/DayCountBasis.py").toString();

        // Verify the dispatcher structure and correct pairing
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "match dcf:");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            """
                    case com.test.DayCountFractionEnum.DayCountFractionEnum.ACT_360:
                        return _DayCountBasis_ACT_360(dcf)
            """);
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            """
                    case com.test.DayCountFractionEnum.DayCountFractionEnum.ACT_365:
                        return _DayCountBasis_ACT_365(dcf)
            """);

        // Verify the default native fallback
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            """
                    case _:
                        basis = rune_execute_native('com.test.functions.DayCountBasis', dcf)
            """);

        // Verify specialized helper functions are present and have correct distinct logic
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            "def _DayCountBasis_ACT_360(dcf: com.test.DayCountFractionEnum.DayCountFractionEnum) -> int:");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "    basis = 360");

        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            "def _DayCountBasis_ACT_365(dcf: com.test.DayCountFractionEnum.DayCountFractionEnum) -> int:");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "    basis = 365");
    }

    /**
     * A dispatch case with no body is generated as a single native case, not as a second
     * dispatcher over the same enum (#359).
     */
    @Test
    public void testDispatchCaseWithNoBody() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            namespace com.test

            enum DayCountFractionEnum:
                ACT_360
                ACT_365
                ACT_ACT

            func DayCountBasis: <"Return the day count basis for the day count fraction.">
                inputs:
                    dcf DayCountFractionEnum (1..1)
                    year int (0..1)
                output:
                    basis int (1..1)

            func DayCountBasis(dcf: DayCountFractionEnum -> ACT_360):
                set basis: 360

            func DayCountBasis(dcf: DayCountFractionEnum -> ACT_365):
                set basis: 365

            func DayCountBasis(dcf: DayCountFractionEnum -> ACT_ACT):
            """);
        String generatedPython = gf.get("src/com/test/functions/DayCountBasis.py").toString();

        // The main function dispatches to the empty case like any other case
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            """
                    case com.test.DayCountFractionEnum.DayCountFractionEnum.ACT_ACT:
                        return _DayCountBasis_ACT_ACT(dcf, year)
            """);

        // The empty case is generated once, as a native case with the main function's inputs
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            "def _DayCountBasis_ACT_ACT(dcf: com.test.DayCountFractionEnum.DayCountFractionEnum, year: int | None) -> int:");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            "    basis = rune_execute_native('com.test.functions.DayCountBasis_ACT_ACT', dcf, year)");

        // Only the main function dispatches, and no copies of the other cases are generated
        assertTrue(generatedPython.indexOf("match dcf:") == generatedPython.lastIndexOf("match dcf:"),
            "Only the main function should contain a match on the enum");
        testUtils.assertGeneratedDoesNotContain(generatedPython, "__DayCountBasis_ACT_ACT_");
    }

    // -------------------------------------------------------------------------
    // From PythonFunctionOrderTest
    // -------------------------------------------------------------------------

    /**
     * Test case for function dependency order.
     */
    @Test
    public void testFunctionDependencyOrder() {
        // Define ClassB which depends on ClassA, and a function which depends on both.
        // Rosetta allows defining them in any order, but Python requires definition
        // before use (or forward refs).
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type ClassB:
                attr ClassA (1..1)

            func MyFunc:
                inputs:
                    arg ClassB (1..1)
                output:
                    out ClassA (1..1)
                set out:
                    arg->attr

            type ClassA:
                val string (1..1)
            """);

        // ClassA and ClassB have no cycle so they are standalone.
        // MyFunc is also standalone. Ordering is enforced by Python imports, not file order.
        assertTrue(gf.containsKey("src/com/rosetta/test/model/ClassA.py"), "ClassA should be generated standalone");
        assertTrue(gf.containsKey("src/com/rosetta/test/model/ClassB.py"), "ClassB should be generated standalone");
        assertTrue(gf.containsKey("src/com/rosetta/test/model/functions/MyFunc.py"), "MyFunc should be generated standalone");
        String funcPython = gf.get("src/com/rosetta/test/model/functions/MyFunc.py").toString();
        testUtils.assertGeneratedContainsExpectedString(funcPython, "def MyFunc");
    }

    /**
     * Test case for circular dependency order.
     */
    @Test
    public void testCircularDependencyOrder() {
        // Define ClassA that depends on ClassB, and ClassB that depends on ClassA.
        // This is a classic circular dependency which the topological sort cannot
        // handle.
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type ClassA:
                b ClassB (0..1)

            type ClassB:
                a ClassA (0..1)
            """);

        String generatedPython = gf.get("src/com/_bundle.py").toString();

        int classAIndex = generatedPython.indexOf("class com_rosetta_test_model_ClassA");
        int classBIndex = generatedPython.indexOf("class com_rosetta_test_model_ClassB");

        // Ideally, one should be defined, and the other use a forward reference or
        // string type hint.
        // For now, we just assert that generation succeeds (which it might not if DAG
        // cyclic error occurs).
        assertTrue(classAIndex != -1 && classBIndex != -1, "Both classes should be generated");
    }
}
