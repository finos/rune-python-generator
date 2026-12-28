/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.functions;

import java.util.Map;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;

/**
 * Every element of this test needs to check the entire generated Python.
 * Merge of: PythonFunctionBasicTest + PythonFunctionTypeTest + PythonFunctionControlFlowTest + PythonFunctionAliasTest
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("checkstyle:LineLength")
public class PythonFunctionDefinitionTest {

    /**
     * Test utils for generating Python code.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    // -------------------------------------------------------------------------
    // From PythonFunctionBasicTest
    // -------------------------------------------------------------------------

    /**
     * Test case for generated function with adding numbers.
     */
    @Test
    public void testGeneratedFunctionWithAddingNumbers() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func AddTwoNumbers: <"Add two numbers together.">
                inputs:
                    number1 number (1..1) <"The first number to add.">
                    number2 number (1..1) <"The second number to add.">
                output:
                    result number (1..1)
                set result:
                    number1 + number2
            """);
        String expectedBundle = """
            @_replaceable
            @validate_call
            def AddTwoNumbers(number1: Decimal, number2: Decimal) -> Decimal:
                \"\"\"
                Add two numbers together.

                Parameters
                ----------
                number1 : Decimal
                The first number to add.

                number2 : Decimal
                The second number to add.

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                number1 = _rune_cow(number1)
                number2 = _rune_cow(number2)


                result = (lambda _left, _right: None if _left is None or _right is None else _left + _right)(_rune_resolve_attr(self, \"number1\"), _rune_resolve_attr(self, \"number2\"))


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/AddTwoNumbers.py").toString(), expectedBundle);
    }

    /**
     * Test case for function with function calling function.
     */
    @Test
    public void testFunctionWithFunctionCallingFunction() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func BaseFunction:
                inputs:
                    value number (1..1)
                output:
                    result number (1..1)
                set result:
                    value * 2
            func MainFunction:
                inputs:
                    value number (1..1)
                output:
                    result number (1..1)
                set result:
                    BaseFunction(value)
            """);

        String expectedBundleBaseFunction = """
            @_replaceable
            @validate_call
            def BaseFunction(value: Decimal) -> Decimal:
                \"\"\"

                Parameters
                ----------
                value : Decimal

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                value = _rune_cow(value)


                result = (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, "value"), 2)


                return result
            """;
        String expectedBundleMainFunction = """
            @_replaceable
            @validate_call
            def MainFunction(value: Decimal) -> Decimal:
                \"\"\"

                Parameters
                ----------
                value : Decimal

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                value = _rune_cow(value)


                result = _rune_call_unchecked(BaseFunction, _rune_resolve_attr(self, "value"))


                return result
            """;

        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/BaseFunction.py").toString(), expectedBundleBaseFunction);
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/MainFunction.py").toString(), expectedBundleMainFunction);
    }

    // -------------------------------------------------------------------------
    // From PythonFunctionTypeTest
    // -------------------------------------------------------------------------

    /**
     * Test case for generated function Abs.
     */
    @Test
    public void testGeneratedFunctionTypeAsInput() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type AInput : <"A type">
                a number (1..1)

            func TestAbsType: <"Returns the absolute value of a number. If the argument is not negative, the argument is returned. If the argument is negative, the negation of the argument is returned.">
                inputs:
                    arg  AInput (1..1)
                output:
                    result number (1..1)
                set result:
                    if arg->a < 0 then -1 * arg->a else arg->a
            """);
        String expectedBundle = """
            @_replaceable
            @validate_call
            def TestAbsType(arg: InstanceOf[AInput]) -> Decimal:
                \"\"\"
                Returns the absolute value of a number. If the argument is not negative, the argument is returned. If the argument is negative, the negation of the argument is returned.

                Parameters
                ----------
                arg : com.rosetta.test.model.AInput

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                arg = _rune_cow(arg)


                def _then_fn0():
                    return (lambda _left, _right: None if _left is None or _right is None else _left * _right)(-1, _rune_resolve_attr(_rune_resolve_attr(self, \"arg\"), \"a\"))

                def _else_fn0():
                    return _rune_resolve_attr(_rune_resolve_attr(self, \"arg\"), \"a\")

                result = _if_cond_fn(_rune_all_elements(_rune_resolve_attr(_rune_resolve_attr(self, \"arg\"), \"a\"), \"<\", 0), _then_fn0, _else_fn0)


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/TestAbsType.py").toString(), expectedBundle);
    }

    /**
     * Test case for generated function Abs.
     */
    @Test
    public void testGeneratedFunctionTypeAsOutput() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type AOutput : <"AOutput type">
                a number (1..1)

            func TestAbsOutputType: <"Returns the absolute value of a number. If the argument is not negative, the argument is returned. If the argument is negative, the negation of the argument is returned.">
                inputs:
                    arg number (1..1)
                output:
                    result AOutput (1..1)
                set result: AOutput {
                    a: if arg < 0 then arg * -1 else arg
                }
            """);

        String expectedBundle = """
            @_replaceable
            @validate_call
            def TestAbsOutputType(arg: Decimal) -> AOutput:
                \"\"\"
                Returns the absolute value of a number. If the argument is not negative, the argument is returned. If the argument is negative, the negation of the argument is returned.

                Parameters
                ----------
                arg : Decimal

                Returns
                -------
                result : com.rosetta.test.model.AOutput

                \"\"\"
                self = inspect.currentframe()

                arg = _rune_cow(arg)


                def _then_fn0():
                    return (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, "arg"), -1)

                def _else_fn0():
                    return _rune_resolve_attr(self, "arg")

                result = AOutput(a=_if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "arg"), "<", 0), _then_fn0, _else_fn0))


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/TestAbsOutputType.py").toString(), expectedBundle);
    }

    /**
     * Test case for numeric precision with decimals.
     */
    @Test
    public void testNumericPrecisionWithDecimals() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func TestPrecision:
                output:
                    result number (1..1)
                set result:
                    0.1 + 0.2
            """);
        String generatedPython = gf.get("src/com/rosetta/test/model/functions/TestPrecision.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            "def TestPrecision() -> Decimal:");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "result = (lambda _left, _right: None if _left is None or _right is None else _left + _right)(Decimal('0.1'), Decimal('0.2'))");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "return result");
    }

    /**
     * Test case for generating function with enum.
     */
    @Test
    public void testGenerateFunctionWithEnum() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            enum ArithmeticOperationEnum: <"An arithmetic operator that can be passed to a function">
                Add <"Addition">
                Subtract <"Subtraction">
                Multiply <"Multiplication">
                Divide <"Division">
                Max <"Max of 2 values">
                Min <"Min of 2 values">

            func ArithmeticOperation:
                inputs:
                    n1 number (1..1)
                    op ArithmeticOperationEnum (1..1)
                    n2 number (1..1)
                output:
                    result number (1..1)

                set result:
                    if op = ArithmeticOperationEnum -> Add then
                        n1 + n2
                    else if op = ArithmeticOperationEnum -> Subtract then
                        n1 - n2
                    else if op = ArithmeticOperationEnum -> Multiply then
                        n1 * n2
                    else if op = ArithmeticOperationEnum -> Divide then
                        n1 / n2
                    else if op = ArithmeticOperationEnum -> Max then
                        [n1, n2] max
                    else if op = ArithmeticOperationEnum -> Min then
                        [n1, n2] min
            """);
        String expectedBundle = """
            @_replaceable
            @validate_call
            def ArithmeticOperation(n1: Decimal, op: com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum, n2: Decimal) -> Decimal:
                \"\"\"

                Parameters
                ----------
                n1 : Decimal

                op : com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum

                n2 : Decimal

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                n1 = _rune_cow(n1)
                op = _rune_cow(op)
                n2 = _rune_cow(n2)


                def _then_fn5():
                    return (lambda items: min((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, "n1"), _rune_resolve_attr(self, "n2"),) if _rune_item is not None])

                def _else_fn5():
                    return None

                def _then_fn4():
                    return (lambda items: max((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, "n1"), _rune_resolve_attr(self, "n2"),) if _rune_item is not None])

                def _else_fn4():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "op"), "=", com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum.MIN), _then_fn5, _else_fn5)

                def _then_fn3():
                    return (lambda _left, _right: None if _left is None or _right is None else _left / _right)(_rune_resolve_attr(self, "n1"), _rune_resolve_attr(self, "n2"))

                def _else_fn3():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "op"), "=", com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum.MAX), _then_fn4, _else_fn4)

                def _then_fn2():
                    return (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, "n1"), _rune_resolve_attr(self, "n2"))

                def _else_fn2():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "op"), "=", com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum.DIVIDE), _then_fn3, _else_fn3)

                def _then_fn1():
                    return (lambda _left, _right: None if _left is None or _right is None else _left - _right)(_rune_resolve_attr(self, "n1"), _rune_resolve_attr(self, "n2"))

                def _else_fn1():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "op"), "=", com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum.MULTIPLY), _then_fn2, _else_fn2)

                def _then_fn0():
                    return (lambda _left, _right: None if _left is None or _right is None else _left + _right)(_rune_resolve_attr(self, "n1"), _rune_resolve_attr(self, "n2"))

                def _else_fn0():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "op"), "=", com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum.SUBTRACT), _then_fn1, _else_fn1)

                result = _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "op"), "=", com.rosetta.test.model.ArithmeticOperationEnum.ArithmeticOperationEnum.ADD), _then_fn0, _else_fn0)


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/ArithmeticOperation.py").toString(), expectedBundle);
    }

    /**
     * Test case for object creation from fields.
     */
    @Test
    public void testObjectCreationFromFields() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type BaseObject:
                value1 int (1..1)
                value2 int (1..1)
            func TestObjectCreationFromFields:
                inputs:
                    baseObject BaseObject (1..1)
                output:
                    result BaseObject (1..1)
                set result:
                    BaseObject {
                        value1: baseObject->value1,
                        value2: baseObject->value2
                    }
            """);

        String expectedBundle = """
            @_replaceable
            @validate_call
            def TestObjectCreationFromFields(baseObject: InstanceOf[BaseObject]) -> BaseObject:
                \"\"\"

                Parameters
                ----------
                baseObject : com.rosetta.test.model.BaseObject

                Returns
                -------
                result : com.rosetta.test.model.BaseObject

                \"\"\"
                self = inspect.currentframe()

                baseObject = _rune_cow(baseObject)


                result = BaseObject(value1=_rune_resolve_attr(_rune_resolve_attr(self, \"baseObject\"), \"value1\"), value2=_rune_resolve_attr(_rune_resolve_attr(self, \"baseObject\"), \"value2\"))


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/TestObjectCreationFromFields.py").toString(), expectedBundle);
    }

    /**
     * Test case for complex set constructors.
     */
    @Test
    public void testComplexSetConstructors() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type InterestRatePayout:
                rateSpecification RateSpecification (0..1)

            type RateSpecification:
                floatingRate FloatingRateSpecification (0..1)

            type FloatingRateSpecification:
                rateOption int (0..1)

            type ObservationIdentifier:
                rateOption int (0..1)
                observationDate date (1..1)

            func ResolveInterestRateObservationIdentifiers:
                inputs:
                    payout InterestRatePayout (1..1)
                    date date (1..1)
                output:
                    identifiers ObservationIdentifier (1..1)

                set identifiers -> rateOption:
                    payout -> rateSpecification -> floatingRate -> rateOption
                set identifiers -> observationDate:
                    date
            """);

        String expectedBundle = """
            @_replaceable
            @validate_call
            def ResolveInterestRateObservationIdentifiers(payout: InstanceOf[InterestRatePayout], date: datetime.date) -> ObservationIdentifier:
            """;
        String generatedPython = gf.get("src/com/rosetta/test/model/functions/ResolveInterestRateObservationIdentifiers.py").toString();
        // Check signature
        testUtils.assertGeneratedContainsExpectedString(generatedPython, expectedBundle);
        // Check ObjectBuilder usage
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "identifiers = ObjectBuilder(ObservationIdentifier)");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "identifiers.rateOption = _rune_resolve_attr(_rune_resolve_attr(_rune_resolve_attr(_rune_resolve_attr(self, \"payout\"), \"rateSpecification\"), \"floatingRate\"), \"rateOption\")");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "identifiers.observationDate = _rune_resolve_attr(self, \"date\")");
    }

    /**
     * Test case for 'as-key' syntax.
     */
    @Test
    public void testAsKey() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type Person:
                [metadata key]
                name string (1..1)

            type House:
                owner Person (1..1)
                    [metadata reference]

            func TestAsKey:
                inputs:
                    p Person (1..1)
                output:
                    h House (1..1)
                set h -> owner: p as-key
            """);
        String expectedBundle = """
                self = inspect.currentframe()

                p = _rune_cow(p)


                h = ObjectBuilder(House)
                h.owner = Reference(_rune_resolve_attr(self, "p"))


                return h
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/TestAsKey.py").toString(), expectedBundle);
    }

    // -------------------------------------------------------------------------
    // Bundled-type import regression tests
    // -------------------------------------------------------------------------

    /**
     * A standalone function whose input is a BUNDLED Data type must use the simple class name
     * in the {@code @validate_call} signature and import that class from its proxy-stub module.
     *
     * <p>Regression: before the fix, the generator used the flattened bundle alias
     * (e.g. {@code com_rosetta_test_model_CycleA}) in the annotation but never emitted an import
     * for it, causing a {@code NameError} when pydantic evaluated the decorator.
     */
    @Test
    public void testStandaloneFunctionImportsBundledInputType() {
        // CycleA and CycleB form a mutual-reference cycle → they become bundled types.
        // ProcessCycle is a function in the same namespace that takes CycleA as input.
        Map<String, CharSequence> gf = testUtils.generatePythonFromString("""
                type CycleA:
                    b CycleB (0..1)

                type CycleB:
                    a CycleA (0..1)

                func ProcessCycle:
                    inputs:
                        inp CycleA (1..1)
                    output:
                        result boolean (1..1)
                    set result:
                        inp -> b exists
                """);

        // Confirm CycleA is bundled (the bundle file must exist).
        assertTrue(gf.containsKey("src/com/_bundle.py"),
                "Cyclic types must produce a _bundle.py");

        String funcFile = gf.get("src/com/rosetta/test/model/functions/ProcessCycle.py").toString();

        // The annotation must use the simple class name so pydantic can resolve it.
        assertTrue(funcFile.contains("InstanceOf[CycleA]"),
                "Signature must use the simple class name CycleA for a bundled input type");

        // A direct import must be present so pydantic's @validate_call can resolve the name.
        assertTrue(funcFile.contains("from com.rosetta.test.model.CycleA import CycleA"),
                "Standalone function file must import the bundled input type by its simple name");

        // The flattened bundle alias must not appear — it is not defined in this file's scope.
        assertFalse(funcFile.contains("com_rosetta_test_model_CycleA"),
                "Flattened bundle alias must not appear in a standalone function file");
    }

    /**
     * Same regression as {@link #testStandaloneFunctionImportsBundledInputType} but for the
     * function's return-type annotation.
     */
    @Test
    public void testStandaloneFunctionImportsBundledOutputType() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString("""
                type CycleA:
                    b CycleB (0..1)

                type CycleB:
                    a CycleA (0..1)

                func GetCycleA:
                    inputs:
                        inp CycleB (1..1)
                    output:
                        result CycleA (0..1)
                    set result:
                        inp -> a
                """);

        assertTrue(gf.containsKey("src/com/_bundle.py"),
                "Cyclic types must produce a _bundle.py");

        String funcFile = gf.get("src/com/rosetta/test/model/functions/GetCycleA.py").toString();

        // Return type annotation must use the simple name.
        assertTrue(funcFile.contains("-> CycleA"),
                "Return type annotation must use the simple class name CycleA");

        assertTrue(funcFile.contains("from com.rosetta.test.model.CycleA import CycleA"),
                "Standalone function file must import the bundled output type by its simple name");

        assertFalse(funcFile.contains("com_rosetta_test_model_CycleA"),
                "Flattened bundle alias must not appear in the return annotation");
    }

    /**
     * Test case for 'as-key' syntax with multiple cardinality.
     */
    @Test
    public void testAsKeyMulti() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            type Person:
                [metadata key]
                name string (1..1)

            type House:
                owners Person (1..*)
                    [metadata reference]

            func TestAsKeyMulti:
                inputs:
                    ps Person (0..*)
                output:
                    h House (1..1)
                set h -> owners: ps as-key
            """);
        String expectedBundle = """
                h = ObjectBuilder(House)
                h.owners = [Reference(x) for x in (_rune_resolve_attr(self, "ps") or []) if x is not None]


                return h
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/TestAsKeyMulti.py").toString(), expectedBundle);
    }

    // -------------------------------------------------------------------------
    // From PythonFunctionControlFlowTest
    // -------------------------------------------------------------------------

    /**
     * Test case for generated function Abs (tests if-then-else control flow in a function body).
     */
    @Test
    public void testGeneratedFunctionAbs() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                func Abs: <"Returns the absolute value of a number. If the argument is not negative, the argument is returned. If the argument is negative, the negation of the argument is returned.">
                    inputs:
                        arg number (1..1)
                    output:
                        result number (1..1)
                    set result:
                        if arg < 0 then -1 * arg else arg
                """);

        String expectedBundle = """
                @_replaceable
                @validate_call
                def Abs(arg: Decimal) -> Decimal:
                    \"\"\"
                    Returns the absolute value of a number. If the argument is not negative, the argument is returned. If the argument is negative, the negation of the argument is returned.

                    Parameters
                    ----------
                    arg : Decimal

                    Returns
                    -------
                    result : Decimal

                    \"\"\"
                    self = inspect.currentframe()

                    arg = _rune_cow(arg)


                    def _then_fn0():
                        return (lambda _left, _right: None if _left is None or _right is None else _left * _right)(-1, _rune_resolve_attr(self, "arg"))

                    def _else_fn0():
                        return _rune_resolve_attr(self, "arg")

                    result = _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "arg"), "<", 0), _then_fn0, _else_fn0)


                    return result
                """;

        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/Abs.py").toString(), expectedBundle);
    }

    // -------------------------------------------------------------------------
    // From PythonFunctionAliasTest
    // -------------------------------------------------------------------------

    /**
     * Test case for simple alias.
     */
    @Test
    public void testAliasSimple() {

        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                func TestAlias:
                    inputs:
                        inp1 number(1..1)
                        inp2 number(1..1)
                    output:
                        result number(1..1)
                    alias Alias:
                        if inp1 < 0 then inp1 else inp2

                    set result:
                        Alias
                """);

        String expectedBundle = """
                @_replaceable
                @validate_call
                def TestAlias(inp1: Decimal, inp2: Decimal) -> Decimal:
                    \"\"\"

                    Parameters
                    ----------
                    inp1 : Decimal

                    inp2 : Decimal

                    Returns
                    -------
                    result : Decimal

                    \"\"\"
                    self = inspect.currentframe()

                    inp1 = _rune_cow(inp1)
                    inp2 = _rune_cow(inp2)


                    def _then_fn0():
                        return _rune_resolve_attr(self, "inp1")

                    def _else_fn0():
                        return _rune_resolve_attr(self, "inp2")

                    Alias = _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "inp1"), "<", 0), _then_fn0, _else_fn0)
                    result = _rune_resolve_attr(self, "Alias")


                    return result
                """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/TestAlias.py").toString(), expectedBundle);

    }

    /**
     * Test case for alias with type output.
     */
    @Test
    public void testAliasWithTypeOutput() {

        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type A:
                    valueA number(1..1)

                type B:
                    valueB number(1..1)

                type C:
                    valueC number(1..1)

                func TestAliasWithTypeOutput:
                    inputs:
                        a A (1..1)
                        b B (1..1)
                    output:
                        c C (1..1)
                    alias Alias1:
                        a->valueA
                    alias Alias2:
                        b->valueB
                    set c->valueC:
                        Alias1*Alias2
                """);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/TestAliasWithTypeOutput.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "c = ObjectBuilder(C)");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "c.valueC = (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, \"Alias1\"), _rune_resolve_attr(self, \"Alias2\"))");
    }

    /**
     * A function used inside a {@code filter} expression must be imported in the
     * generated module.  Before the fix, the dependency scanner did not add a
     * {@code Function} case when walking named symbols inside inline function bodies,
     * so the called function was never imported and raised a {@code NameError} at runtime.
     */
    @Test
    public void testFilterWithFunctionCallGeneratesImport() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString("""
                func IsNonNegative:
                    inputs: val int (1..1)
                    output: result boolean (1..1)
                    set result:
                        val >= 0

                func FilterNonNegative:
                    inputs: vals int (0..*)
                    output: result int (0..*)
                    set result:
                        vals filter IsNonNegative(item)
                """);

        String filterFile = gf.get("src/com/rosetta/test/model/functions/FilterNonNegative.py").toString();

        assertTrue(filterFile.contains("from com.rosetta.test.model.functions.IsNonNegative import IsNonNegative"),
                "FilterNonNegative.py must import IsNonNegative used inside the filter expression");
        assertTrue(filterFile.contains("_rune_filter"),
                "FilterNonNegative.py must contain the _rune_filter call");
    }

    /**
     * A function whose optional output resolves to absent via {@code else empty} must
     * generate {@code None}, not {@code []}.  Before the fix, an empty {@code ListLiteral}
     * (the AST node for the {@code empty} keyword) was rendered as {@code []}, causing
     * downstream absent-value checks to fail.
     */
    @Test
    public void testEmptyKeywordGeneratesNone() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString("""
                func EmptyWhenFalse:
                    inputs: val int (1..1)
                    output: result int (0..1)
                    set result:
                        if val > 0
                        then val
                        else empty
                """);

        String generated = gf.get("src/com/rosetta/test/model/functions/EmptyWhenFalse.py").toString();

        assertTrue(generated.contains("return None"),
                "else empty must generate 'return None', not 'return []'");
        assertFalse(generated.contains("return []"),
                "else empty must not generate 'return []'");
    }
}
