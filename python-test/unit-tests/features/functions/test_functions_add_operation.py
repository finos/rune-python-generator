#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""add operation unit tests"""

from rosetta_dsl.test.functions.add_operation.UnitType import UnitType
from rosetta_dsl.test.functions.add_operation.Quantity import Quantity
from rosetta_dsl.test.functions.add_operation.functions.FilterQuantity import (
    FilterQuantity,
)
from rosetta_dsl.test.functions.add_operation.Colour import Colour
from rosetta_dsl.test.functions.add_operation.functions.AddEnum import AddEnum
from rosetta_dsl.test.functions.add_operation.functions.AddEnumList import (
    AddEnumList,
)


def test_add_operation():
    """Test add operation"""
    fx_eur = UnitType(currency="EUR")
    fx_jpy = UnitType(currency="JPY")
    fx_usd = UnitType(currency="USD")
    list_of_quantities = [
        Quantity(unit=fx_eur),
        Quantity(unit=fx_jpy),
        Quantity(unit=fx_usd),
    ]
    fq = FilterQuantity(quantities=list_of_quantities, unit=fx_jpy)
    assert len(fq) == 1
    assert fq[0].unit.currency == "JPY"


def test_add_single_enum_value():
    """add of a single enum value appends it to the list"""
    assert AddEnum(colour=Colour.RED) == [Colour.RED]


def test_add_enum_list():
    """add of a list of enum values extends the list"""
    assert AddEnumList(colourList=[Colour.RED, Colour.BLUE]) == [
        Colour.RED,
        Colour.BLUE,
    ]
