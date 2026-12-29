#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''a date, dateTime or zonedDateTime can be constructed from its parts, as in Java (#385)'''
from datetime import date, datetime, time, timedelta, timezone

import pytest
from rune.runtime.base_data_class import BaseDataClass

from rosetta_dsl.test.expressions.record_constructor.Event import Event
from rosetta_dsl.test.expressions.record_constructor.functions.FirstOfMonth import FirstOfMonth
from rosetta_dsl.test.expressions.record_constructor.functions.MakeDate import MakeDate
from rosetta_dsl.test.expressions.record_constructor.functions.MakeDateTime import MakeDateTime
from rosetta_dsl.test.expressions.record_constructor.functions.MakeDates import MakeDates
from rosetta_dsl.test.expressions.record_constructor.functions.MakeSchedule import MakeSchedule
from rosetta_dsl.test.expressions.record_constructor.functions.MakeUtc import MakeUtc
from rosetta_dsl.test.expressions.record_constructor.functions.MakeZoned import MakeZoned
from rosetta_dsl.test.expressions.record_constructor.functions.MakeZonedDates import MakeZonedDates
from rosetta_dsl.test.expressions.record_constructor.functions.YearStarts import YearStarts
from rosetta_dsl.test.expressions.record_constructor.functions.ZonedStarts import ZonedStarts

DAY = date(2027, 1, 15)
SUMMER_DAY = date(2027, 7, 15)
TIME = time(10, 30, 15, 250000)


def test_date():
    '''a date is built from its year, month and day'''
    assert MakeDate(2027, 2, 3) == date(2027, 2, 3)
    assert FirstOfMonth(DAY) == date(2027, 1, 1)


def test_invalid_date():
    '''a date that doesn't exist is an error'''
    with pytest.raises(ValueError):
        MakeDate(2027, 2, 30)


def test_date_time():
    '''a dateTime has no timezone'''
    result = MakeDateTime(DAY, TIME)
    assert result == datetime(2027, 1, 15, 10, 30, 15, 250000)
    assert result.tzinfo is None


def test_zoned_date_time_utc():
    '''the example in the issue'''
    result = MakeUtc(date(2027, 1, 1), time(0, 0))
    assert result == datetime(2027, 1, 1, tzinfo=timezone.utc)
    assert result.utcoffset() == timedelta(0)


@pytest.mark.parametrize('day, zone, minutes', [
    (DAY, 'Z', 0), (DAY, 'UTC', 0), (DAY, 'GMT', 0), (DAY, 'UT', 0),
    (DAY, '+2', 120), (DAY, '+02', 120), (DAY, '+02:00', 120), (DAY, '-05:30', -330),
    (DAY, '+0530', 330), (DAY, '+02:00:00', 120), (DAY, 'UTC+01:00', 60), (DAY, 'GMT-5', -300),
    (DAY, 'Europe/Paris', 60), (SUMMER_DAY, 'Europe/Paris', 120),
    (DAY, 'CET', 60), (DAY, 'Etc/GMT+5', -300), (DAY, 'America/Port-au-Prince', -300),
    (DAY, '+18:00', 1080), (DAY, '-18', -1080), (DAY, '+17:59', 1079),
])
def test_zoned_date_time_zones(day, zone, minutes):
    '''every form of timezone that Java's ZoneId.of accepts'''
    result = MakeZoned(day, TIME, zone)
    assert result.replace(tzinfo=None) == datetime.combine(day, TIME)
    assert result.utcoffset() == timedelta(minutes=minutes)


@pytest.mark.parametrize('zone', [
    'Nowhere/City', 'abc', '+25:00', '+530', '', '+01:60', '+18:01', '-18:00:01', '+19', '+02:0000'
])
def test_unknown_zone_is_an_error(zone):
    '''an unknown timezone is an error, not a value without a timezone'''
    with pytest.raises(Exception) as error:
        MakeZoned(DAY, TIME, zone)
    assert not isinstance(error.value, NameError)


@pytest.mark.parametrize('day, expected, hours', [
    (date(2026, 3, 29), time(3, 30), 2),
    (date(2026, 10, 25), time(2, 30), 2),
    (date(2026, 10, 26), time(2, 30), 1),
])
def test_daylight_saving_changes(day, expected, hours):
    '''as in Java, a skipped local time moves forward, and a repeated one is the first'''
    result = MakeZoned(day, time(2, 30), 'Europe/Paris')
    assert result.replace(tzinfo=None) == datetime.combine(day, expected)
    assert result.utcoffset() == timedelta(hours=hours)


def test_zoned_date_times_in_a_list():
    '''a zonedDateTime can be constructed in a list literal and in a closure'''
    paris = MakeZoned(DAY, TIME, 'Europe/Paris')
    assert MakeZonedDates(DAY, TIME, 'Europe/Paris') == [paris, MakeUtc(DAY, TIME)]
    assert MakeZonedDates(DAY, TIME, None) == [MakeUtc(DAY, TIME)]
    assert ZonedStarts([DAY], TIME, 'Europe/Paris') == [paris]


def test_absent_part_gives_an_absent_result():
    '''as in Java, a record is absent when any of its parts is'''
    assert MakeDate(None, 1, 1) is None
    assert MakeDate(2027, 1, None) is None
    assert MakeDateTime(DAY, None) is None
    assert MakeDateTime(None, TIME) is None
    assert MakeZoned(None, TIME, 'Z') is None
    assert MakeZoned(DAY, None, 'Z') is None
    assert MakeZoned(DAY, TIME, None) is None


def test_dates_in_a_list():
    '''an absent record adds nothing to a list'''
    assert MakeDates(2026) == [date(2026, 1, 2), date(2027, 3, 4)]
    assert MakeDates(None) == [date(2027, 3, 4)]


def test_date_in_a_closure():
    '''a record can use the parameter of a closure'''
    assert YearStarts([2026, 2027]) == [date(2026, 1, 1), date(2027, 1, 1)]


def test_date_in_a_type_condition():
    '''a condition can construct a date'''
    Event(on=DAY).validate_model()
    with pytest.raises(Exception, match='After2020'):
        Event(on=date(2020, 1, 1)).validate_model()


@pytest.mark.parametrize('zone, zoned', [
    ('Z', '"zoned":"2027-07-15T10:30:15Z"'),
    ('+02:00', '"zoned":"2027-07-15T10:30:15+02:00"'),
    ('Europe/Paris', '"zoned":"2027-07-15T10:30:15+02:00"'),
])
def test_constructed_records_round_trip(zone, zoned):
    '''constructed values are serialized, and are equal when read back'''
    schedule = MakeSchedule(SUMMER_DAY, time(10, 30, 15), zone)
    json = schedule.rune_serialize()
    assert '"day":"2027-07-01"' in json
    assert '"local":"2027-07-15T10:30:15"' in json
    assert zoned in json
    assert BaseDataClass.rune_deserialize(json) == schedule


def test_absent_constructed_record_round_trip():
    '''an absent record is left out of the JSON'''
    schedule = MakeSchedule(SUMMER_DAY, time(10, 30, 15), None)
    json = schedule.rune_serialize()
    assert '"zoned"' not in json
    assert BaseDataClass.rune_deserialize(json) == schedule
