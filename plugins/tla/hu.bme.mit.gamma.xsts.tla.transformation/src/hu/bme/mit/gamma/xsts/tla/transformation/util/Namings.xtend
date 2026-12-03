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
package hu.bme.mit.gamma.xsts.tla.transformation.util

import hu.bme.mit.gamma.expression.model.EnumerationLiteralDefinition
import java.util.Set

class Namings {

	// Operators defined in the generated TLA+ module
	public static final String VARS = "vars"
	public static final String INIT = "Init"
	public static final String NEXT = "Next"
	public static final String SPEC = "Spec"
	public static final String VIEW = "GammaView"

	public static final String INITIAL_RECORD = "GammaInitialRecord"
	public static final String CURRENT_RECORD = "GammaCurrentRecord"
	public static final String INIT_ACTION = "GammaInitAction"
	public static final String IN_EVENT_ACTION = "GammaInEventAction"
	public static final String OUT_EVENT_ACTION = "GammaOutEventAction"
	public static final String TRANSITION_ACTION = "GammaTransitionAction"

	// Operators of the predicate (continuation-passing) encoding of the next-state relation (for Apalache)
	public static final String SYMBOLIC_NEXT = "GammaSymbolicNext"
	public static final String IN_EVENT_PREDICATE = "GammaInEventPredicate"
	public static final String OUT_EVENT_PREDICATE = "GammaOutEventPredicate"
	public static final String TRANSITION_PREDICATE = "GammaTransitionPredicate"
	public static final String AFTER_IN_EVENT = "GammaAfterInEvent"
	public static final String AFTER_OUT_EVENT = "GammaAfterOutEvent"
	public static final String ASSIGN_NEXT = "GammaAssignNext"
	public static final String CONTINUATION = "GammaContinuation"

	// Type annotations (for Apalache; they are comments for TLC)
	public static final String TYPE_ALIASES = "GammaTypeAliases"
	public static final String RECORD_TYPE_ALIAS = "gammaRecord"

	// Operators defined in the generated wrapper module of the TLC verifier
	public static final String PROPERTY = "GammaProperty"

	// Bound identifiers - they must be unique in TLA+ (no shadowing)
	public static final String RECORD_PREFIX = "st__"
	public static final String HAVOC_PREFIX = "hv__"
	public static final String CHOICE_PREFIX = "ch__" // Indexes of the chosen branches (predicate encoding)
	public static final String LOCAL_VARIABLE_POSTFIX = "__l"
	// Variables storing the values of the variables right after the in-event action (for back-annotation)
	public static final String INPUT_VARIABLE_POSTFIX = "__in"

	// TLA+ keywords and operators of the standard modules that cannot be used as identifiers
	public static final Set<String> RESERVED_WORDS = #{
		"ASSUME", "ASSUMPTION", "AXIOM", "CASE", "CHOOSE", "CONSTANT", "CONSTANTS", "DOMAIN",
		"ELSE", "ENABLED", "EXCEPT", "EXTENDS", "IF", "IN", "INSTANCE", "LET", "LOCAL", "MODULE",
		"OTHER", "SF_", "SUBSET", "THEN", "THEOREM", "UNCHANGED", "UNION", "VARIABLE", "VARIABLES",
		"WF_", "WITH", "TRUE", "FALSE", "BOOLEAN", "STRING", "LAMBDA", "RECURSIVE", "ACTION",
		"Nat", "Int", "Seq", "Len", "Append", "Head", "Tail", "SubSeq", "SelectSeq", "Print",
		"PrintT", "Assert", "JavaTime", "TLCGet", "TLCSet", "Permutations", "SortSeq", "ToString",
		"RandomElement", "Any", "TLCEval", "Infinity",
		VARS, INIT, NEXT, SPEC, VIEW, PROPERTY, SYMBOLIC_NEXT, CONTINUATION, TYPE_ALIASES
	}

	//

	static def String customizeName(String name) {
		if (RESERVED_WORDS.contains(name)) {
			throw new IllegalArgumentException("The following name is a reserved TLA+ keyword: " + name)
		}
		return name
	}

	// TLC requires the module name to be the name of the file; module names must be identifiers
	static def String getModuleName(String extensionlessFileName) {
		return extensionlessFileName.replaceAll("[^A-Za-z0-9_]", "_")
	}

	static def String customizeLocalVariableName(String name, int index) '''«name»«LOCAL_VARIABLE_POSTFIX»«index»'''

	static def String customizeInputVariableName(String name) '''«name»«INPUT_VARIABLE_POSTFIX»'''

	static def boolean isInputVariableName(String name) {
		return name.endsWith(INPUT_VARIABLE_POSTFIX)
	}

	static def String getOriginalNameOfInputVariable(String name) {
		return name.substring(0, name.length - INPUT_VARIABLE_POSTFIX.length)
	}

	static def String getRecordName(int index) '''«RECORD_PREFIX»«index»'''

	static def boolean isRecordName(String name) {
		return name.matches(RECORD_PREFIX + "\\d+")
	}

	static def String getHavocName(int index) '''«HAVOC_PREFIX»«index»'''

	static def String getChoiceName(int index) '''«CHOICE_PREFIX»«index»'''

	// Apalache type annotations

	static def String getTypeAnnotation(String type) '''\* @type: «type»;'''

	static def String getRecordType() '''$«RECORD_TYPE_ALIAS»'''

	static def String getSetOperatorType() '''«recordType» => Set(«recordType»)'''

	static def String getContinuationType() '''«recordType» => Bool'''

	static def String getPredicateOperatorType() '''(«recordType», «continuationType») => Bool'''

	// Enumeration literals are mapped to TLA+ strings

	static def String customizeEnumLiteralName(EnumerationLiteralDefinition literal) {
		return customizeEnumLiteralName(literal.name)
	}

	static def String customizeEnumLiteralName(String literalName) '''"«literalName»"'''

	static def String unwrapString(String value) {
		val trimmedValue = value.trim
		if (trimmedValue.length >= 2 && trimmedValue.startsWith('"') && trimmedValue.endsWith('"')) {
			return trimmedValue.substring(1, trimmedValue.length - 1)
		}
		return trimmedValue
	}

	// Arrays are mapped to TLA+ tuples, which are indexed from 1

	static def int getTlaIndex(int gammaIndex) {
		return gammaIndex + 1
	}

}
