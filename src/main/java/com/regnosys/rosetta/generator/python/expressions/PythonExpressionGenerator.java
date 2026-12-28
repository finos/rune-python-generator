/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.expressions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.regnosys.rosetta.generator.java.enums.EnumHelper;
import com.regnosys.rosetta.generator.python.util.PythonCodeWriter;
import com.regnosys.rosetta.generator.python.util.RuneToPythonMapper;
import com.regnosys.rosetta.rosetta.RosettaCallableWithArgs;
import com.regnosys.rosetta.rosetta.RosettaExternalFunction;
import com.regnosys.rosetta.rosetta.RosettaNamed;
import com.regnosys.rosetta.rosetta.RosettaRecordType;
import com.regnosys.rosetta.rosetta.RosettaEnumValue;
import com.regnosys.rosetta.rosetta.RosettaEnumValueReference;
import com.regnosys.rosetta.rosetta.RosettaEnumeration;
import com.regnosys.rosetta.rosetta.RosettaFeature;
import com.regnosys.rosetta.rosetta.RosettaMetaType;
import com.regnosys.rosetta.rosetta.RosettaSymbol;
import com.regnosys.rosetta.rosetta.expression.AsKeyOperation;
import com.regnosys.rosetta.rosetta.expression.AsOperation;
import com.regnosys.rosetta.rosetta.expression.ChoiceOperation;
import com.regnosys.rosetta.rosetta.expression.ClosureParameter;
import com.regnosys.rosetta.rosetta.expression.DistinctOperation;
import com.regnosys.rosetta.rosetta.expression.ExistsModifier;
import com.regnosys.rosetta.rosetta.expression.FilterOperation;
import com.regnosys.rosetta.rosetta.expression.FirstOperation;
import com.regnosys.rosetta.rosetta.expression.FlattenOperation;
import com.regnosys.rosetta.rosetta.expression.InlineFunction;
import com.regnosys.rosetta.rosetta.expression.LastOperation;
import com.regnosys.rosetta.rosetta.expression.ListLiteral;
import com.regnosys.rosetta.rosetta.expression.LogicalOperation;
import com.regnosys.rosetta.rosetta.expression.MapOperation;
import com.regnosys.rosetta.rosetta.expression.MaxOperation;
import com.regnosys.rosetta.rosetta.expression.MinOperation;
import com.regnosys.rosetta.rosetta.expression.CardinalityModifier;
import com.regnosys.rosetta.rosetta.expression.ModifiableBinaryOperation;
import com.regnosys.rosetta.rosetta.expression.Necessity;
import com.regnosys.rosetta.rosetta.expression.OneOfOperation;
import com.regnosys.rosetta.rosetta.expression.ReverseOperation;
import com.regnosys.rosetta.rosetta.expression.ReduceOperation;
import com.regnosys.rosetta.rosetta.expression.RosettaAbsentExpression;
import com.regnosys.rosetta.rosetta.expression.ArithmeticOperation;
import com.regnosys.rosetta.rosetta.expression.RosettaBinaryOperation;
import com.regnosys.rosetta.rosetta.expression.RosettaBooleanLiteral;
import com.regnosys.rosetta.rosetta.expression.RosettaConditionalExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaConstructorExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaContainsExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaCountOperation;
import com.regnosys.rosetta.rosetta.expression.RosettaDeepFeatureCall;
import com.regnosys.rosetta.rosetta.expression.RosettaDisjointExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaExistsExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaFeatureCall;
import com.regnosys.rosetta.rosetta.expression.RosettaImplicitVariable;
import com.regnosys.rosetta.rosetta.expression.RosettaIntLiteral;
import com.regnosys.rosetta.rosetta.expression.RosettaNumberLiteral;
import com.regnosys.rosetta.rosetta.expression.RosettaOnlyElement;
import com.regnosys.rosetta.rosetta.expression.RosettaOnlyExistsExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaStringLiteral;
import com.regnosys.rosetta.rosetta.expression.RosettaSymbolReference;
import com.regnosys.rosetta.rosetta.expression.SortOperation;
import com.regnosys.rosetta.rosetta.expression.SumOperation;
import com.regnosys.rosetta.rosetta.expression.SwitchCaseGuard;
import com.regnosys.rosetta.rosetta.expression.SwitchOperation;
import com.regnosys.rosetta.rosetta.expression.ThenOperation;
import com.regnosys.rosetta.rosetta.expression.ToDateOperation;
import com.regnosys.rosetta.rosetta.expression.ToDateTimeOperation;
import com.regnosys.rosetta.rosetta.expression.ToEnumOperation;
import com.regnosys.rosetta.rosetta.expression.ToIntOperation;
import com.regnosys.rosetta.rosetta.expression.ToNumberOperation;
import com.regnosys.rosetta.rosetta.expression.ToStringOperation;
import com.regnosys.rosetta.rosetta.expression.ToTimeOperation;
import com.regnosys.rosetta.rosetta.expression.ToZonedDateTimeOperation;
import com.regnosys.rosetta.rosetta.expression.WithMetaOperation;
import com.regnosys.rosetta.rosetta.simple.Attribute;
import com.regnosys.rosetta.rosetta.simple.ChoiceOption;
import com.regnosys.rosetta.rosetta.simple.Condition;
import com.regnosys.rosetta.rosetta.simple.Data;
import com.regnosys.rosetta.rosetta.simple.ShortcutDeclaration;
import com.regnosys.rosetta.types.CardinalityProvider;
import com.regnosys.rosetta.types.RChoiceType;
import com.regnosys.rosetta.types.RDataType;
import com.regnosys.rosetta.types.REnumType;
import com.regnosys.rosetta.types.RMetaAnnotatedType;
import com.regnosys.rosetta.types.RType;
import com.regnosys.rosetta.types.RosettaTypeProvider;
import com.regnosys.rosetta.types.TypeSystem;
import com.regnosys.rosetta.generator.python.PythonCodeGeneratorContext;
import com.regnosys.rosetta.generator.python.util.PythonCodeGeneratorUtil;

import jakarta.inject.Inject;

/**
 * Generate Python for Rune Expressions
 */
public final class PythonExpressionGenerator {

    /**
     * Rune's library functions, which it declares without a body. As in the Java implementations
     * in rune-runtime, Max and Min give the other argument when one is absent, and IsLeapYear
     * drops any fraction and gives nothing for an absent year.
     */
    private static final Map<String, String> LIBRARY_FUNCTIONS = Map.of(
            "Max", "(lambda x, y: y if x is None else x if y is None else max(x, y))",
            "Min", "(lambda x, y: y if x is None else x if y is None else min(x, y))",
            "IsLeapYear", "(lambda year: None if year is None else "
                    + "(lambda y: y % 4 == 0 and (y % 100 != 0 or y % 400 == 0))(int(year)))");

    /**
     * Gives the timezone named by {@code _timezone}, in the forms Java's {@code ZoneId.of} accepts:
     * an offset of up to 18 hours such as {@code +02:00}, optionally after UTC, GMT or UT, or a
     * region such as {@code Europe/Paris}. An unknown name is an error. It has no assignment
     * expression, which Python doesn't allow in the iterable of a comprehension.
     */
    private static final String PYTHON_TIMEZONE =
            "(lambda _m: _datetime.timezone(int(_m[1] + \"1\") * _datetime.timedelta("
                    + "hours=int(_m[2]), minutes=int(_m[4] or 0), seconds=int(_m[5] or 0))) if _m "
                    + "else _datetime.timezone.utc if _timezone in (\"Z\", \"UT\") else _zoneinfo.ZoneInfo(_timezone))("
                    + "_re.fullmatch(r\"(?:UTC|GMT|UT)?([+-])(?!18[:0]*[1-9])(0\\d|1[0-8]|\\d)"
                    + "(?:(?<=\\d\\d)(:?)([0-5]\\d)(?:\\3([0-5]\\d))?)?\", _timezone))";

    /**
     * Moves a local time that daylight saving skips forward by the length of the gap, as Java's
     * {@code ZonedDateTime.of} does. In a gap, the offset after it is larger than the one before.
     */
    private static final String PYTHON_SKIP_GAP =
            "(lambda _zoned: _zoned + max(_zoned.replace(fold=1).utcoffset() - _zoned.utcoffset(), "
                    + "_datetime.timedelta(0)))";

    /**
     * Result of an expression generation.
     * 
     * @param expression      The generated Python code.
     * @param companionBlocks The list of required companion code blocks.
     */
    public record ExpressionResult(String expression, List<String> companionBlocks) {
    }

