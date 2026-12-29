/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.functions;

import com.regnosys.rosetta.types.CardinalityProvider;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.jgrapht.Graph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.GraphCycleProhibitedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.regnosys.rosetta.generator.java.enums.EnumHelper;
import com.regnosys.rosetta.generator.python.PythonCodeGeneratorContext;
import com.regnosys.rosetta.generator.python.expressions.PythonExpressionGenerator;
import com.regnosys.rosetta.generator.python.expressions.PythonExpressionScope;
import com.regnosys.rosetta.generator.python.util.PythonCodeWriter;
import com.regnosys.rosetta.generator.python.util.RuneToPythonMapper;
import com.regnosys.rosetta.generator.util.RosettaFunctionExtensions;
import com.regnosys.rosetta.rosetta.RosettaEnumeration;
import com.regnosys.rosetta.rosetta.RosettaModel;
import com.regnosys.rosetta.rosetta.RosettaNamed;
import com.regnosys.rosetta.rosetta.RosettaType;
import com.regnosys.rosetta.rosetta.expression.RosettaConstructorExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaExpression;
import com.regnosys.rosetta.rosetta.expression.RosettaSymbolReference;
import com.regnosys.rosetta.rosetta.simple.Annotated;
import com.regnosys.rosetta.rosetta.simple.AssignPathRoot;
import com.regnosys.rosetta.rosetta.simple.Attribute;
import com.regnosys.rosetta.rosetta.simple.Condition;
import com.regnosys.rosetta.rosetta.simple.Data;
import com.regnosys.rosetta.rosetta.simple.Function;
import com.regnosys.rosetta.rosetta.simple.Operation;
import com.regnosys.rosetta.rosetta.simple.Segment;
import com.regnosys.rosetta.rosetta.simple.ShortcutDeclaration;
import com.regnosys.rosetta.types.RObjectFactory;

import com.regnosys.rosetta.generator.python.util.PythonDependencyCollector;
import org.eclipse.xtext.EcoreUtil2;
import jakarta.inject.Inject;
import jakarta.inject.Provider;

public final class PythonFunctionGenerator {

    /**
     * The logger.
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(PythonFunctionGenerator.class);

    /**
     * Collects the functions, types and enums an expression refers to.
     */
    @Inject
    private PythonDependencyCollector dependencyCollector;

    /**
     * Determines whether an expression is multi-valued.
     */
    @Inject
    private CardinalityProvider cardinalityProvider;

    /**
     * The function dependency provider.
     */
    @Inject
    private PythonFunctionDependencyProvider functionDependencyProvider;



    /**
     * The object factory.
     */
    @Inject
    private RObjectFactory rObjectFactory;

    /**
     * The Rosetta function extensions.
     */
    @Inject
    private RosettaFunctionExtensions rosettaFunctionExtensions;

    /** Provider for expression generator instances. */
    @Inject
    private Provider<PythonExpressionGenerator> expressionGeneratorProvider;

    /**
     * Scan Rosetta functions to build dependency graph.
     *
     * @param functions the collection of Rosetta functions to generate
     * @param context   the Python code generator context
     */
    public void scan(Iterable<Function> functions, PythonCodeGeneratorContext context) {
        Graph<String, DefaultEdge> dependencyDAG = context.getDependencyDAG();
        for (Function function : functions) {
            String functionName = context.getFullyQualifiedName(function);
            dependencyDAG.addVertex(functionName);
            context.addFunctionName(functionName);

            if (isCodeImplementation(function)) {
                context.addNativeFunctionName(functionName);
            }

            addFunctionDependencies(dependencyDAG, functionName, function, context);
        }
    }

    public Map<String, String> generate(Iterable<Function> functions, PythonCodeGeneratorContext context) {
        Map<String, String> result = new HashMap<>();

        for (Function function : functions) {
            processFunction(function, context, result);
        }
        // native_registry imports are already included in createImports()
        return result;
    }

    private void processFunction(Function function, PythonCodeGeneratorContext context,
            Map<String, String> result) {
        RosettaModel model = function.getModel();
        if (model == null) {
            LOGGER.warn("Function {} has no container, skipping", function.getName());
            return;
        }

        try {
            String pythonFunction = generateFunction(function, context);
            String functionName = context.getFullyQualifiedName(function);
            result.put(functionName, pythonFunction);
        } catch (Exception ex) {
            LOGGER.error("Exception occurred generating function {}", function.getName(), ex);
            throw new RuntimeException(
                "Error generating Python for function " + function.getName(), ex
            );
        }
    }

    private void collectNamedDependencies(RosettaExpression expression, Set<RosettaNamed> dependencies) {
        PythonDependencyCollector.Dependencies found = dependencyCollector.collect(expression);
        found.symbols().stream()
                .filter(symbol -> symbol instanceof Function || symbol instanceof Data
                        || symbol instanceof RosettaEnumeration)
                .forEach(dependencies::add);
        dependencies.addAll(found.constructedTypes());
        dependencies.addAll(found.asTargets());
        dependencies.addAll(found.switchCaseTypes());
    }

