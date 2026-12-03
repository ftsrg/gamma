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

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.Collection
import java.util.List

/**
 * Parses the counterexamples/witnesses of Apalache in the Informal Trace Format
 * (https://apalache-mc.org/docs/adr/015adr-trace.html) into states that can be
 * back-annotated by the {@link TraceBackAnnotator}: the values are serialized in TLA+ syntax.
 * <p>
 * Only the given (model) variables are kept: Apalache adds auxiliary variables, e.g., for temporal
 * properties. Note that the variables of the model can also start with '__'.
 * Lassos of temporal properties are marked either by the 'loop' field (the last state loops back to
 * the state with the given index) or by the auxiliary '__InLoop' variable of the liveness-to-safety
 * transformation of Apalache (it becomes true in the state after the loop start, and the last state
 * is equal to the loop start).
 */
class ItfTraceParser {
	// Singleton
	public static final ItfTraceParser INSTANCE = new ItfTraceParser
	protected new() {}
	//

	protected static final String STATES = "states"
	protected static final String LOOP = "loop"
	protected static final String IN_LOOP = "__InLoop"
	protected static final String BIG_INTEGER = "#bigint"
	protected static final String TUPLE = "#tup"
	protected static final String SET = "#set"
	protected static final String MAP = "#map"
	protected static final String META = "#meta"
	protected static final String UNSERIALIZABLE = "#unserializable"

	/**
	 * @return the states (lists of (variable, value) pairs) and the 1-based index of the state
	 * the last state loops back to (or null)
	 */
	def Pair<List<List<Pair<String, String>>>, Integer> parse(String itfTrace, Collection<String> variables) {
		val trace = JsonParser.parseString(itfTrace).asJsonObject
		val itfStates = trace.getAsJsonArray(STATES)

		val states = <List<Pair<String, String>>>newArrayList
		for (itfState : itfStates) {
			val itfStateObject = itfState.asJsonObject
			val state = <Pair<String, String>>newArrayList
			for (variable : variables) {
				if (itfStateObject.has(variable)) {
					state += variable -> itfStateObject.get(variable).serialize
				}
			}
			states += state
		}

		var Integer loopStateIndex = null
		if (trace.has(LOOP) && !trace.get(LOOP).jsonNull) {
			loopStateIndex = trace.get(LOOP).asInt + 1 // The last state loops back to this state
		}
		else {
			val firstInLoopIndex = itfStates.firstInLoopIndex
			if (firstInLoopIndex >= 0 && states.size >= 2) {
				// The last state is equal to the loop start (the state before the first one in the loop)
				states.remove(states.size - 1)
				loopStateIndex = Integer.max(0, firstInLoopIndex - 1) + 1
			}
		}

		return states -> loopStateIndex
	}

	protected def getFirstInLoopIndex(JsonArray itfStates) {
		for (var i = 0; i < itfStates.size; i++) {
			val itfState = itfStates.get(i).asJsonObject
			if (itfState.has(IN_LOOP)) {
				val inLoop = itfState.get(IN_LOOP)
				if (inLoop.jsonPrimitive && inLoop.asJsonPrimitive.boolean && inLoop.asBoolean) {
					return i
				}
			}
		}
		return -1
	}

	// Serialization of ITF values in TLA+ syntax (arrays of Gamma are mapped to TLA+ tuples/sequences)

	protected def String serialize(JsonElement value) {
		if (value.jsonPrimitive) {
			val primitive = value.asJsonPrimitive
			if (primitive.boolean) {
				return primitive.asBoolean ? "TRUE" : "FALSE"
			}
			if (primitive.string) {
				return '''"«primitive.asString»"'''
			}
			return primitive.asString // JSON numbers are not used in ITF, though
		}
		if (value.jsonArray) { // Sequences
			return '''<<«FOR element : value.asJsonArray SEPARATOR ', '»«element.serialize»«ENDFOR»>>'''
		}
		if (value.jsonObject) {
			val object = value.asJsonObject
			if (object.has(BIG_INTEGER)) {
				return object.get(BIG_INTEGER).asString
			}
			if (object.has(TUPLE)) {
				return '''<<«FOR element : object.getAsJsonArray(TUPLE) SEPARATOR ', '»«element.serialize»«ENDFOR»>>'''
			}
			if (object.has(SET)) {
				return '''{«FOR element : object.getAsJsonArray(SET) SEPARATOR ', '»«element.serialize»«ENDFOR»}'''
			}
			if (object.has(MAP)) {
				return object.getAsJsonArray(MAP).serializeMap
			}
			if (object.has(UNSERIALIZABLE)) {
				throw new IllegalArgumentException("Not serializable ITF value: " + object)
			}
			// Record
			return '''[«FOR field : object.entrySet.filter[it.key != META] SEPARATOR ', '»«field.key» |-> «field.value.serialize»«ENDFOR»]'''
		}
		throw new IllegalArgumentException("Not known ITF value: " + value)
	}

	protected def serializeMap(JsonArray pairs) {
		// Functions with the domain 1..n are equivalent to sequences in TLA+
		val keys = pairs.map[it.asJsonArray.get(0)]
		val isSequence = keys.forall[it.jsonObject && (it as JsonObject).has(BIG_INTEGER)] &&
				keys.map[(it as JsonObject).get(BIG_INTEGER).asString].toList ==
						(1 .. pairs.size).map[it.toString].toList
		if (isSequence || pairs.size == 0) {
			return '''<<«FOR pair : pairs SEPARATOR ', '»«pair.asJsonArray.get(1).serialize»«ENDFOR»>>'''
		}
		return '''(«FOR pair : pairs SEPARATOR ' @@ '»(«pair.asJsonArray.get(0).serialize» :> «pair.asJsonArray.get(1).serialize»)«ENDFOR»)'''
	}

}
