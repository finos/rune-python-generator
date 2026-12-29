#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""contains gives False when either operand is absent or an empty list"""

import pytest

from rosetta_dsl.test.expressions.contains_absent.functions.ContainsConditional import (
    ContainsConditional,
)
from rosetta_dsl.test.expressions.contains_absent.functions.ContainsDistinct import (
    ContainsDistinct,
)
from rosetta_dsl.test.expressions.contains_absent.functions.ContainsList import (
    ContainsList,
)
from rosetta_dsl.test.expressions.contains_absent.functions.ContainsSingle import (
    ContainsSingle,
)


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