    private void addFunctionDependencies(
        Graph<String, DefaultEdge> dependencyDAG,
        String functionName,
        Function function,
        PythonCodeGeneratorContext context
    ) {
        Set<RosettaNamed> dependencies = new HashSet<>();

        DependencySet dependencySet = collectDependencyRoots(function);

        for (RosettaNamed named : dependencySet.namedRoots()) {
            dependencies.add(named);
        }

        for (RosettaExpression expression : dependencySet.expressionRoots()) {
            collectNamedDependencies(expression, dependencies);
        }

        // Also collect types from nested assign paths (used in ObjectBuilder initialization preamble)
        List<Operation> operations = withDispatchCases(function).stream()
                .flatMap(f -> f.getOperations().stream())
                .toList();
        for (Operation operation : operations) {
            if (operation.getPath() != null) {
                Segment segment = operation.getPath();
                while (segment != null) {
                    if (segment.getFeature() instanceof Attribute pathAttr) {
                        if (pathAttr.getTypeCall() != null && pathAttr.getTypeCall().getType() != null) {
                            RosettaNamed attrType = (RosettaNamed) pathAttr.getTypeCall().getType();
                            if (attrType instanceof Data || attrType instanceof Function) {
                                dependencies.add(attrType);
                            }
                        }
                    }
                    segment = segment.getNext();
                }
            }
        }

        for (RosettaNamed dep : dependencies) {
            String depName = "";
            switch (dep) {
                case Data data -> depName = context.applyPrefix(
                    rObjectFactory.buildRDataType(data).getQualifiedName().toString());
                case Function function1 -> depName = context.getFullyQualifiedName(function1);
                case RosettaEnumeration rosettaEnumeration -> depName = rObjectFactory
                    .buildREnumType(rosettaEnumeration)
                    .getQualifiedName()
                    .toString();
                default -> {
                }
            }

            if (!depName.isEmpty() && !functionName.equals(depName)) {
                addDependency(dependencyDAG, functionName, depName);
            }
        }
    }

    private void addDependency(Graph<String, DefaultEdge> dependencyDAG, String className, String dependencyName) {
        dependencyDAG.addVertex(dependencyName);
        if (!className.equals(dependencyName)) {
            try {
                dependencyDAG.addEdge(dependencyName, className);
            } catch (GraphCycleProhibitedException e) {
                // Ignore
            }
        }
    }

    private boolean isCodeImplementation(Function function) {
        if (function == null) {
            throw new RuntimeException("Function is null");
        }

        // 1. Check for explicit annotation first (highest priority)
        Annotated annotated = (Annotated) function;
        boolean hasCodeImplementationAnnotation = annotated.getAnnotations()
                .stream()
                .map(aRef -> aRef.getAnnotation())
                .anyMatch(a -> "codeImplementation".equals(a.getName()));
        if (hasCodeImplementationAnnotation) {
            return true;
        }

        // 2. Implicit indicator: no operations.
        // We exclude Enum Dispatchers (headers) because those have a generated
        // 'match' body and should not default to native execution unless
        // explicitly forced via the annotation.
        return function.getOperations().isEmpty()
            && !rosettaFunctionExtensions.handleAsEnumFunction(function);
    }


    private String generateFunction(Function function, PythonCodeGeneratorContext context) {
        if (function == null) {
            throw new RuntimeException("Function is null");
        }
        String functionFQN = context.getFullyQualifiedName(function);
        boolean isStandalone = context.getStandaloneClasses().contains(functionFQN);
        String pythonName = isStandalone ? function.getName() : context.getBundleObjectName(function);
        return generateFunctionBody(function, pythonName, isStandalone, context);
    }

    private String generateFunctionBody(Function function, String pythonName, PythonCodeGeneratorContext context) {
        String functionFQN = context.getFullyQualifiedName(function);
        boolean isStandalone = context.getStandaloneClasses().contains(functionFQN);
        return generateFunctionBody(function, pythonName, isStandalone, context);
    }

    private String generateFunctionBody(Function function, String pythonName, boolean isStandalone, PythonCodeGeneratorContext context) {
        if (context.getEnumImports() == null) {
            throw new RuntimeException("Enum imports is null");
        }
        Set<String> funcDeps = collectFunctionDependencies(function, context);
        context.getEnumImports().addAll(funcDeps);
        String functionFQN = context.getFullyQualifiedName(function);
        // Dispatch implementations are generated under the base function's name, so add to the
        // imports already recorded rather than replace them.
        context.getFunctionEnumImports().computeIfAbsent(functionFQN, k -> new HashSet<>()).addAll(funcDeps);

        PythonExpressionGenerator expressionGenerator = expressionGeneratorProvider.get();
        expressionGenerator.setContext(context);
        expressionGenerator.setWritingStandaloneFile(isStandalone);
        List<Attribute> frameAttributes = new ArrayList<>(rosettaFunctionExtensions.getInputs(function));
        if (rosettaFunctionExtensions.getOutput(function) != null) {
            frameAttributes.add(rosettaFunctionExtensions.getOutput(function));
        }
        expressionGenerator.setFrameAttributes(frameAttributes);
        expressionGenerator.setCurrentFunction(functionFQN);

        // Generate the body first, so that the imports it needs are known before it is written.
        String aliases = generateAliases(getEffectiveShortcuts(function),
                rosettaFunctionExtensions.getOutput(function), expressionGenerator);
        String conditions = generateConditions(function, expressionGenerator);
        boolean isCodeImplementation = isCodeImplementation(function);
        boolean isDispatcher = rosettaFunctionExtensions.handleAsEnumFunction(function);
        String operations;
        if (isDispatcher) {
            operations = generateDispatchLogic(function, pythonName, isCodeImplementation, context);
        } else if (isCodeImplementation) {
            operations = generateNativeFunctionCall(function, context);
        } else {
            operations = generateOperations(function, context, expressionGenerator);
        }
        String output = generateOutput(function, isCodeImplementation, expressionGenerator);

        PythonCodeWriter writer = new PythonCodeWriter();

        writer.appendLine("");
        writer.appendLine("");

        writer.appendLine("@replaceable");
        writer.appendLine("@validate_call");
        writer.appendLine("def " + pythonName + generateInputs(function, context, isStandalone) + ":");
        writer.indent();

        writer.appendBlock(generateDescription(function, context));

        // Functions in the same cycle of calls are imported here, once both modules have loaded
        expressionGenerator.getFunctionLocalImports().forEach(writer::appendLine);

        writer.appendLine("self = inspect.currentframe()");
        writer.appendLine("");
        Iterable<Attribute> inputs = rosettaFunctionExtensions.getInputs(function);
        if (inputs.iterator().hasNext()) {
            for (Attribute input : inputs) {
                String inputName = RuneToPythonMapper.mangleName(input.getName());
                writer.appendLine(inputName + " = rune_cow(" + inputName + ")");
            }
            writer.appendLine("");
        }

        writer.appendBlock(aliases);
        writer.appendBlock(conditions);
        if (isCodeImplementation && !isDispatcher) {
            writer.appendLine(operations);
        } else {
            writer.appendBlock(operations);
        }
        writer.appendBlock(output);

        writer.unindent();
        writer.newLine();

        if (isDispatcher) {
            writer.appendBlock(generateSpecializations(function, pythonName, context));
        }

        return writer.toString();
    }

