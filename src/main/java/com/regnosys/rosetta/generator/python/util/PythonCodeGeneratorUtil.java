/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.regnosys.rosetta.rosetta.RosettaModel;
import com.regnosys.rosetta.types.RAttribute;

public final class PythonCodeGeneratorUtil {

    /** A release version, {@code #.#.#} (e.g. {@code 1.2.3}). */
    public static final Pattern VALID_VERSION_PATTERN = Pattern.compile("\\d+\\.\\d+\\.\\d+");
    /**
     * A development version, {@code #.#.#-dev.#} (e.g. {@code 1.2.3-dev.4}); groups: the release, then the counter.
     */
    public static final Pattern DEV_VERSION_PATTERN = Pattern.compile("(\\d+\\.\\d+\\.\\d+)-dev\\.(\\d+)");
    /** A Maven snapshot version (e.g. {@code 0.0.0.main-SNAPSHOT}); group: the release. */
    public static final Pattern SNAPSHOT_VERSION_PATTERN = Pattern.compile("(\\d+\\.\\d+\\.\\d+).*-SNAPSHOT");
    /**
     * A version already in PEP 440 development form, {@code #.#.#.dev#} (e.g. {@code 1.2.3.dev4}).
     */
    private static final Pattern PEP440_DEV_VERSION_PATTERN = Pattern.compile("\\d+\\.\\d+\\.\\d+\\.dev\\d+");

    private PythonCodeGeneratorUtil() {
    }

    public static boolean isValidVersion(String version) {
        if (version == null) {
            return false;
        }
        return VALID_VERSION_PATTERN.matcher(version).matches()
            || DEV_VERSION_PATTERN.matcher(version).matches()
            || SNAPSHOT_VERSION_PATTERN.matcher(version).matches();
    }

    public static String fileComment(String version) {
        return """
                # This file is auto-generated from the Rune Python Generator, do not edit.
                # Version: %s

                """.formatted(version).stripIndent();
    }

    public static String comment(String definition) {
        if (definition == null || definition.isEmpty()) {
            return "";
        }
        return """
                    #
                    # %s
                    #
                """.formatted(definition).stripIndent();
    }

    public static String classComment(String definition, Iterable<RAttribute> attributes) {
        if (definition == null || definition.isEmpty()) {
            return "";
        }
        PythonCodeWriter writer = new PythonCodeWriter();
        writer.appendLine("#");
        writer.appendLine("# " + definition);
        writer.appendLine("#");
        for (RAttribute attribute : attributes) {
            writer.appendLine("# @param " + attribute.getName() + " " + attribute.getDefinition());
        }
        writer.appendLine("#");
        return writer.toString();
    }

    public static String createImports() {
        return """
                # pylint: disable=line-too-long, invalid-name, missing-function-docstring
                # pylint: disable=bad-indentation, trailing-whitespace, superfluous-parens
                # pylint: disable=wrong-import-position, unused-import
                # pylint: disable=wrong-import-order, missing-class-docstring
                # pylint: disable=missing-module-docstring
                from __future__ import annotations
                import builtins as _builtins
                import datetime
                import datetime as _datetime
                import decimal as _decimal
                import functools
                import inspect
                import re as _re
                import sys
                import zoneinfo as _zoneinfo
                from decimal import Decimal
                from typing import Annotated, ClassVar, Optional

                from pydantic import ConfigDict, Field, validate_call, InstanceOf

                from rune.runtime.base_data_class import BaseDataClass
                from rune.runtime.cow import _rune_cow, _rune_unwrap
                from rune.runtime.conditions import (
                    _rune_condition,
                    _rune_execute_local_conditions,
                    _rune_local_condition,
                )
                from rune.runtime.func_proxy import (
                    _create_module_attr_guardian,
                    _replaceable,
                    _rune_call_unchecked,
                )
                from rune.runtime.metadata import (
                    DateTimeWithMeta,
                    DateWithMeta,
                    IntWithMeta,
                    NumberWithMeta,
                    Reference,
                    StrWithMeta,
                    TimeWithMeta,
                    _BaseReference,
                )
                from rune.runtime.native_registry import _rune_attempt_register_native_functions, _rune_execute_native
                from rune.runtime.object_builder import ObjectBuilder
                from rune.runtime.utils import (
                    _if_cond_fn,
                    _rune_add_to_list,
                    _rune_all_elements,
                    _rune_any_elements,
                    _rune_attr_exists,
                    _rune_check_one_of,
                    _rune_contains,
                    _rune_disjoint,
                    _rune_filter,
                    _rune_flatten_list,
                    _rune_get_only_element,
                    _rune_resolve_attr,
                    _rune_resolve_attr_values,
                    _rune_resolve_deep_attr,
                    _rune_str,
                    _rune_zoned_date_time,
                    rune_sorted,
                )

                """;
    }

    public static String toFileSystemPath(String namespace) {
        return namespace.replace(".", "/");
    }

    public static String toFlattenedName(String name) {
        return name.replace(".", "_");
    }

    public static String toFileName(String namespace, String fileName) {
        return "src/" + toFileSystemPath(namespace) + "/" + fileName;
    }

    public static String toPyFileName(String namespace, String fileName) {
        return toFileName(namespace, fileName) + ".py";
    }

