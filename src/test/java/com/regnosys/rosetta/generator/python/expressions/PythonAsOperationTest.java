/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.expressions;

import java.util.Map;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;

/**
 * Tests for the {@code as} operator, per docs/AS_OPERATOR_IMPACT.md.
 *
 * <p>These tests assert on generated Python source only (no Python execution), so the
 * "match" vs. "no match" runtime distinction described in the impact analysis collapses
 * into a single generated-code shape per cardinality/mode combination here. The narrowing
 * behaviour itself (returning the value vs. {@code None}) is exercised by the Python
 * runtime's own test suite.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class PythonAsOperationTest {

    /**
     * Test utils for generating Python.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    // -------------------------------------------------------------------------
    // Choice narrowing
    // -------------------------------------------------------------------------

    /**
     * Choice narrowing, single — `as` extracts the named option's value via rune_resolve_attr.
     */
    @Test
    public void testAsChoiceNarrowingSingle() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Bar:
                barAttr int (1..1)

            type Qux:
                quxAttr int (1..1)

            choice Foo:
                Bar
                Qux

            func TestAsChoiceSingle:
                inputs: foo Foo (1..1)
                output: result Bar (0..1)
                set result:
                    foo as Bar
            """,
            """
            result = rune_resolve_attr(rune_resolve_attr(self, "foo"), "Bar")
            """);
    }

    /**
     * Choice narrowing, multi — `as` filters a list to elements holding the named option.
     */
    @Test
    public void testAsChoiceNarrowingMulti() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Bar:
                barAttr int (1..1)

            type Qux:
                quxAttr int (1..1)

            choice Foo:
                Bar
                Qux

            func TestAsChoiceMulti:
                inputs: foos Foo (0..*)
                output: result Bar (0..*)
                set result:
                    foos as Bar
            """,
            """
            result = rune_resolve_attr_values(rune_resolve_attr(self, "foos"), "Bar") or []
            """);
    }

    // -------------------------------------------------------------------------
    // Data type narrowing
    // -------------------------------------------------------------------------

    /**
     * Data type narrowing, single — `as` performs an isinstance check and returns the narrowed
     * value or None.
     */
    @Test
    public void testAsDataTypeNarrowingSingle() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Foo:

            type Bar extends Foo:
                barAttr int (1..1)

            type Qux extends Foo:
                quxAttr int (1..1)

            func TestAsDataSingle:
                inputs: foo Foo (1..1)
                output: result Bar (0..1)
                set result:
                    foo as Bar
            """,
            """
            result = (lambda _x: _x if _builtins.isinstance(rune_unwrap(_x), Bar) else None)(rune_resolve_attr(self, "foo"))
            """);
    }

    /**
     * Data type narrowing, multi — `as` filters a list to instances of the target type.
     */
    @Test
    public void testAsDataTypeNarrowingMulti() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Foo:

            type Bar extends Foo:
                barAttr int (1..1)

            type Qux extends Foo:
                quxAttr int (1..1)

            func TestAsDataMulti:
                inputs: foos Foo (0..*)
                output: result Bar (0..*)
                set result:
                    foos as Bar
            """,
            """
            result = [_x for _x in (rune_resolve_attr(self, "foos") or []) if _builtins.isinstance(rune_unwrap(_x), Bar)]
            """);
    }

    // -------------------------------------------------------------------------
    // Chaining
    // -------------------------------------------------------------------------

    /**
     * Chained `as` followed by `->` attribute access operates on the narrowed type.
     */
    @Test
    public void testAsChainedWithAttributeAccess() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Foo:

            type Bar extends Foo:
                inner Qux (1..1)

            type Qux:
                attr int (1..1)

            func TestAsChained:
                inputs: foo Foo (1..1)
                output: result int (0..1)
                set result:
                    foo as Bar -> inner -> attr
            """,
            """
            result = rune_resolve_attr(rune_resolve_attr((lambda _x: _x if _builtins.isinstance(rune_unwrap(_x), Bar) else None)(rune_resolve_attr(self, "foo")), "inner"), "attr")
            """);
    }

    // -------------------------------------------------------------------------
    // Nested choice narrowing
    // -------------------------------------------------------------------------

    /**
     * Choice narrowing through two levels — `as Opt2` on `NestedFoo` must walk
     * through the intermediate `NestedBar` choice before reaching `Opt2`.
     * The generator's path-finder must emit a chained {@code rune_resolve_attr}
     * for each step in the path, not just the leaf option name directly.
     */
    @Test
    public void testAsNestedChoiceNarrowingSingle() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Opt1:
                opt1Attr int (1..1)

            type Opt2:
                opt2Attr int (1..1)

            type Opt3:
                opt3Attr int (1..1)

            choice NestedBar:
                Opt2
                Opt3

            choice NestedFoo:
                Opt1
                NestedBar

            func TestAsNestedSingle:
                inputs: outer NestedFoo (1..1)
                output: result Opt2 (0..1)
                set result:
                    outer as Opt2
            """,
            """
            result = rune_resolve_attr(rune_resolve_attr(rune_resolve_attr(self, "outer"), "NestedBar"), "Opt2")
            """);
    }

    /**
     * Multi-cardinality nested choice narrowing — generated helper calls must resolve and
     * filter each path step individually, so that elements whose intermediate choice does not
     * hold the expected option are excluded rather than causing an attribute error.
     */
    @Test
    public void testAsNestedChoiceNarrowingMulti() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Opt1:
                opt1Attr int (1..1)

            type Opt2:
                opt2Attr int (1..1)

            type Opt3:
                opt3Attr int (1..1)

            choice NestedBar:
                Opt2
                Opt3

            choice NestedFoo:
                Opt1
                NestedBar

            func TestAsNestedMulti:
                inputs: outers NestedFoo (0..*)
                output: result Opt2 (0..*)
                set result:
                    outers as Opt2
            """,
            """
            result = rune_resolve_attr_values(rune_resolve_attr_values(rune_resolve_attr(self, "outers"), "NestedBar"), "Opt2") or []
            """);
    }

    // -------------------------------------------------------------------------
    // Choice option with metadata
    // -------------------------------------------------------------------------

    /**
     * `as` narrowing to a choice option carrying scheme metadata, followed by
     * `-> scheme`, must emit the {@code get_meta("scheme")} lambda accessor pattern
     * that preserves {@code None} when the narrowing does not match.
     */
    @Test
    public void testAsChoiceOptionWithMetadataScheme() {
        testUtils.assertBundleContainsExpectedString(
            """
            typeAlias MyString: string(maxLength: 42)

            choice ChoiceFooMeta:
                number
                MyString
                    [metadata scheme]

            func TestAsChoiceWithMetadata:
                inputs: c ChoiceFooMeta (0..1)
                output: result string (0..1)
                set result: c as MyString -> scheme
            """,
            """
            result = (lambda _r: _r.get_meta("scheme") if _r is not None else None)(rune_resolve_attr(rune_resolve_attr(self, "c"), "MyString"))
            """);
    }

    // -------------------------------------------------------------------------
    // Inline construction as argument to `as`
    // -------------------------------------------------------------------------

    /**
     * Data type narrowing where the argument is an inline conditional constructor —
     * confirms the {@code isinstance} check wraps the {@code if_cond_fn} result correctly.
     */
    @Test
    public void testAsInlineDataTypeConstruction() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Foo:

            type Bar extends Foo:
                barAttr int (1..1)
                inner Qux (1..1)

            type Qux:
                quxAttr int (1..1)
                attr int (1..1)

            func TestAsInlineData:
                output: result int (0..1)
                set result:
                    (if True
                    then Bar { barAttr: 42, inner: Qux { quxAttr: 0, attr: 0 } }
                    else Foo {})
                        as Bar -> barAttr
            """,
            """
            rune_resolve_attr((lambda _x: _x if _builtins.isinstance(rune_unwrap(_x), Bar) else None)(if_cond_fn(True, _then_fn0, _else_fn0)), "barAttr")
            """);
    }

    /**
     * Choice narrowing where the argument is an inline choice constructor —
     * confirms {@code rune_resolve_attr} is applied directly to the constructed value.
     */
    @Test
    public void testAsInlineChoiceConstruction() {
        testUtils.assertBundleContainsExpectedString(
            """
            type ChoiceBar:
                barAttr int (1..1)

            type ChoiceQux:
                quxAttr int (1..1)

            choice ChoiceFoo:
                ChoiceBar
                ChoiceQux

            func TestAsInlineChoice:
                output: result int (0..1)
                set result:
                    ChoiceFoo { ChoiceBar: ChoiceBar { barAttr: 42 }, ... }
                        as ChoiceBar -> barAttr
            """,
            """
            result = rune_resolve_attr(rune_resolve_attr(ChoiceFoo(ChoiceBar=ChoiceBar(barAttr=42)), "ChoiceBar"), "barAttr")
            """);
    }

    // -------------------------------------------------------------------------
    // File header imports
    // -------------------------------------------------------------------------

    /**
     * Data type narrowing emits {@code rune_unwrap}. Verifies the standard file header
     * imports it alongside {@code rune_cow} from {@code rune.runtime.cow}.
     */
    @Test
    public void testDataTypeNarrowingImportsRuneUnwrap() {
        String generated = testUtils.generatePythonAndExtractBundle(
            """
            type Foo:

            type Bar extends Foo:
                barAttr int (1..1)

            func TestUnwrapImport:
                inputs: foo Foo (1..1)
                output: result Bar (0..1)
                set result:
                    foo as Bar
            """);
        testUtils.assertGeneratedContainsExpectedString(generated,
                "from rune.runtime.cow import rune_cow, rune_unwrap");
    }

    // -------------------------------------------------------------------------
    // Choice options where one type extends a sibling option type
    // -------------------------------------------------------------------------

    /**
     * When a choice option's type extends a sibling option's type, narrowing to the
     * subtype must generate the correct {@code rune_resolve_attr} call and must not
     * throw during code generation.
     *
     * <p>Mirrors Java {@code AsOperationTest#asChoiceOptionThatExtendsSiblingOptionShouldNotThrow}.
     */
    @Test
    public void testAsChoiceOptionThatExtendsSiblingOptionShouldNotThrow() {
        testUtils.assertBundleContainsExpectedString(
            """
            choice Foo:
                Bar
                Qux

            type Bar:
                barAttr string (0..1)

            type Qux extends Bar:
                quxAttr string (0..1)

            func TestSiblingExtends:
                inputs: foo Foo (1..1)
                output: result Qux (0..1)
                set result:
                    foo as Qux
            """,
            """
            result = rune_resolve_attr(rune_resolve_attr(self, "foo"), "Qux")
            """);
    }

    /**
     * CDM-like deep model: {@code InflationRateSpecification extends FloatingRateSpecification},
     * both direct options of the same choice. Chained {@code as} operations must generate the
     * correct path for each narrowing step without throwing.
     *
     * <p>Mirrors Java {@code AsOperationTest#asNestedChoiceOptionThatExtendsSiblingOptionShouldNotThrow}.
     */
    @Test
    public void testAsNestedChoiceOptionThatExtendsSiblingOptionShouldNotThrow() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Product:
                economicTerms EconomicTerms (0..1)

            type EconomicTerms:
                payout PayoutChoice (0..1)

            choice PayoutChoice:
                InterestRatePayout
                OtherPayout

            type InterestRatePayout:
                rateSpecification RateSpecificationChoice (0..1)

            type OtherPayout:
                attr int (0..1)

            choice RateSpecificationChoice:
                FloatingRateSpecification
                InflationRateSpecification

            type FloatingRateSpecification:
                attr1 int (0..1)

            type InflationRateSpecification extends FloatingRateSpecification:
                attr2 int (0..1)

            func TestDeepSiblingExtends:
                inputs: product Product (1..1)
                output: result InflationRateSpecification (0..1)
                set result:
                    product -> economicTerms -> payout as InterestRatePayout
                        -> rateSpecification as InflationRateSpecification
            """,
            """
            result = rune_resolve_attr(rune_resolve_attr(rune_resolve_attr(rune_resolve_attr(rune_resolve_attr(rune_resolve_attr(self, "product"), "economicTerms"), "payout"), "InterestRatePayout"), "rateSpecification"), "InflationRateSpecification")
            """);
    }

    /**
     * {@code Derived extends Base}, where {@code Base} is a direct option of {@code Outer} and
     * {@code Derived} is a direct option of nested {@code Inner}. Narrowing to {@code Derived}
     * must navigate through {@code Inner} (the EObject match), not stop at {@code Base} (the
     * supertype option in the sibling branch).
     *
     * <p>Mirrors Java {@code AsOperationTest#asChoiceOptionReachableViaSiblingSupertypeShouldNotThrow}.
     */
    @Test
    public void testAsChoiceOptionReachableViaSiblingSupertypeShouldNotThrow() {
        testUtils.assertBundleContainsExpectedString(
            """
            choice Outer:
                Inner
                Base

            choice Inner:
                Derived
                Sibling

            type Base:
                baseAttr int (0..1)

            type Derived extends Base:
                derivedAttr int (0..1)

            type Sibling:
                siblingAttr int (0..1)

            func TestSupertypeSibling:
                inputs: outer Outer (1..1)
                output: result Derived (0..1)
                set result:
                    outer as Derived
            """,
            """
            result = rune_resolve_attr(rune_resolve_attr(rune_resolve_attr(self, "outer"), "Inner"), "Derived")
            """);
    }

    /**
     * {@code Bar extends Foo}; {@code Bar} is reachable via {@code Inner1} and {@code Foo} via
     * {@code Inner2}. {@code as Bar} must navigate to the exact {@code Inner1.Bar} EObject,
     * not the supertype {@code Inner2.Foo} slot.
     *
     * <p>Covers Java tests {@code asNavigatesToExactOptionWhenSiblingBranchesAreIncomparable},
     * {@code asToOptionInUnselectedBranchIsAbsentAndDoesNotThrow}, and
     * {@code asDoesNotMatchSubtypeStoredUnderSiblingSupertypeOption}.
     */
    @Test
    public void testAsNavigatesToExactOptionWhenSiblingBranchesAreIncomparable() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Foo:

            type Bar extends Foo:
                barAttr int (0..1)

            type Qux extends Foo:
                quxAttr int (0..1)

            type A:

            type B:

            choice Outer:
                Inner1
                Inner2

            choice Inner1:
                Bar
                A

            choice Inner2:
                Foo
                B

            func TestExactBarPath:
                inputs: outer Outer (1..1)
                output: result Bar (0..1)
                set result:
                    outer as Bar

            func TestExactFooPath:
                inputs: outer Outer (1..1)
                output: result Foo (0..1)
                set result:
                    outer as Foo
            """,
            // `as Bar` must route through Inner1, not Inner2 (even though Bar extends Foo which is in Inner2)
            """
            result = rune_resolve_attr(rune_resolve_attr(rune_resolve_attr(self, "outer"), "Inner1"), "Bar")
            """);
    }

    // -------------------------------------------------------------------------
    // Type names and imports for data type narrowing
    // -------------------------------------------------------------------------

    /**
     * DogB and OwnerB refer to each other, so they are bundled, and so is their supertype Pet.
     * Shape and Circle are standalone. Checker is a standalone class, OwnerB a bundled one, and
     * NarrowPet a function; each narrows to a bundled type and to a standalone one.
     */
    private static final String NARROWING_MODEL = """
            type Pet:

            type DogB extends Pet:
                owner OwnerB (0..1)

            type OwnerB:
                dog DogB (0..1)
                pet Pet (0..1)
                shape Shape (0..1)

                condition NarrowsToBundledType:
                    if pet exists then (pet as DogB) exists

                condition NarrowsToStandaloneType:
                    if shape exists then (shape as Circle) exists

            type Shape:

            type Circle extends Shape:
                radius number (0..1)

            type Checker:
                pet Pet (0..1)
                shape Shape (0..1)

                condition NarrowsToBundledType:
                    if pet exists then (pet as DogB) exists

                condition NarrowsToStandaloneType:
                    if shape exists then (shape as Circle) exists

            func NarrowPet:
                inputs:
                    pet Pet (1..1)
                    shape Shape (1..1)
                output:
                    result boolean (1..1)
                set result:
                    (pet as DogB) exists and (shape as Circle) exists
            """;

    private Map<String, CharSequence> narrowing() {
        return testUtils.generatePythonFromString(NARROWING_MODEL);
    }

    /**
     * A condition in the bundle narrows to a bundled type by its bundle name.
     */
    @Test
    public void testBundledConditionNarrowsToBundledTypeByBundleName() {
        String bundle = narrowing().get("src/com/_bundle.py").toString();
        testUtils.assertAppearsAfter(bundle, "def condition_0_NarrowsToBundledType(self):",
                "), com_rosetta_test_model_DogB) else None)");
    }

    /**
     * A condition in the bundle imports a standalone type it narrows to, inside the condition.
     */
    @Test
    public void testBundledConditionImportsStandaloneTarget() {
        String bundle = narrowing().get("src/com/_bundle.py").toString();
        testUtils.assertAppearsAfter(bundle, "def condition_1_NarrowsToStandaloneType(self):",
                "        from com.rosetta.test.model.Circle import Circle");
    }

    /**
     * A standalone class condition imports the bundled type it narrows to, inside the condition,
     * and uses its stub name.
     */
    @Test
    public void testStandaloneConditionImportsBundledTarget() {
        String checker = narrowing().get("src/com/rosetta/test/model/Checker.py").toString();
        testUtils.assertAppearsAfter(checker, "def condition_0_NarrowsToBundledType(self):",
                "        from com.rosetta.test.model.DogB import DogB");
        testUtils.assertGeneratedContainsExpectedString(checker, "), DogB) else None)");
        testUtils.assertGeneratedDoesNotContain(checker, "com_rosetta_test_model_DogB");
    }

    /**
     * A standalone class condition imports the standalone type it narrows to, inside the
     * condition.
     */
    @Test
    public void testStandaloneConditionImportsStandaloneTarget() {
        String checker = narrowing().get("src/com/rosetta/test/model/Checker.py").toString();
        testUtils.assertAppearsAfter(checker, "def condition_1_NarrowsToStandaloneType(self):",
                "        from com.rosetta.test.model.Circle import Circle");
    }

    /**
     * Control: a function imports both types it narrows to and uses their stub names.
     */
    @Test
    public void testFunctionImportsNarrowingTargets() {
        String narrowPet = narrowing().get("src/com/rosetta/test/model/functions/NarrowPet.py").toString();
        testUtils.assertGeneratedContainsExpectedString(narrowPet,
                "from com.rosetta.test.model.DogB import DogB");
        testUtils.assertGeneratedContainsExpectedString(narrowPet,
                "from com.rosetta.test.model.Circle import Circle");
        testUtils.assertGeneratedContainsExpectedString(narrowPet, "), DogB) else None)");
        testUtils.assertGeneratedDoesNotContain(narrowPet, "com_rosetta_test_model_DogB");
    }
}