    private String generateDispatchLogic(Function function, String pythonName, boolean isCodeImplementation, PythonCodeGeneratorContext context) {
        PythonCodeWriter writer = new PythonCodeWriter();

        Attribute enumInput = rosettaFunctionExtensions.getInputs(function).stream()
                .filter(input -> input.getTypeCall().getType() instanceof RosettaEnumeration)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Dispatcher " + function.getName() + " must have at least one enumeration input"));

        String enumParam = RuneToPythonMapper.mangleName(enumInput.getName());
        String arguments = function.getInputs().stream()
                .map((Attribute input) -> RuneToPythonMapper.mangleName(input.getName()))
                .collect(Collectors.joining(", "));

        List<com.regnosys.rosetta.rosetta.simple.FunctionDispatch> specializations = getSortedSpecializations(function);

        writer.appendLine("match " + enumParam + ":");
        writer.indent();

        for (com.regnosys.rosetta.rosetta.simple.FunctionDispatch spec : specializations) {
            String enumValue = EnumHelper.convertValue(spec.getValue().getValue());
            String specName = "_" + pythonName + "_" + enumValue;
            writer.appendLine("case "
                + context.getFullyQualifiedName(spec.getValue().getEnumeration())
                + "."
                + enumValue
                + ":");
            writer.indent();
            writer.appendLine("return " + specName + "(" + arguments + ")");
            writer.unindent();
        }

        writer.appendLine("case _:");
        writer.indent();
        if (isCodeImplementation) {
             writer.appendLine(generateNativeFunctionCall(function, context));
             writer.appendLine("return " + RuneToPythonMapper.mangleName(function.getOutput().getName()));
        } else {
             writer.appendLine("raise _builtins.ValueError(f\"Enum value {" + enumParam + "} not implemented for " + function.getName() + "\")");
        }
        writer.unindent();
        writer.unindent();
        return writer.toString();
    }

    private String generateSpecializations(Function function, String pythonName, PythonCodeGeneratorContext context) {
        PythonCodeWriter writer = new PythonCodeWriter();

        List<com.regnosys.rosetta.rosetta.simple.FunctionDispatch> specializations = getSortedSpecializations(function);

        for (com.regnosys.rosetta.rosetta.simple.FunctionDispatch spec : specializations) {
            String enumValue = EnumHelper.convertValue(spec.getValue().getValue());
            String specName = "_" + pythonName + "_" + enumValue;
            writer.appendBlock(generateFunctionBody(spec, specName, context));
        }
        return writer.toString();
    }

    private List<com.regnosys.rosetta.rosetta.simple.FunctionDispatch> getSortedSpecializations(Function function) {
        return java.util.stream.StreamSupport
                .stream(rosettaFunctionExtensions.getDispatchingFunctions(function).spliterator(), false)
                .sorted(java.util.Comparator.comparing(f -> f.getValue().getValue().getName()))
                .collect(Collectors.toList());
    }

    private String generateNativeFunctionCall(Function function, PythonCodeGeneratorContext context) {
        String outputName = RuneToPythonMapper.mangleName(function.getOutput().getName());
        String qualifiedName = context.getRuneQualifiedName(function);
        String arguments = function.getInputs().stream()
                .map((Attribute input) -> RuneToPythonMapper.mangleName(input.getName()))
                .collect(Collectors.joining(", "));

        return String.format("%s = rune_execute_native('%s'%s)",
                outputName,
                qualifiedName,
                arguments.isEmpty() ? "" : ", " + arguments);
    }

    private String generateInputs(Function function, PythonCodeGeneratorContext context, boolean isStandalone) {
        String inputs = rosettaFunctionExtensions.getInputs(function).stream()
                .map(input -> {
                    RosettaNamed inputType = input.getTypeCall().getType();
                    String inputTypeName;
                    if (inputType instanceof Data) {
                        // Standalone files import types by simple name; bundled files use the
                        // flattened name defined in the same bundle module.
                        String dataName = isStandalone ? inputType.getName() : getTypeNameForContext(inputType, context);
                        inputTypeName = "InstanceOf[" + dataName + "]";
                    } else {
                        inputTypeName = getTypeNameForContext(inputType, context);
                    }
                    String formattedType = RuneToPythonMapper.formatCardinality(
                            inputTypeName,
                            input.getCard().getInf(),
                            input.getCard().getSup(),
                            true);
                    return RuneToPythonMapper.mangleName(input.getName()) + ": " + formattedType;
                })
                .collect(Collectors.joining(", "));

        StringBuilder result = new StringBuilder("(").append(inputs).append(") -> ");
        Attribute output = rosettaFunctionExtensions.getOutput(function);
        if (output != null) {
            RosettaNamed outputType = output.getTypeCall().getType();
            String outputTypeName = (isStandalone && outputType instanceof Data)
                    ? outputType.getName()
                    : getTypeNameForContext(outputType, context);
            String formattedOutputType = RuneToPythonMapper.formatCardinality(
                    outputTypeName,
                    1, // Force min=1 to suppress Optional/| None for return types
                    output.getCard().getSup(),
                    true);
            result.append(formattedOutputType);
        } else {
            result.append("None");
        }
        return result.toString();
    }

