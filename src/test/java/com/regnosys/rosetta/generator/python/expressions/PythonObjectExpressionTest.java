/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.expressions;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;
import java.util.Map;

/**
 * Every element of this test needs to check the entire generated Python.
 * This class focuses on Rosetta constructor expressions, as-key operations,
 * and alias/shortcut logic.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class PythonObjectExpressionTest {

    /**
     * Test utils for generating Python.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    // -------------------------------------------------------------------------
    // From RosettaConstructorExpressionTest
    // -------------------------------------------------------------------------

    /**
     * Test case for constructor expression.
     */
    @Test
    public void testConstructorExpression() {
        String generatedPython = testUtils.generatePythonFromString("""
                type Foo:
                    a int (1..1)
                    b int (1..1)

                type TestConst:
                    f Foo (1..1)
                    condition ConstCheck:
                        f = Foo { a: 1, b: 2 }
                """).toString();

        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "class TestConst(BaseDataClass):");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "f: Annotated[Foo, Foo.serializer(), Foo.validator()] = Field(..., description='')");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "_result = rune_all_elements(rune_resolve_attr(self, \"f\"), \"=\", Foo(a=1, b=2))");
    }

    // -------------------------------------------------------------------------
    // From RosettaAsKeyOperationTest
    // -------------------------------------------------------------------------

    /**
     * Test case for as-key operation.
     * <p>
     * The operand of {@code as-key} must be a complex type annotated with
     * {@code [metadata key]} so that {@code Reference(obj)} can call
     * {@code get_or_create_key()} on it at runtime.  Using a bare
     * {@code string} input would reach the third branch of the
     * {@code Reference} constructor and raise {@code ValueError} (no parent).
     */
    @Test
    public void testAsKeyOperation() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString("""
                type Source:
                    [metadata key]
                    value string (1..1)

                type Bar:
                    field Source (0..1)
                        [metadata reference]

                func TestAsKey:
                    inputs: val Source (1..1)
                    output: bar Bar (1..1)
                    set bar -> field:
                        val as-key
                """);
        String generatedPython = gf.get("src/com/rosetta/test/model/functions/TestAsKey.py").toString();
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "bar = ObjectBuilder(Bar)");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "bar.field = Reference(rune_resolve_attr(self, \"val\"))");
    }

    // -------------------------------------------------------------------------
    // From RosettaShortcutTest
    // -------------------------------------------------------------------------

    /**
     * Test case for function alias.
     */
    @Test
    public void testFunctionAlias() {
        testUtils.assertBundleContainsExpectedString("""
                func UseShortcut:
                    inputs: val int (1..1)
                    output: result int (1..1)
                    alias MyShortcut: val + 5
                    set result: MyShortcut * 2
                """,
                """
                @replaceable
                @validate_call
                def UseShortcut(val: int) -> int:
                    \"\"\"

                    Parameters
                    ----------
                    val : int

                    Returns
                    -------
                    result : int

                    \"\"\"
                    self = inspect.currentframe()

                    val = rune_cow(val)

                    @functools.cache
                    def _alias_MyShortcut():
                        return (lambda _left, _right: None if _left is None or _right is None else _left + _right)(rune_resolve_attr(self, "val"), 5)


                    result = (lambda _left, _right: None if _left is None or _right is None else _left * _right)(_alias_MyShortcut(), 2)


                    return result""");
    }

    // -------------------------------------------------------------------------
    // From ConstructorTest — derived-class override and nested list construction
    // -------------------------------------------------------------------------

    /**
     * A derived class constructor that overrides a parent attribute with a
     * more specific type generates the derived class name, not the parent's.
     */
    @Test
    public void testDerivedClassConstructorUsesOverriddenType() {
        testUtils.assertBundleContainsExpectedString("""
                type Parent:
                type Child extends Parent:
                    attr int (1..1)

                type Holder:
                    items Parent (0..*)

                type ChildHolder extends Holder:
                    override items Child (0..*)

                func BuildChildHolder:
                    output: result ChildHolder (1..1)
                    set result:
                        ChildHolder {
                            items: [
                                Child { attr: 1 },
                                Child { attr: 2 }
                            ]
                        }
                """,
                "ChildHolder(items=[Child(attr=1), Child(attr=2)])");
    }

    /**
     * A nested constructor with an ellipsis ({@code ...}) generates keyword
     * arguments only for the explicitly provided fields; omitted fields use
     * their Python defaults.
     */
    @Test
    public void testConstructorWithEllipsisOmitsUnspecifiedFields() {
        testUtils.assertBundleContainsExpectedString("""
                type Foo:
                    a int (1..1)
                    b int (0..1)

                func BuildPartialFoo:
                    output: result Foo (1..1)
                    set result:
                        Foo { a: 42, ... }
                """,
                "Foo(a=42)");
    }

    /**
     * Constructor expression with a list literal generates a Python list.
     */
    @Test
    public void testConstructorWithListLiteralGeneratesPythonList() {
        testUtils.assertBundleContainsExpectedString("""
                type Item:
                    val int (1..1)

                type Container:
                    items Item (0..*)

                func BuildContainer:
                    output: result Container (1..1)
                    set result:
                        Container {
                            items: [ Item { val: 1 }, Item { val: 2 }, Item { val: 3 } ]
                        }
                """,
                "Container(items=[Item(val=1), Item(val=2), Item(val=3)])");
    }

    @Test
    public void testConstructorWrapsScalarInListForListAttribute() {
        testUtils.assertBundleContainsExpectedString("""
            type IntList:
                items int (1..*)

            func ConstructListFromSingle:
                inputs: inp int (1..1)
                output: result IntList (1..1)
                set result:
                    IntList { items: inp }
            """,
            "IntList(items=[x for x in rune_flatten_list([rune_resolve_attr(self, \"inp\")]) if x is not None])");
    }

    /**
     * Rune's record types are constructed as Python dates and datetimes, and are absent when any
     * part is (#385).
     */
    @Test
    public void testRecordConstructors() {
        String generated = testUtils.generatePythonFromString("""
                func Call:
                    inputs:
                        d date (1..1)
                        t time (1..1)
                    output:
                        result zonedDateTime (1..1)
                    alias firstDay: date { day: 1, month: d -> month, year: d -> year }
                    alias local: dateTime { date: d, time: t }
                    set result: zonedDateTime { date: firstDay, time: t, timezone: "Z" }
                """).get("src/com/rosetta/test/model/functions/Call.py").toString();
        // The parts are passed in the order Python needs, not the order they are written in
        testUtils.assertGeneratedContainsExpectedString(generated,
                "return (lambda _year, _month, _day: None if None in (_year, _month, _day) else _datetime.date(_year, _month, _day))("
                        + "rune_unwrap(rune_resolve_attr(rune_resolve_attr(self, \"d\"), \"year\")), "
                        + "rune_unwrap(rune_resolve_attr(rune_resolve_attr(self, \"d\"), \"month\")), rune_unwrap(1))");
        testUtils.assertGeneratedContainsExpectedString(generated,
                "return (lambda _date, _time: None if None in (_date, _time) else _datetime.datetime.combine(_date, _time))(");
        testUtils.assertGeneratedContainsExpectedString(generated,
                "result = (lambda _date, _time, _timezone: None if None in (_date, _time, _timezone) else ");
        testUtils.assertGeneratedDoesNotContain(generated, "zonedDateTime(");
    }
}
