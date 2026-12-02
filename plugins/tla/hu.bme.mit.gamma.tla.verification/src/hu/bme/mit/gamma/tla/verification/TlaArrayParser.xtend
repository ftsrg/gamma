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
package hu.bme.mit.gamma.tla.verification

import hu.bme.mit.gamma.expression.util.IndexHierarchy
import hu.bme.mit.gamma.theta.verification.XstsArrayParser
import java.util.List

import static extension hu.bme.mit.gamma.xsts.tla.transformation.util.Namings.*

/**
 * Parses TLC values: arrays are mapped to (potentially nested) tuples, e.g., <<<<1, 2>>, <<3, 4>>>>,
 * and enumeration literals are mapped to strings, e.g., "Green".
 */
class TlaArrayParser implements XstsArrayParser {
	// Singleton
	public static final TlaArrayParser INSTANCE = new TlaArrayParser
	protected new() {}
	//

	static final String TUPLE_START = "<<"
	static final String TUPLE_END = ">>"

	override List<Pair<IndexHierarchy, String>> parseArray(String id, String value) {
		val values = <Pair<IndexHierarchy, String>>newArrayList
		value.trim.parseValue(<Integer>newArrayList, values)
		return values
	}

	protected def void parseValue(String value, List<Integer> indexes,
			List<Pair<IndexHierarchy, String>> values) {
		if (value.isTuple) {
			val elements = value.tupleElements
			for (var i = 0; i < elements.size; i++) {
				val elementIndexes = <Integer>newArrayList
				elementIndexes += indexes
				elementIndexes += i // Gamma arrays are indexed from 0
				elements.get(i).parseValue(elementIndexes, values)
			}
		}
		else {
			values += new IndexHierarchy(indexes) -> value.parseScalarValue
		}
	}

	override isArray(String id, String value) {
		return value.isTuple
	}

	def parseScalarValue(String value) {
		return value.unwrapString
	}

	//

	protected def isTuple(String value) {
		val trimmedValue = value.trim
		return trimmedValue.startsWith(TUPLE_START) && trimmedValue.endsWith(TUPLE_END)
	}

	protected def getTupleElements(String value) {
		val trimmedValue = value.trim
		val content = trimmedValue.substring(TUPLE_START.length, trimmedValue.length - TUPLE_END.length).trim
		val elements = <String>newArrayList
		if (content.empty) {
			return elements
		}
		// Splitting at top-level commas
		var depth = 0
		var isInString = false
		var start = 0
		for (var i = 0; i < content.length; i++) {
			val character = content.charAt(i)
			if (character == '"'.charAt(0)) {
				isInString = !isInString
			}
			else if (!isInString) {
				if (content.startsWith(TUPLE_START, i)) {
					depth++
					i++
				}
				else if (content.startsWith(TUPLE_END, i)) {
					depth--
					i++
				}
				else if (character == ','.charAt(0) && depth == 0) {
					elements += content.substring(start, i).trim
					start = i + 1
				}
			}
		}
		elements += content.substring(start).trim
		return elements
	}

}
