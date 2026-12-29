#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''A model can use the name of a Python built-in, which the generated code must not then call'''
import ast
import builtins
from datetime import date, datetime, time, timezone
from pathlib import Path

import rosetta_dsl
from rosetta_dsl.test.functions.builtin_names.Outer import Outer
from rosetta_dsl.test.functions.builtin_names.Wrapper import Wrapper
from rosetta_dsl.test.functions.builtin_names.functions.BoolAnd import BoolAnd
from rosetta_dsl.test.functions.builtin_names.functions.DatetimeInput import DatetimeInput
from rosetta_dsl.test.functions.builtin_names.functions.DictInput import DictInput
from rosetta_dsl.test.functions.builtin_names.functions.EnumerateDistinct import EnumerateDistinct
from rosetta_dsl.test.functions.builtin_names.functions.HashInput import HashInput
from rosetta_dsl.test.functions.builtin_names.functions.IntInZone import IntInZone
from rosetta_dsl.test.functions.builtin_names.functions.IntInput import IntInput
from rosetta_dsl.test.functions.builtin_names.functions.IntRoundInputs import IntRoundInputs
from rosetta_dsl.test.functions.builtin_names.functions.IntYearInput import IntYearInput
from rosetta_dsl.test.functions.builtin_names.functions.IsinstanceInput import IsinstanceInput
from rosetta_dsl.test.functions.builtin_names.functions.ItemsInClosure import ItemsInClosure
from rosetta_dsl.test.functions.builtin_names.functions.IterInput import IterInput
from rosetta_dsl.test.functions.builtin_names.functions.LenInput import LenInput
from rosetta_dsl.test.functions.builtin_names.functions.ListInput import ListInput
from rosetta_dsl.test.functions.builtin_names.functions.MapInput import MapInput
from rosetta_dsl.test.functions.builtin_names.functions.NextInput import NextInput
from rosetta_dsl.test.functions.builtin_names.functions.RangeInput import RangeInput
from rosetta_dsl.test.functions.builtin_names.functions.ReversedInput import ReversedInput
from rosetta_dsl.test.functions.builtin_names.functions.SortedAliasMap import SortedAliasMap
from rosetta_dsl.test.functions.builtin_names.functions.SortedInput import SortedInput
from rosetta_dsl.test.functions.builtin_names.functions.StrInput import StrInput
from rosetta_dsl.test.functions.builtin_names.functions.TupleInput import TupleInput
from rosetta_dsl.test.functions.builtin_names.functions.ZipDistinct import ZipDistinct


def test_reported_names():
    '''inputs named bool and zip'''
    assert BoolAnd(True, 1) is True
    assert BoolAnd(None, 1) is False
    assert ZipDistinct([1, 2, 1]) == [1, 2]


def test_list_operators():
    '''inputs named after the built-ins that the operators use'''
    assert EnumerateDistinct([Wrapper(value=1), Wrapper(value=1)]) == 1
    assert HashInput([1, 2], [5, 9]) == 7
    assert LenInput([1, 2]) is True
    assert NextInput([1, 2]) == 1
    assert ReversedInput([1, 2]) == 2
    assert MapInput([1, 2]) == [2, 3]
    assert ListInput([1, 2]) == [2, 1]
    assert IsinstanceInput([1, 2]) == 2
    assert SortedInput([2, 1]) == [1, 2]
    assert TupleInput([2, 1]) == 3
    assert RangeInput([2]) == 2
    assert IterInput([2]) is True
    assert StrInput(['a', 'b']) == 'a,b'


def test_other_expressions():
    '''conversions, library functions, records and paths'''
    assert IntInput('12') == 12
    assert DatetimeInput('2027-01-02') == date(2027, 1, 2)
    assert IntRoundInputs(5, 3) == 2
    assert IntYearInput(2024) is True
    assert IntInZone(date(2027, 1, 2), time(3, 4), '+00:00') == datetime(2027, 1, 2, 3, 4, tzinfo=timezone.utc)
    assert DictInput(Outer()).inner.value == 1


def test_closure_parameters_and_aliases():
    '''a parameter named items, and aliases and a parameter named after built-ins'''
    assert ItemsInClosure([1, 2], [3, 4]) == [4, 3]
    assert SortedAliasMap([2, 1]) == [2, 3]


def test_generated_functions_qualify_every_builtin():
    '''any name that a model can use must not be read as a built-in, in any generated function'''
    names = {name for name in dir(builtins) if not name.startswith('_')}
    unqualified = set()
    root = Path(list(rosetta_dsl.__path__)[0])
    for path in root.rglob('*.py'):
        tree = ast.parse(path.read_text(encoding='utf-8'))
        from_model = {node.arg for node in ast.walk(tree) if isinstance(node, ast.arg)}
        for function in ast.walk(tree):
            # A stub module's __getattr__ has no names from the model
            if not isinstance(function, ast.FunctionDef) or function.name == '__getattr__':
                continue
            for node in (n for statement in function.body for n in ast.walk(statement)):
                if isinstance(node, ast.Name) and node.id in names - from_model:
                    unqualified.add((node.id, str(path.relative_to(root))))
    assert not unqualified
