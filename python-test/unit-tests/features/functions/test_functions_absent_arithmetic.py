#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""arithmetic on an absent value unit tests"""

from decimal import Decimal

import pytest
from rune.runtime.conditions import ConditionViolationError
from rosetta_dsl.test.functions.absent_arithmetic.functions.AbsentMultiply import (
    AbsentMultiply,
)
from rosetta_dsl.test.functions.absent_arithmetic.functions.AbsentAdd import (
    AbsentAdd,
)
from rosetta_dsl.test.functions.absent_arithmetic.functions.AbsentSubtract import (
    AbsentSubtract,
)
from rosetta_dsl.test.functions.absent_arithmetic.functions.AbsentDivide import (
    AbsentDivide,
)
from rosetta_dsl.test.functions.absent_arithmetic.functions.AbsentConcatenate import (
    AbsentConcatenate,
)
from rosetta_dsl.test.functions.absent_arithmetic.functions.ArithmeticAliasExists import (
    ArithmeticAliasExists,
)
from rosetta_dsl.test.functions.absent_arithmetic.functions.ArithmeticAliasAbsent import (
    ArithmeticAliasAbsent,
)

# function, left operand, right operand, result with both present
OPERATIONS = {
    "multiply": (AbsentMultiply, 3, 2, 6),
    "add": (AbsentAdd, 3, 2, 5),
    "subtract": (AbsentSubtract, 3, 2, 1),
    "divide": (AbsentDivide, Decimal("3"), Decimal("2"), Decimal("1.5")),
    "concatenate": (AbsentConcatenate, "a", "b", "ab"),
}


@pytest.mark.parametrize("name", OPERATIONS)
def test_both_operands_present(name):
    """with both operands present, the operator gives its result"""
    function, left, right, expected = OPERATIONS[name]
    assert function(left, right) == expected


@pytest.mark.parametrize("name", OPERATIONS)
def test_left_operand_absent(name):
    """with the left operand absent, the result is absent"""
    function, _, right, _ = OPERATIONS[name]
    assert function(None, right) is None


@pytest.mark.parametrize("name", OPERATIONS)
def test_right_operand_absent(name):
    """with the right operand absent, the result is absent"""
    function, left, _, _ = OPERATIONS[name]
    assert function(left, None) is None


@pytest.mark.parametrize("name", OPERATIONS)
def test_both_operands_absent(name):
    """with both operands absent, the result is absent"""
    function = OPERATIONS[name][0]
    assert function(None, None) is None


def test_pre_condition_on_absent_arithmetic_alias_fails_as_condition():
    """a pre-condition that tests an arithmetic alias of an absent input fails as a condition"""
    with pytest.raises(ConditionViolationError):
        ArithmeticAliasExists(a=None)


def test_pre_condition_accepts_absent_arithmetic_alias():
    """a pre-condition that requires an absent arithmetic alias passes when the input is absent"""
    assert ArithmeticAliasAbsent(a=None) == 1