    private String getTypeNameForContext(RosettaNamed type, PythonCodeGeneratorContext context) {
        return getTypeNameForContext(type, context, false);
    }

    /**
     * The name to use for a type in generated code. A standalone file refers to a bundled type by
     * its stub name, which it imports; only _bundle.py defines the bundle name.
     */
    private String getTypeNameForContext(RosettaNamed type, PythonCodeGeneratorContext context,
            boolean writingStandaloneFile) {
        if (type instanceof RosettaEnumeration || RuneToPythonMapper.isRosettaBasicType(type.getName())) {
            return context.getBundleObjectName(type);
        }
        if (writingStandaloneFile && type instanceof Data) {
            return type.getName();
        }
        String fqn = context.getFullyQualifiedName(type);
        if (context.getStandaloneClasses().contains(fqn)) {
            return type.getName();
        }
        return context.getBundleObjectName(type);
    }

    private String generateOutput(Function function, boolean isCodeImplementation,
            PythonExpressionGenerator expressionGenerator) {
        Attribute output = rosettaFunctionExtensions.getOutput(function);
        if (output != null) {
            PythonCodeWriter writer = new PythonCodeWriter();
            String outputName = RuneToPythonMapper.mangleName(output.getName());
            if (function.getOperations().isEmpty() && function.getShortcuts().isEmpty() && !isCodeImplementation) {
                writer.appendLine(outputName + " = rune_resolve_attr(self, \"" + outputName + "\")");
            }
            String postConds = generatePostConditions(function, expressionGenerator);
            if (!postConds.isEmpty()) {
                writer.appendLine("");
                writer.appendBlock(postConds);
                writer.appendLine("");
            } else {
                writer.appendLine("");
                writer.appendLine("");
            }

            writer.appendLine("return " + outputName);
            return writer.toString();
        }
        return "";
    }


    private String generateDescription(Function function, PythonCodeGeneratorContext context) {
        List<Attribute> inputs = function.getInputs();
        Attribute output = function.getOutput();
        String description = function.getDefinition();

        PythonCodeWriter writer = new PythonCodeWriter();
        writer.appendLine("\"\"\"");
        if (description != null) {
            writer.appendLine(description);
        }
        writer.appendLine("");
        writer.appendLine("Parameters");
        writer.appendLine("----------");
        for (Attribute input : inputs) {
            String qName = context.getFullyQualifiedName(input.getTypeCall().getType());
            String paramName = RuneToPythonMapper.formatCardinality(
                    qName,
                    1, // Force min=1 for docstrings
                    input.getCard().getSup(),
                    true);
            writer.appendLine(RuneToPythonMapper.mangleName(input.getName()) + " : " + paramName);
            if (input.getDefinition() != null) {
                writer.appendLine(input.getDefinition());
            }
            writer.appendLine("");
        }
        writer.appendLine("Returns");
        writer.appendLine("-------");
        if (output != null) {
            String qName = context.getFullyQualifiedName(output.getTypeCall().getType());
            String paramName = RuneToPythonMapper.formatCardinality(
                    qName,
                    1, // Force min=1 for docstrings
                    output.getCard().getSup(),
                    true);

            writer.appendLine(RuneToPythonMapper.mangleName(output.getName()) + " : " + paramName);
        } else {
            writer.appendLine("No Return");
        }
        writer.appendLine("");
        writer.appendLine("\"\"\"");
        return writer.toString();
    }

    private Set<String> collectFunctionDependencies(Function function, PythonCodeGeneratorContext context) {
        Set<String> enumImports = new HashSet<>();
        DependencySet dependencySet = collectDependencyRoots(function);

        String sourceNamespace = context.applyPrefix(function.getModel().getName());
        for (RosettaNamed named : dependencySet.namedRoots()) {
            functionDependencyProvider.addDependencies(named, enumImports, sourceNamespace, context);
        }
        for (RosettaExpression expression : dependencySet.expressionRoots()) {
            functionDependencyProvider.addDependencies(expression, enumImports, sourceNamespace, context);
        }
        return enumImports;
    }

    private DependencySet collectDependencyRoots(Function function) {
        List<RosettaNamed> namedRoots = new ArrayList<>();
        List<RosettaExpression> expressionRoots = new ArrayList<>();

        // Inputs and outputs
        rosettaFunctionExtensions.getInputs(function).forEach(input -> {
            if (input.getTypeCall() != null && input.getTypeCall().getType() != null) {
                namedRoots.add((RosettaNamed) input.getTypeCall().getType());
            }
        });
        Attribute output = rosettaFunctionExtensions.getOutput(function);
        if (output != null && output.getTypeCall() != null && output.getTypeCall().getType() != null) {
             namedRoots.add((RosettaNamed) output.getTypeCall().getType());
        }

        for (Function body : withDispatchCases(function)) {
            // Dispatching enums
            if (body instanceof com.regnosys.rosetta.rosetta.simple.FunctionDispatch spec
                    && spec.getValue() != null && spec.getValue().getEnumeration() != null) {
                namedRoots.add(spec.getValue().getEnumeration());
            }

            // Expressions
            body.getShortcuts().forEach(s -> expressionRoots.add(s.getExpression()));
            body.getOperations().forEach(o -> expressionRoots.add(o.getExpression()));
            body.getConditions().forEach(c -> expressionRoots.add(c.getExpression()));
            body.getPostConditions().forEach(c -> expressionRoots.add(c.getExpression()));
        }

        return new DependencySet(namedRoots, expressionRoots);
    }

