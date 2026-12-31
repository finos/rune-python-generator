#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""Conditional expression unit tests"""

import pytest

from rune.runtime.conditions import ConditionViolationError

from rosetta_dsl.test.expressions.conditional.functions.ConditionalValue import (
    ConditionalValue,
)
from rosetta_dsl.test.expressions.conditional.functions.ConditionalNested import (
    ConditionalNested,
)
from rosetta_dsl.test.expressions.conditional.functions.IfThenNoElse import (
    IfThenNoElse,
)
from rosetta_dsl.test.expressions.conditional.functions.IfThenNoElseList import (
    IfThenNoElseList,
)
from rosetta_dsl.test.expressions.conditional.functions.IfThenNoElseInExtract import (
    IfThenNoElseInExtract,
)
from rosetta_dsl.test.expressions.conditional.IfThenNoElseCondition import (
    IfThenNoElseCondition,
)
from rosetta_dsl.test.expressions.conditional.IfThenNoElseNestedCondition import (
    IfThenNoElseNestedCondition,
)
from rosetta_dsl.test.expressions.conditional.IfThenNoElseValueInCondition import (
    IfThenNoElseValueInCondition,
)
from rosetta_dsl.test.expressions.conditional.IfThenNoElseFunctionCondition import (
    IfThenNoElseFunctionCondition,
)
from rosetta_dsl.test.expressions.conditional.functions.IfThenNoElseFunctionPreCondition import (
    IfThenNoElseFunctionPreCondition,
)
from rosetta_dsl.test.expressions.conditional.AbsentFunctionCondition import (
    AbsentFunctionCondition,
)


def test_conditional_value():
    """Test simple if-then-else expression."""
    assert ConditionalValue(param=20) == "High"
    assert ConditionalValue(param=5) == "Low"


def test_conditional_nested():
    """Test nested if-then-else expression."""
    assert ConditionalNested(param=20) == "High"
    assert ConditionalNested(param=8) == "Medium"
    assert ConditionalNested(param=2) == "Low"


@pytest.mark.parametrize("val", [0, -5])
def test_if_then_without_else_is_none(val):
    """if-then without else is empty (None) when the condition is false."""
    result = IfThenNoElse(val=val)
    assert result is None, f"expected None, got {result!r}"


def test_if_then_without_else_returns_then_value():
    """if-then without else returns the then value when the condition is true."""
    assert IfThenNoElse(val=3) == 3


def test_if_then_without_else_list_output():
    """if-then without else gives an empty list for a list output."""
    result = IfThenNoElseList(val=0)
    assert result == [], f"expected [], got {result!r}"
    assert IfThenNoElseList(val=3) == [3]


def test_if_then_without_else_in_extract():
    """if-then without else is also empty (None) inside extract."""
    result = IfThenNoElseInExtract(val=0)
    assert result is None, f"expected None, got {result!r}"
    assert IfThenNoElseInExtract(val=3) == 3


def test_if_then_without_else_in_condition():
    """A condition with no else passes when its if is false, and applies when it is true."""
    IfThenNoElseCondition(val=0).validate_model()
    IfThenNoElseCondition(val=1, other=2).validate_model()
    with pytest.raises(ConditionViolationError):
        IfThenNoElseCondition(val=1).validate_model()


def test_if_then_without_else_nested_in_condition():
    """A conditional in the then branch of a condition's if also passes when it does not apply."""
    IfThenNoElseNestedCondition(val=0).validate_model()
    IfThenNoElseNestedCondition(val=1).validate_model()
    IfThenNoElseNestedCondition(val=1, other=2).validate_model()
    with pytest.raises(ConditionViolationError):
        IfThenNoElseNestedCondition(val=1, other=-2).validate_model()


def test_if_then_without_else_as_value_in_condition():
    """A conditional used as a value in a condition is empty when its if is false."""
    IfThenNoElseValueInCondition(val=1, other=2).validate_model()
    with pytest.raises(ConditionViolationError):
        IfThenNoElseValueInCondition(val=0, other=2).validate_model()


if __name__ == "__main__":
    test_conditional_value()
    test_conditional_nested()


def test_condition_on_function_with_absent_result():
    """A type condition that calls a function passes when the function's result is absent."""
    IfThenNoElseFunctionCondition().validate_model()
    IfThenNoElseFunctionCondition(other=2).validate_model()
    with pytest.raises(ConditionViolationError):
        IfThenNoElseFunctionCondition(other=-2).validate_model()


def test_pre_condition_on_function_with_absent_result():
    """A function pre-condition that calls a function passes when that function's result is absent."""
    assert IfThenNoElseFunctionPreCondition(other=None) is None
    assert IfThenNoElseFunctionPreCondition(other=2) == 2
    with pytest.raises(ConditionViolationError):
        IfThenNoElseFunctionPreCondition(other=-2)


def test_condition_on_absent_function_output():
    """A type condition passes when the function it calls returns an absent optional input."""
    AbsentFunctionCondition().validate_model()
    AbsentFunctionCondition(flag=True).validate_model()
    with pytest.raises(ConditionViolationError):
        AbsentFunctionCondition(flag=False).validate_model()

