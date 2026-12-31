#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''An output with several values is always a list, and is separate from what it was set from'''
import pytest

from rosetta_dsl.test.functions.list_output.Box import Box
from rosetta_dsl.test.functions.list_output.functions.AddDistinct import AddDistinct
from rosetta_dsl.test.functions.list_output.functions.AddInput import AddInput
from rosetta_dsl.test.functions.list_output.functions.AddItemsUsingOutput import AddItemsUsingOutput
from rosetta_dsl.test.functions.list_output.functions.AddToCopiedAttribute import AddToCopiedAttribute
from rosetta_dsl.test.functions.list_output.functions.AddToCopiedPath import AddToCopiedPath
from rosetta_dsl.test.functions.list_output.functions.AddTwice import AddTwice
from rosetta_dsl.test.functions.list_output.functions.AddWithoutElse import AddWithoutElse
from rosetta_dsl.test.functions.list_output.functions.PostConditionUsesOutput import PostConditionUsesOutput
from rosetta_dsl.test.functions.list_output.functions.SetDistinct import SetDistinct
from rosetta_dsl.test.functions.list_output.functions.SetInput import SetInput
from rosetta_dsl.test.functions.list_output.functions.SetWithoutElse import SetWithoutElse
from rosetta_dsl.test.functions.list_output.functions.SetWithoutElseThenAdd import SetWithoutElseThenAdd


@pytest.mark.parametrize('function', [SetInput, SetDistinct, AddInput, AddDistinct])
@pytest.mark.parametrize('values', [None, []])
def test_nothing_to_return(function, values):
    '''an absent input and an empty one both give an empty list'''
    assert function(values) == []


def test_conditional_without_else():
    '''a conditional that gives nothing leaves the output empty, and it can be added to'''
    assert SetWithoutElse(False, [1]) == []
    assert SetWithoutElse(True, [1]) == [1]
    assert SetWithoutElseThenAdd(False, [1]) == [5]
    assert SetWithoutElseThenAdd(True, [1]) == [1, 5]
    assert AddWithoutElse(False, [1]) == []


def test_adding_to_the_output_does_not_change_the_input():
    '''the second add uses the values as they were passed'''
    values = [1, 2]
    assert AddTwice(values) == [1, 2, 5, 1, 2]
    assert AddTwice(None) == [5]
    assert values == [1, 2]


def test_adding_to_a_copied_object_does_not_change_the_original():
    '''the size is that of the object that was passed'''
    before = Box(items=[1, 2], inner=Box(items=[3]))
    result = AddToCopiedAttribute(before)
    assert (result.items, result.size) == ([1, 2, 5], 2)
    result = AddToCopiedPath(before)
    assert (result.inner.items, result.size) == ([3, 5], 1)
    assert (before.items, before.inner.items) == ([1, 2], [3])


def test_closure_uses_the_output():
    '''inside a closure, the name of the output still means the output'''
    assert AddItemsUsingOutput([1, 5]) == [1, 5, 1]
    assert PostConditionUsesOutput([1, 2]) == [2, 3]
