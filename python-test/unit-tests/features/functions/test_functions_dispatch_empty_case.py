#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''A dispatch case with no body is an ordinary case with a native implementation'''
import pytest

from rune.runtime.native_registry import rune_deregister_native, rune_register_native

from rosetta_dsl.test.functions.dispatch_empty_case.DayCountFractionEnum import (
    DayCountFractionEnum)
from rosetta_dsl.test.functions.dispatch_empty_case.functions.DayCountBasis import DayCountBasis

ACT_ACT_NATIVE_NAME = 'rosetta_dsl.test.functions.dispatch_empty_case.functions.DayCountBasis_ACT_ACT'


def test_cases_with_a_body():
    '''the cases with a body are unchanged'''
    assert DayCountBasis(DayCountFractionEnum.ACT_360, None) == 360
    assert DayCountBasis(DayCountFractionEnum.ACT_365, None) == 365


def test_empty_case_without_implementation():
    '''the empty case asks for a native implementation'''
    with pytest.raises(NotImplementedError, match=ACT_ACT_NATIVE_NAME):
        DayCountBasis(DayCountFractionEnum.ACT_ACT, 2024)


def test_empty_case_with_registered_implementation():
    '''the empty case runs the registered implementation with the main function's inputs'''
    rune_register_native(ACT_ACT_NATIVE_NAME, lambda dcf, year: 366 if year % 4 == 0 else 365)
    try:
        assert DayCountBasis(DayCountFractionEnum.ACT_ACT, 2024) == 366
        assert DayCountBasis(DayCountFractionEnum.ACT_ACT, 2023) == 365
    finally:
        rune_deregister_native(ACT_ACT_NATIVE_NAME)
