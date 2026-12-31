#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''A model can use a Python keyword as a name. The Python name then starts with rune_attr_ (#388)'''
import pytest

from rune.runtime.metadata import Reference
from rosetta_dsl.test.functions.keyword_names.AnyKind import AnyKind
from rosetta_dsl.test.functions.keyword_names.AtMostOne import AtMostOne
from rosetta_dsl.test.functions.keyword_names.Flags import Flags
from rosetta_dsl.test.functions.keyword_names.Holder import Holder
from rosetta_dsl.test.functions.keyword_names.Kind import Kind
from rosetta_dsl.test.functions.keyword_names.OnlyOne import OnlyOne
from rosetta_dsl.test.functions.keyword_names.OtherKind import OtherKind
from rosetta_dsl.test.functions.keyword_names.Outer import Outer
from rosetta_dsl.test.functions.keyword_names.Side import Side
from rosetta_dsl.test.functions.keyword_names.Target import Target
from rosetta_dsl.test.functions.keyword_names.functions.Aliases import Aliases
from rosetta_dsl.test.functions.keyword_names.functions.BuildNested import BuildNested
from rosetta_dsl.test.functions.keyword_names.functions.ByReference import ByReference
from rosetta_dsl.test.functions.keyword_names.functions.Calls import Calls
from rosetta_dsl.test.functions.keyword_names.functions.ClassInput import ClassInput
from rosetta_dsl.test.functions.keyword_names.functions.ClassOutput import ClassOutput
from rosetta_dsl.test.functions.keyword_names.functions.Closures import Closures
from rosetta_dsl.test.functions.keyword_names.functions.Construct import Construct
from rosetta_dsl.test.functions.keyword_names.functions.Dispatch import Dispatch
from rosetta_dsl.test.functions.keyword_names.functions.IsOnlyOne import IsOnlyOne
from rosetta_dsl.test.functions.keyword_names.functions.MatchInput import MatchInput
from rosetta_dsl.test.functions.keyword_names.functions.MatchOutput import MatchOutput
from rosetta_dsl.test.functions.keyword_names.functions.OnlyType import OnlyType
from rosetta_dsl.test.functions.keyword_names.functions.Read import Read
from rosetta_dsl.test.functions.keyword_names.functions.ReadType import ReadType
from rosetta_dsl.test.functions.keyword_names.functions.SetAttributes import SetAttributes
from rosetta_dsl.test.functions.keyword_names.functions.SetNested import SetNested
from rosetta_dsl.test.functions.keyword_names.functions.TypeInput import TypeInput
from rosetta_dsl.test.functions.keyword_names.functions.TypeOfAny import TypeOfAny
from rosetta_dsl.test.functions.keyword_names.functions.UnderscoreInput import UnderscoreInput


def nested_values(outer):
    '''the class and pass values of the object inside outer'''
    return outer.rune_attr_class.rune_attr_class, outer.rune_attr_class.rune_attr_pass


def test_inputs():
    '''by position or by the Python name'''
    assert ClassInput(1) == 2
    assert ClassInput(rune_attr_class=1) == 2
    assert MatchInput(1) == 2
    assert UnderscoreInput(1, 2) == 3


def test_outputs():
    '''a function can also read its output'''
    assert ClassOutput(1) == 2
    assert MatchOutput(5) == [5, 1]


def test_aliases():
    '''an alias can use another one'''
    assert Aliases(1) == 3


def test_closure_parameters():
    '''filter, extract, reduce, sort, max, min and then'''
    assert Closures([1, 2, 3]) == [2, 3] + [10, 20, 30] + [6] + [3, 2, 1] + [1] + [3] + [1, 2, 300]


def test_constructor():
    '''no value is lost'''
    result = Construct()
    assert (result.rune_attr_class, result.rune_attr_match, result.rune_attr_None) == (1, 2, 3)
    assert result.rune_attr_pass == [4, 5]


def test_read():
    '''each attribute gives its value'''
    assert Read(Construct()) == [1, 2, 3, 4, 5]


def test_set_attributes():
    '''the other attributes keep their values, and the input doesn't change'''
    flags = Construct()
    result = SetAttributes(flags)
    assert (result.rune_attr_class, result.rune_attr_match, result.rune_attr_None) == (7, 8, 3)
    assert result.rune_attr_pass == [4, 5, 9]
    assert flags == Construct()


def test_set_nested_attributes():
    '''every part of the path is a keyword'''
    outer = Outer(rune_attr_class=Flags(rune_attr_class=1, rune_attr_pass=[2]))
    assert nested_values(SetNested(outer)) == (7, [2, 9])
    assert nested_values(outer) == (1, [2])
    assert nested_values(SetNested(Outer())) == (7, [9])
    assert nested_values(SetNested(None)) == (7, [9])
    assert nested_values(BuildNested()) == (7, [8, 9])


@pytest.mark.parametrize('values, is_one, at_most_one', [
    ({}, False, True),
    ({'rune_attr_class': 1}, True, True),
    ({'rune_attr_match': 1}, True, True),
    ({'rune_attr_class': 1, 'rune_attr_match': 1}, False, False),
])
def test_one_of_and_choice(values, is_one, at_most_one):
    '''the conditions count the attributes that are set'''
    assert (not OnlyOne(**values).validate_model(raise_exc=False)) is is_one
    assert (not AtMostOne(**values).validate_model(raise_exc=False)) is at_most_one
    assert IsOnlyOne(OnlyOne(**values)) is is_one


def test_references():
    '''an attribute can hold a reference'''
    target = Target(value=1)
    by_reference = Holder(rune_attr_class=Reference(target))
    by_value = Holder(rune_attr_class=Target(value=2))
    assert not by_reference.validate_model(raise_exc=False)
    assert by_value.validate_model(raise_exc=False)
    assert len(ByReference([by_reference, by_value])) == 1


def test_dispatch():
    '''the input that chooses the function, another input and the output'''
    assert Dispatch(Side.BUY, 5) == 6
    assert Dispatch(Side.SELL, 5) == 4


def test_calls():
    '''a function calls others whose inputs are keywords'''
    assert Calls(1) == 3


def test_names_that_are_also_rune_keywords():
    '''a model writes these with ^; type is a Python keyword only from Python 3.12'''
    kind = TypeInput(1, 2)
    assert (kind.rune_attr_type, kind.rune_attr_if) == (1, 2)
    assert ReadType(kind) == [1, 2]
    assert OnlyType(kind) is False
    assert OnlyType(Kind(rune_attr_type=1)) is True
    assert TypeOfAny(AnyKind(Kind=kind)) == 1
    assert TypeOfAny(AnyKind(OtherKind=OtherKind(rune_attr_type=3))) == 3