    /**
     * The list of if condition blocks.
     */
    private final List<String> ifCondBlocks = new ArrayList<>();


    /**
     * The Rosetta type provider.
     */
    @Inject
    private RosettaTypeProvider typeProvider;

    /**
     * Strips type aliases, to tell an enum argument of to-enum from a string one.
     */
    @Inject
    private TypeSystem typeSystem;

    /**
     * The cardinality provider.
     */
    @Inject
    private CardinalityProvider cardinalityProvider;

    /**
     * The counter for generated helper functions.
     */
    private int generatedFunctionCounter = 0;

    /**
     * Imports for the functions called and types built by the class condition being generated, or
     * null when no class condition is being generated. Each is emitted inside that condition, so it
     * only runs once all modules have loaded, whichever module was imported first.
     */
    private Set<String> conditionImports = null;

    /**
     * The conditional expressions whose value is the result of the condition being generated: its
     * expression, and the branches of a conditional in that position. Without an else, such a
     * conditional gives True, so the condition passes when it doesn't apply, as an empty result
     * does in Java. Anywhere else a missing else gives None.
     */
    private final Set<RosettaConditionalExpression> conditionResults = new HashSet<>();

    /**
     * True when generating code for a standalone file rather than for _bundle.py. A standalone
     * file refers to a bundled type by its stub name; only _bundle.py defines the bundle name.
     */
    private boolean writingStandaloneFile = false;

    /**
     * The inputs of the function being generated, which are read from the function's frame rather
     * than from the current item. Empty when generating a class.
     */
    private Set<Attribute> functionInputs = Set.of();

    /** The function being generated, or null when generating a class. */
    private String currentFunction = null;

    /**
     * Imports for calls to functions in the same cycle of function calls as the function being
     * generated. They are written inside that function, rather than at the top of its module.
     */
    private final Set<String> functionLocalImports = new LinkedHashSet<>();

    /** The Python code generator context. */
    private PythonCodeGeneratorContext context;

    public void setWritingStandaloneFile(boolean writingStandaloneFile) {
        this.writingStandaloneFile = writingStandaloneFile;
    }

    public void setCurrentFunction(String functionFqn) {
        this.currentFunction = functionFqn;
    }

    /**
     * @return the imports to write inside the function being generated
     */
    public Set<String> getFunctionLocalImports() {
        return functionLocalImports;
    }

    public void setFunctionInputs(Collection<Attribute> functionInputs) {
        this.functionInputs = Set.copyOf(functionInputs);
    }

    public void setContext(PythonCodeGeneratorContext context) {
        this.context = context;
    }

    /**
     * Clears the block list.
     */
    private void clearBlocks() {
        ifCondBlocks.clear();
    }




    /**
     * Generates Python code for an expression and returns it along with any required 
     * companion blocks. This method automatically manages internal state (clearing blocks).
     * 
     * @param expr  The Rune expression to generate Python code for.
     * @param scope The current expression scope.
     * @return The generated Python code and its companion blocks.
     */
    public ExpressionResult generate(RosettaExpression expr, PythonExpressionScope scope) {
        clearBlocks();
        String code = generateExpression(expr, scope);
        List<String> blocks = new ArrayList<>(ifCondBlocks);
        clearBlocks();
        return new ExpressionResult(code, blocks);
    }

    /**
     * Generates Python code for a Rune expression.
     * 
     * @param expr  The Rune expression to generate Python code for.
     * @param scope The current expression scope.
     * @return The generated Python code.
     */
    private String generateExpression(RosettaExpression expr,
        PythonExpressionScope scope) {

        switch (expr) {
            case null -> {
                return "None";
            }
            case RosettaBooleanLiteral bool -> {
                return bool.isValue() ? "True" : "False";
            }
            case RosettaIntLiteral i -> {
                return String.valueOf(i.getValue());
            }
            case RosettaNumberLiteral n -> {
                return "Decimal('" + n.getValue().toString() + "')";
            }
            case RosettaStringLiteral s -> {
                return "\"" + s.getValue() + "\"";
            }
            case AsKeyOperation asKey -> {
                return generateAsKeyOperation(asKey, scope);
            }
            case AsOperation asOp -> {
                return generateAsOperation(asOp, scope);
            }
            case DistinctOperation distinct -> {
                return generateDistinctOperation(distinct, scope);
            }
            case FilterOperation filter -> {
                return generateFilterOperation(filter, scope);
            }
            case FirstOperation first -> {
                return "next((x for x in (" + generateExpression(first.getArgument(), scope) + " or []) if x is not None), None)";
            }
            case FlattenOperation flatten -> {
                return generateFlattenOperation(flatten, scope);
            }
            case ListLiteral listLiteral -> {
                return generateListLiteral(listLiteral, scope);
            }
            case LastOperation last -> {
                return generateLastOperation(last, scope);
            }
            case MapOperation mapOp -> {
                return generateMapOperation(mapOp, scope);
            }
            case MaxOperation maxOp -> {
                return generateMaxOperation(maxOp, scope);
            }
            case MinOperation minOp -> {
                return generateMinOperation(minOp, scope);
            }
            case SortOperation sort -> {
                return generateSortOperation(sort, scope);
            }
            case ThenOperation then -> {
                return generateThenOperation(then, scope);
            }
            case SumOperation sum -> {
                return generateSumOperation(sum, scope);
            }
            case ReverseOperation reverse -> {
                return generateReverseOperation(reverse, scope);
            }
            case SwitchOperation switchOp -> {
                return generateSwitchOperation(switchOp, scope);
            }
            case ToEnumOperation toEnum -> {
                return generateToEnumOperation(toEnum, scope);
            }
            case ToStringOperation toString -> {
                return "rune_str(" + generateExpression(toString.getArgument(), scope) + ")";
            }
            case ToDateOperation toDate -> {
                return "datetime.datetime.strptime(" + generateExpression(toDate.getArgument(), scope)
                        + ", \"%Y-%m-%d\").date()";
            }
            case ToDateTimeOperation toDateTime -> {
                return "datetime.datetime.strptime(" + generateExpression(toDateTime.getArgument(), scope)
                        + ", \"%Y-%m-%d %H:%M:%S\")";
            }
            case ToIntOperation toInt -> {
                return "int(" + generateExpression(toInt.getArgument(), scope) + ")";
            }
            case ToNumberOperation toNumber -> {
                return "Decimal(" + generateExpression(toNumber.getArgument(), scope) + ")";
            }
            case ReduceOperation reduceOp -> {
                return generateReduceOperation(reduceOp, scope);
            }
            case OneOfOperation oneOf -> {
                return generateOneOfOperation(oneOf, scope);
            }
            case ToTimeOperation toTime -> {
                return "datetime.datetime.strptime(" + generateExpression(toTime.getArgument(), scope)
                        + ", \"%H:%M:%S\").time()";
            }
            case ToZonedDateTimeOperation toZoned -> {
                return "rune_zoned_date_time(" + generateExpression(toZoned.getArgument(), scope) + ")";
            }
            case RosettaAbsentExpression absent -> {
                return "(not rune_attr_exists(" + generateExpression(absent.getArgument(), scope) + "))";
            }
            case RosettaBinaryOperation binary -> {
                return generateBinaryExpression(binary, scope);
            }
            case RosettaConditionalExpression cond -> {
                return generateConditionalExpression(cond, scope);
            }
            case RosettaConstructorExpression constructor -> {
                return generateConstructorExpression(constructor, scope);
            }
            case RosettaCountOperation count -> {
                return generateCountOperation(count, scope);
            }
            case RosettaDeepFeatureCall deepFeature -> {
                String receiver = generateExpression(deepFeature.getReceiver(), scope);
                return "rune_resolve_deep_attr(" + receiver + ", \"" + deepFeature.getFeature().getName() + "\")";
            }
            case RosettaEnumValueReference enumRef -> {
                return enumRef.getEnumeration().getName() + "." + EnumHelper.convertValue(enumRef.getValue());
            }
            case RosettaExistsExpression exists -> {
                return generateExistsOperation(exists, scope);
            }
            case RosettaFeatureCall featureCall -> {
                return generateFeatureCall(featureCall, scope);
            }
            case RosettaOnlyElement onlyElement -> {
                return "rune_get_only_element([x for x in (" + generateExpression(onlyElement.getArgument(), scope) + " or []) if x is not None])";
            }
            case RosettaOnlyExistsExpression onlyExists -> {
                return generateOnlyExistsExpression(onlyExists, scope);
            }
            case RosettaSymbolReference symbolRef -> {
                return generateSymbolReference(symbolRef, scope);
            }
            case RosettaImplicitVariable implicit -> {
                return implicit.getName();
            }
            case WithMetaOperation withMeta -> {
                return generateWithMetaOperation(withMeta, scope);
            }
            case ChoiceOperation choice -> {
                String receiver = choice.getArgument() != null
                        ? generateExpression(choice.getArgument(), scope)
                        : scope.receiver();
                String attrs = choice.getAttributes().stream()
                        .map(a -> "'" + a.getName() + "'")
                        .collect(Collectors.joining(", "));
                String necessity = choice.getNecessity() == Necessity.OPTIONAL ? "necessity=False" : "necessity=True";
                return "rune_check_one_of(" + receiver + ", " + attrs + ", " + necessity + ")";
            }
            default -> throw new UnsupportedOperationException(
                    "Unsupported expression type of " + expr.getClass().getSimpleName());
        }
    }

