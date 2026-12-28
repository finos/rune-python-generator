#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''and and or treat an absent operand as false, as in Java; the result is absent only if both are'''
import pytest

from rune.runtime.conditions import ConditionViolationError
from rosetta_dsl.test.expressions.logical_operation.EitherFlag import EitherFlag
from rosetta_dsl.test.expressions.logical_operation.FlagFirst import FlagFirst
from rosetta_dsl.test.expressions.logical_operation.FlagLast import FlagLast
from rosetta_dsl.test.expressions.logical_operation.functions.And import And
from rosetta_dsl.test.expressions.logical_operation.functions.AndComparison import AndComparison
from rosetta_dsl.test.expressions.logical_operation.functions.AndInClosure import AndInClosure
from rosetta_dsl.test.expressions.logical_operation.functions.Or import Or
from rosetta_dsl.test.expressions.logical_operation.functions.OrComparison import OrComparison


@pytest.mark.parametrize('left, right, both, either', [
    (True, True, True, True),
    (True, False, False, True),
    (True, None, False, True),
    (False, True, False, True),
    (False, False, False, False),
    (False, None, False, False),
    (None, True, False, True),
    (None, False, False, False),
    (None, None, None, None),
])
def test_optional_operands(left, right, both, either):
    '''both operands can be absent'''
    assert And(left, right) is both
    assert Or(left, right) is either


@pytest.mark.parametrize('flag, n, both, either', [
    (None, 1, False, True),
    (None, -1, False, False),
    (True, 1, True, True),
    (False, -1, False, False),
])
def test_one_optional_operand(flag, n, both, either):
    '''a comparison is never absent, so the result isn't either'''
    assert AndComparison(flag, n) is both
    assert OrComparison(flag, n) is either


@pytest.mark.parametrize('model', [FlagFirst, FlagLast])
@pytest.mark.parametrize('n', [1, -1])
def test_absent_flag_fails_the_condition(model, n):
    '''the order of the operands makes no difference'''
    with pytest.raises(ConditionViolationError):
        model(n=n).validate_model()


def test_condition_with_both_operands_absent_passes():
    '''a condition whose value is absent passes'''
    EitherFlag().validate_model()
    with pytest.raises(ConditionViolationError):
        EitherFlag(a=False).validate_model()


def test_in_closure():
    '''the operands can use a closure parameter'''
    assert AndInClosure([True, False], True) == [True, False]
    assert AndInClosure([True, False], None) == [False, False]
