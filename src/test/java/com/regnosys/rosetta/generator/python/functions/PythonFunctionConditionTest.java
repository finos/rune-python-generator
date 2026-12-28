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

@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class PythonFunctionConditionTest {

    /**
     * Test utils for generating Python code.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    /**
     * Test case for simple condition.
     */
    @Test
    public void testSimpleCondition() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func MinMaxWithSimpleCondition:
                inputs:
                    in1 number (1..1)
                    in2 number (1..1)
                    direction string (1..1)
                output:
                    result number (1..1)
                condition Directiom:
                    direction = "min" or direction = "max"
                set result:
                    if direction = "min" then
                        [in1, in2] min
                    else if direction = "max" then
                        [in1, in2] max
            """);

        String expectedBundle = """
            @_replaceable
            @validate_call
            def MinMaxWithSimpleCondition(in1: Decimal, in2: Decimal, direction: str) -> Decimal:
                \"\"\"

                Parameters
                ----------
                in1 : Decimal

                in2 : Decimal

                direction : str

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                in1 = _rune_cow(in1)
                in2 = _rune_cow(in2)
                direction = _rune_cow(direction)

                _pre_registry = {}
                # conditions

                @_rune_local_condition(_pre_registry)
                def condition_0_Directiom():
                    item = self
                    _result = (_rune_all_elements(_rune_resolve_attr(self, \"direction\"), "=", \"min\") or _rune_all_elements(_rune_resolve_attr(self, \"direction\"), "=", \"max\"))
                    return True if _result is None else _result
                # Execute all registered conditions
                _rune_execute_local_conditions(_pre_registry, 'Pre-condition')

                def _then_fn1():
                    return (lambda items: max((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, \"in1\"), _rune_resolve_attr(self, \"in2\"),) if _rune_item is not None])

                def _else_fn1():
                    return None

                def _then_fn0():
                    return (lambda items: min((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, "in1"), _rune_resolve_attr(self, "in2"),) if _rune_item is not None])

                def _else_fn0():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "direction"), "=", "max"), _then_fn1, _else_fn1)

                result = _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "direction"), "=", "min"), _then_fn0, _else_fn0)


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/MinMaxWithSimpleCondition.py").toString(), expectedBundle);
    }

    /**
     * Test case for post condition.
     */
    @Test
    public void testPostCondition() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func MinMaxWithPostCondition:
                inputs:
                    in1 number (1..1)
                    in2 number (1..1)
                    direction string (1..1)
                output:
                    result number (1..1)
                set result:
                    if direction = "min" then
                        [in1, in2] min
                    else if direction = "max" then
                        [in1, in2] max
                post-condition Directiom:
                    direction = "min" or direction = "max"
            """);
        String expectedBundle = """
            @_replaceable
            @validate_call
            def MinMaxWithPostCondition(in1: Decimal, in2: Decimal, direction: str) -> Decimal:
                \"\"\"

                Parameters
                ----------
                in1 : Decimal

                in2 : Decimal

                direction : str

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                in1 = _rune_cow(in1)
                in2 = _rune_cow(in2)
                direction = _rune_cow(direction)

                _post_registry = {}

                def _then_fn1():
                    return (lambda items: max((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, \"in1\"), _rune_resolve_attr(self, \"in2\"),) if _rune_item is not None])

                def _else_fn1():
                    return None

                def _then_fn0():
                    return (lambda items: min((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, \"in1\"), _rune_resolve_attr(self, \"in2\"),) if _rune_item is not None])

                def _else_fn0():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, \"direction\"), "=", \"max\"), _then_fn1, _else_fn1)

                result = _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, \"direction\"), "=", \"min\"), _then_fn0, _else_fn0)

                # post-conditions

                @_rune_local_condition(_post_registry)
                def condition_0_Directiom():
                    item = self
                    _result = (_rune_all_elements(_rune_resolve_attr(self, \"direction\"), "=", \"min\") or _rune_all_elements(_rune_resolve_attr(self, \"direction\"), "=", \"max\"))
                    return True if _result is None else _result
                # Execute all registered post-conditions
                _rune_execute_local_conditions(_post_registry, 'Post-condition')

                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/MinMaxWithPostCondition.py").toString(), expectedBundle);
    }

    /**
     * Test case for multiple conditions.
     */
    @Test
    public void testMultipleConditions() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func MinMaxWithMPositiveNumbersAndMultipleCondition:
                inputs:
                    in1 number (1..1)
                    in2 number (1..1)
                    direction string (1..1)

                output:
                    result number (1..1)
                condition Directiom:
                    direction = "min" or direction = "max"
                condition PositiveNumbers:
                    in1 > 0 and in2 > 0
                set result:
                    if direction = "min" then
                        [in1, in2] min
                    else if direction = "max" then
                        [in1, in2] max
            """);
        String expectedBundle = """
            @_replaceable
            @validate_call
            def MinMaxWithMPositiveNumbersAndMultipleCondition(in1: Decimal, in2: Decimal, direction: str) -> Decimal:
                \"\"\"

                Parameters
                ----------
                in1 : Decimal

                in2 : Decimal

                direction : str

                Returns
                -------
                result : Decimal

                \"\"\"
                self = inspect.currentframe()

                in1 = _rune_cow(in1)
                in2 = _rune_cow(in2)
                direction = _rune_cow(direction)

                _pre_registry = {}
                # conditions

                @_rune_local_condition(_pre_registry)
                def condition_0_Directiom():
                    item = self
                    _result = (_rune_all_elements(_rune_resolve_attr(self, "direction"), "=", "min") or _rune_all_elements(_rune_resolve_attr(self, "direction"), "=", "max"))
                    return True if _result is None else _result

                @_rune_local_condition(_pre_registry)
                def condition_1_PositiveNumbers():
                    item = self
                    _result = (_rune_all_elements(_rune_resolve_attr(self, "in1"), ">", 0) and _rune_all_elements(_rune_resolve_attr(self, "in2"), ">", 0))
                    return True if _result is None else _result
                # Execute all registered conditions
                _rune_execute_local_conditions(_pre_registry, 'Pre-condition')

                def _then_fn1():
                    return (lambda items: max((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, \"in1\"), _rune_resolve_attr(self, \"in2\"),) if _rune_item is not None])

                def _else_fn1():
                    return None

                def _then_fn0():
                    return (lambda items: min((x for x in (items or []) if x is not None), default=None) if items is not None else None)([_rune_item for _rune_item in (_rune_resolve_attr(self, "in1"), _rune_resolve_attr(self, "in2"),) if _rune_item is not None])

                def _else_fn0():
                    return _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "direction"), "=", "max"), _then_fn1, _else_fn1)

                result = _if_cond_fn(_rune_all_elements(_rune_resolve_attr(self, "direction"), "=", "min"), _then_fn0, _else_fn0)


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/MinMaxWithMPositiveNumbersAndMultipleCondition.py").toString(), expectedBundle);
    }

    /**
     * Test case for a pre-condition that uses an alias: the aliases it uses are assigned before
     * the pre-conditions run, and the other aliases after.
     */
    @Test
    public void testPreConditionUsingAlias() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func PreConditionUsingAlias:
                inputs:
                    a int (1..1)
                output:
                    result int (1..1)
                alias doubled: a * 2
                alias quadrupled: doubled * 2
                alias tripled: a * 3
                condition QuadrupledPositive:
                    quadrupled > 0
                set result: tripled
            """);

        String expected = """
                a = _rune_cow(a)

                doubled = (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, "a"), 2)
                quadrupled = (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, "doubled"), 2)
                _pre_registry = {}
                # conditions

                @_rune_local_condition(_pre_registry)
                def condition_0_QuadrupledPositive():
                    item = self
                    _result = _rune_all_elements(_rune_resolve_attr(self, "quadrupled"), ">", 0)
                    return True if _result is None else _result
                # Execute all registered conditions
                _rune_execute_local_conditions(_pre_registry, 'Pre-condition')

                tripled = (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_rune_resolve_attr(self, "a"), 3)
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/PreConditionUsingAlias.py").toString(), expected);
    }
}
