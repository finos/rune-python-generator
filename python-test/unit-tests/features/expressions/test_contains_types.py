#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""contains for each type of value, for absent operands, and inside a filter and a type condition"""

import datetime
from decimal import Decimal

import pytest

from rosetta_dsl.test.expressions.contains_types.Checked import Checked
from rosetta_dsl.test.expressions.contains_types.Color import Color
from rosetta_dsl.test.expressions.contains_types.Item import Item
from rosetta_dsl.test.expressions.contains_types.functions.ContainsBoolean import (
    ContainsBoolean,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsConditional import (
    ContainsConditional,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsDate import (
    ContainsDate,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsDistinct import (
    ContainsDistinct,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsEnum import (
    ContainsEnum,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsInFilter import (
    ContainsInFilter,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsList import (
    ContainsList,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsNumber import (
    ContainsNumber,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsScheme import (
    ContainsScheme,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsSingle import (
    ContainsSingle,
)
from rosetta_dsl.test.expressions.contains_types.functions.ContainsString import (
    ContainsString,
)

_DAY = datetime.date(2024, 1, 2)
_NEXT_DAY = datetime.date(2024, 1, 3)


@pytest.mark.parametrize("function, present, other", [
    pytest.param(ContainsBoolean, True, False, id="true"),
    pytest.param(ContainsBoolean, False, True, id="false"),
    pytest.param(ContainsString, "ab", "a", id="string"),
    pytest.param(ContainsString, "", "a", id="empty-string"),
    pytest.param(ContainsDate, _DAY, _NEXT_DAY, id="date"),
    pytest.param(ContainsEnum, Color.RED, Color.BLUE, id="enum"),
])
def test_contains_type(function, present, other):
    """False and an empty string are values, so they are not treated as absent"""
    assert function(left=[present], right=present) is True
    assert function(left=[present], right=other) is False
    assert function(left=[present], right=None) is False
    assert function(left=None, right=present) is False


@pytest.mark.parametrize("left, right, expected", [
    ("1.0", 1, True),
    ("0", 0, True),
    ("1.5", 1, False),
    ("0", None, False),
])
def test_contains_number(left, right, expected):
    """a number and an int are compared by value, and zero is not absent"""
    assert ContainsNumber(left=[Decimal(left)], right=right) is expected


@pytest.mark.parametrize("right, expected", [("USD", True), ("EUR", False), (None, False)])
def test_contains_scheme(right, expected):
    """a value that has a scheme is compared by its value, and absent values are skipped"""
    items = [Item(), Item(code="USD")]
    items[1].code.set_meta(scheme="http://currency")
    assert ContainsScheme(items=items, right=right) is expected


@pytest.mark.parametrize("right, expected", [(1, [[1, 2]]), (3, []), (None, [])])
def test_contains_in_filter(right, expected):
    """an item whose list is absent is not selected"""
    result = ContainsInFilter(items=[Item(sizes=[1, 2]), Item()], right=right)
    assert [item.sizes for item in result or []] == expected


@pytest.mark.parametrize("allowed, value, is_valid", [
    (["a", "b"], "a", True),
    (["a", "b"], "c", False),
    (None, "a", False),
    (None, None, True),
])
def test_contains_in_condition(allowed, value, is_valid):
    """an absent list does not satisfy the condition"""
    errors = Checked(allowed=allowed, value=value).validate_model(raise_exc=False)
    assert (not errors) is is_valid


@pytest.mark.parametrize("left, right, expected", [
    ([1, 2], [2], True),
    ([0], [0], True),
    ([1], [3], False),
    ([1], None, False),
    ([1], [], False),
    (None, [1], False),
    (None, None, False),
    ([], [], False),
])
def test_contains_list(left, right, expected):
    """both operands are lists"""
    assert ContainsList(left=left, right=right) is expected


@pytest.mark.parametrize("left, right, expected", [
    ([1], 1, True),
    ([0], 0, True),
    ([1], 2, False),
    ([1], None, False),
    (None, 1, False),
    (None, None, False),
])
def test_contains_single(left, right, expected):
    """the right operand is a single value"""
    assert ContainsSingle(left=left, right=right) is expected


@pytest.mark.parametrize("right, expected", [([1, 1], True), ([], False), (None, False)])
def test_contains_distinct(right, expected):
    """a list operator gives an empty list for an absent value"""
    assert ContainsDistinct(right=right) is expected


@pytest.mark.parametrize("flag, many, one, expected", [
    (True, [1], None, True),
    (True, None, 1, False),
    (False, None, 1, True),
    (False, [1], None, False),
])
def test_contains_conditional(flag, many, one, expected):
    """a conditional has a list in one branch and a single value in the other"""
    assert ContainsConditional(flag=flag, many=many, one=one) is expected
