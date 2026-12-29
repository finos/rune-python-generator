/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.syntax;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.regnosys.rosetta.generator.python.PythonGeneratorTestUtils;
import com.regnosys.rosetta.tests.RosettaInjectorProvider;

import jakarta.inject.Inject;

/**
 * A model can use the name of a Python built-in for an input or a closure parameter, so generated
 * expressions must call built-ins through {@code _builtins}.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
public class PythonQualifiedBuiltinsTest {

    /** Python's built-in functions and types, and the exceptions that generated code could use. */
    private static final Set<String> BUILTINS = Set.of(("""
            abs aiter all anext any ascii bin bool breakpoint bytearray bytes callable chr classmethod compile \
            complex delattr dict dir divmod enumerate eval exec filter float format frozenset getattr globals \
            hasattr hash help hex id input int isinstance issubclass iter len list locals map max memoryview min \
            next object oct open ord pow print property range repr reversed round set setattr slice sorted \
            staticmethod str sum super tuple vars zip \
            ArithmeticError AttributeError Exception IndexError KeyError LookupError NotImplementedError \
            RuntimeError StopIteration TypeError ValueError""").split(" "));

    /** The built-ins that the generator uses in expressions. */
    private static final List<String> USED = List.of(
            "all", "bool", "dict", "enumerate", "int", "isinstance", "len", "map", "max", "min", "next", "reversed",
            "set", "sum", "zip");

    /** Text and comments, in which a name is not code. */
    private static final Pattern NOT_CODE = Pattern.compile(
            "(?s)\"\"\".*?\"\"\"|'''.*?'''|\"(?:\\\\.|[^\"\\\\\n])*\"|'(?:\\\\.|[^'\\\\\n])*'|#[^\n]*");

    /** A name that is not an attribute of something else. */
    private static final Pattern NAME = Pattern.compile("(?<![\\w.])[A-Za-z]\\w*");

    /** Every kind of expression. None of the names in the model is that of a built-in. */
    private static final String MODEL = """
            enum Side:
                Buy
                Sell

            type Leg:
                amount number (0..1)
                sizes int (0..*)
                inner Leg (0..1)

                condition OnlyAmount:
                    if amount exists then sizes is absent or sizes count > 1

                condition EveryItem:
                    sizes all > 0 and sizes any < 100

                condition Choices:
                    required choice amount, sizes

            type Cash:
                amount number (1..1)

            type Stock:
                amount number (1..1)

            type Bond extends Cash:
                rate number (0..1)

            choice Asset:
                Cash
                Stock

            func Lists:
                inputs:
                    flag boolean (0..1)
                    ns int (0..*)
                    n int (0..1)
                    legs Leg (0..*)
                output:
                    result int (0..*)
                alias either: if flag then ns else n
                condition Guard:
                    flag and n > 0 or ns contains 1 or ns disjoint [2, 3]
                set result: either distinct
                add result: either sort
                add result: either reverse
                add result: either filter [ item > 1 ]
                add result: either extract [ item + 1 ]
                add result: either then distinct
                add result: either default 7
                add result: [either, 9, n]
                add result: legs extract [ sizes ] then flatten
                add result: legs distinct count
                add result: legs sort [ sizes count ] then extract [ sizes sum ]

            func Items:
                inputs:
                    ns int (0..*)
                    legs Leg (0..*)
                output:
                    result int (0..*)
                add result: ns first
                add result: ns last
                add result: ns sum
                add result: ns min
                add result: ns max
                add result: ns only-element
                add result: ns count
                add result: ns reduce p, q [ p * q - 1 ]
                add result: legs max [ sizes count ] -> sizes
                add result: legs min [ sizes count ] -> sizes

            func Tests:
                inputs:
                    ns int (0..*)
                    ms int (0..*)
                    leg Leg (0..1)
                output:
                    result boolean (0..*)
                add result: ns exists
                add result: ns single exists
                add result: ns multiple exists
                add result: ns is absent
                add result: ns = ms
                add result: ns <> ms
                add result: ns any = 1
                add result: ns all <> 1
                add result: ns all >= 1
                add result: ns any <= 1
                add result: leg -> amount only exists

            func Texts:
                inputs:
                    words string (0..*)
                    n number (0..1)
                    side Side (0..1)
                output:
                    result string (0..*)
                add result: words join ","
                add result: n to-string
                add result: side to-string
                add result: side switch Buy then "b", default "s"
                add result: words first switch "a" then "b", default "c"

            func Conversions:
                inputs:
                    word string (1..1)
                    n number (1..1)
                output:
                    result int (0..*)
                add result: word to-int
                add result: if word to-number > 1.5 then 1
                add result: if word to-date exists then 1
                add result: if word to-time exists then 1
                add result: if word to-date-time exists then 1
                add result: if word to-zoned-date-time exists then 1
                add result: if word to-enum Side exists then 1
                add result: if n / 2 = 1 then 1

            func Records:
                inputs:
                    year int (1..1)
                    day date (1..1)
                    hour time (1..1)
                output:
                    result zonedDateTime (0..*)
                add result: zonedDateTime { date: day, time: hour, timezone: "Europe/Paris" }
                add result: zonedDateTime { date: date { year: year, month: 1, day: 1 }, time: hour, timezone: "Z" }

            func Library:
                inputs:
                    n int (0..1)
                    m int (0..1)
                output:
                    result number (0..*)
                add result: Min(n, m)
                add result: Max(n, m)
                add result: if IsLeapYear(n) then 1

            func Objects:
                inputs:
                    leg Leg (0..1)
                output:
                    result Leg (1..1)
                set result: leg
                set result -> inner -> amount: 1
                add result -> inner -> sizes: 2
                add result -> sizes: [3, 4]

            func Construct:
                inputs:
                    n int (0..1)
                output:
                    result Leg (1..1)
                set result: Leg { amount: n, sizes: [n, 1], ... }

            func Narrow:
                inputs:
                    asset Asset (0..1)
                    cash Cash (0..1)
                    cashes Cash (0..*)
                output:
                    result number (0..*)
                add result: asset ->> amount
                add result: asset switch Cash then amount, default 0
                add result: asset as Stock -> amount
                add result: cash as Bond -> rate
                add result: cashes as Bond -> rate
                add result: cash switch Bond then rate, default 0

            func Dispatch:
                inputs:
                    side Side (1..1)
                    n int (1..1)
                output:
                    result int (1..1)

            func Dispatch(side: Side -> Buy):
                set result: n + 1

            func Dispatch(side: Side -> Sell):
                set result: n - 1
            """;

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    /**
     * Collects the code inside the functions and conditions, without their signatures, text and comments.
     * Class attributes are left out: PythonBuiltinNameClashTest covers their types.
     *
     * @return the code by file name
     */
    private Map<String, String> generatedCode() {
        Map<String, String> result = new TreeMap<>();
        testUtils.generatePythonFromString(MODEL).forEach((file, python) -> {
            if (!file.endsWith(".py") || !file.contains("/test/model/")) {
                return;
            }
            StringBuilder code = new StringBuilder();
            int indent = -1;
            for (String line : NOT_CODE.matcher(python).replaceAll("''").split("\n")) {
                if (line.isBlank()) {
                    continue;
                }
                int lineIndent = line.length() - line.stripLeading().length();
                if (indent >= 0 && lineIndent <= indent) {
                    indent = -1;
                }
                if (line.stripLeading().startsWith("def ")) {
                    indent = indent < 0 ? lineIndent : indent;
                } else if (indent >= 0) {
                    code.append(line).append('\n');
                }
            }
            result.put(file, code.toString());
        });
        return result;
    }

    @Test
    public void testExpressionsQualifyEveryBuiltin() {
        Set<String> unqualified = new TreeSet<>();
        generatedCode().forEach((file, code) -> {
            Matcher name = NAME.matcher(code);
            while (name.find()) {
                if (BUILTINS.contains(name.group())) {
                    unqualified.add(name.group() + " in " + file);
                }
            }
        });
        assertEquals(Set.of(), unqualified);
    }

    @Test
    public void testModelUsesEveryBuiltinOfTheGenerator() {
        String code = String.join("\n", generatedCode().values());
        Set<String> missing = new TreeSet<>(USED);
        missing.removeIf(builtin -> Pattern.compile("\\b_builtins\\." + builtin + "\\b").matcher(code).find());
        assertEquals(Set.of(), missing);
    }
}
