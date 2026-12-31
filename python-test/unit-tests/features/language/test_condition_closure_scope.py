#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""In a type condition, a closure with a named parameter reads the type's
attributes from the object being validated, not from the closure parameter."""

import pytest

from rune.runtime.conditions import ConditionViolationError

from rosetta_dsl.test.conditions.closure_scope.ScopeItem import ScopeItem
from rosetta_dsl.test.conditions.closure_scope.FilterScope import FilterScope
from rosetta_dsl.test.conditions.closure_scope.ExtractScope import ExtractScope


def _items(*values):
    return [ScopeItem(value=v) for v in values]


def test_filter_reads_type_attribute():
    """filter i [i -> value = target] compares with the object's target"""
    FilterScope(items=_items(1, 2), target=1).validate_model()


def test_filter_fails_when_no_item_matches():
    """the condition still fails when no item matches the target"""
    with pytest.raises(ConditionViolationError):
        FilterScope(items=_items(1, 2), target=3).validate_model()


def test_extract_reads_type_attribute():
    """extract i [i -> value = target] compares with the object's target"""
    ExtractScope(items=_items(1, 2), target=2).validate_model()


def test_extract_fails_when_no_item_matches():
    """the condition still fails when no item matches the target"""
    with pytest.raises(ConditionViolationError):
        ExtractScope(items=_items(1, 2), target=3).validate_model()
