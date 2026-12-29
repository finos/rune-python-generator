#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

'''a function or type used only inside a dispatch case is imported (#380)'''
import subprocess
import sys
import textwrap

import pytest

from rosetta_dsl.test.functions.dispatch_import.Construction import Construction
from rosetta_dsl.test.functions.dispatch_import.Convention import Convention
from rosetta_dsl.test.functions.dispatch_import.Usage import Usage
from rosetta_dsl.test.functions.dispatch_import.functions.Build import Build
from rosetta_dsl.test.functions.dispatch_import.functions.Fraction import Fraction
from rosetta_dsl.test.functions.dispatch_import.functions.Use import Use

NAMESPACE = 'rosetta_dsl.test.functions.dispatch_import'


def test_case_without_a_call():
    '''control: a case that calls nothing works'''
    assert Fraction(Convention.FIXED, 0, 90) == 1


def test_function_called_in_alias_of_case():
    '''the alias of a case can call another function'''
    assert float(Fraction(Convention.ACTUAL, 0, 90)) == 0.25


def test_function_called_in_operation_of_case():
    '''the operation of a case can call another function'''
    assert Use(Usage.IN_OPERATION, 1) == 11


def test_function_called_in_condition_of_case():
    '''the condition of a case can call another function, and is checked'''
    assert Use(Usage.IN_CONDITION, 1) == 1
    with pytest.raises(Exception, match='Positive'):
        Use(Usage.IN_CONDITION, -1)


def test_function_called_in_post_condition_of_case():
    '''the post-condition of a case can call another function, and is checked'''
    assert Use(Usage.IN_POST_CONDITION, 1) == 1
    with pytest.raises(Exception, match='Small'):
        Use(Usage.IN_POST_CONDITION, 100)


def test_type_on_assign_path_of_case():
    '''a case can set a value on a nested path'''
    assert Build(Construction.BY_PATH, 5).pathInner.value == 5


def test_type_constructed_in_case():
    '''a case can construct a type'''
    assert Build(Construction.BY_CONSTRUCTOR, 6).constructedInner.value == 6


@pytest.mark.parametrize('first', ['Halve', 'Repeat'])
def test_case_in_cycle_works_whichever_is_imported_first(first):
    '''a case and a function that call each other work in either import order, which needs a
    new interpreter because pytest may have loaded the modules already'''
    code = f'''
        from {NAMESPACE}.functions.{first} import {first}
        from {NAMESPACE}.Convention import Convention
        from {NAMESPACE}.functions.Halve import Halve
        from {NAMESPACE}.functions.Repeat import Repeat
        assert Halve(Convention.ACTUAL, 6) == 3
        assert Repeat(6) == 3
    '''
    result = subprocess.run([sys.executable, '-c', textwrap.dedent(code)],
                            capture_output=True, text=True, check=False)
    assert result.returncode == 0, result.stderr