    /**
     * The function and, for a dispatcher, its cases. The cases are generated in the dispatcher's
     * module, so what they refer to is a dependency of the dispatcher.
     */
    private List<Function> withDispatchCases(Function function) {
        List<Function> functions = new ArrayList<>();
        functions.add(function);
        if (rosettaFunctionExtensions.handleAsEnumFunction(function)) {
            functions.addAll(getSortedSpecializations(function));
        }
        return functions;
    }

    private record DependencySet(List<RosettaNamed> namedRoots, List<RosettaExpression> expressionRoots) {
        
    }

    private String generateConditions(Function function, PythonExpressionGenerator expressionGenerator) {
        PythonCodeWriter writer = new PythonCodeWriter();
        List<Condition> conditions = function.getConditions();
        if (!conditions.isEmpty()) {
            writer.appendLine("_pre_registry = {}");
        }
        if (!function.getPostConditions().isEmpty()) {
            writer.appendLine("_post_registry = {}");
        }
        if (!conditions.isEmpty()) {
            writer.appendLine("# conditions");
            writer.appendBlock(expressionGenerator.generateFunctionConditions(conditions, "_pre_registry"));
            writer.appendLine("# Execute all registered conditions");
            writer.appendLine("rune_execute_local_conditions(_pre_registry, 'Pre-condition')");
        }
        writer.appendLine("");
        return writer.toString();
    }

    private String generatePostConditions(Function function, PythonExpressionGenerator expressionGenerator) {
        if (!function.getPostConditions().isEmpty()) {
            PythonCodeWriter writer = new PythonCodeWriter();
            writer.appendLine("# post-conditions");
            writer.appendBlock(
                    expressionGenerator.generateFunctionConditions(function.getPostConditions(), "_post_registry"));
            writer.appendLine("# Execute all registered post-conditions");
            writer.appendLine("rune_execute_local_conditions(_post_registry, 'Post-condition')");
            return writer.toString();
        }
        return "";
    }

    /**
     * Writes each alias as a function without parameters, as the Java generator writes a method.
     * An alias is therefore evaluated only where it is used, so a condition can guard it, and it
     * can use an alias declared later. Its value is kept for the rest of the call, except for an
     * alias of the output, whose value changes as the output is built.
     */
    private String generateAliases(List<ShortcutDeclaration> shortcuts, Attribute output,
            PythonExpressionGenerator expressionGenerator) {
        PythonCodeWriter writer = new PythonCodeWriter();
        for (ShortcutDeclaration shortcut : shortcuts) {
            PythonExpressionGenerator.ExpressionResult result = expressionGenerator.generate(
                    shortcut.getExpression(),
                    PythonExpressionScope.of("self"));
            if (!usesOutput(shortcut, output)) {
                writer.appendLine("@functools.cache");
            }
            writer.appendLine("def " + PythonExpressionGenerator.aliasFunctionName(shortcut.getName()) + "():");
            writer.indent();
            appendCompanionBlocks(writer, result.companionBlocks());
            writer.appendLine("return " + result.expression());
            writer.unindent();
            writer.appendLine("");
        }
        return writer.toString();
    }

    /**
     * Whether an alias uses the function's output, directly or through another alias.
     */
    private boolean usesOutput(ShortcutDeclaration shortcut, Attribute output) {
        Set<ShortcutDeclaration> visited = new HashSet<>();
        List<ShortcutDeclaration> pending = new ArrayList<>(List.of(shortcut));
        while (!pending.isEmpty()) {
            ShortcutDeclaration current = pending.remove(pending.size() - 1);
            if (!visited.add(current)) {
                continue;
            }
            for (RosettaSymbolReference reference
                    : EcoreUtil2.eAllOfType(current.getExpression(), RosettaSymbolReference.class)) {
                if (reference.getSymbol() == output) {
                    return true;
                }
                if (reference.getSymbol() instanceof ShortcutDeclaration used) {
                    pending.add(used);
                }
            }
        }
        return false;
    }

    private List<ShortcutDeclaration> getEffectiveShortcuts(Function function) {
        List<ShortcutDeclaration> shortcuts = new ArrayList<>(function.getShortcuts());
        if (function instanceof com.regnosys.rosetta.rosetta.simple.FunctionDispatch spec) {
            Function main = rosettaFunctionExtensions.getMainFunction(spec);
            if (main != null) {
                // Prepend base shortcuts so they are defined first
                shortcuts.addAll(0, main.getShortcuts());
            }
        }
        return shortcuts;
    }

