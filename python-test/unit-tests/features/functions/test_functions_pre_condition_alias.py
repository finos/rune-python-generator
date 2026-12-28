#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""pre-conditions that use an alias unit tests"""

from decimal import Decimal

import pytest
from rune.runtime.conditions import ConditionViolationError
from rosetta_dsl.test.functions.pre_condition_alias.functions.PreConditionGuardsAlias import (
    PreConditionGuardsAlias,
)
from rosetta_dsl.test.functions.pre_condition_alias.functions.PreConditionAliasExists import (
    PreConditionAliasExists,
)
from rosetta_dsl.test.functions.pre_condition_alias.functions.PreConditionAliasCompared import (
    PreConditionAliasCompared,
)
from rosetta_dsl.test.functions.pre_condition_alias.functions.PreConditionAliasAbsent import (
    PreConditionAliasAbsent,
)
from rosetta_dsl.test.functions.pre_condition_alias.functions.PreConditionAliasChained import (
    PreConditionAliasChained,
)
from rosetta_dsl.test.functions.pre_condition_alias.functions.PreConditionInlined import (
    PreConditionInlined,
)
from rosetta_dsl.test.functions.pre_condition_alias.functions.PreConditionAliasAlone import (
    PreConditionAliasAlone,
)


def test_pre_condition_sees_alias_value():
    """a pre-condition that tests an alias for existence sees its value"""
    assert PreConditionAliasExists(a=2) == 2


def test_pre_condition_on_absent_alias_fails_as_condition():
    """a pre-condition that tests an alias for existence fails when the alias is absent"""
    with pytest.raises(ConditionViolationError):
        PreConditionAliasExists(a=None)


def test_pre_condition_compares_alias_value():
    """a pre-condition that compares an alias sees its value"""
    assert PreConditionAliasCompared(a=2) == 4


def test_pre_condition_compares_alias_value_and_rejects():
    """a pre-condition that compares an alias rejects an input that fails it"""
    with pytest.raises(ConditionViolationError):
        PreConditionAliasCompared(a=-1)


def test_pre_condition_alias_is_absent_rejects_present_value():
    """a pre-condition that requires an absent alias fails when the alias has a value"""
    with pytest.raises(ConditionViolationError):
        PreConditionAliasAbsent(a=2)


def test_pre_condition_alias_is_absent_accepts_absent_value():
    """a pre-condition that requires an absent alias passes when the alias is absent"""
    assert PreConditionAliasAbsent(a=None) == 1


def test_pre_condition_sees_alias_that_uses_another_alias():
    """a pre-condition sees an alias whose expression uses another alias"""
    assert PreConditionAliasChained(a=2) == 8


def test_pre_condition_that_is_only_an_alias():
    """a pre-condition whose whole expression is an alias sees its value"""
    assert PreConditionAliasAlone(a=2) == 2
    with pytest.raises(ConditionViolationError):
        PreConditionAliasAlone(a=-1)


def test_pre_condition_without_alias():
    """a pre-condition that writes the expression out, as a control"""
    assert PreConditionInlined(a=2) == 4


def test_pre_condition_runs_before_alias_of_a_later_one():
    """a pre-condition is checked before an alias that only a later one uses is evaluated"""
    with pytest.raises(ConditionViolationError, match="NotZero"):
        PreConditionGuardsAlias(x=0)


def test_later_pre_conditions_use_the_alias():
    """every pre-condition is checked"""
    assert PreConditionGuardsAlias(x=1) == 1
    with pytest.raises(ConditionViolationError, match="SmallReciprocal"):
        PreConditionGuardsAlias(x=Decimal("0.01"))
    with pytest.raises(ConditionViolationError, match="LargeReciprocal"):
        PreConditionGuardsAlias(x=-1)
