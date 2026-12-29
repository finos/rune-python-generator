/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.functions;

import java.util.Map;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;

/**
 * Every element of this test needs to check the entire generated Python.
 * Merge of: PythonFunctionAddOperationTest + PythonFunctionListTest
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class PythonFunctionOutputTest {

    /**
     * Test utils for generating Python code.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    // -------------------------------------------------------------------------
    // From PythonFunctionAddOperationTest
    // -------------------------------------------------------------------------

    /**
     * Test case for function with add operation.
     */
    /**
     * Setting a whole multi-valued output from a single value must still give a list.
     */
    @Test
    public void testSetMultiValuedOutputFromSingleValueWrapsInList() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type Leaf:
                    value number (1..1)

                func SetFromSingle:
                    inputs:
                        leaf Leaf (0..1)
                    output:
                        result Leaf (0..*)
                    set result:
                        leaf
                """);
        String generatedPython = gf.get("src/com/rosetta/test/model/functions/SetFromSingle.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "result = [x for x in rune_flatten_list([rune_resolve_attr(self, \"leaf\")]) if x is not None]");
    }

    /**
     * Setting a whole multi-valued output from a list leaves the assignment unchanged.
     */
    @Test
    public void testSetMultiValuedOutputFromListIsNotWrapped() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type Leaf:
                    value number (1..1)

                func SetFromList:
                    inputs:
                        leaves Leaf (0..*)
                    output:
                        result Leaf (0..*)
                    set result:
                        leaves
                """);
        String generatedPython = gf.get("src/com/rosetta/test/model/functions/SetFromList.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "result = rune_resolve_attr(self, \"leaves\")");
    }

    @Test
    public void testGenerateAddOperation() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type Quantity:
                    value number (0..1)
                    unit UnitType (0..1)
                type UnitType:
                    value int (1..1)
                func FilterQuantity:
                    inputs:
                        quantities Quantity (0..*)
                        unit UnitType (1..1)
                    output:
                        filteredQuantities Quantity (0..*)
                    add filteredQuantities:
                        quantities
                            filter quantities -> unit all = unit
                """);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/FilterQuantity.py").toString();
        // Check core logic separately to maintain robustness. As in Java, quantities inside the
        // filter is the whole input, not the item.
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "filteredQuantities = rune_cow([])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "rune_add_to_list(filteredQuantities, rune_filter(rune_resolve_attr(self, \"quantities\"), lambda item: (lambda _items, _value: _value is not None and _builtins.len(_items) > 0 and _builtins.all(rune_all_elements(_item, \"=\", _value) for _item in _items))([_item for _item in rune_flatten_list(rune_resolve_attr(rune_resolve_attr(self, \"quantities\"), \"unit\")) if _item is not None], rune_resolve_attr(self, \"unit\")))");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "return filteredQuantities");
    }

    @Test
    public void testGenerateAddOperationWithIntListAndAlias() {
       Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                func MakeIntListWithAlias:
                    output:
                        result int (3..3)

                    alias tempList: [2, 3]

                    set result: [1]

                    add result: tempList
                """);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/MakeIntListWithAlias.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "    def _alias_tempList():\n        return [2, 3]");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "result = [1]");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "rune_add_to_list(result, _alias_tempList() or [])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "return result");
    }

    @Test
    public void testGenerateAddOperationWithIntListOnlyAndAlias() {
       Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                func MakeIntListOnlyWithAlias:
                    output:
                        result int (3..3)

                    alias tempList: [2, 3]

                    add result: tempList
                """);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/MakeIntListOnlyWithAlias.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "result = rune_cow([])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "    def _alias_tempList():\n        return [2, 3]");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "rune_add_to_list(result, _alias_tempList() or [])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "return result");
    }

    /**
     * Test case for function with append to list.
     */
    @Test
    public void testGenerateAddOperationWithAppendToList() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                func AppendToList: <"Append a single value to a list of numbers.">
                    inputs:
                        list number (0..*) <"Input list.">
                        value number (1..1) <"Value to add to a list.">
                    output:
                        result number (0..*) <"Resulting list.">

                    add result: list
                    add result: value
                """);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/AppendToList.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "result = rune_cow([])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "rune_add_to_list(result, rune_resolve_attr(self, \"list\") or [])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "rune_add_to_list(result, rune_resolve_attr(self, \"value\"))");
    }

    @Test
    public void testGenerateAddOperationWithAppendToListAndAlias() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                func AppendToList: <"Append a single value to a list of numbers.">
                    inputs:
                        list number (0..*) <"Input list.">
                        value number (1..1) <"Value to add to a list.">
                    output:
                        result number (0..*) <"Resulting list.">

                    alias tempList: [2, 3]

                    add result: list
                    add result: value
                """);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/AppendToList.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "    def _alias_tempList():\n        return [2, 3]");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "result = rune_cow([])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "rune_add_to_list(result, rune_resolve_attr(self, \"list\") or [])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "rune_add_to_list(result, rune_resolve_attr(self, \"value\"))");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "return result");
    }

    @Test
    public void testGenerateAddOperationWithComplexObject() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type IntHolder:
                    items int (0..*)

                func MakeHolderWithItems:
                    output:
                        result IntHolder (1..1)

                    add result -> items: [1,2,3]
                """);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/MakeHolderWithItems.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "result = ObjectBuilder(IntHolder)");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "result.items = rune_cow([])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "rune_add_to_list(result.items, [1, 2, 3])");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "return result");
    }

    // -------------------------------------------------------------------------
    // From PythonFunctionListTest
    // -------------------------------------------------------------------------

    /**
     * Test case for function dependency order.
     */
    @Test
    public void testFunctionList() {
        String rosetta = """
                func TestListFunction:
                    inputs:
                        list1 number (1..*)
                        multiplier number (1..1)
                    output:
                        result number (1..*)
                    set result:
                        list1 extract [ item * multiplier ]
                """;
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(rosetta);

        String generatedPython = gf.get("src/com/rosetta/test/model/functions/TestListFunction.py").toString();

        testUtils.assertGeneratedContainsExpectedString(generatedPython,
            "(lambda _left, _right: None if _left is None or _right is None else _left * _right)(item, rune_resolve_attr(self, \"multiplier\"))");
    }

    /**
     * A set on a nested path after a whole-object set creates each absent object on the path.
     */
    @Test
    public void testSetPathAfterWholeSetCreatesAbsentObjects() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type Inner:
                    c int (1..1)

                type Outer:
                    inner Inner (0..1)

                func SetPathAfterCopy:
                    inputs:
                        before Outer (0..1)
                        v int (1..1)
                    output:
                        result Outer (1..1)
                    set result: before
                    set result -> inner -> c: v
                """);
        String generatedPython = gf.get("src/com/rosetta/test/model/functions/SetPathAfterCopy.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                """
                    result = rune_cow(rune_unwrap(rune_resolve_attr(self, "before")))
                    if result is None:
                        result = ObjectBuilder(Outer)
                    if result.inner is None:
                        result.inner = Inner.model_construct(**_builtins.dict.fromkeys(Inner.model_fields))
                    result.inner.c = rune_resolve_attr(self, "v")
                """);
    }

    /**
     * A constructed output is copied if a later operation changes a value that came from an input.
     */
    @Test
    public void testAddBelowConstructorCopiesSharedValue() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type Items:
                    items int (0..*)

                type Package:
                    main Items (0..1)
                    size int (0..1)

                func AddBelowInput:
                    inputs:
                        before Items (1..1)
                    output:
                        result Package (1..1)
                    set result: Package { main: before, ... }
                    add result -> main -> items: 5

                func SetOtherAttribute:
                    inputs:
                        before Items (1..1)
                    output:
                        result Package (1..1)
                    set result: Package { main: before, ... }
                    set result -> size: 1
                """);
        testUtils.assertGeneratedContainsExpectedString(
                gf.get("src/com/rosetta/test/model/functions/AddBelowInput.py").toString(),
                "result = rune_cow(rune_unwrap(Package(main=rune_resolve_attr(self, \"before\"))))");
        testUtils.assertGeneratedContainsExpectedString(
                gf.get("src/com/rosetta/test/model/functions/SetOtherAttribute.py").toString(),
                "result = Package(main=rune_resolve_attr(self, \"before\"))");
    }

    /**
     * Only a change that can be seen in the input or alias a value came from needs a copy. What the
     * constructors create is new, so replacing or adding to that does not.
     */
    @Test
    public void testChangeAfterNestedConstructorCopiesOnlySharedValue() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type Items:
                    items int (0..*)
                    child Items (0..1)

                func AddToSharedList:
                    inputs:
                        before Items (1..1)
                    output:
                        result Items (1..1)
                    set result: Items { child: Items { items: before -> items, ... }, ... }
                    add result -> child -> items: 5

                func SetBelowSharedObject:
                    inputs:
                        before Items (1..1)
                    output:
                        result Items (1..1)
                    set result: Items { child: Items { child: before, ... }, ... }
                    set result -> child -> child -> items: 5

                func ReplaceSharedList:
                    inputs:
                        before Items (1..1)
                    output:
                        result Items (1..1)
                    set result: Items { child: Items { items: before -> items, ... }, ... }
                    set result -> child -> items: 5

                func AddToAbsentList:
                    inputs:
                        before Items (1..1)
                    output:
                        result Items (1..1)
                    set result: Items { child: Items { child: before, ... }, ... }
                    add result -> child -> items: 5
                """);
        for (String name : new String[] {"AddToSharedList", "SetBelowSharedObject"}) {
            testUtils.assertGeneratedContainsExpectedString(
                    gf.get("src/com/rosetta/test/model/functions/" + name + ".py").toString(),
                    "result = rune_cow(rune_unwrap(Items(child=Items(");
        }
        for (String name : new String[] {"ReplaceSharedList", "AddToAbsentList"}) {
            testUtils.assertGeneratedContainsExpectedString(
                    gf.get("src/com/rosetta/test/model/functions/" + name + ".py").toString(),
                    "result = Items(child=Items(");
        }
    }

    /**
     * After a whole-object set from a constructor, the output is present, so only the
     * absent objects below it are created.
     */
    @Test
    public void testSetPathAfterConstructorCreatesAbsentObjects() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                type Inner:
                    c int (1..1)

                type Outer:
                    inner Inner (0..1)
                    tag int (0..1)

                func SetPathAfterConstructor:
                    inputs:
                        v int (1..1)
                    output:
                        result Outer (1..1)
                    set result: Outer { tag: 1, ... }
                    set result -> inner -> c: v
                """);
        String generatedPython = gf.get("src/com/rosetta/test/model/functions/SetPathAfterConstructor.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                """
                    result = Outer(tag=1)
                    if result.inner is None:
                        result.inner = Inner.model_construct(**_builtins.dict.fromkeys(Inner.model_fields))
                    result.inner.c = rune_resolve_attr(self, "v")
                """);
    }
}
