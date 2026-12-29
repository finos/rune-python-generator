/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.syntax;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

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

    /** Python's keywords and soft keywords that are also keywords in Rune, so no name in a model can be one. */
    private static final List<String> ALSO_RUNE_KEYWORDS = List.of(
            "False", "True", "and", "as", "else", "for", "from", "if", "import", "in", "is", "or", "type", "with");

    /** Python's other keywords and soft keywords, which a model can use as names. */
    private static final List<String> ALLOWED_IN_RUNE = List.of(
            "None", "_", "assert", "async", "await", "break", "case", "class", "continue", "def", "del", "elif",
            "except", "finally", "global", "lambda", "match", "nonlocal", "not", "pass", "raise", "return", "try",
            "while", "yield");

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    /**
     * Repeats a part of a model for every keyword that a model can use as a name.
     *
     * @param template the part of the model, with KEYWORD in place of the name
     * @return the parts, one after the other
     */
    private static String forEachKeyword(String template) {
        return ALLOWED_IN_RUNE.stream()
                .map(keyword -> template.replace("KEYWORD", keyword))
                .collect(Collectors.joining());
    }

    @Test
    public void testEveryKeywordIsRenamed() {
        for (List<String> keywords : List.of(ALSO_RUNE_KEYWORDS, ALLOWED_IN_RUNE)) {
            for (String keyword : keywords) {
                assertEquals("rune_attr_" + keyword, RuneToPythonMapper.mangleName(keyword));
            }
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
                "type Foo:\n" + forEachKeyword("    KEYWORD int (0..1)\n"))
                .get("src/com/rosetta/test/model/Foo.py").toString();
        for (String keyword : ALLOWED_IN_RUNE) {
            testUtils.assertGeneratedContainsExpectedString(python,
                    "\n    rune_attr_" + keyword + ": Optional[int] = Field(None, description='')\n");
            testUtils.assertGeneratedDoesNotContain(python, "\n    " + keyword + ":");
        }
    }

    @Test
    public void testAttributesInConditions() {
        String python = testUtils.generatePythonFromString(
                "type Foo:\n" + forEachKeyword("    KEYWORD int (0..1)\n")
                        + forEachKeyword("\n    condition CheckKEYWORD:\n        KEYWORD exists\n"))
                .get("src/com/rosetta/test/model/Foo.py").toString();
        for (String keyword : ALLOWED_IN_RUNE) {
            testUtils.assertGeneratedContainsExpectedString(python,
                    "_result = rune_attr_exists(rune_resolve_attr(self, \"" + keyword + "\"))");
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
                + forEachKeyword("    alias KEYWORD: n + 1\n")
                + forEachKeyword("    add result: KEYWORD\n"))
                .get("src/com/rosetta/test/model/functions/Foo.py").toString();
        for (String keyword : ALLOWED_IN_RUNE) {
            testUtils.assertGeneratedContainsExpectedString(python, "\n    def _alias_" + keyword + "():\n");
            testUtils.assertGeneratedContainsExpectedString(python, "_alias_" + keyword + "()");
            testUtils.assertGeneratedDoesNotContain(python, "\n    " + keyword + " = ");
        }
    }
}