    private String generateAsKeyOperation(AsKeyOperation asKey, PythonExpressionScope scope) {
        String arg = generateExpression(asKey.getArgument(), scope);
        if (cardinalityProvider.isMulti(asKey.getArgument())) {
            return "[Reference(x) for x in (" + arg + " or []) if x is not None]";
        }
        return "Reference(" + arg + ")";
    }

    /**
     * Generates Python for the {@code as} operator. Narrows a choice to one of its options
     * (by navigating the option's attribute) or a data type to one of its extensions
     * (by an isinstance check), per docs/AS_OPERATOR_IMPACT.md.
     */
    private String generateAsOperation(AsOperation expr, PythonExpressionScope scope) {
        boolean isMulti = cardinalityProvider.isMulti(expr.getArgument());
        String arg = generateExpression(expr.getArgument(), scope);
        RType argType = typeProvider.getRMetaAnnotatedType(expr.getArgument()).getRType();

        if (argType instanceof RChoiceType rChoiceType) {
            ChoiceOption targetOption = (ChoiceOption) expr.getType();
            List<String> path = findChoiceOptionPath(rChoiceType, targetOption);
            if (path == null) {
                path = List.of(targetOption.getName());
            }
            if (isMulti) {
                // Resolve each step across the current collection, filtering out None values
                // before navigating the next step of a nested choice path.
                String result = arg;
                for (String step : path) {
                    result = "rune_resolve_attr_values(" + result + ", \"" + step + "\")";
                }
                return result;
            }
            // Single: chain rune_resolve_attr calls.
            String result = arg;
            for (String step : path) {
                result = "rune_resolve_attr(" + result + ", \"" + step + "\")";
            }
            return result;
        }

        // Narrowed values may still be wrapped in a copy-on-write proxy (rune_cow), which is
        // not a subclass of the wrapped type, so the isinstance check must unwrap first.
        String targetTypeName = typeReference((Data) expr.getType());
        if (isMulti) {
            return "[_x for _x in (" + arg + " or []) if isinstance(rune_unwrap(_x), " + targetTypeName + ")]";
        }
        return "(lambda _x: _x if isinstance(rune_unwrap(_x), " + targetTypeName + ") else None)(" + arg + ")";
    }

    private List<String> findChoiceOptionPath(RChoiceType choiceType, ChoiceOption targetOption) {
        for (var option : choiceType.getOwnOptions()) {
            if (option.getEObject().equals(targetOption)) {
                return List.of(option.getEObject().getName());
            }
            if (option.getType().getRType() instanceof RChoiceType nested) {
                List<String> subPath = findChoiceOptionPath(nested, targetOption);
                if (subPath != null) {
                    List<String> path = new ArrayList<>();
                    path.add(option.getEObject().getName());
                    path.addAll(subPath);
                    return path;
                }
            }
        }
        return null;
    }

    private String generateConditionalExpression(RosettaConditionalExpression expr, PythonExpressionScope scope) {
        if (scope.isInClosure()) {
            // Inline lambdas can use the closure's parameters. Functions written before the
            // expression would not see them.
            String ifExpr = generateExpression(expr.getIf(), scope);
            String ifThen = generateExpression(expr.getIfthen(), scope);
            String elseThen = generateElse(expr, scope);
            return "if_cond_fn(%s, lambda: %s, lambda: %s)".formatted(ifExpr, ifThen, elseThen);
        }
        // Top-level scope: assign ID before recursing into sub-expressions so that
        // pre-order numbering is preserved (outer conditional gets a lower ID than inner).
        int currentId = generatedFunctionCounter++;
        String ifExpr = generateExpression(expr.getIf(), scope);
        String ifThen = generateExpression(expr.getIfthen(), scope);
        String elseThen = generateElse(expr, scope);
        String ifBlocks = """
                def _then_fn%d():
                    return %s

                def _else_fn%d():
                    return %s
                """.formatted(currentId, ifThen, currentId, elseThen).stripIndent();
        ifCondBlocks.add(ifBlocks);
        return "if_cond_fn(%s, _then_fn%d, _else_fn%d)".formatted(ifExpr, currentId, currentId);
    }

    /**
     * A list literal is flat, as Java's {@code MapperC.of} builds it: an element that is a list
     * contributes its items, and an absent element contributes nothing. A literal of constants
     * and type constructors is written as it is, since none of its elements can be a list or
     * absent. A constructed record, such as a date, can be absent.
     */
    private String generateListLiteral(ListLiteral listLiteral, PythonExpressionScope scope) {
        List<RosettaExpression> elements = listLiteral.getElements();
        if (elements.isEmpty()) {
            return "None";
        }
        if (elements.stream().allMatch(PythonExpressionGenerator::isAlwaysSingleValue)) {
            return "[" + elements.stream()
                    .map(arg -> generateExpression(arg, scope))
                    .collect(Collectors.joining(", ")) + "]";
        }
        // Whether an element is a list is checked when the code runs: an element that can be a
        // list, such as a conditional with one branch of each kind, can also be a single value.
        String parts = elements.stream()
                .map(arg -> generateExpression(arg, scope))
                .collect(Collectors.joining(", "));
        return "[_rune_item for _rune_item in rune_flatten_list([" + parts + "]) if _rune_item is not None]";
    }

    private static boolean isRecordConstructor(RosettaConstructorExpression expr) {
        return expr.getTypeCall() != null && expr.getTypeCall().getType() instanceof RosettaRecordType;
    }

    private static boolean isAlwaysSingleValue(RosettaExpression expr) {
        return expr instanceof RosettaIntLiteral
                || (expr instanceof RosettaConstructorExpression constructor && !isRecordConstructor(constructor))
                || expr instanceof RosettaNumberLiteral
                || expr instanceof RosettaStringLiteral
                || expr instanceof RosettaBooleanLiteral;
    }

    /**
     * A missing else is empty, as if {@code else empty} had been written, except where the
     * conditional gives the result of a condition (see {@link #conditionResults}).
     */
    private String generateElse(RosettaConditionalExpression expr, PythonExpressionScope scope) {
        if (expr.getElsethen() != null && expr.isFull()) {
            return generateExpression(expr.getElsethen(), scope);
        }
        return conditionResults.contains(expr) ? "True" : "None";
    }

    private static void collectConditionResults(RosettaExpression expr, Set<RosettaConditionalExpression> results) {
        if (expr instanceof RosettaConditionalExpression cond) {
            results.add(cond);
            collectConditionResults(cond.getIfthen(), results);
            if (cond.isFull()) {
                collectConditionResults(cond.getElsethen(), results);
            }
        }
    }

    private String generateFeatureCall(RosettaFeatureCall expr, PythonExpressionScope scope) {
        if (expr.getFeature() instanceof RosettaEnumValue evalue) {
            // Name the enum written in the model: for an extended enum, the declaring parent
            // is a different Python Enum, whose members don't compare equal.
            if (expr.getReceiver() instanceof RosettaSymbolReference receiverRef
                    && receiverRef.getSymbol() instanceof RosettaEnumeration receiverEnum) {
                return generateEnumString(evalue, receiverEnum.getModel().getName(), receiverEnum.getName());
            }
            return generateEnumString(evalue, typeProvider.getRMetaAnnotatedType(expr).getRType());
        }
        if (expr.getFeature() instanceof RosettaMetaType metaType) {
            String metaDataName = PythonCodeGeneratorUtil.mapMetaTypeToMetaDataName(metaType.getName());
            if (metaDataName.startsWith("ref")
                    && expr.getReceiver() instanceof RosettaSymbolReference receiverRef
                    && receiverRef.getSymbol() instanceof Attribute refAttr) {
                RMetaAnnotatedType receiverType = typeProvider.getRMetaAnnotatedType(expr.getReceiver());
                if (receiverType != null && receiverType.hasAttributeMeta()
                        && receiverType.getMetaAttributes().stream()
                                .anyMatch(ma -> "reference".equals(ma.getName())
                                        || "address".equals(ma.getName()))) {
                    return scope.receiver() + ".resolve_ref_key(\"" + refAttr.getName() + "\")";
                }
            }
            String functionName = metaDataName.startsWith("ref") ? ".resolve_ref_key" : ".get_meta";
            String receiver = generateExpression(expr.getReceiver(), scope);
            return "(lambda _r: _r" + functionName + "(\"" + metaDataName + "\") if _r is not None else None)(" + receiver + ")";
        }
        String right = expr.getFeature().getName();
        if ("None".equals(right)) {
            right = "NONE";
        }
        String receiver = generateExpression(expr.getReceiver(), scope);
        return (receiver == null) ? right : "rune_resolve_attr(" + receiver + ", \"" + right + "\")";
    }

