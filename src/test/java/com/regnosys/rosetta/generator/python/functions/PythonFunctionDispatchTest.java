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
     * A function called only inside a dispatch case is imported by the generated module (#380).
     */
    @Test
    public void testFunctionsCalledOnlyInDispatchCasesAreImported() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            namespace com.test

            enum Kind:
                First
                Second

            func InAlias:
                inputs: n int (1..1)
                output: result int (1..1)
                set result: n + 1

            func InOperation:
                inputs: n int (1..1)
                output: result int (1..1)
                set result: n + 2

            func InCondition:
                inputs: n int (1..1)
                output: result boolean (1..1)
                set result: n > 0

            func InPostCondition:
                inputs: n int (1..1)
                output: result boolean (1..1)
                set result: n > 0

            func Dispatch:
                inputs:
                    kind Kind (1..1)
                    n int (1..1)
                output:
                    result int (1..1)

            func Dispatch(kind: Kind -> First):
                alias a: InAlias(n)
                condition Pre: InCondition(n)
                set result: a

            func Dispatch(kind: Kind -> Second):
                set result: InOperation(n)
                post-condition Post: InPostCondition(result)
            """);
        String generatedPython = gf.get("src/com/test/functions/Dispatch.py").toString();

        for (String name : new String[] {"InAlias", "InOperation", "InCondition", "InPostCondition"}) {
            testUtils.assertImportAppearsExactlyOnce(generatedPython,
                "from com.test.functions." + name + " import " + name);
        }
    }

    /**
     * A type used only inside a dispatch case is imported by the generated module (#380).
     */
    @Test
    public void testTypesUsedOnlyInDispatchCasesAreImported() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            namespace com.test

            enum Kind:
                First
                Second

            type PathInner:
                value int (1..1)

            type ConstructedInner:
                value int (1..1)

            type Outer:
                pathInner PathInner (0..1)
                constructedInner ConstructedInner (0..1)

            func Build:
                inputs:
                    kind Kind (1..1)
                    n int (1..1)
                output:
                    result Outer (1..1)

            func Build(kind: Kind -> First):
                set result -> pathInner -> value: n

            func Build(kind: Kind -> Second):
                set result: Outer { constructedInner: ConstructedInner { value: n }, ... }
            """);
        String generatedPython = gf.get("src/com/test/functions/Build.py").toString();

        for (String name : new String[] {"PathInner", "ConstructedInner"}) {
            testUtils.assertImportAppearsExactlyOnce(generatedPython,
                "from com.test." + name + " import " + name);
        }
    }

    /**
     * A dispatch case and a function that call each other are in a cycle, so each imports the
     * other inside the calling function (#380).
     */
    @Test
    public void testDispatchCaseInCycleImportsInsideTheCase() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            namespace com.test

            enum Kind:
                First
                Second

            func Halve:
                inputs:
                    kind Kind (1..1)
                    n int (1..1)
                output:
                    result int (1..1)

            func Halve(kind: Kind -> First):
                set result: Repeat(n - 2) + 1

            func Halve(kind: Kind -> Second):
                set result: 0

            func Repeat:
                inputs: n int (1..1)
                output: result int (1..1)
                set result: if n <= 0 then 0 else Halve(Kind -> First, n)
            """);
        String halve = gf.get("src/com/test/functions/Halve.py").toString();
        String repeat = gf.get("src/com/test/functions/Repeat.py").toString();
        String importRepeat = "from com.test.functions.Repeat import Repeat";
        String importHalve = "from com.test.functions.Halve import Halve";

        testUtils.assertAppearsAfter(halve, "def _Halve_FIRST(", "    " + importRepeat);
        testUtils.assertGeneratedDoesNotContain(halve, "\n" + importRepeat);
        testUtils.assertAppearsAfter(repeat, "def Repeat(", "    " + importHalve);
        testUtils.assertGeneratedDoesNotContain(repeat, "\n" + importHalve);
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

    // -------------------------------------------------------------------------
    // Dispatch case docstrings
    // -------------------------------------------------------------------------

    /**
     * Each dispatch case's docstring lists the main function's parameters,
     * their descriptions and the return value, as the main function's does.
     */
    @Test
    public void testDispatchCaseDocstringListsMainFunctionSignature() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            namespace test.dispatch

            enum DayCountFractionEnum:
                ACT_360
                ACT_365
                ACT_ACT

            func DayCountBasis: <"Return the day count basis for the day count fraction.">
                inputs:
                    dcf DayCountFractionEnum (1..1) <"Day count fraction.">
                    year int (0..1) <"Year, used by ACT/ACT.">
                output:
                    basis int (1..1) <"The corresponding basis.">

            func DayCountBasis(dcf: DayCountFractionEnum -> ACT_360):
                set basis: 360

            func DayCountBasis(dcf: DayCountFractionEnum -> ACT_365): <"Actual/365 basis.">
                alias fixed: 365
                set basis: fixed
            """);
        String generatedPython = gf.get("src/test/dispatch/functions/DayCountBasis.py").toString();

        String parametersAndReturns = """
                Parameters
                ----------
                dcf : test.dispatch.DayCountFractionEnum.DayCountFractionEnum
                Day count fraction.

                year : int
                Year, used by ACT/ACT.

                Returns
                -------
                basis : int

                \"""
            """;

        // Case without a description of its own
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            """
            def _DayCountBasis_ACT_360(dcf: test.dispatch.DayCountFractionEnum.DayCountFractionEnum, year: int | None) -> int:
                \"""

            """ + parametersAndReturns);

        // Case with a description of its own keeps it above the sections
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            """
            def _DayCountBasis_ACT_365(dcf: test.dispatch.DayCountFractionEnum.DayCountFractionEnum, year: int | None) -> int:
                \"""
                Actual/365 basis.

            """ + parametersAndReturns);

        // No docstring in the file has an empty Parameters section or reports no return value
        testUtils.assertGeneratedDoesNotContain(generatedPython, "No Return");
        testUtils.assertGeneratedDoesNotContain(generatedPython, "----------\n    Returns");
    }
}
