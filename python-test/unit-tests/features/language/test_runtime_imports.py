#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""Generated modules import every rune.runtime name they use.

A missing import inside a lambda or a function body only fails when that code runs, so the
source of every generated module is checked rather than relying on the import succeeding.
"""

import ast
import importlib
from pathlib import Path

import pytest
import rosetta_dsl

RUNTIME_MODULES = (
    'base_data_class',
    'conditions',
    'cow',
    'func_proxy',
    'metadata',
    'native_registry',
    'object_builder',
    'utils',
)


def _runtime_names() -> set[str]:
    """Names defined by the runtime modules that generated code imports from."""
    names = set()
    for module_name in RUNTIME_MODULES:
        module = importlib.import_module(f'rune.runtime.{module_name}')
        names |= {
            name for name, value in vars(module).items()
            if getattr(value, '__module__', None) == module.__name__
        }
    return names


def _generated_trees() -> list[tuple[Path, ast.Module]]:
    files = [file for root in rosetta_dsl.__path__ for file in sorted(Path(root).rglob('*.py'))]
    return [(file, ast.parse(file.read_text(encoding='utf-8'))) for file in files]


@pytest.fixture(name='trees', scope='module')
def fixture_trees():
    """Parsed source of every generated module."""
    trees = _generated_trees()
    assert trees
    return trees


def test_no_wildcard_runtime_imports(trees):
    """Internal runtime names are not in __all__, so a wildcard import would miss them."""
    found = [
        f'{file}:{node.lineno}' for file, tree in trees for node in ast.walk(tree)
        if isinstance(node, ast.ImportFrom)
        and (node.module or '').startswith('rune.runtime')
        and any(alias.name == '*' for alias in node.names)
    ]
    assert not found


def test_runtime_names_are_imported(trees):
    """Every runtime name used in a module, including inside lambdas, is bound in that module."""
    runtime_names = _runtime_names()
    missing = set()
    for file, tree in trees:
        bound = set()
        used = set()
        for node in ast.walk(tree):
            if isinstance(node, (ast.Import, ast.ImportFrom)):
                bound |= {alias.asname or alias.name for alias in node.names}
            elif isinstance(node, (ast.ClassDef, ast.FunctionDef)):
                bound.add(node.name)
            elif isinstance(node, ast.Name):
                (used if isinstance(node.ctx, ast.Load) else bound).add(node.id)
        missing |= {f'{file}: {name}' for name in (used & runtime_names) - bound}
    assert not missing
