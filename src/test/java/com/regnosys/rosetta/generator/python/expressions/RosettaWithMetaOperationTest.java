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

/**
 * Tests that WithMetaOperation generates correct Python for basic types,
 * enum types, and complex (derived) types.
 *
 * Expected emission rules:
 *   - Basic type:   StrWithMeta(arg, scheme=val) / NumberWithMeta(arg, id=val) etc.
 *   - Enum type:    EnumType._deserialize({'@data': arg, '@scheme': val}, allowed_meta={'@scheme'})
 *   - Complex type: (lambda _wm: (_wm.set_meta(check_allowed=False, location=val), _wm)[-1])(arg)
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(RosettaInjectorProvider.class)
@SuppressWarnings("LineLength")
public class RosettaWithMetaOperationTest {

    /** Injected test utilities. */
    @Inject
    private PythonGeneratorTestUtils testUtils;

    // -------------------------------------------------------------------------
    // Basic type: string with scheme
    // -------------------------------------------------------------------------

    @Test
    public void testWithMetaBasicTypeScheme() {
        testUtils.assertBundleContainsExpectedString("""
                func TestWithMetaString:
                    inputs:
                        val string (0..1)
                        schemeVal string (0..1)
                    output:
                        result string (0..1)
                            [metadata scheme]
                    set result:
                        val with-meta { scheme: schemeVal }
                """,
                "StrWithMeta(_rune_resolve_attr(self, \"val\"), scheme=_rune_resolve_attr(self, \"schemeVal\"))");
    }

    // -------------------------------------------------------------------------
    // Basic type: string with id
    // -------------------------------------------------------------------------

    @Test
    public void testWithMetaBasicTypeId() {
        testUtils.assertBundleContainsExpectedString("""
                func TestWithMetaStringId:
                    inputs:
                        val string (0..1)
                        idVal string (0..1)
                    output:
                        result string (0..1)
                            [metadata id]
                    set result:
                        val with-meta { id: idVal }
                """,
                "StrWithMeta(_rune_resolve_attr(self, \"val\"), id=_rune_resolve_attr(self, \"idVal\"))");
    }

    // -------------------------------------------------------------------------
    // Basic type: number with scheme
    // -------------------------------------------------------------------------

    @Test
    public void testWithMetaBasicTypeNumber() {
        testUtils.assertBundleContainsExpectedString("""
                func TestWithMetaNumber:
                    inputs:
                        val number (0..1)
                        schemeVal string (0..1)
                    output:
                        result number (0..1)
                            [metadata scheme]
                    set result:
                        val with-meta { scheme: schemeVal }
                """,
                "NumberWithMeta(_rune_resolve_attr(self, \"val\"), scheme=_rune_resolve_attr(self, \"schemeVal\"))");
    }

    // -------------------------------------------------------------------------
    // Basic type: multiple metadata entries
    // -------------------------------------------------------------------------

    @Test
    public void testWithMetaBasicTypeMultipleEntries() {
        testUtils.assertBundleContainsExpectedString("""
                func TestWithMetaMulti:
                    inputs:
                        val string (0..1)
                        idVal string (0..1)
                        schemeVal string (0..1)
                    output:
                        result string (0..1)
                            [metadata id]
                            [metadata scheme]
                    set result:
                        val with-meta { id: idVal, scheme: schemeVal }
                """,
                "StrWithMeta(_rune_resolve_attr(self, \"val\"), id=_rune_resolve_attr(self, \"idVal\"), scheme=_rune_resolve_attr(self, \"schemeVal\"))");
    }

    // -------------------------------------------------------------------------
    // Enum type: enum with scheme
    // -------------------------------------------------------------------------

    @Test
    public void testWithMetaEnumScheme() {
        testUtils.assertBundleContainsExpectedString("""
                enum MyEnum:
                    VALUE_A
                    VALUE_B

                func TestWithMetaEnum:
                    inputs:
                        val MyEnum (0..1)
                        schemeVal string (0..1)
                    output:
                        result MyEnum (0..1)
                            [metadata scheme]
                    set result:
                        val with-meta { scheme: schemeVal }
                """,
                "com.rosetta.test.model.MyEnum.MyEnum._deserialize({'@data': _rune_resolve_attr(self, \"val\"), '@scheme': _rune_resolve_attr(self, \"schemeVal\")}, allowed_meta={'@scheme'})");
    }

    // -------------------------------------------------------------------------
    // Complex type: with location (scoped key)
    // -------------------------------------------------------------------------

    @Test
    public void testWithMetaComplexTypeLocation() {
        testUtils.assertBundleContainsExpectedString("""
                type MyData:
                    value string (1..1)

                func TestWithMetaLocation:
                    inputs:
                        val MyData (0..1)
                        keyVal string (0..1)
                    output:
                        result MyData (0..1)
                            [metadata location]
                    set result:
                        val with-meta { location: keyVal }
                """,
                "(lambda _wm: (_wm.set_meta(check_allowed=False, location=_rune_resolve_attr(self, \"keyVal\")), _wm)[-1])(_rune_resolve_attr(self, \"val\"))");
    }

    // -------------------------------------------------------------------------
    // Complex type: with address (scoped reference)
    // -------------------------------------------------------------------------

    @Test
    public void testWithMetaComplexTypeAddress() {
        testUtils.assertBundleContainsExpectedString("""
                type MyData:
                    value string (1..1)

                func TestWithMetaAddress:
                    inputs:
                        val MyData (0..1)
                        addrVal string (0..1)
                    output:
                        result MyData (0..1)
                            [metadata address]
                    set result:
                        val with-meta { address: addrVal }
                """,
                "(lambda _wm: (_wm.set_meta(check_allowed=False, address=_rune_resolve_attr(self, \"addrVal\")), _wm)[-1])(_rune_resolve_attr(self, \"val\"))");
    }
}
