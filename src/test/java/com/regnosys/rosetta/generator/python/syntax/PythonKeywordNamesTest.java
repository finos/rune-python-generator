/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.syntax;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.generator.python.util.RuneToPythonMapper;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;

/**
 * A name in a model that is a Python keyword must not be written as it is in the generated code.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
public class PythonKeywordNamesTest {

    /**
     * Python's keywords and soft keywords. Some, such as {@code if}, are also keywords in Rune, so the
     * models write each name with ^, as Rune requires for those.
     */
    private static final List<String> KEYWORDS = List.of(
            "False", "None", "True", "_", "and", "as", "assert", "async", "await", "break", "case", "class", "continue",
            "def", "del", "elif", "else", "except", "finally", "for", "from", "global", "if", "import", "in", "is",
            "lambda", "match", "nonlocal", "not", "or", "pass", "raise", "return", "try", "type", "while", "with",
            "yield");

    /** The keywords that Python also accepts as names in most places. A closure parameter can be one. */
    private static final List<String> SOFT_KEYWORDS = List.of("_", "case", "match", "type");

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    /**
     * Repeats a part of a model for every keyword.
     *
     * @param template the part of the model, with KEYWORD in place of the name
     * @return the parts, one after the other
     */
    private static String forEachKeyword(String template) {
        return KEYWORDS.stream()
                .map(keyword -> template.replace("KEYWORD", keyword))
                .collect(Collectors.joining());
    }

    /**
     * Generates a function for each keyword and checks that the code has the keyword's Python name.
     *
     * @param keywords the keywords to use as names
     * @param template a function called FooKEYWORD, with KEYWORD in place of the name
     * @param expected the texts that the code must contain, with KEYWORD in place of the name
     */
    private void assertRenamedInFunctions(List<String> keywords, String template, String... expected) {
        String model = """
                type Flags:
                """
                + forEachKeyword("    ^KEYWORD int (0..1)\n")
                + keywords.stream().map(keyword -> template.replace("KEYWORD", keyword)).collect(Collectors.joining());
        Map<String, CharSequence> python = testUtils.generatePythonFromString(model);
        List<String> notRenamed = keywords.stream()
                .filter(keyword -> {
                    String code = python.get("src/com/rosetta/test/model/functions/Foo" + keyword + ".py").toString();
                    return !Stream.of(expected).allMatch(text -> code.contains(text.replace("KEYWORD", keyword)));
                })
                .toList();
        assertEquals(List.of(), notRenamed, "Keywords that are not renamed");
    }

    @Test
    public void testEveryKeywordIsRenamed() {
        for (String keyword : KEYWORDS) {
            assertEquals("rune_attr_" + keyword, RuneToPythonMapper.mangleName(keyword));
        }
    }

    @Test
    public void testOtherNamesAreNotRenamed() {
        for (String name : List.of("value", "Class", "classes", "none", "print")) {
            assertEquals(name, RuneToPythonMapper.mangleName(name));
        }
    }

    @Test
    public void testAttributes() {
        String python = testUtils.generatePythonFromString(
                "type Foo:\n" + forEachKeyword("    ^KEYWORD int (0..1)\n"))
                .get("src/com/rosetta/test/model/Foo.py").toString();
        for (String keyword : KEYWORDS) {
            testUtils.assertGeneratedContainsExpectedString(python,
                    "\n    rune_attr_" + keyword + ": Optional[int] = Field(None, description='')\n");
            testUtils.assertGeneratedDoesNotContain(python, "\n    " + keyword + ":");
        }
    }

    @Test
    public void testAttributesInConditions() {
        String python = testUtils.generatePythonFromString(
                "type Foo:\n" + forEachKeyword("    ^KEYWORD int (0..1)\n")
                        + forEachKeyword("\n    condition CheckKEYWORD:\n        ^KEYWORD exists\n"))
                .get("src/com/rosetta/test/model/Foo.py").toString();
        for (String keyword : KEYWORDS) {
            testUtils.assertGeneratedContainsExpectedString(python,
                    "_result = rune_attr_exists(rune_resolve_attr(self, \"rune_attr_" + keyword + "\"))");
        }
    }

    @Test
    public void testAliases() {
        String python = testUtils.generatePythonFromString("""
                func Foo:
                    inputs:
                        n int (1..1)
                    output:
                        result int (0..*)
                """
                + forEachKeyword("    alias ^KEYWORD: n + 1\n")
                + forEachKeyword("    add result: ^KEYWORD\n"))
                .get("src/com/rosetta/test/model/functions/Foo.py").toString();
        for (String keyword : KEYWORDS) {
            testUtils.assertGeneratedContainsExpectedString(python, "\n    def _alias_" + keyword + "():\n");
            testUtils.assertGeneratedContainsExpectedString(python, "_alias_" + keyword + "()");
            testUtils.assertGeneratedDoesNotContain(python, "\n    " + keyword + " = ");
        }
    }

    @Test
    public void testFunctionInputs() {
        // #388
        assertRenamedInFunctions(KEYWORDS, """

                func FooKEYWORD:
                    inputs:
                        ^KEYWORD int (1..1)
                    output:
                        result int (1..1)
                    set result: ^KEYWORD + 1
                """,
                "\ndef FooKEYWORD(rune_attr_KEYWORD: int) -> int:\n",
                "\n    rune_attr_KEYWORD = rune_cow(rune_attr_KEYWORD)\n");
    }

    @Test
    public void testFunctionOutputs() {
        // #388
        assertRenamedInFunctions(KEYWORDS, """

                func FooKEYWORD:
                    inputs:
                        n int (1..1)
                    output:
                        ^KEYWORD int (1..1)
                    set ^KEYWORD: n
                """,
                "\n    rune_attr_KEYWORD = rune_resolve_attr(self, \"n\")\n",
                "\n    return rune_attr_KEYWORD\n");
    }

    @Test
    public void testClosureParameters() {
        // #388
        List<String> keywords = KEYWORDS.stream().filter(keyword -> !SOFT_KEYWORDS.contains(keyword)).toList();
        assertRenamedInFunctions(keywords, """

                func FooKEYWORD:
                    inputs:
                        ns int (0..*)
                    output:
                        result int (0..*)
                    set result: ns extract ^KEYWORD [ ^KEYWORD ]
                """,
                "lambda rune_attr_KEYWORD: rune_attr_KEYWORD,");
    }

    @Test
    public void testAttributesInConstructors() {
        // #388
        assertRenamedInFunctions(KEYWORDS, """

                func FooKEYWORD:
                    output:
                        result Flags (1..1)
                    set result: Flags { ^KEYWORD: 1, ... }
                """,
                "Flags(rune_attr_KEYWORD=1)");
    }

    @Test
    public void testAttributesInSetPaths() {
        // #388
        assertRenamedInFunctions(KEYWORDS, """

                func FooKEYWORD:
                    inputs:
                        flags Flags (1..1)
                    output:
                        result Flags (1..1)
                    set result: flags
                    set result -> ^KEYWORD: 2
                """,
                "\n    result.rune_attr_KEYWORD = 2\n");
    }

    @Test
    public void testAttributesInPaths() {
        // #388
        assertRenamedInFunctions(KEYWORDS, """

                func FooKEYWORD:
                    inputs:
                        flags Flags (1..1)
                    output:
                        result int (0..1)
                    set result: flags -> ^KEYWORD
                """,
                "\n    result = rune_resolve_attr(rune_resolve_attr(self, \"flags\"), \"rune_attr_KEYWORD\")\n");
    }

    @Test
    public void testAttributesInOneOfAndChoice() {
        // #388
        for (String condition : List.of("one-of", "required choice ^KEYWORD, other", "optional choice ^KEYWORD, other")) {
            for (String keyword : KEYWORDS) {
                String python = testUtils.generatePythonFromString("""
                        type Foo:
                            ^KEYWORD int (0..1)
                            other int (0..1)

                            condition Check: CONDITION
                        """.replace("CONDITION", condition).replace("KEYWORD", keyword))
                        .get("src/com/rosetta/test/model/Foo.py").toString();
                testUtils.assertGeneratedContainsExpectedString(python,
                        ", 'rune_attr_" + keyword + "', 'other', ");
            }
        }
    }

    @Test
    public void testReferences() {
        // #388
        String python = testUtils.generatePythonFromString("""
                metaType reference string

                type Bar:
                    [metadata key]
                    value int (1..1)

                type Foo:
                    class Bar (0..1)
                        [metadata reference]

                    condition Check:
                        class -> reference exists
                """).get("src/com/rosetta/test/model/Foo.py").toString();
        testUtils.assertGeneratedContainsExpectedString(python, "\n        'rune_attr_class': {'@key', ");
        testUtils.assertGeneratedContainsExpectedString(python, "self.resolve_ref_key(\"rune_attr_class\")");
    }

    @Test
    public void testNativeFunctions() {
        // #388
        assertRenamedInFunctions(KEYWORDS, """

                func FooKEYWORD:
                    [codeImplementation]
                    inputs:
                        ^KEYWORD int (1..1)
                    output:
                        KEYWORDResult int (1..1)
                """,
                "rune_execute_native('com.rosetta.test.model.functions.FooKEYWORD', rune_attr_KEYWORD)\n");
    }

    @Test
    public void testDispatchFunctions() {
        // #388
        String python = testUtils.generatePythonFromString("""
                enum Side:
                    Buy
                    Sell

                func Foo:
                    inputs:
                        match Side (1..1)
                        class int (1..1)
                    output:
                        return int (1..1)

                func Foo(match: Side -> Buy):
                    set return: class
                """).get("src/com/rosetta/test/model/functions/Foo.py").toString();
        testUtils.assertGeneratedContainsExpectedString(python, "    match rune_attr_match:\n");
        testUtils.assertGeneratedContainsExpectedString(python,
                "return _Foo_BUY(rune_attr_match, rune_attr_class)\n");
        testUtils.assertGeneratedContainsExpectedString(python, "ValueError(f\"Enum value {rune_attr_match} not");
        testUtils.assertGeneratedContainsExpectedString(python,
                "\n    rune_attr_return = rune_resolve_attr(self, \"rune_attr_class\")\n");
    }

    @Test
    public void testOnlyExists() {
        // #388
        assertRenamedInFunctions(KEYWORDS, """

                func FooKEYWORD:
                    inputs:
                        flags Flags (0..1)
                    output:
                        result boolean (0..1)
                    set result: flags -> ^KEYWORD only exists
                """,
                "\"rune_attr_KEYWORD\"", "== {\"rune_attr_KEYWORD\"}");
    }

    @Test
    public void testDeepPaths() {
        // #388
        Map<String, CharSequence> python = testUtils.generatePythonFromString("""
                type Bar:
                    ^type int (0..1)

                type Baz:
                    ^type int (0..1)

                choice Either:
                    Bar
                    Baz

                func Foo:
                    inputs:
                        either Either (0..1)
                    output:
                        result int (0..1)
                    set result: either ->> ^type
                """);
        testUtils.assertGeneratedContainsExpectedString(
                python.get("src/com/rosetta/test/model/functions/Foo.py").toString(),
                "rune_resolve_deep_attr(rune_resolve_attr(self, \"either\"), \"rune_attr_type\")");
        testUtils.assertGeneratedContainsExpectedString(
                python.get("src/com/rosetta/test/model/Either.py").toString(),
                "_CHOICE_ALIAS_MAP ={\"rune_attr_type\":[");
    }
}