    private String generateThenOperation(ThenOperation expr, PythonExpressionScope scope) {
        InlineFunction funcExpr = expr.getFunction();

        if (expr.getArgument() instanceof MapOperation mapOp
                && funcExpr.getBody() instanceof FilterOperation filterOp) {
            String specialResult = tryGenerateReferenceFilterChain(mapOp, filterOp, funcExpr, scope);
            if (specialResult != null) {
                return specialResult;
            }
        }

        String argExpr = generateExpression(expr.getArgument(), scope);

        String funcParams = funcExpr.getParameters().stream().map(ClosureParameter::getName)
                .collect(Collectors.joining(", "));
        String param = funcParams.isEmpty() ? "item" : funcParams;

        PythonExpressionScope subScope = closureScope(scope, funcExpr, param);

        String body = generateExpression(funcExpr.getBody(), subScope);
        String lambdaFunction = (funcParams.isEmpty()) ? "(lambda item: " + body + ")"
                : "(lambda " + funcParams + ": " + body + ")";
        return lambdaFunction + "(" + argExpr + ")";
    }

    private String tryGenerateReferenceFilterChain(
            MapOperation mapOp, FilterOperation filterOp,
            InlineFunction thenFunc, PythonExpressionScope scope) {

        RosettaExpression mapBody = mapOp.getFunction().getBody();
        if (!(mapBody instanceof RosettaSymbolReference mapRef)
                || !(mapRef.getSymbol() instanceof Attribute refAttr)) {
            return null;
        }
        RMetaAnnotatedType mapBodyType = typeProvider.getRMetaAnnotatedType(mapBody);
        if (mapBodyType == null || !mapBodyType.hasAttributeMeta()
                || mapBodyType.getMetaAttributes().stream()
                        .noneMatch(ma -> "reference".equals(ma.getName())
                                || "address".equals(ma.getName()))) {
            return null;
        }

        RosettaExpression filterBody = filterOp.getFunction().getBody();
        if (!(filterBody instanceof RosettaExistsExpression existsExpr)
                || !(existsExpr.getArgument() instanceof RosettaSymbolReference metaRef)
                || !(metaRef.getSymbol() instanceof RosettaMetaType metaType)) {
            return null;
        }
        String metaDataName = PythonCodeGeneratorUtil.mapMetaTypeToMetaDataName(metaType.getName());
        if (!metaDataName.startsWith("ref")) {
            return null;
        }

        String param = thenFunc.getParameters().isEmpty() ? "item"
                : thenFunc.getParameters().get(0).getName();
        String rawCollection = generateExpression(mapOp.getArgument(), scope);
        String rawItems = cardinalityProvider.isMulti(mapOp.getArgument())
                ? rawCollection + " or []" : "[" + rawCollection + "]";
        String rawArg = "[x for x in " + rawItems + " if x is not None]";

        String fieldName = refAttr.getName();
        String resolveCall = param + ".resolve_ref_key(\"" + fieldName + "\")";
        String existsCall;
        if (existsExpr.getModifier() == ExistsModifier.SINGLE) {
            existsCall = "rune_attr_exists(" + resolveCall + ", \"single\")";
        } else if (existsExpr.getModifier() == ExistsModifier.MULTIPLE) {
            existsCall = "rune_attr_exists(" + resolveCall + ", \"multiple\")";
        } else {
            existsCall = "rune_attr_exists(" + resolveCall + ")";
        }
        String filterExpr = "rune_filter(" + param + ", lambda " + param + ": " + existsCall + ")";
        return "(lambda " + param + ": " + filterExpr + ")(" + rawArg + ")";
    }

    private String generateReduceOperation(ReduceOperation expr, PythonExpressionScope scope) {
        String argument = generateExpression(expr.getArgument(), scope);
        InlineFunction func = expr.getFunction();
        String accParam = func.getParameters().isEmpty() ? "a" : func.getParameters().get(0).getName();
        String itemParam = func.getParameters().size() < 2 ? "b" : func.getParameters().get(1).getName();

        PythonExpressionScope subScope = closureScope(scope.withClosureParameter(accParam), func, itemParam);
        String body = generateExpression(func.getBody(), subScope);

        return "functools.reduce(lambda " + accParam + ", " + itemParam + ": " + body + ", " + argument + ")";
    }

    /**
     * Generates {@code only exists}: true when exactly the listed attributes are set on the
     * parent object and every other attribute of the parent's type (including inherited ones)
     * is absent. Mirrors the Java runtime's {@code ExpressionOperators.onlyExists}.
     *
     * <p>The parent is the receiver of the first argument when it is a feature call
     * ({@code bar -> before only exists}), otherwise the implicit variable
     * ({@code before only exists} in a type condition). The DSL requires a single-cardinality
     * parent, so it is a single object or {@code None}.
     *
     * <p>Generated inline from existing runtime helpers. If rune-python-runtime adds an
     * {@code only exists} helper, this can delegate to it (finos/rune-python-generator#346).
     */
    private String generateOnlyExistsExpression(RosettaOnlyExistsExpression expr, PythonExpressionScope scope) {
        RosettaExpression first = expr.getArgs().isEmpty() ? null : expr.getArgs().get(0);
        String parent;
        RMetaAnnotatedType parentType;
        if (first instanceof RosettaFeatureCall firstFeatureCall) {
            parent = generateExpression(firstFeatureCall.getReceiver(), scope);
            parentType = typeProvider.getRMetaAnnotatedType(firstFeatureCall.getReceiver());
        } else {
            parent = scope.receiver();
            parentType = typeProvider.typeOfImplicitVariable(expr);
        }

        RType rt = parentType == null ? null : typeSystem.stripFromTypeAliases(parentType.getRType());
        RDataType dataType = rt instanceof RChoiceType choiceType ? choiceType.asRDataType()
                : rt instanceof RDataType dt ? dt : null;
        if (dataType == null) {
            throw new UnsupportedOperationException(
                    "Unsupported parent type in `only exists` expression: " + (rt == null ? null : rt.getName()));
        }

        Set<String> allNames = new LinkedHashSet<>();
        dataType.getAllAttributes().forEach(a -> allNames.add(a.getName()));
        Set<String> requiredNames = new LinkedHashSet<>();
        for (RosettaExpression arg : expr.getArgs()) {
            if (arg instanceof RosettaFeatureCall featureCall) {
                requiredNames.add(featureCall.getFeature().getName());
            } else if (arg instanceof RosettaSymbolReference symbolReference) {
                requiredNames.add(symbolReference.getSymbol().getName());
            } else {
                throw new UnsupportedOperationException(
                        "Unsupported argument in `only exists` expression: " + arg.getClass().getSimpleName());
            }
        }

        String allTuple = allNames.stream().map(n -> "\"" + n + "\"").collect(Collectors.joining(", "))
                + (allNames.size() == 1 ? "," : "");
        String requiredSet = requiredNames.stream().map(n -> "\"" + n + "\"").collect(Collectors.joining(", "));
        return "(lambda _p: _p is not None and {n for n in (" + allTuple
                + ") if rune_attr_exists(rune_resolve_attr(_p, n))} == {" + requiredSet + "})(" + parent + ")";
    }