    private String generateOperations(Function function,
        PythonCodeGeneratorContext context,
        PythonExpressionGenerator expressionGenerator) {
        if (rosettaFunctionExtensions.getOutput(function) != null) {
            PythonCodeWriter writer = new PythonCodeWriter();
            boolean isStandalone = context.getStandaloneClasses().contains(context.getFullyQualifiedName(function));
            PythonFunctionGenerationScope scope = new PythonFunctionGenerationScope(isStandalone);

            // 1. Preamble: Proactive initialization
            Set<String> seenRoots = new HashSet<>();

            for (Operation operation : function.getOperations()) {
                AssignPathRoot root = operation.getAssignRoot();
                String rootName = RuneToPythonMapper.mangleName(root.getName());

                // 1a. Root initialization on first sight
                if (!seenRoots.contains(rootName)) {
                    seenRoots.add(rootName);
                    if (operation.isAdd() || operation.getPath() != null) {
                        if (root instanceof Attribute attribute) {
                            RosettaType type = attribute.getTypeCall().getType();
                            boolean isEnum = type instanceof RosettaEnumeration;
                            if (attribute.getCard().isIsMany() || isEnum) {
                                writer.appendLine(rootName + " = rune_cow([])");
                                scope.markInitialized(rootName);
                            } else if (operation.getPath() != null) {
                                String bundleName = (type instanceof RosettaNamed named)
                                        ? getTypeNameForContext(named, context, scope.isStandalone())
                                        : context.getBundleObjectName((RosettaNamed) type);
                                scope.markAsObjectBuilder(rootName);
                                writer.appendLine(rootName + " = ObjectBuilder(" + bundleName + ")");
                            }
                        } else {
                            // Handle ShortcutDeclaration or other AssignPathRoots
                            if (operation.isAdd()) {
                                writer.appendLine(rootName + " = rune_cow([])");
                                scope.markInitialized(rootName);
                            }
                        }
                    }
                }

                // 1b. Nested path initialization
                if (operation.getPath() != null && scope.isObjectBuilder(rootName)) {
                    initializePathInPreamble(rootName, operation.getPath(), function, writer, scope, context);
                }
            }

            // 2. Execution: Actual operations
            for (Operation operation : function.getOperations()) {
                AssignPathRoot root = operation.getAssignRoot();

                PythonExpressionGenerator.ExpressionResult result = expressionGenerator.generate(
                        operation.getExpression(),
                        PythonExpressionScope.of("self"));

                appendCompanionBlocks(writer, result.companionBlocks());

                String expression = result.expression();
                if (operation.isAdd()) {
                    writer.appendBlock(generateAddOperation(root, operation, expression, scope, expressionGenerator, context));
                } else {
                    writer.appendBlock(generateSetOperation(root, operation, expression, scope, expressionGenerator, context));
                }
            }
            // ObjectBuilder import is already included in createImports()
            return writer.toString();
        }
        return "";
    }

    private String generateDottedPath(Segment path) {
        return getSegmentNames(path).stream().map(RuneToPythonMapper::mangleName).collect(Collectors.joining("."));
    }

    private String generateSetOperation(
        AssignPathRoot root,
        Operation operation,
        String expression,
        PythonFunctionGenerationScope scope,
        PythonExpressionGenerator expressionGenerator,
        PythonCodeGeneratorContext context
    ) {
        PythonCodeWriter writer = new PythonCodeWriter();
        String rootName = RuneToPythonMapper.mangleName(root.getName());
        RosettaType rootType = (root instanceof Attribute attr) ? attr.getTypeCall().getType() : null;

        if (rootType instanceof RosettaEnumeration || operation.getPath() == null) {
            if (operation.getPath() == null && root instanceof Attribute attr && attr.getCard().isIsMany()) {
                // An output with several values is always a list, which is empty if the value is absent
                expression = expressionGenerator.orEmptyList(
                        expressionGenerator.generateListValue(operation.getExpression(), expression));
            }
            expression = copyIfChangedLater(operation, expression);
            writer.appendLine(rootName + " = " + expression);
            scope.markInitialized(rootName);
            scope.markAssignedWhole(rootName, !(operation.getExpression() instanceof RosettaConstructorExpression));
        } else {
            if (!scope.isInitialized(rootName)) {
                if (rootType != null) {
                    String bundleName = (rootType instanceof RosettaNamed named)
                            ? getTypeNameForContext(named, context, scope.isStandalone())
                            : context.getBundleObjectName((RosettaNamed) rootType);
                    scope.markAsObjectBuilder(rootName);
                    writer.appendLine(rootName + " = ObjectBuilder(" + bundleName + ")");
                }
            }

            ensurePathExists(root, operation.getPath(), writer, scope, context);
            String target = rootName + "." + generateDottedPath(operation.getPath());
            if (isMany(operation)) {
                expression = expressionGenerator.generateListValue(operation.getExpression(), expression);
            }
            writer.appendLine(target + " = " + copyIfChangedLater(operation, expression));
            scope.forgetFrom(target);
        }
        return writer.toString();
    }

    /**
     * If a later operation changes part of the value that this one sets, gives a copy-on-write copy
     * of the value. Otherwise the change would also be seen in the input or alias it came from.
     */
    private String copyIfChangedLater(Operation operation, String expression) {
        if (PythonExpressionGenerator.isAlwaysList(expression)) {
            // The list is new, so nothing else can have it
            return expression;
        }
        List<String> path = getSegmentNames(operation.getPath());
        List<Operation> operations = ((Function) operation.eContainer()).getOperations();
        boolean isChangedLater = operations.subList(operations.indexOf(operation) + 1, operations.size()).stream()
                .filter(later -> later.getAssignRoot() == operation.getAssignRoot())
                .anyMatch(later -> {
                    List<String> laterPath = getSegmentNames(later.getPath());
                    boolean isBelow = laterPath.size() > path.size() && laterPath.subList(0, path.size()).equals(path);
                    return (isBelow || (later.isAdd() && laterPath.equals(path)))
                            && changesSharedValue(operation.getExpression(),
                                    laterPath.subList(path.size(), laterPath.size()), later.isAdd());
                });
        return isChangedLater ? "rune_cow(rune_unwrap(" + expression + "))" : expression;
    }

