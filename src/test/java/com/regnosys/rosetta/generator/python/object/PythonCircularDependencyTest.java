/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.object;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;
import java.util.Map;

/**
 * This is an Anchor test for circular dependencies and complex generation patterns.
 * Every element of this test needs to check the entire generated Python.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class PythonCircularDependencyTest {

    /**
     * PythonGeneratorTestUtils is used to generate Python code from Rosetta models.
     */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    @Test
    public void testLazyConstruction() {
        String model = """
                namespace rosetta_dsl.test.semantic.object_construction
                type C:
                    p1 int(1..1)
                    p2 int(1..1)


                func TestLazyConstruction:
                    output:
                        result C(1..1)
                    set result->p1: 1
                    set result->p2: 2
                """;

        testUtils.assertBundleContainsExpectedString(model, "result = ObjectBuilder(C)");
        testUtils.assertBundleContainsExpectedString(model, "result.p1 = 1");
        testUtils.assertBundleContainsExpectedString(model, "result.p2 = 2");
    }

    @Test
    public void testForCircularDependency() {
        String model = """
                namespace rosetta_dsl.test.model.circular_dependency

                type Bar1: <"Test Circular Dependency">
                    number1 int(1..1)
                    bar2 Bar2(0..1)
                type Bar2:
                    number2 int(1..1)
                    bar1 Bar1(0..1)
                    condition Test:
                        if bar1 exists
                            then bar1->number1 > 0
                """;

        testUtils.assertBundleContainsExpectedString(model, "# Phase 2: Delayed Annotation Updates");
        testUtils.assertBundleContainsExpectedString(model,
                "rosetta_dsl_test_model_circular_dependency_Bar1.__annotations__[\"bar2\"] = Annotated[Optional[rosetta_dsl_test_model_circular_dependency_Bar2], rosetta_dsl_test_model_circular_dependency_Bar2._serializer(), rosetta_dsl_test_model_circular_dependency_Bar2._validator()]");
        testUtils.assertBundleContainsExpectedString(model,
                "rosetta_dsl_test_model_circular_dependency_Bar2.__annotations__[\"bar1\"] = Annotated[Optional[rosetta_dsl_test_model_circular_dependency_Bar1], rosetta_dsl_test_model_circular_dependency_Bar1._serializer(), rosetta_dsl_test_model_circular_dependency_Bar1._validator()]");

        testUtils.assertBundleContainsExpectedString(model,
                "rosetta_dsl_test_model_circular_dependency_Bar1.model_fields[\"bar2\"].annotation = Optional[rosetta_dsl_test_model_circular_dependency_Bar2]");
        testUtils.assertBundleContainsExpectedString(model,
                "rosetta_dsl_test_model_circular_dependency_Bar2.model_fields[\"bar1\"].annotation = Optional[rosetta_dsl_test_model_circular_dependency_Bar1]");

        // Bundled classes use defer_build=True (cheaper build) + Phase 3 model_rebuild (correctness)
        testUtils.assertBundleContainsExpectedString(model, "model_rebuild(force=True)");
        testUtils.assertBundleContainsExpectedString(model, "model_config = ConfigDict(defer_build=True)");
    }

    /**
     * Test case for attribute circular dependency.
     */
    @Test
    public void testAttributeCircularDependency() {
        String model = """
                type CircularA:
                    b CircularB (1..1)

                type CircularB:
                    a CircularA (1..1)
                """;

        testUtils.assertBundleContainsExpectedString(model, "class com_rosetta_test_model_CircularA(BaseDataClass):");
        testUtils.assertBundleContainsExpectedString(model, "_FQRTN: ClassVar[str] = 'com.rosetta.test.model.CircularA'");
        testUtils.assertBundleContainsExpectedString(model, "b: None = Field(..., description='')");

        testUtils.assertBundleContainsExpectedString(model, "class com_rosetta_test_model_CircularB(BaseDataClass):");
        testUtils.assertBundleContainsExpectedString(model, "_FQRTN: ClassVar[str] = 'com.rosetta.test.model.CircularB'");
        testUtils.assertBundleContainsExpectedString(model, "a: None = Field(..., description='')");

        testUtils.assertBundleContainsExpectedString(model, "# Phase 2: Delayed Annotation Updates");
        testUtils.assertBundleContainsExpectedString(model,
                "com_rosetta_test_model_CircularA.__annotations__[\"b\"] = Annotated[com_rosetta_test_model_CircularB, com_rosetta_test_model_CircularB._serializer(), com_rosetta_test_model_CircularB._validator()]");
        testUtils.assertBundleContainsExpectedString(model,
                "com_rosetta_test_model_CircularB.__annotations__[\"a\"] = Annotated[com_rosetta_test_model_CircularA, com_rosetta_test_model_CircularA._serializer(), com_rosetta_test_model_CircularA._validator()]");

        testUtils.assertBundleContainsExpectedString(model,
                "com_rosetta_test_model_CircularA.model_fields[\"b\"].annotation = com_rosetta_test_model_CircularB");
        testUtils.assertBundleContainsExpectedString(model,
                "com_rosetta_test_model_CircularB.model_fields[\"a\"].annotation = com_rosetta_test_model_CircularA");

        // Bundled classes use defer_build=True (cheaper build) + Phase 3 model_rebuild (correctness)
        testUtils.assertBundleContainsExpectedString(model, "model_rebuild(force=True)");
        testUtils.assertBundleContainsExpectedString(model, "model_config = ConfigDict(defer_build=True)");
    }

    /**
     * Bundled types must have proxy stubs at their FQ-path files so that
     * external code can import via the fully-qualified name without touching
     * _bundle.py directly.
     */
    @Test
    public void testProxyStubsForBundledTypes() {
        // Attribute cycle: CircularA ↔ CircularB (default namespace → com._bundle)
        Map<String, CharSequence> gfAttr = testUtils.generatePythonFromString(
                """
                type CircularA:
                    b CircularB (1..1)

                type CircularB:
                    a CircularA (1..1)
                """);

        String proxyCircularA = gfAttr.get("src/com/rosetta/test/model/CircularA.py").toString();
        testUtils.assertGeneratedContainsExpectedString(proxyCircularA, "def __getattr__(name: str):");
        testUtils.assertGeneratedContainsExpectedString(proxyCircularA, "import com._bundle as _b");
        testUtils.assertGeneratedContainsExpectedString(proxyCircularA, "_v = _b.com_rosetta_test_model_CircularA");
        testUtils.assertGeneratedContainsExpectedString(proxyCircularA, "globals()['CircularA'] = _v");
        testUtils.assertGeneratedContainsExpectedString(proxyCircularA, "# EOF");
        testUtils.assertGeneratedDoesNotContain(proxyCircularA, "class ");

        String proxyCircularB = gfAttr.get("src/com/rosetta/test/model/CircularB.py").toString();
        testUtils.assertGeneratedContainsExpectedString(proxyCircularB, "def __getattr__(name: str):");
        testUtils.assertGeneratedContainsExpectedString(proxyCircularB, "_v = _b.com_rosetta_test_model_CircularB");
        testUtils.assertGeneratedContainsExpectedString(proxyCircularB, "globals()['CircularB'] = _v");
        testUtils.assertGeneratedContainsExpectedString(proxyCircularB, "# EOF");
        testUtils.assertGeneratedDoesNotContain(proxyCircularB, "class ");

        // Inheritance cycle: Parent ↔ Child (default namespace → com._bundle)
        Map<String, CharSequence> gfInh = testUtils.generatePythonFromString(
                """
                type Parent:
                    child Child (0..1)

                type Child extends Parent:
                    val int (1..1)
                """);

        String proxyParent = gfInh.get("src/com/rosetta/test/model/Parent.py").toString();
        testUtils.assertGeneratedContainsExpectedString(proxyParent, "def __getattr__(name: str):");
        testUtils.assertGeneratedContainsExpectedString(proxyParent, "_v = _b.com_rosetta_test_model_Parent");
        testUtils.assertGeneratedContainsExpectedString(proxyParent, "globals()['Parent'] = _v");
        testUtils.assertGeneratedContainsExpectedString(proxyParent, "# EOF");

        String proxyChild = gfInh.get("src/com/rosetta/test/model/Child.py").toString();
        testUtils.assertGeneratedContainsExpectedString(proxyChild, "def __getattr__(name: str):");
        testUtils.assertGeneratedContainsExpectedString(proxyChild, "_v = _b.com_rosetta_test_model_Child");
        testUtils.assertGeneratedContainsExpectedString(proxyChild, "globals()['Child'] = _v");
        testUtils.assertGeneratedContainsExpectedString(proxyChild, "# EOF");
    }

    /**
     * Test case for inheritance circular dependency.
     */
    @Test
    public void testInheritanceCircularDependency() {
        String model = """
                type Parent:
                    child Child (0..1)

                type Child extends Parent:
                    val int (1..1)
                """;

        String generatedPython = testUtils.generatePythonAndExtractBundle(model);

        int parentIndex = generatedPython.indexOf("class com_rosetta_test_model_Parent");
        int childIndex = generatedPython.indexOf("class com_rosetta_test_model_Child(com_rosetta_test_model_Parent)");

        assertTrue(parentIndex != -1, "Parent class definition not found");
        assertTrue(childIndex != -1, "Child class definition not found");
        assertTrue(parentIndex < childIndex, "Parent must be defined before Child for inheritance to work");
    }

    /**
     * Test case for circular dependency implementation.
     */
    @Test
    public void testCircularDependencyImplementation() {
        Map<String, CharSequence> gf = testUtils.generatePythonFromString(
                """
                namespace rosetta_dsl.test.language.CircularDependency

                type A:
                        b B (1..1)

                type B:
                        a A (0..1)
                """);

        String generatedPython = gf.get("src/rosetta_dsl/_bundle.py").toString();

        // 1. Verify Clean Definitions in Phase 1
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "class rosetta_dsl_test_language_CircularDependency_A(BaseDataClass):");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "b: None = Field(..., description='')");

        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "class rosetta_dsl_test_language_CircularDependency_B(BaseDataClass):");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "a: None = Field(None, description='')");

        // 2. Verify Delayed Annotation Updates in Phase 2
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "rosetta_dsl_test_language_CircularDependency_A.__annotations__[\"b\"] = Annotated[rosetta_dsl_test_language_CircularDependency_B, rosetta_dsl_test_language_CircularDependency_B._serializer(), rosetta_dsl_test_language_CircularDependency_B._validator()]");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "rosetta_dsl_test_language_CircularDependency_B.__annotations__[\"a\"] = Annotated[Optional[rosetta_dsl_test_language_CircularDependency_A], rosetta_dsl_test_language_CircularDependency_A._serializer(), rosetta_dsl_test_language_CircularDependency_A._validator()]");

        // 2b. Verify model_fields annotation updates (picked up by Pydantic at first use via defer_build)
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "rosetta_dsl_test_language_CircularDependency_A.model_fields[\"b\"].annotation = rosetta_dsl_test_language_CircularDependency_B");
        testUtils.assertGeneratedContainsExpectedString(generatedPython,
                "rosetta_dsl_test_language_CircularDependency_B.model_fields[\"a\"].annotation = Optional[rosetta_dsl_test_language_CircularDependency_A]");

        // 3. Phase 3 model_rebuild calls present — needed alongside defer_build=True for correctness
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "model_rebuild(force=True)");
        testUtils.assertGeneratedContainsExpectedString(generatedPython, "model_config = ConfigDict(defer_build=True)");

        // 4. Verify Proxy Stubs at FQ paths — external imports must always use
        //    the fully-qualified path, never import from _bundle directly.
        String proxyA = gf.get("src/rosetta_dsl/test/language/CircularDependency/A.py").toString();
        testUtils.assertGeneratedContainsExpectedString(proxyA, "# pylint: disable=unused-import");
        testUtils.assertGeneratedContainsExpectedString(proxyA, "def __getattr__(name: str):");
        testUtils.assertGeneratedContainsExpectedString(proxyA, "import rosetta_dsl._bundle as _b");
        testUtils.assertGeneratedContainsExpectedString(proxyA,
                "_v = _b.rosetta_dsl_test_language_CircularDependency_A");
        testUtils.assertGeneratedContainsExpectedString(proxyA, "globals()['A'] = _v");
        testUtils.assertGeneratedContainsExpectedString(proxyA, "# EOF");

        String proxyB = gf.get("src/rosetta_dsl/test/language/CircularDependency/B.py").toString();
        testUtils.assertGeneratedContainsExpectedString(proxyB, "# pylint: disable=unused-import");
        testUtils.assertGeneratedContainsExpectedString(proxyB, "def __getattr__(name: str):");
        testUtils.assertGeneratedContainsExpectedString(proxyB,
                "_v = _b.rosetta_dsl_test_language_CircularDependency_B");
        testUtils.assertGeneratedContainsExpectedString(proxyB, "globals()['B'] = _v");
        testUtils.assertGeneratedContainsExpectedString(proxyB, "# EOF");
    }

    /**
     * A standalone function refers to a bundled type by its stub name, which its file imports.
     * The bundle name is only defined in _bundle.py.
     */
    @Test
    public void testStandaloneFunctionUsesStubNameForBundledType() {
        Map<String, CharSequence> python = testUtils.generatePythonFromString(
                """
                type GroupB1:
                    value number (0..1)
                    groupB2 GroupB2 (0..1)

                type GroupB2:
                    groupB1 GroupB1 (0..1)

                func MakeGroupB1:
                    inputs:
                        value number (0..1)
                    output:
                        result GroupB1 (0..1)
                    set result:
                        GroupB1 { value: value, ... }

                func SetPathGroupB1:
                    inputs:
                        value number (0..1)
                    output:
                        result GroupB1 (0..1)
                    set result -> value:
                        value
                """);
        String make = python.get("src/com/rosetta/test/model/functions/MakeGroupB1.py").toString();
        testUtils.assertGeneratedContainsExpectedString(make,
                "from com.rosetta.test.model.GroupB1 import GroupB1");
        testUtils.assertGeneratedContainsExpectedString(make, "result = GroupB1(value=");
        testUtils.assertGeneratedDoesNotContain(make, "com_rosetta_test_model_GroupB1");

        String setPath = python.get("src/com/rosetta/test/model/functions/SetPathGroupB1.py").toString();
        testUtils.assertGeneratedContainsExpectedString(setPath, "result = ObjectBuilder(GroupB1)");
        testUtils.assertGeneratedDoesNotContain(setPath, "com_rosetta_test_model_GroupB1");
    }

    /**
     * A standalone class condition imports a bundled type it builds, inside the condition, and a
     * bundled condition does the same for a standalone type. The bundle itself keeps the bundle
     * name for bundled types.
     */
    @Test
    public void testConditionsImportTypesTheyBuild() {
        Map<String, CharSequence> python = testUtils.generatePythonFromString(
                """
                type GroupB1:
                    value number (0..1)
                    groupB2 GroupB2 (0..1)

                type GroupB2:
                    groupB1 GroupB1 (0..1)

                    condition BuildsStandaloneType:
                        Leaf { value: 1 } -> value = 1

                    condition BuildsBundledType:
                        GroupB1 { value: 1, ... } -> value = 1

                type Leaf:
                    value number (0..1)

                type Checker:
                    value number (0..1)

                    condition BuildsBundledType:
                        GroupB1 { value: 1, ... } -> value = 1
                """);
        String checker = python.get("src/com/rosetta/test/model/Checker.py").toString();
        testUtils.assertAppearsAfter(checker, "def condition_0_BuildsBundledType(self):",
                "        from com.rosetta.test.model.GroupB1 import GroupB1");
        testUtils.assertGeneratedDoesNotContain(checker, "com_rosetta_test_model_GroupB1");

        String bundle = python.get("src/com/_bundle.py").toString();
        testUtils.assertAppearsAfter(bundle, "def condition_0_BuildsStandaloneType(self):",
                "        from com.rosetta.test.model.Leaf import Leaf");
        testUtils.assertGeneratedContainsExpectedString(bundle, "com_rosetta_test_model_GroupB1(value=1)");
    }

    /**
     * A bundled field gets its metadata serializer and validator on the field pydantic builds,
     * not only in __annotations__, so its metadata (such as @key:scoped) is written. A bundled
     * field inherited by a bundled subclass gets them on the subclass too. A field with no
     * serializer or validator gets no metadata line.
     */
    @Test
    public void testBundledFieldGetsMetadataSerializerAndValidator() {
        Map<String, CharSequence> python = testUtils.generatePythonFromString(
                """
                type Measure:
                    value number (0..1)

                type Holder:
                    measure Measure (0..1)
                        [metadata location]
                    back Back (0..1)

                type ChildHolder extends Holder:
                    extra number (0..1)

                type Back:
                    holder Holder (0..1)
                """);
        String bundle = python.get("src/com/_bundle.py").toString();
        testUtils.assertGeneratedContainsExpectedString(bundle,
                "com_rosetta_test_model_Holder.model_fields[\"measure\"].metadata += "
                        + "[Measure._serializer(), Measure._validator(('@key:scoped', ))]");
        testUtils.assertGeneratedContainsExpectedString(bundle,
                "com_rosetta_test_model_ChildHolder.model_fields[\"measure\"].metadata += "
                        + "[Measure._serializer(), Measure._validator(('@key:scoped', ))]");
        testUtils.assertAppearsAfter(bundle,
                "com_rosetta_test_model_Holder.__annotations__[\"measure\"] = ",
                "com_rosetta_test_model_Holder.model_fields[\"measure\"].metadata += ");
    }
}