    private String generateOneOfOperation(OneOfOperation expr, PythonExpressionScope scope) {
        String argument = generateExpression(expr.getArgument(), scope);
        RMetaAnnotatedType metaType = typeProvider.getRMetaAnnotatedType(expr.getArgument());
        if (metaType != null) {
            RType type = metaType.getRType();
            RDataType dt = null;
            if (type instanceof RDataType) {
                dt = (RDataType) type;
            } else if (type instanceof RChoiceType ct) {
                dt = ct.asRDataType();
            }
            if (dt != null) {
                String attrs = dt.getAllAttributes().stream()
                        .map(a -> "'" + a.getName() + "'")
                        .collect(Collectors.joining(", "));
                return "rune_check_one_of(" + argument + ", " + attrs + ", necessity=True)";
            }
        }
        return "rune_check_one_of(" + argument + ", necessity=True)";
    }

    /**
     * The scope of a closure's body. Only a closure without named parameters defines the implicit
     * variable ({@code item}), as in the DSL's ImplicitVariableUtil; inside a closure with a named
     * parameter, an attribute without a receiver keeps the enclosing receiver, such as the object
     * a type condition validates.
     */
    private static PythonExpressionScope closureScope(PythonExpressionScope scope, InlineFunction function, String param) {
        PythonExpressionScope inner = scope.withClosureParameter(param);
        return function.getParameters().isEmpty() ? inner.withReceiver(param) : inner;
    }

    private String generateFilterOperation(FilterOperation expr, PythonExpressionScope scope) {
        String argument = generateExpression(expr.getArgument(), scope);
        String param = expr.getFunction().getParameters().isEmpty() ? "item"
                : expr.getFunction().getParameters().get(0).getName();

        PythonExpressionScope subScope = closureScope(scope, expr.getFunction(), param);

        String filterExpression = generateExpression(expr.getFunction().getBody(), subScope);
        if (!cardinalityProvider.isMulti(expr.getArgument())) {
            // A single value isn't iterable, and the result stays a single value
            return "(lambda " + param + ": " + param + " if " + param + " is not None and (" + filterExpression
                    + ") else None)(" + argument + ")";
        }
        return "rune_filter(" + argument + ", lambda " + param + ": " + filterExpression + ")";
    }

    private String generateMapOperation(MapOperation expr, PythonExpressionScope scope) {
        InlineFunction inlineFunc = expr.getFunction();
        String param = inlineFunc.getParameters().isEmpty() ? "item" : inlineFunc.getParameters().get(0).getName();
        String argument = generateExpression(expr.getArgument(), scope);

        PythonExpressionScope subScope = closureScope(scope, inlineFunc, param);

        String funcBody = generateExpression(inlineFunc.getBody(), subScope);
        if (!cardinalityProvider.isMulti(expr.getArgument())) {
            // A single value isn't iterable, and the result stays a single value
            return "(lambda " + param + ": None if " + param + " is None else " + funcBody + ")(" + argument + ")";
        }
        String lambdaFunction = "lambda " + param + ": " + funcBody;
        return "[x for x in map(" + lambdaFunction + ", " + argument + " or []) if x is not None]";
    }

    /**
     * Constructs one of Rune's record types. As in Java, the result is absent if any part is.
     */
    private String generateRecordConstructor(RosettaRecordType recordType, RosettaConstructorExpression expr,
            PythonExpressionScope scope) {
        return switch (recordType.getName()) {
            case "date" -> generateRecord(expr, scope, List.of("year", "month", "day"),
                    "_datetime.date(_year, _month, _day)");
            case "dateTime" -> generateRecord(expr, scope, List.of("date", "time"),
                    "_datetime.datetime.combine(_date, _time)");
            case "zonedDateTime" -> generateRecord(expr, scope, List.of("date", "time", "timezone"),
                    PYTHON_SKIP_GAP + "(_datetime.datetime.combine(_date, _time, " + PYTHON_TIMEZONE + "))");
            default -> throw new UnsupportedOperationException("Unsupported record type " + recordType.getName());
        };
    }

    private String generateRecord(RosettaConstructorExpression expr, PythonExpressionScope scope, List<String> parts,
            String construction) {
        String parameters = parts.stream().map(part -> "_" + part).collect(Collectors.joining(", "));
        String arguments = parts.stream()
                .map(part -> expr.getValues().stream()
                        .filter(pair -> part.equals(pair.getKey().getName()))
                        .findFirst()
                        .map(pair -> "rune_unwrap(" + generateExpression(pair.getValue(), scope) + ")")
                        .orElse("None"))
                .collect(Collectors.joining(", "));
        return "(lambda " + parameters + ": None if None in (" + parameters + ") else " + construction + ")("
                + arguments + ")";
    }

    private String generateConstructorExpression(RosettaConstructorExpression expr, PythonExpressionScope scope) {
        if (isRecordConstructor(expr)) {
            return generateRecordConstructor((RosettaRecordType) expr.getTypeCall().getType(), expr, scope);
        }
        String type = null;
        if (expr.getTypeCall() != null && expr.getTypeCall().getType() != null) {
            com.regnosys.rosetta.rosetta.RosettaNamed typeNamed = expr.getTypeCall().getType();
            type = typeReference(typeNamed);
        }
        if (type != null) {
            return type + "(" + expr.getValues().stream()
                    .map(pair -> {
                        String valueExpr = generateExpression(pair.getValue(), scope);
                        if (pair.getKey() instanceof Attribute attr && attr.getCard().isIsMany() && !cardinalityProvider.isMulti(pair.getValue())) {
                            valueExpr = "[" + valueExpr + "]";
                        }
                        return pair.getKey().getName() + "=" + valueExpr;
                    })
                    .collect(Collectors.joining(", ")) + ")";
        } else {
            return "{" + expr.getValues().stream()
                    .map(pair -> {
                        String valueExpr = generateExpression(pair.getValue(), scope);
                        if (pair.getKey() instanceof Attribute attr && attr.getCard().isIsMany() && !cardinalityProvider.isMulti(pair.getValue())) {
                            valueExpr = "[" + valueExpr + "]";
                        }
                        return "'" + pair.getKey().getName() + "': " + valueExpr;
                    })
                    .collect(Collectors.joining(", ")) + "}";
        }
    }

    private String getGuardExpression(SwitchCaseGuard caseGuard, RosettaExpression switchArgument,
            PythonExpressionScope scope) {
        if (caseGuard == null) {
            throw new UnsupportedOperationException("Null SwitchCaseGuard");
        }
        RosettaExpression literalGuard = caseGuard.getLiteralGuard();
        if (literalGuard != null) {
            return "switchAttribute == " + generateExpression(literalGuard, scope);
        }
        RosettaEnumValue enumGuard = caseGuard.getEnumGuard();
        if (enumGuard != null) {
            RType argumentType = typeProvider.getRMetaAnnotatedType(switchArgument).getRType();
            return "switchAttribute == " + generateEnumString(enumGuard, argumentType);
        }
        RosettaFeature optionGuard = caseGuard.getChoiceOptionGuard();
        if (optionGuard != null) {
            return "rune_resolve_attr(switchAttribute,\"" + optionGuard.getName() + "\")";
        }
        Data dataGuard = caseGuard.getDataGuard();
        if (dataGuard != null) {
            return "rune_resolve_attr(switchAttribute,\"" + dataGuard.getName() + "\")";
        }
        throw new UnsupportedOperationException("Unsupported SwitchCaseGuard type");
    }

    private String generateSymbolReference(RosettaSymbolReference expr, PythonExpressionScope scope) {

        RosettaSymbol symbol = expr.getSymbol();
        if (symbol instanceof Data || symbol instanceof RosettaEnumeration) {
            return symbol.getName();
        } else if (symbol instanceof Attribute attr) {
            return generateAttributeReference(attr, scope);
        } else if (symbol instanceof RosettaEnumValue evalue) {
            return generateEnumString(evalue, typeProvider.getRMetaAnnotatedType(expr).getRType());
        } else if (symbol instanceof RosettaCallableWithArgs callable) {
            return generateCallableWithArgsCall(callable, expr, scope);
        } else if (symbol instanceof ClosureParameter) {
            return symbol.getName();
        } else if (symbol instanceof ShortcutDeclaration) {
            return "rune_resolve_attr(self, \"" + symbol.getName() + "\")";
        } else if (symbol instanceof RosettaMetaType metaType) {
            String metaDataName = PythonCodeGeneratorUtil.mapMetaTypeToMetaDataName(metaType.getName());
            String functionName = (metaDataName.startsWith(("ref"))) ? ".resolve_ref_key" : ".get_meta";
            return scope.receiver() + functionName + "(\"" + metaDataName + "\")";
        } else {
            throw new UnsupportedOperationException(
                    "Unsupported symbol reference for: " + symbol.getClass().getSimpleName());
        }
    }

