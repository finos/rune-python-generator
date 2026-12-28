#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''distinct keeps the first of each equal item in the original order, as in Java (#387)'''
import time
from decimal import Decimal

import pytest

from rune.runtime.conditions import ConditionViolationError
from rosetta_dsl.test.expressions.distinct_operation.Identifier import Identifier
from rosetta_dsl.test.expressions.distinct_operation.Owner import Owner
from rosetta_dsl.test.expressions.distinct_operation.Size import Size
from rosetta_dsl.test.expressions.distinct_operation.UniqueIdentifiers import UniqueIdentifiers
from rosetta_dsl.test.expressions.distinct_operation.functions.AddDistinctNames import AddDistinctNames
from rosetta_dsl.test.expressions.distinct_operation.functions.CountDistinct import CountDistinct
from rosetta_dsl.test.expressions.distinct_operation.functions.DistinctIdentifiers import DistinctIdentifiers
from rosetta_dsl.test.expressions.distinct_operation.functions.DistinctNumbers import DistinctNumbers
from rosetta_dsl.test.expressions.distinct_operation.functions.DistinctOwned import DistinctOwned
from rosetta_dsl.test.expressions.distinct_operation.functions.DistinctSizes import DistinctSizes
from rosetta_dsl.test.expressions.distinct_operation.functions.LastDistinctName import LastDistinctName
from rosetta_dsl.test.expressions.distinct_operation.functions.SetDistinctNames import SetDistinctNames


def identifiers(*values):
    '''one Identifier for each value'''
    return [Identifier(value=value) for value in values]


@pytest.mark.parametrize('function', [AddDistinctNames, SetDistinctNames])
@pytest.mark.parametrize('names, expected', [
    (['c', 'a', 'b', 'a'], ['c', 'a', 'b']),
    (['b', 'b'], ['b']),
    ([], []),
])
def test_names(function, names, expected):
    '''the result is a list of the items, in order, whether it is added or set'''
    assert function(names) == expected


def test_position_after_distinct():
    '''an operator that depends on the order can follow distinct'''
    assert LastDistinctName(['c', 'a', 'b', 'a']) == 'b'


def test_numbers():
    '''numbers are compared by value, ignoring precision'''
    assert DistinctNumbers([Decimal('1.0'), Decimal('2'), Decimal('1.00')]) == [1, 2]


def test_enums():
    '''enum values'''
    assert DistinctSizes([Size.LARGE, Size.SMALL, Size.LARGE]) == [Size.LARGE, Size.SMALL]


def test_count_objects():
    '''objects are compared by their content'''
    assert CountDistinct(identifiers('a', 'a', 'b')) == 2
    assert CountDistinct([]) == 0


def test_objects():
    '''objects are returned in order'''
    assert DistinctIdentifiers(identifiers('b', 'a', 'b')) == identifiers('b', 'a')


def test_objects_with_different_parents():
    '''equal objects held by different objects are duplicates'''
    owners = [Owner(identifier=item) for item in identifiers('b', 'a', 'b')]
    assert DistinctOwned(owners) == identifiers('b', 'a')


def test_type_condition():
    '''distinct on objects in a type condition'''
    UniqueIdentifiers(identifiers=identifiers('a', 'b', 'a')).validate_model()
    with pytest.raises(ConditionViolationError):
        UniqueIdentifiers(identifiers=identifiers('a', 'a')).validate_model()


def test_long_list():
    '''the time for a list of simple values grows with its length, not its square'''
    names = [str(i) for i in range(50000)]
    start = time.perf_counter()
    assert len(SetDistinctNames(names + names)) == 50000
    assert time.perf_counter() - start < 5
