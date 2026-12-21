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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Immutable array value of the XSTS interpreter. Updates return new instances, so states can be
 * copied shallowly.
 */
public record ArrayValue(List<Object> elements) {

	public ArrayValue {
		elements = List.copyOf(elements);
	}

	public int size() {
		return elements.size();
	}

	public Object get(int index) {
		checkIndex(index);
		return elements.get(index);
	}

	public ArrayValue with(int index, Object value) {
		checkIndex(index);
		List<Object> newElements = new ArrayList<Object>(elements);
		newElements.set(index, value);
		return new ArrayValue(newElements);
	}

	private void checkIndex(int index) {
		if (index < 0 || elements.size() <= index) {
			throw new IndexOutOfBoundsException("Array index " + index +
					" is out of bounds for an array of size " + elements.size());
		}
	}

	@Override
	public boolean equals(Object object) {
		if (object instanceof ArrayValue other) {
			if (size() != other.size()) {
				return false;
			}
			for (int i = 0; i < size(); i++) {
				if (!Values.areEqual(elements.get(i), other.elements.get(i))) {
					return false;
				}
			}
			return true;
		}
		return false;
	}

	@Override
	public int hashCode() {
		return elements.stream()
				.mapToInt(Values::hashCodeOf)
				.reduce(17, (a, b) -> 31 * a + b);
	}

	@Override
	public String toString() {
		return elements.stream()
				.map(Values::toString)
				.collect(Collectors.joining(", ", "[", "]"));
	}

}
