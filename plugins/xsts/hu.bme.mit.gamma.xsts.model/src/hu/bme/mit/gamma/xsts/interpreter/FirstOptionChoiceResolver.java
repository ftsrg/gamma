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

import hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures;
import hu.bme.mit.gamma.expression.model.Type;
import hu.bme.mit.gamma.xsts.model.Action;

/**
 * Deterministic resolver that always takes the first option, similarly to the generated Java code.
 * For unbounded domains, it returns the first suggested value if there is one; otherwise the
 * default value of the type or, if that was rejected, the integer within the bounds that is closest
 * to zero and has not been rejected (0, 1, -1, 2, -2, ...).
 */
public class FirstOptionChoiceResolver implements ChoiceResolver {

	@Override
	public Action chooseBranch(BranchChoice choice) {
		return choice.options().get(0);
	}

	@Override
	public Object chooseValue(ValueChoice choice) {
		if (choice.isBounded()) {
			return choice.options().get(0);
		}
		for (Object suggestedValue : choice.suggestedValues()) {
			if (!choice.isRejected(suggestedValue)) {
				return suggestedValue;
			}
		}
		Object defaultValue = getDefaultValue(choice.type());
		if (!Values.isNumber(defaultValue)) {
			return defaultValue;
		}
		if (!choice.isRejected(defaultValue) && (!Values.isIntegerType(choice.type()) ||
				choice.isWithinBounds(Values.asInteger(defaultValue)))) {
			return defaultValue;
		}
		BigInteger center = clamp(BigInteger.ZERO, choice);
		for (BigInteger distance = BigInteger.ZERO; ; distance = distance.add(BigInteger.ONE)) {
			BigInteger above = center.add(distance);
			BigInteger below = center.subtract(distance);
			boolean aboveInBounds = choice.isWithinBounds(above);
			boolean belowInBounds = choice.isWithinBounds(below);
			if (!aboveInBounds && !belowInBounds) {
				return defaultValue; // Every value in the bounds has been rejected
			}
			if (aboveInBounds && !choice.isRejected(above)) {
				return Values.coerce(above, choice.type());
			}
			if (belowInBounds && !choice.isRejected(below)) {
				return Values.coerce(below, choice.type());
			}
		}
	}

	protected static BigInteger clamp(BigInteger value, ValueChoice choice) {
		if (choice.lowerBound() != null && value.compareTo(choice.lowerBound()) < 0) {
			return choice.lowerBound();
		}
		if (choice.upperBound() != null && choice.upperBound().compareTo(value) < 0) {
			return choice.upperBound();
		}
		return value;
	}

	/**
	 * The default value of a type, as defined by Gamma (see
	 * {@link ExpressionModelDerivedFeatures#getDefaultExpression(Type)}).
	 */
	public static Object getDefaultValue(Type type) {
		return Values.coerce(
				ExpressionInterpreter.INSTANCE.evaluate(
						ExpressionModelDerivedFeatures.getDefaultExpression(type), XstsState.EMPTY),
				type);
	}

}
