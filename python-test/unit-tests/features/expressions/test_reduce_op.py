#
# Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
# SPDX-License-Identifier: Apache-2.0
#

"""Reduce expression unit tests"""

from rosetta_dsl.test.expressions.reduce_op.functions.SumList import SumList


def test_reduce_op():
    """Test reduce operation."""
    items = [1, 2, 3, 4, 5]
    result = SumList(items)
    assert result == 15


def test_reduce_op_empty():
    """Test reduce operation with an empty or absent list, which gives nothing."""
    assert SumList([]) is None
    assert SumList(None) is None