    /**
     * Whether a change below a value would also be seen elsewhere. A constructed object is new, but
     * the values given to its attributes can come from an input or an alias, at any depth.
     *
     * @param value the value
     * @param path  the path of the change, from the value
     * @param isAdd whether the change adds to a list, rather than replacing what is at the path
     */
    private static boolean changesSharedValue(RosettaExpression value, List<String> path, boolean isAdd) {
        if (!(value instanceof RosettaConstructorExpression constructor)) {
            return true;
        }
        if (path.isEmpty() || (path.size() == 1 && !isAdd)) {
            return false;
        }
        return constructor.getValues().stream()
                .filter(pair -> path.get(0).equals(pair.getKey().getName()))
                .anyMatch(pair -> changesSharedValue(pair.getValue(), path.subList(1, path.size()), isAdd));
    }

    /**
     * Writes code that creates each absent object on a set or add path before the path is
     * written, as Java's builders do with getOrCreate. After a whole-object set, the output
     * itself may be absent and becomes an ObjectBuilder; an absent object below it is created
     * without validation, so that the rest of the function can complete it.
     */
    private void ensurePathExists(
        AssignPathRoot root,
        Segment path,
        PythonCodeWriter writer,
        PythonFunctionGenerationScope scope,
        PythonCodeGeneratorContext context
    ) {
        String rootName = RuneToPythonMapper.mangleName(root.getName());
        if (!(root instanceof Attribute rootAttribute) || rootAttribute.getCard().isIsMany()) {
            return;
        }
        if (scope.isAssignedWhole(rootName)) {
            if (rootAttribute.getTypeCall().getType() instanceof Data data) {
                String typeName = getTypeNameForContext(data, context, scope.isStandalone());
                writer.appendLine("if " + rootName + " is None:");
                writer.indent();
                writer.appendLine(rootName + " = ObjectBuilder(" + typeName + ")");
                writer.unindent();
            }
            scope.clearAssignedWhole(rootName);
        }
        String currentPath = rootName;
        for (Segment current = path; current.getNext() != null; current = current.getNext()) {
            currentPath += "." + RuneToPythonMapper.mangleName(current.getFeature().getName());
            if (!(current.getFeature() instanceof Attribute attribute) || attribute.getCard().isIsMany()
                    || !(attribute.getTypeCall().getType() instanceof Data data)) {
                return;
            }
            if (!scope.isInitialized(currentPath)) {
                String typeName = getTypeNameForContext(data, context, scope.isStandalone());
                writer.appendLine("if " + currentPath + " is None:");
                writer.indent();
                writer.appendLine(currentPath + " = " + typeName + ".model_construct(**_builtins.dict.fromkeys("
                        + typeName + ".model_fields))");
                writer.unindent();
                scope.markInitialized(currentPath);
            }
        }
    }

    private void appendCompanionBlocks(PythonCodeWriter writer, List<String> blocks) {
        for (String block : blocks) {
            writer.appendBlock(block);
            writer.newLine();
        }
    }

    private String generateAddOperation(
        AssignPathRoot root,
        Operation operation,
        String expression,
        PythonFunctionGenerationScope scope,
        PythonExpressionGenerator expressionGenerator,
        PythonCodeGeneratorContext context
    ) {
        PythonCodeWriter writer = new PythonCodeWriter();
        Attribute attribute = root instanceof Attribute ? (Attribute) root : null;
        String rootName = RuneToPythonMapper.mangleName(root.getName());
        RosettaType attributeType = attribute != null ? attribute.getTypeCall().getType() : null;
        if (attributeType == null && attribute != null) {
            throw new RuntimeException("Attribute type is null for " + rootName);
        }

        if (isMany(operation)) {
            String path = (operation.getPath() == null) ? "" : "." + generateDottedPath(operation.getPath());
            String target = rootName + path;
            if (operation.getPath() != null) {
                ensurePathExists(root, operation.getPath(), writer, scope, context);
            }
            if (operation.getPath() != null && !scope.isInitialized(target)) {
                // The preamble creates the list only for a new output. After a whole-object set,
                // the list may be absent; add creates it, as Java's builders do.
                // The list is read with rune_resolve_attr, because an ObjectBuilder gives a
                // placeholder rather than None for an attribute that isn't set.
                String current = rootName;
                for (String segment : getSegmentNames(operation.getPath())) {
                    current = "rune_resolve_attr(" + current + ", \"" + RuneToPythonMapper.mangleName(segment) + "\")";
                }
                writer.appendLine("if " + current + " is None:");
                writer.indent();
                writer.appendLine(target + " = rune_cow([])");
                writer.unindent();
            }
            // Adding an absent list adds nothing
            String added = cardinalityProvider.isMulti(operation.getExpression())
                    ? expressionGenerator.orEmptyList(expression) : expression;
            writer.appendLine("rune_add_to_list(" + target + ", " + added + ")");
        } else {
            if (!scope.isInitialized(rootName)) {
                if (operation.getPath() != null) {
                    String bundleName = (attributeType instanceof RosettaNamed named)
                            ? getTypeNameForContext(named, context, scope.isStandalone())
                            : context.getBundleObjectName((RosettaNamed) attributeType);
                    scope.markAsObjectBuilder(rootName);
                    writer.appendLine(rootName + " = ObjectBuilder(" + bundleName + ")");
                    writer.appendLine(rootName + "." + generateDottedPath(operation.getPath()) + " = " + expression);
                } else {
                    writer.appendLine(rootName + " = " + expression);
                    scope.markInitialized(rootName);
                }
            } else {
                if (operation.getPath() == null) {
                    writer.appendLine(rootName + " = " + expression);
                    scope.markAssignedWhole(rootName,
                            !(operation.getExpression() instanceof RosettaConstructorExpression));
                } else {
                    ensurePathExists(root, operation.getPath(), writer, scope, context);
                    String target = rootName + "." + generateDottedPath(operation.getPath());
                    writer.appendLine(target + " = " + expression);
                    scope.forgetFrom(target);
                }
            }
        }
        return writer.toString();
    }

