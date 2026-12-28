#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""set on a nested path unit tests"""

from rosetta_dsl.test.functions.set_path.Inner import Inner
from rosetta_dsl.test.functions.set_path.Basket import Basket
from rosetta_dsl.test.functions.set_path.Outer import Outer
from rosetta_dsl.test.functions.set_path.functions.AddAttributeAfterCopy import (
    AddAttributeAfterCopy,
)
from rosetta_dsl.test.functions.set_path.functions.AddOnlyAfterCopy import (
    AddOnlyAfterCopy,
)
from rosetta_dsl.test.functions.set_path.functions.SetPathOnFreshOutput import (
    SetPathOnFreshOutput,
)
from rosetta_dsl.test.functions.set_path.functions.SetPathAfterCopy import (
    SetPathAfterCopy,
)
from rosetta_dsl.test.functions.set_path.functions.SetPathAfterConstructor import (
    SetPathAfterConstructor,
)
from rosetta_dsl.test.functions.set_path.functions.AddPathAfterCopy import (
    AddPathAfterCopy,
)


def test_set_path_on_fresh_output():
    """set on a nested path of an unassigned output creates the path"""
    result = SetPathOnFreshOutput(v=5)
    assert result.inner.c == 5


def test_set_path_after_copy_with_object_present():
    """set on a nested path changes an object that the copy holds"""
    before = Outer(inner=Inner(c=1, d=2), tag=3)
    result = SetPathAfterCopy(before=before, v=5)
    assert result.inner.c == 5
    assert result.inner.d == 2
    assert result.tag == 3


def test_set_path_after_copy_with_object_absent():
    """set on a nested path creates an object that the copy lacks"""
    result = SetPathAfterCopy(before=Outer(tag=3), v=5)
    assert result.inner.c == 5
    assert result.tag == 3


def test_set_path_after_copy_of_absent_input():
    """set on a nested path after copying an absent input creates the path"""
    result = SetPathAfterCopy(before=None, v=5)
    assert result.inner.c == 5
    assert result.tag is None


def test_set_path_after_copy_leaves_input_unchanged():
    """set on a nested path does not change the copied input"""
    before = Outer(tag=3)
    SetPathAfterCopy(before=before, v=5)
    assert before.inner is None


def test_set_path_after_constructor():
    """set on a nested path creates an object that the constructor left absent"""
    result = SetPathAfterConstructor(v=5)
    assert result.inner.c == 5
    assert result.tag == 1


def test_add_path_after_copy_with_object_absent():
    """add on a nested path creates the object and the list"""
    result = AddPathAfterCopy(before=Outer(tag=3), v=5)
    assert result.inner.c == 5
    assert result.inner.items == [5]
    assert result.tag == 3


def test_add_path_after_copy_of_absent_input():
    """add creates the object and the list when the copied input is absent"""
    result = AddPathAfterCopy(before=None, v=5)
    assert result.inner.items == [5]
    assert result.inner.c == 5


def test_add_attribute_after_copy():
    """add to an attribute of the output, after a copy of an absent, empty or filled input"""
    assert AddAttributeAfterCopy(before=None, v=5).numbers == [5]
    assert AddAttributeAfterCopy(before=Basket(), v=5).numbers == [5]
    before = Basket(numbers=[1])
    assert AddAttributeAfterCopy(before=before, v=5).numbers == [1, 5]
    assert before.numbers == [1]


def test_add_path_after_copy_keeps_items():
    """add keeps the items the copied input has"""
    before = Outer(inner=Inner(c=1, items=[1]))
    assert AddOnlyAfterCopy(before=before, v=5).inner.items == [1, 5]
    assert before.inner.items == [1]
