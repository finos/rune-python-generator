/*
 * Copyright (c) 2023 CLOUDRISK Limited and FT Advisory LLC
 * SPDX-License-Identifier: Apache-2.0
 */
package com.regnosys.rosetta.generator.python.expressions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.regnosys.rosetta.rosetta.RosettaSymbol;

/**
 * Tracks the scope of a Python expression, including the default receiver, shadowed symbols and
 * the parameters of the enclosing closures.
 * 
 * @param receiver        The default receiver (e.g., "self" or "item").
 * @param shadowedSymbols A map of Rosetta symbols to their Python names in this scope.
 * @param closureParameters The Python parameters of the enclosing closures, outermost first. Code
 *                          generated outside the closure, such as a separate function, can't see
 *                          them unless they are passed to it.
 */
public record PythonExpressionScope(
    String receiver, 
    Map<RosettaSymbol, String> shadowedSymbols,
    List<String> closureParameters
) {
    /**
     * Creates a new scope with the given receiver and no shadowed symbols.
     * 
     * @param receiver The default receiver (e.g., "self" or "item").
     * @return A new scope.
     */
    public static PythonExpressionScope of(String receiver) {
        return new PythonExpressionScope(receiver, Map.of(), List.of());
    }

    /**
     * Creates a new scope with a different receiver but the same shadowed symbols.
     * 
     * @param newReceiver The new default receiver.
     * @return A new scope.
     */
    public PythonExpressionScope withReceiver(String newReceiver) {
        return new PythonExpressionScope(newReceiver, shadowedSymbols, closureParameters);
    }

    /**
     * Creates a new scope with an additional shadowed symbol.
     * 
     * @param symbol The Rosetta symbol to shadow.
     * @param pythonName The Python name to map it to.
     * @return A new scope.
     */
    public PythonExpressionScope withShadow(RosettaSymbol symbol, String pythonName) {
        Map<RosettaSymbol, String> newShadowed = new HashMap<>(shadowedSymbols);
        newShadowed.put(symbol, pythonName);
        return new PythonExpressionScope(receiver, Map.copyOf(newShadowed), closureParameters);
    }

    /**
     * Creates a new scope inside a closure with the given parameter.
     * 
     * @param parameter The Python name of the closure's parameter.
     * @return A new scope.
     */
    public PythonExpressionScope withClosureParameter(String parameter) {
        if (closureParameters.contains(parameter)) {
            return this;
        }
        List<String> parameters = new ArrayList<>(closureParameters);
        parameters.add(parameter);
        return new PythonExpressionScope(receiver, shadowedSymbols, List.copyOf(parameters));
    }

    /**
     * @return true if the expression is inside a closure
     */
    public boolean isInClosure() {
        return !closureParameters.isEmpty();
    }
}
