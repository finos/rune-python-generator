#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''An alias stands for its expression: it is evaluated only where it is used'''
from decimal import Decimal

import pytest

from rune.runtime.conditions import ConditionViolationError
from rosetta_dsl.test.functions.alias_evaluation.functions.AddedToAfterSet import AddedToAfterSet
from rosetta_dsl.test.functions.alias_evaluation.functions.DeclaredLater import DeclaredLater
from rosetta_dsl.test.functions.alias_evaluation.functions.GuardedInCondition import GuardedInCondition
from rosetta_dsl.test.functions.alias_evaluation.functions.GuardedInPostCondition import GuardedInPostCondition
from rosetta_dsl.test.functions.alias_evaluation.functions.GuardedInResult import GuardedInResult
from rosetta_dsl.test.functions.alias_evaluation.functions.InClosure import InClosure
from rosetta_dsl.test.functions.alias_evaluation.functions.NotUsed import NotUsed
from rosetta_dsl.test.functions.alias_evaluation.functions.OfTheOutput import OfTheOutput


def test_guarded_alias_is_not_evaluated():
    '''a guard in the same expression stops the alias from dividing by zero'''
    assert GuardedInCondition(Decimal(0)) == 0
    assert GuardedInResult(Decimal(0)) is None
    assert GuardedInPostCondition(Decimal(0)) == 0


def test_guarded_alias_is_evaluated_when_the_guard_passes():
    '''the alias has its value where it is used'''
    assert GuardedInCondition(Decimal(2)) == 2
    assert GuardedInResult(Decimal(2)) == Decimal('0.5')
    assert GuardedInPostCondition(Decimal(2)) == 2
    with pytest.raises(ConditionViolationError):
        GuardedInCondition(Decimal('0.01'))
    with pytest.raises(ConditionViolationError):
        GuardedInPostCondition(Decimal('0.01'))


def test_alias_that_is_not_used():
    '''an alias that nothing uses is not evaluated'''
    assert NotUsed(Decimal(0)) == 0


def test_alias_that_uses_a_later_alias():
    '''the order of the declarations makes no difference'''
    assert DeclaredLater(Decimal(1)) == 4
    with pytest.raises(ConditionViolationError):
        DeclaredLater(Decimal(-2))


def test_alias_in_a_closure():
    '''a closure can use an alias'''
    assert InClosure([1, 2]) == [3, 4]


def test_alias_of_the_output():
    '''an alias of the output gives its value at that point'''
    assert OfTheOutput([7]) == [7, 101, 102]


def test_adding_to_the_output_does_not_change_an_alias():
    '''the output set from an alias is a separate list'''
    values = [1, 2]
    assert AddedToAfterSet(values) == [1, 2, 5, 1, 2]
    assert values == [1, 2]
