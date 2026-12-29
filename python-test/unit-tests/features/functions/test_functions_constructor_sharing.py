#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""changing an output that was constructed from an input or an alias"""

import pytest

from rosetta_dsl.test.functions.constructor_sharing.Items import Items
from rosetta_dsl.test.functions.constructor_sharing.functions.AddBelowConstructor import (
    AddBelowConstructor,
)
from rosetta_dsl.test.functions.constructor_sharing.functions.AddBelowConstructorWithAlias import (
    AddBelowConstructorWithAlias,
)
from rosetta_dsl.test.functions.constructor_sharing.functions.AddBelowNestedConstructor import (
    AddBelowNestedConstructor,
)
from rosetta_dsl.test.functions.constructor_sharing.functions.SetBelowConstructor import (
    SetBelowConstructor,
)


@pytest.fixture(name="before")
def fixture_before():
    """an input with two items"""
    return Items(items=[1, 2])


def test_add_below_constructor(before):
    """add changes neither the input nor another attribute that has the same value"""
    result = AddBelowConstructor(before=before)
    assert result.main.items == [1, 2, 5]
    assert result.others[0].items == [1, 2]
    assert result.size == 2
    assert before.items == [1, 2]


def test_add_below_nested_constructor(before):
    """the input can be at any depth of the constructed object"""
    result = AddBelowNestedConstructor(before=before)
    assert result.child.child.items == [1, 2, 5]
    assert before.items == [1, 2]


def test_add_below_constructor_with_alias(before):
    """add does not change the value of an alias"""
    result = AddBelowConstructorWithAlias(before=before)
    assert result.main.items == [1, 2, 5]
    assert result.size == 2
    assert before.items == [1, 2]


def test_set_below_constructor(before):
    """set on a path below the input does not change the input"""
    assert SetBelowConstructor(before=before).main.items == [9]
    assert before.items == [1, 2]
