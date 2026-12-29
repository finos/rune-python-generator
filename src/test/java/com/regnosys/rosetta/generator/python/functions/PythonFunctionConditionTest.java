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
            @replaceable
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

                in1 = rune_cow(in1)
                in2 = rune_cow(in2)
                direction = rune_cow(direction)

                _pre_registry = {}
                # conditions

                @rune_local_condition(_pre_registry)
                def condition_0_Directiom():
                    item = self
                    _result = (rune_all_elements(rune_resolve_attr(self, \"direction\"), "=", \"min\") or rune_all_elements(rune_resolve_attr(self, \"direction\"), "=", \"max\"))
                    return True if _result is None else _result
                # Execute all registered conditions
                rune_execute_local_conditions(_pre_registry, 'Pre-condition')

                def _then_fn1():
                    return _builtins.max((x for x in [_rune_item for _rune_item in rune_flatten_list([rune_resolve_attr(self, \"in1\"), rune_resolve_attr(self, \"in2\")]) if _rune_item is not None] if x is not None), default=None)

                def _else_fn1():
                    return None

                def _then_fn0():
                    return _builtins.min((x for x in [_rune_item for _rune_item in rune_flatten_list([rune_resolve_attr(self, "in1"), rune_resolve_attr(self, "in2")]) if _rune_item is not None] if x is not None), default=None)

                def _else_fn0():
                    return if_cond_fn(rune_all_elements(rune_resolve_attr(self, "direction"), "=", "max"), _then_fn1, _else_fn1)

                result = if_cond_fn(rune_all_elements(rune_resolve_attr(self, "direction"), "=", "min"), _then_fn0, _else_fn0)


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
            @replaceable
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

                in1 = rune_cow(in1)
                in2 = rune_cow(in2)
                direction = rune_cow(direction)

                _post_registry = {}

                def _then_fn1():
                    return _builtins.max((x for x in [_rune_item for _rune_item in rune_flatten_list([rune_resolve_attr(self, \"in1\"), rune_resolve_attr(self, \"in2\")]) if _rune_item is not None] if x is not None), default=None)

                def _else_fn1():
                    return None

                def _then_fn0():
                    return _builtins.min((x for x in [_rune_item for _rune_item in rune_flatten_list([rune_resolve_attr(self, \"in1\"), rune_resolve_attr(self, \"in2\")]) if _rune_item is not None] if x is not None), default=None)

                def _else_fn0():
                    return if_cond_fn(rune_all_elements(rune_resolve_attr(self, \"direction\"), "=", \"max\"), _then_fn1, _else_fn1)

                result = if_cond_fn(rune_all_elements(rune_resolve_attr(self, \"direction\"), "=", \"min\"), _then_fn0, _else_fn0)

                # post-conditions

                @rune_local_condition(_post_registry)
                def condition_0_Directiom():
                    item = self
                    _result = (rune_all_elements(rune_resolve_attr(self, \"direction\"), "=", \"min\") or rune_all_elements(rune_resolve_attr(self, \"direction\"), "=", \"max\"))
                    return True if _result is None else _result
                # Execute all registered post-conditions
                rune_execute_local_conditions(_post_registry, 'Post-condition')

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
            @replaceable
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

                in1 = rune_cow(in1)
                in2 = rune_cow(in2)
                direction = rune_cow(direction)

                _pre_registry = {}
                # conditions

                @rune_local_condition(_pre_registry)
                def condition_0_Directiom():
                    item = self
                    _result = (rune_all_elements(rune_resolve_attr(self, "direction"), "=", "min") or rune_all_elements(rune_resolve_attr(self, "direction"), "=", "max"))
                    return True if _result is None else _result

                @rune_local_condition(_pre_registry)
                def condition_1_PositiveNumbers():
                    item = self
                    _result = (rune_all_elements(rune_resolve_attr(self, "in1"), ">", 0) and rune_all_elements(rune_resolve_attr(self, "in2"), ">", 0))
                    return True if _result is None else _result
                # Execute all registered conditions
                rune_execute_local_conditions(_pre_registry, 'Pre-condition')

                def _then_fn1():
                    return _builtins.max((x for x in [_rune_item for _rune_item in rune_flatten_list([rune_resolve_attr(self, \"in1\"), rune_resolve_attr(self, \"in2\")]) if _rune_item is not None] if x is not None), default=None)

                def _else_fn1():
                    return None

                def _then_fn0():
                    return _builtins.min((x for x in [_rune_item for _rune_item in rune_flatten_list([rune_resolve_attr(self, "in1"), rune_resolve_attr(self, "in2")]) if _rune_item is not None] if x is not None), default=None)

                def _else_fn0():
                    return if_cond_fn(rune_all_elements(rune_resolve_attr(self, "direction"), "=", "max"), _then_fn1, _else_fn1)

                result = if_cond_fn(rune_all_elements(rune_resolve_attr(self, "direction"), "=", "min"), _then_fn0, _else_fn0)


                return result
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/MinMaxWithMPositiveNumbersAndMultipleCondition.py").toString(), expectedBundle);
    }

    /**
     * Test case for a pre-condition that uses an alias: every alias is a function, which
     * is evaluated where it is used.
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
                a = rune_cow(a)

                @functools.cache
                def _alias_doubled():
                    return (lambda _left, _right: None if _left is None or _right is None else _left * _right)(rune_resolve_attr(self, "a"), 2)

                @functools.cache
                def _alias_quadrupled():
                    return (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_alias_doubled(), 2)

                @functools.cache
                def _alias_tripled():
                    return (lambda _left, _right: None if _left is None or _right is None else _left * _right)(rune_resolve_attr(self, "a"), 3)

                _pre_registry = {}
                # conditions

                @rune_local_condition(_pre_registry)
                def condition_0_QuadrupledPositive():
                    item = self
                    _result = rune_all_elements(_alias_quadrupled(), ">", 0)
                    return True if _result is None else _result
                # Execute all registered conditions
                rune_execute_local_conditions(_pre_registry, 'Pre-condition')

                result = _alias_tripled()
            """;
        testUtils.assertGeneratedContainsExpectedString(
            gf.get("src/com/rosetta/test/model/functions/PreConditionUsingAlias.py").toString(), expected);
    }

    /**
     * Test case for an alias of the output: its value isn't kept, because the output changes.
     */
    @Test
    public void testAliasOfTheOutputIsNotCached() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func CountSoFar:
                inputs:
                    values int (0..*)
                output:
                    result int (0..*)
                alias size: result count
                alias total: values sum
                alias next: size + 1
                add result: total
                add result: next
            """);
        String generated = gf.get("src/com/rosetta/test/model/functions/CountSoFar.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generated, "@functools.cache\n    def _alias_total():");
        testUtils.assertGeneratedDoesNotContain(generated, "@functools.cache\n    def _alias_size():");
        testUtils.assertGeneratedDoesNotContain(generated, "@functools.cache\n    def _alias_next():");
    }

    /**
     * Test case for and with operands that can be absent: comparisons never are, so they keep the
     * Python operator.
     */
    @Test
    public void testLogicalOperationWithAbsentOperands() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
            """
            func Logical:
                inputs:
                    a boolean (0..1)
                    b boolean (0..1)
                    n int (1..1)
                output:
                    result boolean (0..1)
                alias both: a and b
                alias mixed: a and n > 0
                set result: both or mixed
            """);
        String generated = gf.get("src/com/rosetta/test/model/functions/Logical.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generated,
            "return (lambda _left: False if _left is False else (lambda _right: None if _left is None and _right is None else _builtins.bool(_left and _right))(rune_resolve_attr(self, \"b\")))(rune_resolve_attr(self, \"a\"))");
        testUtils.assertGeneratedContainsExpectedString(generated,
            "return _builtins.bool(rune_resolve_attr(self, \"a\") and rune_all_elements(rune_resolve_attr(self, \"n\"), \">\", 0))");
    }
}
