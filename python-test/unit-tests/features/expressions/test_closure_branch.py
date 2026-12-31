#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''the branches of an if or a switch inside a closure can use the closure's parameter (#382, #383)'''
import importlib

import pytest

from rosetta_dsl.test.expressions.closure_branch.Account import Account
from rosetta_dsl.test.expressions.closure_branch.Asset import Asset
from rosetta_dsl.test.expressions.closure_branch.Bond import Bond
from rosetta_dsl.test.expressions.closure_branch.Cash import Cash
from rosetta_dsl.test.expressions.closure_branch.Dog import Dog
from rosetta_dsl.test.expressions.closure_branch.Holding import Holding
from rosetta_dsl.test.expressions.closure_branch.IfInCondition import IfInCondition
from rosetta_dsl.test.expressions.closure_branch.Kind import Kind
from rosetta_dsl.test.expressions.closure_branch.Position import Position
from rosetta_dsl.test.expressions.closure_branch.SwitchInCondition import SwitchInCondition

NAMESPACE = 'rosetta_dsl.test.expressions.closure_branch.functions'


def _call(name, *args):
    return getattr(importlib.import_module(f'{NAMESPACE}.{name}'), name)(*args)


def _holdings():
    return [Holding(name='a', units=3, kind=Kind.SMALL),
            Holding(name='b', units=8, kind=Kind.BIG)]


@pytest.mark.parametrize('function, expected', [
    ('IfNamed', [0, 8]),
    ('IfImplicit', [0, 8]),
    ('IfWithoutElse', [8]),
    ('IfNested', [30, 8]),
    ('IfInFilter', ['a', 'b']),
    ('IfInThen', 11),
    ('IfInSort', ['b', 'a']),
    ('IfInMax', 'a'),
    ('SwitchNamed', [3, 80]),
    ('SwitchImplicit', [3, 80]),
    ('IfInSwitchInClosure', [5, 0]),
])
def test_branch_uses_closure_parameter(function, expected):
    '''each branch sees the item that the closure is evaluated for'''
    assert _call(function, _holdings()) == expected


def test_if_in_constructor():
    '''an if can set an attribute of an object built in a closure'''
    assert [h.units for h in _call('IfInConstructor', _holdings())] == [0, 8]


def test_if_in_nested_closures():
    '''a branch sees the parameters of every enclosing closure, and the function's inputs'''
    accounts = [Account(holdings=_holdings()), Account(holdings=_holdings()[:1])]
    assert _call('IfInNestedClosures', accounts, 5) == [2, 8, 1]


def test_if_in_reduce():
    '''a branch sees both parameters of a reduce'''
    assert _call('IfInReduce', [3, 9, 4]) == 9


def test_if_in_closure_in_type_condition():
    '''a branch sees the parameter and the attributes of the type being validated'''
    IfInCondition(limit=5, holdings=_holdings()).validate_model()
    with pytest.raises(Exception, match='AllWithinLimit'):
        IfInCondition(limit=2, holdings=_holdings()).validate_model()


def test_switch_in_closure_in_type_condition():
    '''item is the closure's item, not the object being validated, which also has a name'''
    valid = [Holding(name='a', units=3), Holding(name='b', units=0)]
    SwitchInCondition(name='x', holdings=valid).validate_model()
    with pytest.raises(Exception, match='OnlyAHasUnits'):
        SwitchInCondition(name='x', holdings=_holdings()).validate_model()


def test_switch_in_case_of_type_switch():
    '''a switch inside a case on a type sees the matched value'''
    assert _call('SwitchInTypeCase', Dog(legs=4, size=Kind.SMALL, weight=7)) == 7
    assert _call('SwitchInTypeCase', Dog(legs=4, size=Kind.BIG, weight=7)) == 70


def test_choice_switch_in_closure():
    '''a switch on a choice sees the closure's item, and each case sees the matched option'''
    assets = [Asset(Cash=Cash(amount=3)), Asset(Bond=Bond(units=5))]
    assert _call('ChoiceSwitchImplicit', assets) == [3, 0]


def test_choice_switch_in_closure_with_named_parameter():
    '''a case sees both the matched option and the closure's parameter'''
    positions = [Position(asset=Asset(Cash=Cash(amount=3)), quantity=2),
                 Position(asset=Asset(Bond=Bond(units=5)), quantity=4)]
    assert _call('ChoiceSwitchNamed', positions) == [6, 4]
