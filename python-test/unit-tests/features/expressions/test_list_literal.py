#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""List literal unit tests: an element that is a list contributes its items"""

from rosetta_dsl.test.expressions.list_literal.Item import Item
from rosetta_dsl.test.expressions.list_literal.Named import Named
from rosetta_dsl.test.expressions.list_literal.NamedOrNumbered import NamedOrNumbered
from rosetta_dsl.test.expressions.list_literal.Numbered import Numbered
from rosetta_dsl.test.expressions.list_literal.functions.BranchAndItem import BranchAndItem
from rosetta_dsl.test.expressions.list_literal.functions.NarrowedItems import NarrowedItems
from rosetta_dsl.test.expressions.list_literal.functions.TextBranchAndItem import TextBranchAndItem
from rosetta_dsl.test.expressions.list_literal.functions.ListAndItem import (
    ListAndItem,
)
from rosetta_dsl.test.expressions.list_literal.functions.TwoLists import TwoLists
from rosetta_dsl.test.expressions.list_literal.functions.AddLiteral import (
    AddLiteral,
)
from rosetta_dsl.test.expressions.list_literal.functions.CountLiteral import (
    CountLiteral,
)
from rosetta_dsl.test.expressions.list_literal.functions.ContainsLiteral import (
    ContainsLiteral,
)
from rosetta_dsl.test.expressions.list_literal.functions.SumLiteral import (
    SumLiteral,
)
from rosetta_dsl.test.expressions.list_literal.functions.AttrLiteral import (
    AttrLiteral,
)
from rosetta_dsl.test.expressions.list_literal.functions.ObjectLiteral import (
    ObjectLiteral,
)
from rosetta_dsl.test.expressions.list_literal.functions.OptionalItemAndItem import (
    OptionalItemAndItem,
)
from rosetta_dsl.test.expressions.list_literal.functions.CountOptionalItemAndItem import (
    CountOptionalItemAndItem,
)


def test_list_and_item():
    """[xs, x] is flat"""
    assert ListAndItem(xs=[1, 2], x=3) == [1, 2, 3]


def test_empty_list_and_item():
    """an empty list contributes no items"""
    assert ListAndItem(xs=[], x=3) == [3]


def test_absent_list_and_item():
    """an absent list contributes no items"""
    assert ListAndItem(xs=None, x=3) == [3]


def test_two_lists():
    """[xs, ys] is flat"""
    assert TwoLists(xs=[1, 2], ys=[3, 4]) == [1, 2, 3, 4]


def test_add_literal():
    """add of a list literal adds its items"""
    assert AddLiteral(xs=[1, 2], x=3) == [1, 2, 3]


def test_count_literal():
    """count of a list literal counts its items"""
    assert CountLiteral(xs=[1, 2], x=3) == 3


def test_contains_literal():
    """contains finds an item of a list literal"""
    assert ContainsLiteral(xs=[1, 2], x=4) is False
    assert ContainsLiteral(xs=[1, 3], x=4) is True


def test_sum_literal():
    """sum of a list literal adds its items"""
    assert SumLiteral(xs=[1, 2], x=3) == 6


def test_attr_literal():
    """a list literal assigned to a list attribute is flat"""
    assert AttrLiteral(xs=[1, 2], x=3).items == [1, 2, 3]


def test_object_literal():
    """extract over a list literal of objects runs on each object"""
    result = ObjectLiteral(xs=[Item(value=1), Item(value=2)], x=Item(value=3))
    assert result == [1, 2, 3]


def test_absent_item_and_item():
    """an absent single element contributes no item, as in Java"""
    assert OptionalItemAndItem(a=None, x=3) == [3]
    assert OptionalItemAndItem(a=1, x=3) == [1, 3]


def test_count_absent_item_and_item():
    """count does not include an absent single element"""
    assert CountOptionalItemAndItem(a=None, x=3) == 1


def test_branch_that_is_a_list_or_an_item():
    """an element that is a list in one branch and a single value in the other"""
    assert BranchAndItem(True, [1, 2], 3) == [1, 2, 9]
    assert BranchAndItem(False, [1, 2], 3) == [3, 9]
    assert BranchAndItem(False, [1, 2], 0) == [0, 9]
    assert BranchAndItem(False, [1, 2], None) == [9]
    assert BranchAndItem(True, None, 3) == [9]


def test_text_branch_is_not_split():
    """a single text value is one item"""
    assert TextBranchAndItem(False, ["a"], "xy") == ["xy", "z"]
    assert TextBranchAndItem(True, ["ab", "c"], "xy") == ["ab", "c", "z"]


def test_narrowed_items():
    """an element can use as; one that doesn't match adds nothing"""
    named = NamedOrNumbered(Named=Named(name="a"))
    numbered = NamedOrNumbered(Numbered=Numbered(number=1))
    assert NarrowedItems(named, numbered) == [Named(name="a")]
    assert NarrowedItems(numbered, numbered) in (None, [])
