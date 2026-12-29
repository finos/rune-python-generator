#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""changing an output does not change the input that it was set from, or any other attribute"""

import importlib

import pytest

from rosetta_dsl.test.functions.output_copying.Items import Items
from rosetta_dsl.test.functions.output_copying.Package import Package

_FUNCTIONS = "rosetta_dsl.test.functions.output_copying.functions."
_SOURCES = ("Input", "Constructor", "NestedConstructor", "Alias", "Call", "Conditional", "Attributes")
_CHANGES = ("SetTop", "AddTop", "SetNested", "AddNested", "AddDeep")


def _run(name, *args):
    """run a generated function"""
    return getattr(importlib.import_module(_FUNCTIONS + name), name)(*args)


def _values(value):
    """the values that are present, as plain dictionaries and lists"""
    if isinstance(value, (Items, Package)):
        values = {name: _values(getattr(value, name)) for name in type(value).model_fields}
        return {name: item for name, item in values.items() if item not in (None, [])}
    if isinstance(value, list):
        return [_values(item) for item in value]
    return value


def _items():
    return Items(name="a", items=[1], child=Items(name="c", items=[2]))


def _separate():
    """each attribute has its own object"""
    return Package(main=_items(), same=_items(), others=[_items()], numbers=[1], size=1)


def _shared():
    """several attributes have the same object"""
    items = _items()
    return Package(main=items, same=items, others=[items], numbers=[1], size=1)


def _changed(package, change):
    """what the change gives, from the values of the input"""
    if change == "SetTop":
        package["size"] = 9
    elif change == "AddTop":
        package.setdefault("numbers", []).append(9)
    elif change == "SetNested":
        package.setdefault("main", {})["name"] = "new"
    elif change == "AddNested":
        package.setdefault("main", {}).setdefault("items", []).append(9)
    else:
        child = package.setdefault("main", {}).setdefault("child", {})
        child.setdefault("items", []).append(9)
    return package


@pytest.mark.parametrize("make_input", [_separate, _shared], ids=["separate", "shared"])
@pytest.mark.parametrize("change", _CHANGES)
@pytest.mark.parametrize("source", _SOURCES)
def test_change_after_set(source, change, make_input):
    """only the changed attribute of the output differs from the input"""
    before = make_input()
    result = _run(source + change, before)
    assert _values(result) == _changed(_values(_separate()), change)
    assert _values(before) == _values(_separate())


@pytest.mark.parametrize("change", _CHANGES)
@pytest.mark.parametrize("source", _SOURCES)
def test_change_after_set_from_empty_input(source, change):
    """absent objects on the path are created in the output, not in the input"""
    before = Package()
    result = _run(source + change, before)
    # A nested constructor creates the object even if nothing in it is present
    expected = {"main": {}} if source == "NestedConstructor" else {}
    assert _values(result) == _changed(expected, change)
    assert not _values(before)


@pytest.mark.parametrize("name, expected", [
    ("ConditionalInConstructor", {"main": {"items": [1, 9]}, "same": {"items": [1]}}),
    ("ConstructorInConditional", {"main": {"items": [1, 9]}, "same": {"items": [1]}}),
    ("ReplaceThenAdd", {"main": {"child": {"items": [1, 9]}}, "size": 1}),
    ("ChangeResultOfFunction", {"main": {"items": [1, 9]}, "same": {"items": [1, 7]}, "size": 1}),
])
def test_other_shapes(name, expected):
    """conditionals, replaced values and the result of a function that changes its own output"""
    before = Items(items=[1])
    assert _values(_run(name, before)) == expected
    assert before.items == [1]


def test_add_to_list_input():
    """adding to a list output does not change the list it was set from"""
    before = [1]
    assert _run("AddToListInput", before) == [1, 9]
    assert before == [1]


def test_add_to_object_list_input():
    """adding to a list of objects does not change the list it was set from"""
    before = [Items(items=[1])]
    assert _values(_run("AddToObjectListInput", before, Items(items=[2]))) == [{"items": [1]}, {"items": [2]}]
    assert _values(before) == [{"items": [1]}]


def test_same_object_as_two_inputs():
    """an object passed as two inputs gives two independent attributes"""
    items = Items(items=[1])
    assert _values(_run("TwoInputs", items, items)) == {"main": {"items": [1, 9]}, "same": {"items": [1]}}
    assert items.items == [1]


@pytest.mark.parametrize("name, expected", [
    ("AddBelowConstructor", {"main": {"items": [1, 2, 5]}, "others": [{"items": [1, 2]}], "size": 2}),
    ("AddBelowNestedConstructor", {"child": {"child": {"items": [1, 2, 5]}}}),
    ("AddBelowConstructorWithAlias", {"main": {"items": [1, 2, 5]}, "size": 2}),
    ("SetBelowConstructor", {"main": {"items": [9]}}),
])
def test_change_below_constructor(name, expected):
    """the input is also unchanged when it is read after the change, directly or through an alias"""
    before = Items(items=[1, 2])
    assert _values(_run(name, before)) == expected
    assert before.items == [1, 2]