    private String generateAttributeReference(Attribute s, PythonExpressionScope scope) {
        String receiver = functionInputs.contains(s) ? "self" : scope.receiver();
        return "rune_resolve_attr(" + receiver + ", \"" + s.getName() + "\")";
    }

    /**
     * A conversion that gives nothing when the input matches no value, as Rune specifies and the
     * Java generator does. A string matches by display name, which the generated Python enums
     * store as each member's value. Another enum matches by value name, as Java's
     * {@code valueOf(e.name())} does; {@code _EnumWrapper.name} passes through to the member.
     */
    private String generateToEnumOperation(ToEnumOperation toEnum, PythonExpressionScope scope) {
        RosettaEnumeration enumeration = toEnum.getEnumeration();
        String enumName = context.applyPrefix(enumeration.getModel().getName()) + "."
                + enumeration.getName() + "." + enumeration.getName();
        String argument = generateExpression(toEnum.getArgument(), scope);
        boolean argumentIsEnum = typeSystem.stripFromTypeAliases(
                typeProvider.getRMetaAnnotatedType(toEnum.getArgument()).getRType()) instanceof REnumType;
        String lookup = argumentIsEnum
                ? enumName + ".__members__.get(rune_unwrap(v).name)"
                : "next((m for m in " + enumName + " if m.value == v), None)";
        return "(lambda v: None if v is None else " + lookup + ")(" + argument + ")";
    }

    private String generateEnumString(RosettaEnumValue rev) {
        RosettaEnumeration parent = rev.getEnumeration();
        return generateEnumString(rev, parent.getModel().getName(), parent.getName());
    }

    /**
     * Names an enum value through the enum type of the expression, if known. For a value that an
     * extended enum inherits, that's the extended enum, not the parent that declares the value.
     */
    private String generateEnumString(RosettaEnumValue rev, RType referencedType) {
        if (referencedType instanceof REnumType enumType) {
            return generateEnumString(rev, enumType.getNamespace().toString(), enumType.getName());
        }
        return generateEnumString(rev);
    }

    private String generateEnumString(RosettaEnumValue rev, String namespace, String enumName) {
        String value = EnumHelper.convertValue(rev);
        return context.applyPrefix(namespace) + "." + enumName + "." + enumName + "." + value;
    }

    private String generateCallableWithArgsCall(RosettaCallableWithArgs s, RosettaSymbolReference expr,
            PythonExpressionScope scope) {
        // Dependency handled by PythonFunctionDependencyProvider
        String args = expr.getArgs().stream().map(arg -> generateExpression(arg, scope))
                .collect(Collectors.joining(", "));
        String funcName;
        String fqn = context.getFullyQualifiedName(s);
        if (s instanceof RosettaExternalFunction && LIBRARY_FUNCTIONS.containsKey(s.getName())) {
            funcName = LIBRARY_FUNCTIONS.get(s.getName());
        } else if (context.getStandaloneClasses().contains(fqn)) {
            if (conditionImports != null) {
                conditionImports.add("from " + fqn + " import " + s.getName());
            }
            if (currentFunction != null && context.isInFunctionCycle(currentFunction, fqn)) {
                functionLocalImports.add("from " + fqn + " import " + s.getName());
            }
            funcName = s.getName();
        } else {
            funcName = context.getBundleObjectName(s);
        }
        return "rune_call_unchecked(" + funcName + ", " + args + ")";
    }

    /**
     * As in Java ({@code andNullSafe} and {@code orNullSafe}), {@code and} and {@code or} treat an
     * absent operand as false, and give an absent result only when both operands are absent. The
     * right operand is not evaluated when the left one decides the result.
     */
    private String generateLogicalOperation(LogicalOperation expr, PythonExpressionScope scope) {
        String left = generateExpression(expr.getLeft(), scope);
        String right = generateExpression(expr.getRight(), scope);
        boolean isAnd = "and".equals(expr.getOperator());
        String operation = "(" + left + " " + expr.getOperator() + " " + right + ")";
        if (isNeverAbsent(expr.getLeft()) && isNeverAbsent(expr.getRight())) {
            return operation;
        }
        if (isNeverAbsent(expr)) {
            return "bool" + operation;
        }
        return "(lambda _left: " + (isAnd ? "False if _left is False" : "True if _left")
                + " else (lambda _right: None if _left is None and _right is None else bool("
                + (isAnd ? "_left and _right" : "_right") + "))(" + right + "))(" + left + ")";
    }

    /**
     * Whether a logical expression always gives true or false, going by the form of the expression.
     */
    private static boolean isNeverAbsent(RosettaExpression expr) {
        if (expr instanceof LogicalOperation logical) {
            return isNeverAbsent(logical.getLeft()) || isNeverAbsent(logical.getRight());
        }
        return expr instanceof ModifiableBinaryOperation
                || expr instanceof RosettaExistsExpression
                || expr instanceof RosettaAbsentExpression
                || expr instanceof RosettaOnlyExistsExpression
                || expr instanceof RosettaContainsExpression
                || expr instanceof RosettaDisjointExpression
                || expr instanceof OneOfOperation
                || expr instanceof ChoiceOperation
                || expr instanceof RosettaBooleanLiteral;
    }

    private String generateBinaryExpression(RosettaBinaryOperation expr, PythonExpressionScope scope) {

        if (expr instanceof ModifiableBinaryOperation mod) {
            String left = generateExpression(mod.getLeft(), scope);
            String right = generateExpression(mod.getRight(), scope);
            String op = mod.getOperator();
            if (mod.getCardMod() == CardinalityModifier.ANY) {
                // any <op> y  — cross-product, handles scalar or list rhs
                return "rune_any_elements(" + left + ", \"" + op + "\", " + right + ")";
            } else if (mod.getCardMod() == CardinalityModifier.ALL) {
                if ("<>".equals(op) && !cardinalityProvider.isMulti(mod.getRight())) {
                    // all <> scalar  ≡  not any(el == y for el in x)
                    // De Morgan avoids rune_all_elements pairwise zip which fails when len(x) != len([y])
                    return "(not rune_any_elements(" + left + ", \"=\", " + right + "))";
                }
                if (!cardinalityProvider.isMulti(mod.getRight())) {
                    // all <op> scalar  — every item is compared to the value. As in Java, an empty
                    // list or an absent value gives False.
                    return "(lambda _items, _value: _value is not None and len(_items) > 0 and "
                            + "all(rune_all_elements(_item, \"" + op + "\", _value) for _item in _items))("
                            + "[_item for _item in rune_flatten_list(" + left + ") if _item is not None], "
                            + right + ")";
                }
                // all <op> list  — rune_all_elements pairwise is correct when both sides are lists
                return "rune_all_elements(" + left + ", \"" + op + "\", " + right + ")";
            } else {
                // no cardinality modifier — plain list equality/inequality
                if ("<>".equals(op)) {
                    // x <> y  ≡  not (x and y are pairwise equal)
                    return "(not rune_all_elements(" + left + ", \"=\", " + right + "))";
                }
                // x = y  — pairwise equality
                return "rune_all_elements(" + left + ", \"" + op + "\", " + right + ")";
            }
        } else if (expr instanceof ArithmeticOperation) {
            // As in Rune (MapperMaths in Java), the result is absent when either operand is absent
            return "(lambda _left, _right: None if _left is None or _right is None else _left "
                    + expr.getOperator() + " _right)(" + generateExpression(expr.getLeft(), scope) + ", "
                    + generateExpression(expr.getRight(), scope) + ")";
        } else if (expr instanceof LogicalOperation logical) {
            return generateLogicalOperation(logical, scope);
        } else {
            return switch (expr.getOperator()) {
                case "=" -> "(" + generateExpression(expr.getLeft(), scope) + " == "
                        + generateExpression(expr.getRight(), scope) + ")";
                case "<>" -> "(" + generateExpression(expr.getLeft(), scope) + " != "
                        + generateExpression(expr.getRight(), scope) + ")";
                case "contains" -> "rune_contains(" + generateExpression(expr.getLeft(), scope) + ", "
                        + generateExpression(expr.getRight(), scope) + ")";
                case "disjoint" -> "rune_disjoint(" + generateExpression(expr.getLeft(), scope) + ", "
                        + generateExpression(expr.getRight(), scope) + ")";
                case "join" -> "(lambda items, sep: (sep or \"\").join(x for x in (items or []) if x is not None) if items is not None else None)("
                        + generateExpression(expr.getLeft(), scope) + ", " + generateExpression(expr.getRight(), scope) + ")";
                case "default" -> "(" + generateExpression(expr.getLeft(), scope) + " if "
                        + generateExpression(expr.getLeft(), scope) + " is not None else "
                        + generateExpression(expr.getRight(), scope) + ")";
                default -> "(" + generateExpression(expr.getLeft(), scope) + " " + expr.getOperator() + " "
                        + generateExpression(expr.getRight(), scope) + ")";
            };
        }
    }

