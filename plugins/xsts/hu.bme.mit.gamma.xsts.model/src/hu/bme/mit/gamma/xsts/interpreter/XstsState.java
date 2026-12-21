/********************************************************************************
 * Copyright (c) 2026 Contributors to the Gamma project
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * SPDX-License-Identifier: EPL-1.0
 ********************************************************************************/
package hu.bme.mit.gamma.xsts.interpreter;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import hu.bme.mit.gamma.expression.model.Declaration;

/**
 * A valuation of XSTS variables (and, during execution, of local variables and loop parameters).
 * Values are immutable (see {@link Values}), so {@link #copy()} is shallow.
 */
public class XstsState implements Environment {

	/** An empty, unmodifiable state, e.g., for evaluating constant expressions. */
	public static final XstsState EMPTY = new XstsState(Collections.emptyMap());

	private final Map<Declaration, Object> values;

	public XstsState() {
		this(new LinkedHashMap<Declaration, Object>());
	}

	private XstsState(Map<Declaration, Object> values) {
		this.values = values;
	}

	@Override
	public boolean isBound(Declaration declaration) {
		return values.containsKey(declaration);
	}

	@Override
	public Object getValue(Declaration declaration) {
		Object value = values.get(declaration);
		if (value == null) {
			throw new IllegalArgumentException("No value for " + declaration.getName());
		}
		return value;
	}

	public void setValue(Declaration declaration, Object value) {
		if (value == null) {
			throw new IllegalArgumentException("Null value for " + declaration.getName());
		}
		values.put(declaration, value);
	}

	public void removeValue(Declaration declaration) {
		values.remove(declaration);
	}

	public Map<Declaration, Object> getValues() {
		return Collections.unmodifiableMap(values);
	}

	public XstsState copy() {
		return new XstsState(new LinkedHashMap<Declaration, Object>(values));
	}

	/**
	 * Returns a copy that contains only the given declarations, e.g., the global variables of an
	 * XSTS (dropping local variables and loop parameters).
	 */
	public XstsState restrictTo(Collection<? extends Declaration> declarations) {
		XstsState restricted = new XstsState();
		for (Declaration declaration : declarations) {
			if (isBound(declaration)) {
				restricted.setValue(declaration, getValue(declaration));
			}
		}
		return restricted;
	}

	@Override
	public String toString() {
		return values.entrySet().stream()
				.map(it -> it.getKey().getName() + " = " + Values.toString(it.getValue()))
				.collect(Collectors.joining(System.lineSeparator()));
	}

	/**
	 * Compares the values of the two states (with value semantics for numbers).
	 */
	public boolean hasSameValues(XstsState other) {
		if (values.size() != other.values.size()) {
			return false;
		}
		for (Entry<Declaration, Object> entry : values.entrySet()) {
			Declaration declaration = entry.getKey();
			if (!other.isBound(declaration) ||
					!Values.areEqual(entry.getValue(), other.getValue(declaration))) {
				return false;
			}
		}
		return true;
	}

}
