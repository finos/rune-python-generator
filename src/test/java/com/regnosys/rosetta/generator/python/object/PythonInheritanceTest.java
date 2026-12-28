/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.object;

import jakarta.inject.Inject;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;
import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Tests for Python inheritance code generation using the standalone partitioning strategy.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("checkstyle:LineLength")
public class PythonInheritanceTest {

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    /**
     * Test case for multiple parents.
     */
    @Test
    public void testPythonClassGenerationWithMultipleParents() {
        String pythonString = testUtils.generatePythonFromString(
                """
                type D extends C:
                    dd string (0..1)
                type B extends A:
                    bb string (0..1)
                type C extends B:
                    cc string (0..1)
                type A:
                    aa string (0..1)
                """).toString();

        String expectedA = """
                class A(BaseDataClass):
                    model_config = ConfigDict(defer_build=True)
                    aa: Optional[str] = Field(None, description='')
                """;
        String expectedB = """
                from com.rosetta.test.model.A import A

                class B(A):
                    model_config = ConfigDict(defer_build=True)
                    bb: Optional[str] = Field(None, description='')
                """;
        String expectedC = """
                from com.rosetta.test.model.B import B

                class C(B):
                    model_config = ConfigDict(defer_build=True)
                    cc: Optional[str] = Field(None, description='')
                """;
        String expectedD = """
                from com.rosetta.test.model.C import C

                class D(C):
                    model_config = ConfigDict(defer_build=True)
                    dd: Optional[str] = Field(None, description='')
                """;
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedA);
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedB);
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedC);
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedD);
    }

    /**
     * Test case for super classes.
     */
    @Test
    public void testSuperClasses() {
        String pythonString = testUtils.generatePythonFromString(
                """
                namespace test

                type Foo extends Bar:

                type Bar extends Baz:

                type Baz:

                """).toString();

        String expectedBaz = """
                class Baz(BaseDataClass):
                    model_config = ConfigDict(defer_build=True)
                    pass
                """;

        String expectedBar = """
                from test.Baz import Baz

                class Bar(Baz):
                    model_config = ConfigDict(defer_build=True)
                    pass
                """;

        String expectedFoo = """
                from test.Bar import Bar

                class Foo(Bar):
                    model_config = ConfigDict(defer_build=True)
                    pass
                """;

        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedBaz);
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedBar);
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedFoo);
    }

    /**
     * Test case for enum value (enum inheritance).
     */
    @Test
    public void testEnumValue() {
        String pythonString = testUtils.generatePythonFromString(
                """
                namespace test
                version "1.2.3"

                enum Foo:
                    foo0 foo1

                enum Bar extends Foo:
                    bar

                enum Baz extends Bar:
                    baz
                """).toString();

        String expectedBar = """
                class Bar(rune.runtime.metadata._EnumWithMetaMixin, Enum):
                    BAR = "bar"
                    FOO_0 = "foo0"
                    FOO_1 = "foo1"
                """;

        String expectedBaz = """
                class Baz(rune.runtime.metadata._EnumWithMetaMixin, Enum):
                    BAR = "bar"
                    BAZ = "baz"
                    FOO_0 = "foo0"
                    FOO_1 = "foo1"
                """;

        String expectedFoo = """
                class Foo(rune.runtime.metadata._EnumWithMetaMixin, Enum):
                    FOO_0 = "foo0"
                    FOO_1 = "foo1"
                """;

        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedBar);
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedBaz);
        testUtils.assertGeneratedContainsExpectedString(pythonString, expectedFoo);
    }

    @Test
    public void testInheritance() {
        testUtils.assertBundleContainsExpectedString(
            """
            type A extends B:
                a string (1..1)

            type B:
                b string (1..1)
            """,
            """
            class B(BaseDataClass):
                model_config = ConfigDict(defer_build=True)
                b: str = Field(..., description='')
            """);

        testUtils.assertBundleContainsExpectedString(
            """
            type A extends B:
                a string (1..1)

            type B:
                b string (1..1)
            """,
            """
            class A(B):
                model_config = ConfigDict(defer_build=True)
                a: str = Field(..., description='')
            """);
    }

    @Test
    public void testExtendATypeWithSameAttribute() {
        testUtils.assertBundleContainsExpectedString(
            """
            type Foo:
                a string (0..1)
                b string (0..1)

            type Bar extends Foo:
                override a string (0..1)
            """,
            """
            class Foo(BaseDataClass):
                model_config = ConfigDict(defer_build=True)
                a: Optional[str] = Field(None, description='')
                b: Optional[str] = Field(None, description='')
            """);

        testUtils.assertBundleContainsExpectedString(
            """
            type Foo:
                a string (0..1)
                b string (0..1)

            type Bar extends Foo:
                override a string (0..1)
            """,
            """
            class Bar(Foo):
                model_config = ConfigDict(defer_build=True)
                a: Optional[str] = Field(None, description='')
            """);
    }

    @Test
    public void testSetAttributesOnEmptyClassWithInheritance() {
        testUtils.assertBundleContainsExpectedString(
            """
            type A extends B:

            type B:
                b string (1..1)
            """,
            """
            class A(B):
                model_config = ConfigDict(defer_build=True)
                pass
            """);
    }

    @Test
    public void testInheritanceWithDelayedUpdates() {
        String model = """
            type MeasureBase: <"Provides an abstract type to define a measure as a number associated to a unit. This type is abstract because all its attributes are optional. The types that extend it can specify further existence constraints.">
                value number (0..1) <"Specifies the value of the measure as a number. Optional because in a measure vector or schedule, this single value may be omitted.">
                unit UnitType (0..1) <"Qualifies the unit by which the amount is measured. Optional because a measure may be unit-less (e.g. when representing a ratio between amounts in the same unit).">

            type Measure extends MeasureBase: <"Defines a concrete measure as a number associated to a unit. It extends MeasureBase by requiring the value attribute to be present. A measure may be unit-less so the unit attribute is still optional.">
                condition ValueExists:
                    value exists

            type UnitType: <"Defines the unit to be used for price, quantity, or other purposes">
                capacityUnit CapacityUnitEnum (0..1) <"Provides an enumerated value for a capacity unit, generally used in the context of defining quantities for commodities.">
                weatherUnit WeatherUnitEnum (0..1) <"Provides an enumerated values for a weather unit, generally used in the context of defining quantities for commodities.">
                financialUnit FinancialUnitEnum (0..1) <"Provides an enumerated value for financial units, generally used in the context of defining quantities for securities.">
                currency string (0..1) <"Defines the currency to be used as a unit for a price, quantity, or other purpose."> [metadata scheme]
                condition UnitType:
                    one-of

            enum CapacityUnitEnum: <"Provides enumerated values for capacity units, generally used in the context of defining quantities for commodities.">
                ALW <"Denotes Allowances as standard unit.">
                BBL <"Denotes a Barrel as a standard unit.">
                BCF <"Denotes Billion Cubic Feet as a standard unit.">

            enum WeatherUnitEnum: <"Provides enumerated values for weather units, generally used in the context of defining quantities for commodities.">
                CDD <"Denotes Cooling Degree Days as a standard unit.">
                CPD <"Denotes Critical Precipitation Day as a standard unit.">
                HDD <"Heating Degree Day as a standard unit.">

            enum FinancialUnitEnum: <"Provides enumerated values for financial units, generally used in the context of defining quantities for securities.">
                Contract <"Denotes financial contracts, such as listed futures and options.">
                ContractualProduct <"Denotes a Contractual Product as defined in the CDM.  This unit type would be used when the price applies to the whole product, for example, in the case of a premium expressed as a cash amount.">
                IndexUnit <"Denotes a price expressed in index points, e.g. for a stock index.">
            """;

        testUtils.assertBundleContainsExpectedString(model,
            """
            class MeasureBase(BaseDataClass):
                model_config = ConfigDict(defer_build=True)
                \"\"\"
                Provides an abstract type to define a measure as a number associated to a unit. This type is abstract because all its attributes are optional. The types that extend it can specify further existence constraints.
                \"\"\"
                value: Optional[Decimal] = Field(None, description='Specifies the value of the measure as a number. Optional because in a measure vector or schedule, this single value may be omitted.')
                \"\"\"
                Specifies the value of the measure as a number. Optional because in a measure vector or schedule, this single value may be omitted.
                \"\"\"
                unit: Annotated[Optional[UnitType], UnitType._serializer(), UnitType._validator()] = Field(None, description='Qualifies the unit by which the amount is measured. Optional because a measure may be unit-less (e.g. when representing a ratio between amounts in the same unit).')
                \"\"\"
                Qualifies the unit by which the amount is measured. Optional because a measure may be unit-less (e.g. when representing a ratio between amounts in the same unit).
                \"\"\"
            """);

        testUtils.assertBundleContainsExpectedString(model,
            """
            class Measure(MeasureBase):
                model_config = ConfigDict(defer_build=True)
                \"\"\"
                Defines a concrete measure as a number associated to a unit. It extends MeasureBase by requiring the value attribute to be present. A measure may be unit-less so the unit attribute is still optional.
                \"\"\"

                @_rune_condition
                def condition_0_ValueExists(self):
                    item = self
                    _result = _rune_attr_exists(_rune_resolve_attr(self, "value"))
                    return True if _result is None else _result
            """);

        testUtils.assertBundleContainsExpectedString(model,
            """
            class UnitType(BaseDataClass):
                model_config = ConfigDict(defer_build=True)
                \"\"\"
                Defines the unit to be used for price, quantity, or other purposes
                \"\"\"
                capacityUnit: Optional[com.rosetta.test.model.CapacityUnitEnum.CapacityUnitEnum] = Field(None, description='Provides an enumerated value for a capacity unit, generally used in the context of defining quantities for commodities.')
                \"\"\"
                Provides an enumerated value for a capacity unit, generally used in the context of defining quantities for commodities.
                \"\"\"
                weatherUnit: Optional[com.rosetta.test.model.WeatherUnitEnum.WeatherUnitEnum] = Field(None, description='Provides an enumerated values for a weather unit, generally used in the context of defining quantities for commodities.')
                \"\"\"
                Provides an enumerated values for a weather unit, generally used in the context of defining quantities for commodities.
                \"\"\"
                financialUnit: Optional[com.rosetta.test.model.FinancialUnitEnum.FinancialUnitEnum] = Field(None, description='Provides an enumerated value for financial units, generally used in the context of defining quantities for securities.')
                \"\"\"
                Provides an enumerated value for financial units, generally used in the context of defining quantities for securities.
                \"\"\"
                currency: Annotated[Optional[StrWithMeta], StrWithMeta._serializer(), StrWithMeta._validator(('@scheme', ))] = Field(None, description='Defines the currency to be used as a unit for a price, quantity, or other purpose.')
                \"\"\"
                Defines the currency to be used as a unit for a price, quantity, or other purpose.
                \"\"\"

                @_rune_condition
                def condition_0_UnitType(self):
                    item = self
                    return _rune_check_one_of(item, 'capacityUnit', 'weatherUnit', 'financialUnit', 'currency', necessity=True)
            """);
    }

    /**
     * A field of a data type in a standalone class gets the runtime's serializer and
     * validator even without metadata, so a subtype keeps its type and `@type` (#329).
     */
    @Test
    public void testStandaloneDataTypeFieldHasSerializerAndValidator() {
        String model = """
            type Animal:
                name string (1..1)

            type Dog extends Animal:
                breed string (1..1)

            type Owner:
                pet Animal (0..1)
                pets Animal (0..*)
                firstPet Animal (1..1)
            """;
        testUtils.assertBundleContainsExpectedString(model,
            "pet: Annotated[Optional[Animal], Animal._serializer(), Animal._validator()] = Field(None, description='')");
        testUtils.assertBundleContainsExpectedString(model,
            "pets: Annotated[Optional[list[Animal | None]], Animal._serializer(), Animal._validator()] = Field(None, description='')");
        testUtils.assertBundleContainsExpectedString(model,
            "firstPet: Annotated[Animal, Animal._serializer(), Animal._validator()] = Field(..., description='')");
    }
}
