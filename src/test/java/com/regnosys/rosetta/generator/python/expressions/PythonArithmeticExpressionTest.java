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
 * Every element of this test needs to check the entire generated Python.
 * This class focuses on expression-to-python logic for math operations and type conversions.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("checkstyle:LineLength")
public class PythonArithmeticExpressionTest {

    /**
     * Test utils for generating Python.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    // -------------------------------------------------------------------------
    // From RosettaMathOperationTest
    // -------------------------------------------------------------------------

    /**
     * Test case for math operations.
     */
    @Test
    public void testMathOperations() {
        String generatedPython = testUtils.generatePythonFromString("""
                type TestMath:
                    a int (1..1)
                    b int (1..1)
                    condition MathCheck:
                        if a * b = 10 and a - b = 3 and a / b = 2
                        then True
                """).toString();

        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                """
                class TestMath(BaseDataClass):
                    model_config = ConfigDict(defer_build=True)
                    a: int = Field(..., description='')
                    b: int = Field(..., description='')

                    @_rune_condition
                    def condition_0_MathCheck(self):
                        item = self
                        def _then_fn0():
                            return True

                        def _else_fn0():
                            return True

                        _result = _if_cond_fn(((_rune_all_elements((lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, "a"), _rune_resolve_attr(self, "b")), "=", 10) and _rune_all_elements((lambda _left, _right: None if _left is None or _right is None else _left - _right)(_rune_resolve_attr(self, "a"), _rune_resolve_attr(self, "b")), "=", 3)) and _rune_all_elements((lambda _left, _right: None if _left is None or _right is None else _left / _right)(_rune_resolve_attr(self, "a"), _rune_resolve_attr(self, "b")), "=", 2)), _then_fn0, _else_fn0)
                        return True if _result is None else _result""");
    }

    /**
     * Test case for arithmetic operator.
     */
    @Test
    public void testArithmeticOperator() {
        // This was already full output style
        String generatedPython = testUtils.generatePythonFromString("""
                type ArithmeticTest:
                    a int (1..1)
                    b int (1..1)
                    condition Test:
                        if a + b = 3 then True
                        else False
                """).toString();

        testUtils.assertGeneratedContainsExpectedString(
                generatedPython,
                """
                class ArithmeticTest(BaseDataClass):
                    model_config = ConfigDict(defer_build=True)
                    a: int = Field(..., description='')
                    b: int = Field(..., description='')

                    @_rune_condition
                    def condition_0_Test(self):
                        item = self
                        def _then_fn0():
                            return True

                        def _else_fn0():
                            return False

                        _result = _if_cond_fn(_rune_all_elements((lambda _left, _right: None if _left is None or _right is None else _left + _right)(_rune_resolve_attr(self, "a"), _rune_resolve_attr(self, "b")), "=", 3), _then_fn0, _else_fn0)
                        return True if _result is None else _result""");
    }

    // -------------------------------------------------------------------------
    // From RosettaConversionTest
    // -------------------------------------------------------------------------

    /**
     * Test case for basic conversions.
     */
    @Test
    public void testBasicConversions() {
        testUtils.assertBundleContainsExpectedString("""
                type TestConv:
                    val int (1..1)
                    s string (1..1)
                    condition ConvCheck:
                        val to-string = "1" and
                        s to-int = 1
                """,
                """
                        class TestConv(BaseDataClass):
                            model_config = ConfigDict(defer_build=True)
                            val: int = Field(..., description='')
                            s: str = Field(..., description='')

                            @_rune_condition
                            def condition_0_ConvCheck(self):
                                item = self
                                _result = (_rune_all_elements(_rune_str(_rune_resolve_attr(self, "val")), "=", "1") and _rune_all_elements(int(_rune_resolve_attr(self, "s")), "=", 1))
                                return True if _result is None else _result""");
    }

    /**
     * Test case for date conversions.
     */
    @Test
    public void testDateConversions() {
        testUtils.assertBundleContainsExpectedString("""
                type TestDateConv:
                    s string (1..1)
                    condition DateConvCheck:
                        s to-date = "2023-11-20" to-date and
                        s to-date-time = "2023-11-20 12:00:00" to-date-time and
                        s to-time = "12:00:00" to-time
                """,
                """
                        class TestDateConv(BaseDataClass):
                            model_config = ConfigDict(defer_build=True)
                            s: str = Field(..., description='')

                            @_rune_condition
                            def condition_0_DateConvCheck(self):
                                item = self
                                _result = ((_rune_all_elements(datetime.datetime.strptime(_rune_resolve_attr(self, "s"), "%Y-%m-%d").date(), "=", datetime.datetime.strptime("2023-11-20", "%Y-%m-%d").date()) and _rune_all_elements(datetime.datetime.strptime(_rune_resolve_attr(self, "s"), "%Y-%m-%d %H:%M:%S"), "=", datetime.datetime.strptime("2023-11-20 12:00:00", "%Y-%m-%d %H:%M:%S"))) and _rune_all_elements(datetime.datetime.strptime(_rune_resolve_attr(self, "s"), "%H:%M:%S").time(), "=", datetime.datetime.strptime("12:00:00", "%H:%M:%S").time()))
                                return True if _result is None else _result""");
    }

    /**
     * Test case for enum conversion.
     */
    @Test
    public void testEnumConversion() {
        testUtils.assertBundleContainsExpectedString("""
                enum MyEnum:
                    Value1
                type TestEnumConv:
                    s string (1..1)
                    condition EnumConvCheck:
                        s to-enum MyEnum = MyEnum -> Value1
                """,
                """
                        class TestEnumConv(BaseDataClass):
                            model_config = ConfigDict(defer_build=True)
                            s: str = Field(..., description='')

                            @_rune_condition
                            def condition_0_EnumConvCheck(self):
                                item = self
                                _result = _rune_all_elements((lambda v: None if v is None else next((m for m in com.rosetta.test.model.MyEnum.MyEnum if m.value == v), None))(_rune_resolve_attr(self, "s")), "=", com.rosetta.test.model.MyEnum.MyEnum.VALUE_1)
                                return True if _result is None else _result""");
    }

    /**
     * Converting one enum to another matches the value name, and gives nothing if the target
     * has no value of that name, as in Rune's Java generator.
     */
    @Test
    public void testEnumToEnumConversion() {
        testUtils.assertBundleContainsExpectedString("""
                enum Source:
                    Red
                enum Target:
                    Red
                type TestEnumToEnumConv:
                    colour Source (1..1)
                    condition EnumConvCheck:
                        colour to-enum Target = Target -> Red
                """,
                "_result = _rune_all_elements((lambda v: None if v is None else com.rosetta.test.model.Target.Target.__members__.get(_rune_unwrap(v).name))(_rune_resolve_attr(self, \"colour\")), \"=\", com.rosetta.test.model.Target.Target.RED)");
    }
}