    public String generateTypeConditions(Data cls) {
        int nConditions = 0;
        StringBuilder result = new StringBuilder();
        for (Condition cond : cls.getConditions()) {
            conditionImports = new LinkedHashSet<>();
            String body = isConstraintCondition(cond)
                    ? generateConstraintCondition(cls, cond)
                    : generateIfThenElseOrSwitch(cond);
            result.append(generateConditionBoilerPlate(cond, nConditions, conditionImports));
            result.append(body);
            conditionImports = null;
            nConditions++;
        }
        return result.toString();
    }

    /**
     * Generates the given conditions of a function.
     *
     * @param firstIndex the number of the function's conditions already generated, which keeps the
     *                   generated names unique
     */
    public String generateFunctionConditions(List<Condition> conditions, String conditionType, int firstIndex) {

        int nConditions = firstIndex;
        StringBuilder result = new StringBuilder();
        for (Condition cond : conditions) {
            result.append(generateFunctionConditionBoilerPlate(cond, nConditions, conditionType));
            result.append(generateIfThenElseOrSwitch(cond));

            nConditions++;
        }
        return result.toString();
    }

    private boolean isConstraintCondition(Condition cond) {
        return isOneOf(cond) || isChoice(cond);
    }

    private boolean isOneOf(Condition cond) {
        return cond.getExpression() instanceof OneOfOperation;
    }

    private boolean isChoice(Condition cond) {
        return cond.getExpression() instanceof ChoiceOperation;
    }

    private String generateConditionBoilerPlate(Condition cond, int nConditions, Set<String> imports) {
        PythonCodeWriter writer = new PythonCodeWriter();
        writer.newLine();
        writer.appendLine("@rune_condition");
        String name = cond.getName() != null ? cond.getName() : "";
        writer.appendLine("def condition_" + nConditions + "_" + name + "(self):");
        writer.indent();
        if (cond.getDefinition() != null) {
            writer.appendLine("\"\"\"");
            writer.appendLine(cond.getDefinition());
            writer.appendLine("\"\"\"");
        }
        imports.forEach(writer::appendLine);
        writer.appendLine("item = self");
        return writer.toString();
    }

    private String generateFunctionConditionBoilerPlate(Condition cond, int nConditions, String conditionType) {
        PythonCodeWriter writer = new PythonCodeWriter();
        writer.newLine();
        writer.appendLine("@rune_local_condition(" + conditionType + ")");
        String name = cond.getName() != null ? cond.getName() : "";
        writer.appendLine("def condition_" + nConditions + "_" + name + "():");
        writer.indent();
        if (cond.getDefinition() != null) {
            writer.appendLine("\"\"\"");
            writer.appendLine(cond.getDefinition());
            writer.appendLine("\"\"\"");
        }
        writer.appendLine("item = self");
        return writer.toString();
    }

    private String generateConstraintCondition(Data cls, Condition cond) {
        PythonCodeWriter writer = new PythonCodeWriter();
        writer.indent();
        writer.appendLine("return " + generateExpression(cond.getExpression(), PythonExpressionScope.of("self")));
        return writer.toString();
    }


    /**
     * Generates an if-then-else or switch statement for a condition.
     * 
     * @param c The condition to generate an if-then-else or switch statement for.
     * @return The generated if-then-else or switch statement.
     */
    private String generateIfThenElseOrSwitch(Condition c) {
        collectConditionResults(c.getExpression(), conditionResults);
        ExpressionResult result;
        try {
            result = generate(c.getExpression(), PythonExpressionScope.of("self"));
        } finally {
            conditionResults.clear();
        }

        PythonCodeWriter writer = new PythonCodeWriter();
        writer.indent();

        if (!result.companionBlocks().isEmpty()) {
            for (String block : result.companionBlocks()) {
                writer.appendBlock(block);
                writer.appendLine("");
            }
        }
        // As in Java (getOrDefault(true)), a condition whose value is absent passes
        writer.appendLine("_result = " + result.expression());
        writer.appendLine("return True if _result is None else _result");
        return writer.toString();
    }

    // ... (helper methods like isConstraintCondition, etc. remain unchanged) ...

    /**
     * A switch tries its cases in order, as Rune's Java generator does. An absent value gives
     * nothing. A case on a type or on a choice option passes the matched value to its body as
     * {@code item}, so the body can use that value's attributes directly. The switch is a function
     * written before the expression, so it is passed the parameters of the enclosing closures.
     */
    private String generateSwitchOperation(SwitchOperation expr, PythonExpressionScope scope) {
        String attr = generateExpression(expr.getArgument(), scope);
        RType argumentType = typeSystem.stripFromTypeAliases(
                typeProvider.getRMetaAnnotatedType(expr.getArgument()).getRType());
        boolean narrows = argumentType instanceof RChoiceType || argumentType instanceof RDataType;
        PythonCodeWriter writer = new PythonCodeWriter();

        String switchFuncName = "_switch_fn_" + generatedFunctionCounter++;

        String signature = switchFuncName + "(" + String.join(", ", scope.closureParameters()) + ")";
        writer.appendLine("def " + signature + ":");
        writer.indent();

        var cases = expr.getCases();
        for (int i = 0; i < cases.size(); i++) {
            var currentCase = cases.get(i);
            boolean isDefault = currentCase.isDefault();
            String funcName = isDefault ? "_then_default" : "_then_" + (i + 1);
            String thenExprDef;
            if (isDefault) {
                thenExprDef = generateExpression(expr.getDefault(), scope);
                writer.appendLine("def " + funcName + "():");
            } else if (narrows) {
                thenExprDef = generateExpression(currentCase.getExpression(),
                        scope.withReceiver("item").withClosureParameter("item"));
                writer.appendLine("def " + funcName + "(item):");
            } else {
                thenExprDef = generateExpression(currentCase.getExpression(), scope);
                writer.appendLine("def " + funcName + "():");
            }
            writer.indent();
            writer.appendLine("return " + thenExprDef);
            writer.unindent();
        }

        writer.appendLine("switchAttribute = " + attr);
        writer.appendLine("if switchAttribute is None:");
        writer.indent();
        writer.appendLine("return None");
        writer.unindent();

        for (int i = 0; i < cases.size(); i++) {
            var currentCase = cases.get(i);
            if (currentCase.isDefault()) {
                writer.appendLine("else:");
                writer.indent();
                writer.appendLine("return _then_default()");
                writer.unindent();
                continue;
            }
            String funcName = "_then_" + (i + 1);
            String prefix = (i == 0) ? "if " : "elif ";
            SwitchCaseGuard guard = currentCase.getGuard();
            String call;
            if (argumentType instanceof RChoiceType choiceType && guard.getChoiceOptionGuard() != null) {
                // The option may be in a nested choice, so follow the path of options to it
                List<String> path = findChoiceOptionPath(choiceType, guard.getChoiceOptionGuard());
                if (path == null) {
                    path = List.of(guard.getChoiceOptionGuard().getName());
                }
                String option = "switchAttribute";
                for (String step : path) {
                    option = "rune_resolve_attr(" + option + ", \"" + step + "\")";
                }
                writer.appendLine(prefix + "(caseValue := " + option + ") is not None:");
                call = funcName + "(caseValue)";
            } else if (guard.getDataGuard() != null) {
                // Copy-on-write proxies aren't subclasses of the type they wrap, so unwrap first
                writer.appendLine(prefix + "isinstance(rune_unwrap(switchAttribute), "
                        + typeReference(guard.getDataGuard()) + "):");
                call = funcName + "(switchAttribute)";
            } else {
                writer.appendLine(prefix + getGuardExpression(guard, expr.getArgument(), scope) + ":");
                call = narrows ? funcName + "(switchAttribute)" : funcName + "()";
            }
            writer.indent();
            writer.appendLine("return " + call);
            writer.unindent();
        }

        writer.unindent();

        ifCondBlocks.add(writer.toString());
        return signature;
    }

    /**
     * The name to use for a type in generated code: the stub name for a bundled type in a
     * standalone file, the bundle name inside _bundle.py, or the type's own name if it is
     * standalone. Inside a class condition, the name is also imported there.
     */
    private String typeReference(RosettaNamed type) {
        String fqn = context.getFullyQualifiedName(type);
        if (writingStandaloneFile || context.getStandaloneClasses().contains(fqn)) {
            if (conditionImports != null) {
                conditionImports.add("from " + fqn + " import " + type.getName());
            }
            return type.getName();
        }
        return context.getBundleObjectName(type);
    }

