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
from rosetta_dsl.test.functions.add_operation.Holder import Holder
from rosetta_dsl.test.functions.add_operation.functions.AddToCopy import AddToCopy
from rosetta_dsl.test.functions.add_operation.functions.AddModelToCopy import (
    AddModelToCopy,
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


def test_add_after_set_to_absent_list():
    """add after set from an input whose list is absent creates the list"""
    h0 = Holder(name="n")
    h = AddToCopy(h0=h0, x="a")
    assert h.items == ["a"]
    assert h.name == "n"
    assert h0.items is None


def test_add_after_set_to_list_with_values():
    """add after set from an input whose list has values appends to it"""
    h0 = Holder(items=["x"])
    h = AddToCopy(h0=h0, x="a")
    assert h.items == ["x", "a"]
    assert h0.items == ["x"]


def test_add_model_after_set_to_absent_list():
    """add of a model after set from an input whose list is absent creates the list"""
    h0 = Holder(name="n")
    q = Quantity(value=1)
    h = AddModelToCopy(h0=h0, q=q)
    assert [item.value for item in h.quantities] == [1]
    assert h0.quantities is None


def test_add_model_after_set_to_list_with_values():
    """add of a model after set from an input whose list has values appends to it"""
    h0 = Holder(quantities=[Quantity(value=1)])
    h = AddModelToCopy(h0=h0, q=Quantity(value=2))
    assert [item.value for item in h.quantities] == [1, 2]
    assert [item.value for item in h0.quantities] == [1]