    public static String createTopLevelInitFile(String version, String namespacePrefix) {
        StringBuilder sb = new StringBuilder();
        sb.append("from .version import __version__\n");
        sb.append("from rune.runtime.base_data_class import BaseDataClass\n");
        String namespacePrefixOrNone = (namespacePrefix == null) ? "None" : "'" + namespacePrefix + "'";
        sb.append("rune_namespace_prefix=" + namespacePrefixOrNone + "\n\n");
        sb.append(
            """
            def rune_deserialize(
                rune_data,
                validate_model=True,
                check_rune_constraints=True,
                strict=False,
                raise_validation_errors=True,
            ):
                return BaseDataClass.rune_deserialize(
                    rune_data,
                    validate_model=validate_model,
                    check_rune_constraints=check_rune_constraints,
                    strict=strict,
                    raise_validation_errors=raise_validation_errors,
                    namespace_prefix=rune_namespace_prefix,
                )
            """);
        return sb.toString();
    }

    public static String createVersionFile(String version) {
        String numericBase = version.contains(".dev")
                ? version.substring(0, version.indexOf(".dev"))
                : version;
        String versionTuple = numericBase.replace('.', ',');
        return "version = ("
                + versionTuple + ")\n"
                + "version_str = '" + version + "'\n"
                + "__version__ = '" + version + "'\n"
                + "__build_time__ = '"
                + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "'";
    }

    public static String getNamespace(RosettaModel rm) {
        if (rm.getName() == null) {
            return "com.rosetta.test.model".split("\\.")[0];
        }
        return rm.getName().split("\\.")[0];
    }

    public static String createPYProjectTomlFile(String namespace, String version) {
        return createPYProjectTomlFile(namespace, version, null);
    }

    public static String createPYProjectTomlFile(String namespace, String version, String projectName) {
        return createPYProjectTomlFile(namespace, version, projectName, null);
    }

    /**
     * Creates the generated package's pyproject.toml.
     *
     * @param namespace   the namespace used to derive the project name when none is given
     * @param version     the package version
     * @param projectName the project name, or null to derive it from the namespace
     * @param licenseInfo the model's licence terms, giving {@code license} and {@code authors};
     *                    null to leave both out
     * @return the pyproject.toml content
     */
    public static String createPYProjectTomlFile(String namespace, String version, String projectName,
            SpdxLicenseInfo licenseInfo) {
        String name = (projectName != null && !projectName.isBlank())
                ? projectName
                : "python-" + namespace;
        String licenseLine = "";
        String authorsLine = "";
        if (licenseInfo != null) {
            licenseLine = "license = \"" + tomlEscape(licenseInfo.licenseId()) + "\"\n";
            if (licenseInfo.originatorName() != null) {
                String email = licenseInfo.originatorEmail() != null
                        ? ", email = \"" + tomlEscape(licenseInfo.originatorEmail()) + "\""
                        : "";
                authorsLine = "authors = [\n    { name = \"" + tomlEscape(licenseInfo.originatorName()) + "\""
                        + email + " }\n]\n";
            }
        }
        return """
                [build-system]
                requires = ["setuptools>=77.0.3"]
                build-backend = "setuptools.build_meta"

                [project]
                name = "%s"
                version = "%s"
                %srequires-python = ">= 3.11"
                dependencies = [
                   "pydantic>=2.12.0",
                   "rune.runtime>=3.1.0,<4.0.0"
                ]
                readme = "README.md"
                classifiers = [
                    "Programming Language :: Python :: 3 :: Only",
                    "Programming Language :: Python :: 3.11",
                    "Programming Language :: Python :: 3.12",
                    "Programming Language :: Python :: 3.13"
                ]
                %s
                [tool.setuptools.packages.find]
                where = ["src"]""".formatted(name, version, licenseLine, authorsLine).stripIndent();
    }

    private static String tomlEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * Creates the README that pyproject.toml names as the package's description, so that the
     * generated package is complete without any file supplied from elsewhere.
     *
     * @param projectName the package name, as in pyproject.toml
     * @param version     the package version, as in pyproject.toml
     * @return the README content
     */
    public static String createReadmeFile(String projectName, String version) {
        return """
                # %s

                Python package generated from a Rune model by \
                [rune-python-generator](https://github.com/finos/rune-python-generator).

                Version: %s

                The generated code depends on the `rune.runtime` package.
                """.formatted(projectName, version);
    }

    public static String cleanVersion(String version) {
        if (version == null || version.equals("${project.version}")) {
            return "0.0.0";
        }
        if (PEP440_DEV_VERSION_PATTERN.matcher(version).matches()) {
            return version;
        }
        Matcher snapshotMatcher = SNAPSHOT_VERSION_PATTERN.matcher(version);
        if (snapshotMatcher.matches()) {
            return snapshotMatcher.group(1) + ".dev0";
        }
        Matcher devMatcher = DEV_VERSION_PATTERN.matcher(version);
        if (devMatcher.matches()) {
            return devMatcher.group(1) + ".dev" + devMatcher.group(2);
        }
        if (VALID_VERSION_PATTERN.matcher(version).matches()) {
            return version;
        }
        return "0.0.0";
    }
    public static String mapMetaTypeToMetaDataName(String metaTypeName) {
        return switch (metaTypeName) {
            case "reference" -> "ref";
            case "key" -> "key";
            case "scheme" -> "scheme";
            case "id" -> "key_external";
            case "location" -> "key_scoped";
            case "address" -> "ref_scoped";
            default -> throw new UnsupportedOperationException("Unsupported meta type: " + metaTypeName);
        };
    }
}
