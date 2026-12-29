#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''Rune's library functions IsLeapYear, Min and Max give the same results as in Java (#381)'''
from datetime import date
from decimal import Decimal

import pytest

from rosetta_dsl.test.functions.library_function.Term import Term
from rosetta_dsl.test.functions.library_function.functions.Clamp import Clamp
from rosetta_dsl.test.functions.library_function.functions.Larger import Larger
from rosetta_dsl.test.functions.library_function.functions.LargerNumber import LargerNumber
from rosetta_dsl.test.functions.library_function.functions.Leap import Leap
from rosetta_dsl.test.functions.library_function.functions.LeapDate import LeapDate
from rosetta_dsl.test.functions.library_function.functions.LeapNumber import LeapNumber
from rosetta_dsl.test.functions.library_function.functions.Smaller import Smaller
from rosetta_dsl.test.functions.library_function_name.functions.UsesOwnMax import UsesOwnMax


@pytest.mark.parametrize('year, expected', [
    (2024, True), (2023, False), (1900, False), (2000, True), (0, True), (None, None)])
def test_is_leap_year(year, expected):
    '''the ISO calendar rule applies, and an absent year gives nothing'''
    assert Leap(year) is expected


@pytest.mark.parametrize('year, expected', [
    ('2024', True), ('2023', False), ('2024.9', True)])
def test_is_leap_year_of_number(year, expected):
    '''the fraction of a number is dropped, as BigDecimal.longValue does'''
    assert LeapNumber(Decimal(year)) is expected


def test_is_leap_year_of_date():
    '''the year can come from a date'''
    assert LeapDate(date(2024, 7, 1)) is True
    assert LeapDate(date(2023, 7, 1)) is False


@pytest.mark.parametrize('x, y, larger, smaller', [
    (1, 2, 2, 1), (2, 1, 2, 1), (3, 3, 3, 3),
    (None, 2, 2, 2), (1, None, 1, 1), (None, None, None, None),
    # zero is a value, not an absent one
    (0, None, 0, 0), (None, 0, 0, 0), (0, -1, 0, -1)])
def test_max_and_min(x, y, larger, smaller):
    '''an absent argument gives the other one, and nothing when both are absent'''
    assert Larger(x, y) == larger
    assert Smaller(x, y) == smaller


def test_max_of_numbers():
    '''decimal numbers follow the same rule'''
    assert LargerNumber(Decimal('1.5'), Decimal('1.25')) == Decimal('1.5')
    assert LargerNumber(None, Decimal('1.25')) == Decimal('1.25')


@pytest.mark.parametrize('args, expected', [
    ((5, 1, 3), 3), ((0, 1, 3), 1), ((None, 1, 3), 1), ((5, None, None), 5)])
def test_nested_calls(args, expected):
    '''a library function can be an argument of another'''
    assert Clamp(*args) == expected


def test_library_functions_in_type_condition():
    '''the conditions of a type can call library functions'''
    Term(year=2024, high=1).validate_model()
    with pytest.raises(Exception, match='LeapYearOnly'):
        Term(year=2023, high=1).validate_model()
    with pytest.raises(Exception, match='LargestIsPositive'):
        Term(year=2024, low=-1).validate_model()


def test_function_of_the_model_with_a_library_function_name():
    '''a model's own Max is called, not the library function'''
    assert UsesOwnMax(1, 2) == 3
