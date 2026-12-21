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

import java.math.BigInteger;
import java.util.List;

import hu.bme.mit.gamma.expression.model.Declaration;
import hu.bme.mit.gamma.expression.model.ReferenceExpression;
import hu.bme.mit.gamma.expression.model.Type;
import hu.bme.mit.gamma.xsts.model.HavocAction;

/**
 * A nondeterministic value for the target of a havoc action.
 *
 * @param source the havoc action
 * @param target the havocked reference (a variable or an array element)
 * @param variable the variable containing the target
 * @param type the type of the target
 * @param options the acceptable values if the type is finite (only values that let the execution
 * complete); empty if the domain is unbounded, in which case any value of the type may be returned
 * @param lowerBound the known inclusive lower bound of an unbounded integer value, or null
 * @param upperBound the known inclusive upper bound of an unbounded integer value, or null
 * @param suggestedValues acceptable values of an unbounded domain found among the constants of the
 * model; computed only after a value has been rejected, otherwise empty
 * @param rejectedValues values returned earlier for this choice that turned out not to let the
 * execution complete
 * @param state the state at the choice point (read-only)
 */
public record ValueChoice(HavocAction source, ReferenceExpression target, Declaration variable,
		Type type, List<Object> options, BigInteger lowerBound, BigInteger upperBound,
		List<Object> suggestedValues, List<Object> rejectedValues, XstsState state) {

	public ValueChoice {
		options = List.copyOf(options);
		suggestedValues = List.copyOf(suggestedValues);
		rejectedValues = List.copyOf(rejectedValues);
	}

	public boolean isBounded() {
		return !options.isEmpty();
	}

	public boolean isWithinBounds(BigInteger value) {
		return (lowerBound == null || lowerBound.compareTo(value) <= 0) &&
				(upperBound == null || value.compareTo(upperBound) <= 0);
	}

	public boolean isRejected(Object value) {
		return rejectedValues.stream()
				.anyMatch(it -> Values.areEqual(it, value));
	}

}
