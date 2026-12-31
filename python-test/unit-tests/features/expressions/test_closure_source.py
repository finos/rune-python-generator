#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''inside a closure, the name of the list it iterates over still means the list'''
import pytest

from rune.runtime.conditions import ConditionViolationError
from rosetta_dsl.test.expressions.closure_source.Numbers import Numbers
from rosetta_dsl.test.expressions.closure_source.Quantity import Quantity
from rosetta_dsl.test.expressions.closure_source.functions.ExtractNamed import ExtractNamed
from rosetta_dsl.test.expressions.closure_source.functions.FilterAllUnits import FilterAllUnits
from rosetta_dsl.test.expressions.closure_source.functions.FilterImplicit import FilterImplicit
from rosetta_dsl.test.expressions.closure_source.functions.FilterNamed import FilterNamed
from rosetta_dsl.test.expressions.closure_source.functions.MaxNamed import MaxNamed
from rosetta_dsl.test.expressions.closure_source.functions.MinNamed import MinNamed
from rosetta_dsl.test.expressions.closure_source.functions.ReduceNamed import ReduceNamed
from rosetta_dsl.test.expressions.closure_source.functions.SortNamed import SortNamed


@pytest.mark.parametrize('function', [FilterNamed, FilterImplicit])
def test_filter(function):
    '''the count is of the list, not of the item'''
    assert function([1, -1, 2], 2) == [1, 2]
    assert function([1, -1, 2], 3) == []


def test_extract():
    '''each item gives the size of the list'''
    assert ExtractNamed([4, 5]) == [2, 2]


def test_sort_max_min():
    '''the key can use the list'''
    assert SortNamed([1, 2]) == [1, 2]
    assert SortNamed([1, 2, 3]) == [3, 2, 1]
    assert MaxNamed([1, 2]) == 2
    assert MaxNamed([1, 2, 3]) == 1
    assert MinNamed([1, 2]) == 1
    assert MinNamed([1, 2, 3]) == 3


def test_reduce():
    '''the size of the list is added at each step'''
    assert ReduceNamed([1, 2, 3]) == 12


def test_type_condition():
    '''the list is an attribute of the type'''
    Numbers(values=[1, 2]).validate_model()
    with pytest.raises(ConditionViolationError):
        Numbers(values=[1]).validate_model()


def test_path_from_the_list():
    '''a path that starts at the list covers all of its items'''
    usd, eur = Quantity(value=1, unit='USD'), Quantity(value=2, unit='EUR')
    assert FilterAllUnits([usd, usd], 'USD') == [usd, usd]
    assert FilterAllUnits([usd, eur], 'USD') == []
