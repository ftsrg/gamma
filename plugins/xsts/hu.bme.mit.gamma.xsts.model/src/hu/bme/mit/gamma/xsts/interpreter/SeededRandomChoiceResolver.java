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
import java.util.Random;

import hu.bme.mit.gamma.xsts.model.Action;

/**
 * Resolves choices randomly; the same seed (and the same model and inputs) gives the same
 * decisions. Unbounded numeric values are drawn from the suggested values if there are any,
 * otherwise from a configurable integer window, moved inside the known bounds of the value.
 */
public class SeededRandomChoiceResolver implements ChoiceResolver {

	public static final long DEFAULT_MIN_VALUE = -100;
	public static final long DEFAULT_MAX_VALUE = 100;
	private static final int MAX_DRAWS = 1000;

	private final long seed;
	private final Random random;
	private final long minValue;
	private final long maxValue;

	public SeededRandomChoiceResolver(long seed) {
		this(seed, DEFAULT_MIN_VALUE, DEFAULT_MAX_VALUE);
	}

	public SeededRandomChoiceResolver(long seed, long minValue, long maxValue) {
		if (maxValue < minValue) {
			throw new IllegalArgumentException("Empty value range: [" + minValue + ", " + maxValue + "]");
		}
		this.seed = seed;
		this.random = new Random(seed);
		this.minValue = minValue;
		this.maxValue = maxValue;
	}

	public long getSeed() {
		return seed;
	}

	@Override
	public Action chooseBranch(BranchChoice choice) {
		return pick(choice.options());
	}

	@Override
	public Object chooseValue(ValueChoice choice) {
		if (choice.isBounded()) {
			return pick(choice.options());
		}
		List<Object> suggestedValues = choice.suggestedValues().stream()
				.filter(it -> !choice.isRejected(it))
				.toList();
		if (!suggestedValues.isEmpty()) {
			return pick(suggestedValues);
		}
		if (Values.isNumericType(choice.type())) {
			BigInteger[] window = getWindow(choice);
			BigInteger width = window[1].subtract(window[0]).add(BigInteger.ONE);
			for (int i = 0; i < MAX_DRAWS; i++) {
				BigInteger offset = new BigInteger(width.bitLength() + 8, random).mod(width);
				Object value = Values.coerce(window[0].add(offset), choice.type());
				if (!choice.isRejected(value)) {
					return value;
				}
			}
		}
		// Other unbounded types (e.g., arrays), or every drawn value was rejected
		return FirstOptionChoiceResolver.getDefaultValue(choice.type());
	}

	/**
	 * The [min, max] window, intersected with the bounds of the value or, if they do not overlap,
	 * moved next to the closest bound.
	 */
	protected BigInteger[] getWindow(ValueChoice choice) {
		BigInteger min = BigInteger.valueOf(minValue);
		BigInteger max = BigInteger.valueOf(maxValue);
		BigInteger width = max.subtract(min);
		BigInteger lower = choice.lowerBound();
		BigInteger upper = choice.upperBound();
		if (lower != null && max.compareTo(lower) < 0) {
			min = lower;
			max = lower.add(width);
		}
		else if (upper != null && upper.compareTo(min) < 0) {
			max = upper;
			min = upper.subtract(width);
		}
		if (lower != null && min.compareTo(lower) < 0) {
			min = lower;
		}
		if (upper != null && upper.compareTo(max) < 0) {
			max = upper;
		}
		return new BigInteger[] { min, max };
	}

	protected <T> T pick(List<T> options) {
		return options.get(
				random.nextInt(options.size()));
	}

}
