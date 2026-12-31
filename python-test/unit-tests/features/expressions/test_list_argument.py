#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''A list operator treats a single value as a list of one item, and an absent value as an empty list.

The expected results are worked out on ordinary Python lists.'''
from functools import reduce

import pytest

from rosetta_dsl.test.expressions.list_argument.functions.AllAboveOne import AllAboveOne
from rosetta_dsl.test.expressions.list_argument.functions.AnyIsTwo import AnyIsTwo
from rosetta_dsl.test.expressions.list_argument.functions.BranchAsArgument import BranchAsArgument
from rosetta_dsl.test.expressions.list_argument.functions.BranchInClosure import BranchInClosure
from rosetta_dsl.test.expressions.list_argument.functions.BranchInConstructor import BranchInConstructor
from rosetta_dsl.test.expressions.list_argument.functions.ConstantDistinct import ConstantDistinct
from rosetta_dsl.test.expressions.list_argument.functions.Count import Count
from rosetta_dsl.test.expressions.list_argument.functions.DefaultItem import DefaultItem
from rosetta_dsl.test.expressions.list_argument.functions.DefaultList import DefaultList
from rosetta_dsl.test.expressions.list_argument.functions.Distinct import Distinct
from rosetta_dsl.test.expressions.list_argument.functions.Exists import Exists
from rosetta_dsl.test.expressions.list_argument.functions.Extract import Extract
from rosetta_dsl.test.expressions.list_argument.functions.Filter import Filter
from rosetta_dsl.test.expressions.list_argument.functions.First import First
from rosetta_dsl.test.expressions.list_argument.functions.IsAbsent import IsAbsent
from rosetta_dsl.test.expressions.list_argument.functions.ItemAsArgument import ItemAsArgument
from rosetta_dsl.test.expressions.list_argument.functions.JoinBranch import JoinBranch
from rosetta_dsl.test.expressions.list_argument.functions.Last import Last
from rosetta_dsl.test.expressions.list_argument.functions.Max import Max
from rosetta_dsl.test.expressions.list_argument.functions.MaxByKey import MaxByKey
from rosetta_dsl.test.expressions.list_argument.functions.Min import Min
from rosetta_dsl.test.expressions.list_argument.functions.MultipleExists import MultipleExists
from rosetta_dsl.test.expressions.list_argument.functions.NestedBranches import NestedBranches
from rosetta_dsl.test.expressions.list_argument.functions.OnlyElement import OnlyElement
from rosetta_dsl.test.expressions.list_argument.functions.OrSeven import OrSeven
from rosetta_dsl.test.expressions.list_argument.functions.Reduce import Reduce
from rosetta_dsl.test.expressions.list_argument.functions.Reverse import Reverse
from rosetta_dsl.test.expressions.list_argument.functions.SingleExists import SingleExists
from rosetta_dsl.test.expressions.list_argument.functions.Sort import Sort
from rosetta_dsl.test.expressions.list_argument.functions.SortByKey import SortByKey
from rosetta_dsl.test.expressions.list_argument.functions.Sum import Sum
from rosetta_dsl.test.expressions.list_argument.functions.SwitchBranches import SwitchBranches
from rosetta_dsl.test.expressions.list_argument.functions.TextDistinct import TextDistinct
from rosetta_dsl.test.expressions.list_argument.functions.ThenDistinct import ThenDistinct
from rosetta_dsl.test.expressions.list_argument.functions.Value import Value

CASES = [
    (True, [2, 3, 2, 1], None),
    (True, [2], 9),
    (True, [], 9),
    (True, None, 9),
    (False, [2, 3], 5),
    (False, [2, 3], 2),
    (False, [2, 3], 0),
    (False, [2, 3], None),
]

EXPECTED = [
    (Value, lambda items: items),
    (Distinct, lambda items: list(dict.fromkeys(items))),
    (ThenDistinct, lambda items: list(dict.fromkeys(items))),
    (Reverse, lambda items: items[::-1]),
    (Sort, sorted),
    (SortByKey, lambda items: sorted(items, reverse=True)),
    (Filter, lambda items: [item for item in items if item > 1]),
    (Extract, lambda items: [item + 1 for item in items]),
    (Count, len),
    (Sum, sum),
    (First, lambda items: items[0] if items else None),
    (Last, lambda items: items[-1] if items else None),
    (Min, lambda items: min(items, default=None)),
    (Max, lambda items: max(items, default=None)),
    (MaxByKey, lambda items: min(items, default=None)),
    (OnlyElement, lambda items: items[0] if len(items) == 1 else None),
    (Exists, bool),
    (IsAbsent, lambda items: not items),
    (SingleExists, lambda items: len(items) == 1),
    (MultipleExists, lambda items: len(items) > 1),
    (AnyIsTwo, lambda items: 2 in items),
    (AllAboveOne, lambda items: bool(items) and min(items) > 1),
    (Reduce, lambda items: reduce(lambda p, q: p + q, items) if items else None),
    (OrSeven, lambda items: items or [7]),
]


@pytest.mark.parametrize('take_list, xs, x', CASES)
@pytest.mark.parametrize('function, expected', EXPECTED, ids=lambda value: getattr(value, '__name__', ''))
def test_operator(function, expected, take_list, xs, x):
    '''every operator, on a conditional with a list in one branch and a single value in the other'''
    items = (xs or []) if take_list else [] if x is None else [x]
    assert function(take_list, xs, x) == expected(items)


def test_other_sources_of_a_list_or_an_item():
    '''default, a nested conditional and switch can also give a list or a single value'''
    assert DefaultList([1, 1], 5) == [5]
    assert DefaultList([1, 1], None) == [1]
    assert DefaultList(None, None) == []
    assert DefaultItem([1, 1], 5) == [1]
    assert DefaultItem([], 5) == [5]
    assert DefaultItem(None, 5) == [5]
    assert NestedBranches(True, False, [1, 1], 5) == [1]
    assert NestedBranches(False, True, [1, 1], 5) == [5]
    assert NestedBranches(False, False, [1, 1], 5) == []
    assert SwitchBranches('list', [1, 1], 5) == [1]
    assert SwitchBranches('item', [1, 1], 5) == [5]
    assert SwitchBranches('other', [1, 1], 5) == []
    assert SwitchBranches(None, [1, 1], 5) == []


def test_where_a_list_is_expected():
    '''the branches of a closure, a function's argument and an attribute'''
    assert BranchInClosure(True, [1, 2], None) == [1, 2, 1, 2]
    assert BranchInClosure(False, [1, 2], None) == [1, 2]
    assert BranchAsArgument(True, [4, 5], 6) == [4, 5, 2]
    assert BranchAsArgument(False, [4, 5], 6) == [6, 1]
    assert BranchAsArgument(False, [4, 5], None) == [0]
    assert ItemAsArgument(6) == [6, 1]
    assert ItemAsArgument(None) == [0]
    assert BranchInConstructor(True, [4, 5], 6) == [4, 5]
    assert BranchInConstructor(False, [4, 5], 6) == [6]
    assert BranchInConstructor(False, [4, 5], None) == []


def test_text_is_one_item():
    '''text is not split into its characters'''
    assert TextDistinct(False, ['a'], 'USD') == ['USD']
    assert TextDistinct(True, ['a', 'a'], 'USD') == ['a']
    assert ConstantDistinct(False, ['a']) == ['USD']
    assert JoinBranch(False, ['a'], 'USD') == 'USD'
    assert JoinBranch(True, ['a', 'b'], 'USD') == 'a,b'
    assert JoinBranch(True, None, 'USD') == ''
