#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''all compares every item of a list to a single value, as in Java (#384)'''
import pytest

from rosetta_dsl.test.expressions.all_comparison.Assembly import Assembly
from rosetta_dsl.test.expressions.all_comparison.Color import Color
from rosetta_dsl.test.expressions.all_comparison.Part import Part
from rosetta_dsl.test.expressions.all_comparison.functions.AllEqual import AllEqual
from rosetta_dsl.test.expressions.all_comparison.functions.ListsEqual import ListsEqual
from rosetta_dsl.test.expressions.all_comparison.functions.AllGreater import AllGreater
from rosetta_dsl.test.expressions.all_comparison.functions.AllGreaterOrEqual import AllGreaterOrEqual
from rosetta_dsl.test.expressions.all_comparison.functions.AllLess import AllLess
from rosetta_dsl.test.expressions.all_comparison.functions.AllLessOrEqual import AllLessOrEqual
from rosetta_dsl.test.expressions.all_comparison.functions.AllRed import AllRed
from rosetta_dsl.test.expressions.all_comparison.functions.AllTextEqual import AllTextEqual
from rosetta_dsl.test.expressions.all_comparison.functions.EveryResultIsTrue import EveryResultIsTrue

ALL_OPERATORS = [AllEqual, AllGreater, AllGreaterOrEqual, AllLess, AllLessOrEqual]


@pytest.mark.parametrize('function, numbers, value, expected', [
    (AllEqual, [5], 5, True),
    (AllEqual, [5, 5], 5, True),
    (AllEqual, [5, 6], 5, False),
    (AllEqual, [6, 5], 5, False),
    (AllEqual, [0, 0], 0, True),
    (AllGreater, [5, 6], 4, True),
    (AllGreater, [5, 4], 4, False),
    (AllGreaterOrEqual, [5, 4], 4, True),
    (AllGreaterOrEqual, [5, 3], 4, False),
    (AllLess, [2, 3], 4, True),
    (AllLess, [2, 4], 4, False),
    (AllLessOrEqual, [2, 4], 4, True),
    (AllLessOrEqual, [2, 5], 4, False),
])
def test_every_item_is_compared_to_the_value(function, numbers, value, expected):
    '''the result is True only when every item matches'''
    assert function(numbers, value) is expected


@pytest.mark.parametrize('function', ALL_OPERATORS)
@pytest.mark.parametrize('numbers, value', [([], 5), (None, 5), ([5, 5], None), ([], None)])
def test_nothing_to_compare_is_false(function, numbers, value):
    '''an empty list or an absent value gives False'''
    assert function(numbers, value) is False


def test_two_lists_are_compared_item_by_item():
    '''control: comparing two lists, which doesn't use all, is unchanged'''
    assert ListsEqual([5, 6], [5, 6]) is True
    assert ListsEqual([5, 5], [5]) is False


def test_strings():
    '''a string is one value, not a list of characters'''
    assert AllTextEqual(['ab', 'ab'], 'ab') is True
    assert AllTextEqual(['ab'], 'ab') is True
    assert AllTextEqual(['a', 'b'], 'ab') is False


def test_enums():
    '''enum values are compared too'''
    assert AllRed([Color.RED, Color.RED]) is True
    assert AllRed([Color.RED, Color.BLUE]) is False


def test_all_true_after_extract():
    '''the results of an extract can be checked together'''
    assert EveryResultIsTrue([1, 2, 3]) is True
    assert EveryResultIsTrue([1, 0, 3]) is False


def test_all_in_type_condition():
    '''a condition can check an attribute of every item; an absent one is skipped'''
    Assembly(limit=5, parts=[Part(size=3), Part(), Part(size=5)]).validate_model()
    with pytest.raises(Exception, match='PartsWithinLimit'):
        Assembly(limit=5, parts=[Part(size=3), Part(size=6)]).validate_model()