    private String generateWithMetaOperation(WithMetaOperation expr, PythonExpressionScope scope) {
        RType argType = typeProvider.getRMetaAnnotatedType(expr.getArgument()).getRType();
        String arg = generateExpression(expr.getArgument(), scope);

        // Build metadata as plain Python kwargs (key=value).
        // set_meta / *WithMeta constructors convert plain names to @-prefixed keys internally.
        String kwargs = expr.getEntries().stream()
                .map(entry -> entry.getKey().getName() + "=" + generateExpression(entry.getValue(), scope))
                .collect(Collectors.joining(", "));

        // Basic type: Python immutability requires constructing a new *WithMeta wrapper.
        if (RuneToPythonMapper.isRosettaBasicType(argType)) {
            String withMetaType = RuneToPythonMapper.getAttributeTypeWithMeta(
                    RuneToPythonMapper.toPythonType(argType));
            return withMetaType + "(" + arg + ", " + kwargs + ")";
        }

        // Enum type: use EnumWithMetaMixin.deserialize as the public factory.
        // Keys must be @-prefixed in the dict since deserialize receives serialised form.
        // The class reference uses the dotted module path consistent with how enum values
        // are referenced elsewhere in function bodies (namespace.EnumName.EnumName).
        if (argType instanceof REnumType) {
            String enumName = argType.getName();
            String enumType = context.applyPrefix(argType.getNamespace().toString()) + "." + enumName + "." + enumName;
            List<String[]> mappedEntries = expr.getEntries().stream()
                    .map(entry -> {
                        String mappedKey = switch (entry.getKey().getName()) {
                            case "scheme" -> "@scheme";
                            case "id", "key" -> "@key";
                            case "reference" -> "@ref";
                            default -> "@" + entry.getKey().getName();
                        };
                        return new String[]{mappedKey, generateExpression(entry.getValue(), scope)};
                    })
                    .toList();
            String dictEntries = mappedEntries.stream()
                    .map(e -> "'" + e[0] + "': " + e[1])
                    .collect(Collectors.joining(", "));
            String allowedMeta = mappedEntries.stream()
                    .map(e -> "'" + e[0] + "'")
                    .collect(Collectors.joining(", "));
            return enumType + ".deserialize({'@data': " + arg + ", " + dictEntries + "}, allowed_meta={" + allowedMeta + "})";
        }

        // Complex type (BaseDataClass subclass): mutate in-place via set_meta.
        // Lambda assigns arg to _wm once to avoid double-evaluation, then returns it.
        return "(lambda _wm: (_wm.set_meta(check_allowed=False, " + kwargs + "), _wm)[-1])(" + arg + ")";
    }

    private String generateMaxOperation(MaxOperation expr, PythonExpressionScope scope) {
        String argument = generateExpression(expr.getArgument(), scope);
        InlineFunction inlineFunc = expr.getFunction();
        if (inlineFunc == null) {
            return "(lambda items: max((x for x in (items or []) if x is not None), default=None) if items is not None else None)(" + argument + ")";
        }
        String param = inlineFunc.getParameters().isEmpty() ? "item" : inlineFunc.getParameters().get(0).getName();
        PythonExpressionScope subScope = closureScope(scope, inlineFunc, param);
        String funcBody = generateExpression(inlineFunc.getBody(), subScope);
        return "(lambda items: max((x for x in (items or []) if x is not None), key=lambda " + param + ": " + funcBody + ", default=None) if items is not None else None)(" + argument + ")";
    }

    private String generateMinOperation(MinOperation expr, PythonExpressionScope scope) {
        String argument = generateExpression(expr.getArgument(), scope);
        InlineFunction inlineFunc = expr.getFunction();
        if (inlineFunc == null) {
            return "(lambda items: min((x for x in (items or []) if x is not None), default=None) if items is not None else None)(" + argument + ")";
        }
        String param = inlineFunc.getParameters().isEmpty() ? "item" : inlineFunc.getParameters().get(0).getName();
        PythonExpressionScope subScope = closureScope(scope, inlineFunc, param);
        String funcBody = generateExpression(inlineFunc.getBody(), subScope);
        return "(lambda items: min((x for x in (items or []) if x is not None), key=lambda " + param + ": " + funcBody + ", default=None) if items is not None else None)(" + argument + ")";
    }

    private String generateSortOperation(SortOperation expr, PythonExpressionScope scope) {
        String argument = generateExpression(expr.getArgument(), scope);
        InlineFunction inlineFunc = expr.getFunction();
        if (inlineFunc == null) {
            // rune_sorted keeps the reference details of each item, which sorted() drops;
            // skip_none=True drops None items, and the guard keeps None for a None list.
            return "(lambda items: rune_sorted(items, skip_none=True) if items is not None else None)(" + argument + ")";
        }
        String param = inlineFunc.getParameters().isEmpty() ? "item" : inlineFunc.getParameters().get(0).getName();
        PythonExpressionScope subScope = closureScope(scope, inlineFunc, param);
        String funcBody = generateExpression(inlineFunc.getBody(), subScope);
        return "(lambda items: rune_sorted(items, key=lambda " + param + ": " + funcBody + ", skip_none=True) if items is not None else None)(" + argument + ")";
    }
    private String generateDistinctOperation(DistinctOperation distinct, PythonExpressionScope scope) {
        String arg = generateExpression(distinct.getArgument(), scope);
        // As in Java, the result is a list that keeps the first of each equal item, in order. The
        // items are compared without their copy-on-write proxies. Objects are not hashable, so a
        // list that has any is compared with ==, which takes longer for a long list.
        return "(lambda items: (lambda _items, _values, _seen: [_item for _item, _value in zip(_items, _values) "
                + "if _value not in _seen and not _seen.add(_value)] "
                + "if all(_value.__hash__ for _value in _values) "
                + "else [_item for _i, _item in enumerate(_items) if _values[_i] not in _values[:_i]])("
                + "[x for x in items if x is not None], [rune_unwrap(x) for x in items if x is not None], _builtins.set()) "
                + "if items is not None else None)(" + arg + ")";
    }

    private String generateFlattenOperation(FlattenOperation flatten, PythonExpressionScope scope) {
        String arg = generateExpression(flatten.getArgument(), scope);
        return "(lambda nested: [x for sub in (nested or []) if sub is not None for x in (sub if (hasattr(sub, '__iter__') and not isinstance(sub, (str, dict, bytes, bytearray))) else [sub]) if x is not None] if nested is not None else None)(" + arg + ")";
    }

    private String generateLastOperation(LastOperation last, PythonExpressionScope scope) {
        return "next((x for x in reversed(" + generateExpression(last.getArgument(), scope) + " or []) if x is not None), None)";
    }

    private String generateSumOperation(SumOperation sum, PythonExpressionScope scope) {
        String arg = generateExpression(sum.getArgument(), scope);
        return "(lambda items: sum(x for x in (items or []) if x is not None) if items is not None else None)(" + arg + ")";
    }

    private String generateReverseOperation(ReverseOperation reverse, PythonExpressionScope scope) {
        String arg = generateExpression(reverse.getArgument(), scope);
        return "(lambda items: list(reversed([x for x in (items or []) if x is not None])) if items is not None else None)(" + arg + ")";
    }

    private String generateCountOperation(RosettaCountOperation count, PythonExpressionScope scope) {
        String arg = generateExpression(count.getArgument(), scope);
        // Models define __iter__ over their fields, and function inputs are proxies that
        // appear to have it, so a single model object must not be treated as a collection.
        return "(lambda items: sum(1 for x in (items if (hasattr(items, '__iter__') and not isinstance(rune_unwrap(items), (str, dict, bytes, bytearray, BaseDataClass))) else ([items] if items is not None else [])) if x is not None))(" + arg + ")";
    }

    private String generateExistsOperation(RosettaExistsExpression exists, PythonExpressionScope scope) {
        String arg = generateExpression(exists.getArgument(), scope);
        if (exists.getModifier() == ExistsModifier.SINGLE) {
            return "rune_attr_exists(" + arg + ", \"single\")";
        } else if (exists.getModifier() == ExistsModifier.MULTIPLE) {
            return "rune_attr_exists(" + arg + ", \"multiple\")";
        }
        return "rune_attr_exists(" + arg + ")";
    }
}