    private boolean isMany(Operation operation) {
        if (operation.getPath() == null) {
            return operation.getAssignRoot() instanceof Attribute attr && attr.getCard().isIsMany();
        }
        Segment current = operation.getPath();
        while (current.getNext() != null) {
            current = current.getNext();
        }
        return current.getFeature() instanceof Attribute attr && attr.getCard().isIsMany();
    }

    private void initializePathInPreamble(
        String rootName,
        Segment path,
        Function function,
        PythonCodeWriter writer,
        PythonFunctionGenerationScope scope,
        PythonCodeGeneratorContext context
    ) {
        Segment current = path;
        String currentPath = rootName;

        while (current != null) {
            String attrName = RuneToPythonMapper.mangleName(current.getFeature().getName());
            currentPath += "." + attrName;

            if (current.getFeature() instanceof Attribute attribute && !scope.isInitialized(currentPath)) {
                // Determine if this path element is ever first-touched by an 'add'
                final Segment capturedCurrent = current;
                boolean needsPreamble = function.getOperations().stream()
                    .filter(op -> RuneToPythonMapper.mangleName(op.getAssignRoot().getName()).equals(rootName) && op.getPath() != null)
                    .filter(op -> isSamePath(path, op.getPath(), capturedCurrent))
                    .findFirst()
                    .map(op -> op.isAdd() || op.getPath().getNext() != null)
                    .orElse(false);

                if (needsPreamble) {
                    if (attribute.getCard().isIsMany()) {
                        writer.appendLine(currentPath + " = rune_cow([])");
                        scope.markInitialized(currentPath);
                    } else if (current.getNext() != null) {
                        RosettaType attrType = attribute.getTypeCall().getType();
                        String bundleName = (attrType instanceof RosettaNamed named)
                                ? getTypeNameForContext(named, context, scope.isStandalone())
                                : context.getBundleObjectName((RosettaNamed) attrType);
                        writer.appendLine(currentPath + " = ObjectBuilder(" + bundleName + ")");
                        scope.markInitialized(currentPath);
                    }
                }
            }
            current = current.getNext();
        }
    }

    private boolean isSamePath(Segment targetPath, Segment opPath, Segment upToSegment) {
        Segment t = targetPath;
        Segment o = opPath;
        while (t != null && o != null) {
            if (!t.getFeature().getName().equals(o.getFeature().getName())) {
                return false;
            }
            if (t == upToSegment) {
                return true;
            }
            t = t.getNext();
            o = o.getNext();
        }
        return false;
    }

    private List<String> getSegmentNames(Segment path) {
        List<String> segments = new ArrayList<>();
        Segment current = path;
        while (current != null) {
            segments.add(current.getFeature().getName());
            current = current.getNext();
        }
        return segments;
    }

    /**
     * Tracks the initialization state and metadata of local Python variables within
     * a function.
     */
    private static class PythonFunctionGenerationScope {
        /** Whether the function is written to its own file rather than to _bundle.py. */
        private final boolean standalone;
        /** The set of variable names that have been initialized in this scope. */
        private final HashSet<String> initializedNames = new HashSet<>();
        /** The set of variable names that are marked as ObjectBuilders. */
        private final HashSet<String> objectBuilderNames = new HashSet<>();
        /** The outputs last set as a whole, whose value may be absent. */
        private final HashSet<String> assignedWholeNames = new HashSet<>();

        PythonFunctionGenerationScope(boolean standalone) {
            this.standalone = standalone;
        }

        /**
         * Whether the function is written to its own file rather than to _bundle.py.
         *
         * @return true for a standalone function
         */
        public boolean isStandalone() {
            return standalone;
        }

        /**
         * Checks if a variable name has been initialized in this scope.
         * 
         * @param name the variable name
         * @return true if initialized, false otherwise
         */
        public boolean isInitialized(String name) {
            return initializedNames.contains(name);
        }

        /**
         * Marks a variable name as initialized with a simple value or list.
         * 
         * @param name the variable name
         */
        public void markInitialized(String name) {
            initializedNames.add(name);
        }

        /**
         * Marks a variable name as an ObjectBuilder. This will trigger .to_model()
         * finalization.
         * 
         * @param name the variable name
         */
        public void markAsObjectBuilder(String name) {
            objectBuilderNames.add(name);
            initializedNames.add(name);
        }

        /**
         * Checks if a variable name is marked as an ObjectBuilder.
         *
         * @param name the variable name
         * @return true if it's an ObjectBuilder, false otherwise
         */
        public boolean isObjectBuilder(String name) {
            return objectBuilderNames.contains(name);
        }

        /**
         * Records that an output was set as a whole: nothing below it is known to exist, and
         * unless it was set from a constructor, its value may be absent.
         *
         * @param name the output name
         * @param mayBeAbsent whether the value set may be absent
         */
        public void markAssignedWhole(String name, boolean mayBeAbsent) {
            if (mayBeAbsent) {
                assignedWholeNames.add(name);
            } else {
                assignedWholeNames.remove(name);
            }
            initializedNames.removeIf(n -> n.startsWith(name + "."));
        }

        /**
         * Checks if an output was set as a whole since its last path operation.
         *
         * @param name the output name
         * @return true if the output may be absent
         */
        public boolean isAssignedWhole(String name) {
            return assignedWholeNames.contains(name);
        }

        /**
         * Clears the record that an output was set as a whole.
         *
         * @param name the output name
         */
        public void clearAssignedWhole(String name) {
            assignedWholeNames.remove(name);
        }

        /**
         * Forgets that a path and the paths below it exist, after the path is set.
         *
         * @param path the dotted path
         */
        public void forgetFrom(String path) {
            initializedNames.removeIf(n -> n.equals(path) || n.startsWith(path + "."));
        }
    }
}
