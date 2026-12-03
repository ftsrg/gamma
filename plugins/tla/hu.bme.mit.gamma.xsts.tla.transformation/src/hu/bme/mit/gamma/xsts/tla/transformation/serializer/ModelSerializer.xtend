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
package hu.bme.mit.gamma.xsts.tla.transformation.serializer

import hu.bme.mit.gamma.expression.model.ArrayTypeDefinition
import hu.bme.mit.gamma.expression.model.DirectReferenceExpression
import hu.bme.mit.gamma.expression.model.ReferenceExpression
import hu.bme.mit.gamma.expression.model.VariableDeclaration
import hu.bme.mit.gamma.util.GammaEcoreUtil
import hu.bme.mit.gamma.xsts.model.Action
import hu.bme.mit.gamma.xsts.model.AssertAction
import hu.bme.mit.gamma.xsts.model.AssignmentAction
import hu.bme.mit.gamma.xsts.model.AssumeAction
import hu.bme.mit.gamma.xsts.model.EmptyAction
import hu.bme.mit.gamma.xsts.model.HavocAction
import hu.bme.mit.gamma.xsts.model.IfAction
import hu.bme.mit.gamma.xsts.model.MultiaryAction
import hu.bme.mit.gamma.xsts.model.NonDeterministicAction
import hu.bme.mit.gamma.xsts.model.OpaqueAction
import hu.bme.mit.gamma.xsts.model.OrthogonalAction
import hu.bme.mit.gamma.xsts.model.ParallelAction
import hu.bme.mit.gamma.xsts.model.SequentialAction
import hu.bme.mit.gamma.xsts.model.VariableDeclarationAction
import hu.bme.mit.gamma.xsts.model.XSTS
import hu.bme.mit.gamma.xsts.model.XTransition
import hu.bme.mit.gamma.xsts.tla.transformation.util.Configuration
import hu.bme.mit.gamma.xsts.tla.transformation.util.HavocHandler
import hu.bme.mit.gamma.xsts.transformation.util.VariableGroupRetriever
import hu.bme.mit.gamma.xsts.util.XstsActionUtil
import java.util.List

import static extension hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures.*
import static extension hu.bme.mit.gamma.xsts.derivedfeatures.XstsDerivedFeatures.*
import static extension hu.bme.mit.gamma.xsts.tla.transformation.util.Namings.*

/**
 * Maps an XSTS to a TLA+ module that can be checked by TLC.
 *
 * Every variable of the XSTS is a TLA+ variable. The actions are mapped using a relational
 * semantics: the (local and global) variables are stored in a record, and every action is mapped
 * to an expression that returns the set of records reachable from its input record.
 * Deterministic actions are mapped to expressions that return a single record (using LET and EXCEPT).
 * This way, no intermediate (e.g., SSA) variables are needed in the TLA+ state,
 * and every TLA+ state corresponds to a stable state of the XSTS (environment and transition steps are atomic).
 * <p>
 * The module also contains a second, equivalent next-state relation for Apalache (SYMBOLIC_NEXT):
 * in this predicate encoding, every action is mapped to an operator that holds iff its continuation holds
 * for some record reachable from its input record: the nondeterministic choices (havocked values and indexes
 * of the chosen branches) are existentially quantified, and the action is mapped to a guard and a resulting record.
 * TLC is efficient with the set-based encoding (the sets merge identical intermediate records), whereas Apalache
 * is efficient with the predicate-based one (no sets of records have to be constructed symbolically).
 * Apalache type annotations are comments for TLC.
 */
class ModelSerializer {
	// Singleton
	public static ModelSerializer INSTANCE = new ModelSerializer
	protected new() {}
	//

	protected static final String TRUE = "TRUE"

	protected int recordIndex = 0
	protected int havocIndex = 0
	protected int choiceIndex = 0

	//
	protected final extension ExpressionSerializer expressionSerializer = ExpressionSerializer.INSTANCE
	protected final extension TypeSerializer typeSerializer = TypeSerializer.INSTANCE
	protected final extension ApalacheTypeSerializer apalacheTypeSerializer = ApalacheTypeSerializer.INSTANCE
	protected final extension HavocHandler havocHandler = HavocHandler.INSTANCE
	protected final extension XstsActionUtil xStsActionUtil = XstsActionUtil.INSTANCE
	protected final extension VariableGroupRetriever variableGroupRetriever = VariableGroupRetriever.INSTANCE
	protected final extension GammaEcoreUtil ecoreUtil = GammaEcoreUtil.INSTANCE

	//

	def String serializeTla(XSTS xSts, String moduleName) {
		recordIndex = 0
		havocIndex = 0
		choiceIndex = 0
		expressionSerializer.clearNames

		val variables = xSts.variableDeclarations

		val localVariables = xSts.getAllContentsOfType(VariableDeclarationAction).map[it.variableDeclaration]
		for (var i = 0; i < localVariables.size; i++) {
			val localVariable = localVariables.get(i)
			localVariable.registerName(localVariable.name.customizeLocalVariableName(i))
		}

		val initializingAction = xSts.initializingAction
		val inEventAction = xSts.inEventTransition.action
		val outEventAction = xSts.outEventTransition.action
		val transitions = xSts.transitions

		// The values of the variables written in the in-event action are stored in additional variables
		// to support back-annotation (TLC shows only the states at the end of the XSTS steps)
		val writtenInputVariables = inEventAction.writtenVariables
		val inputVariables = variables.filter[writtenInputVariables.contains(it)].toList
		
		// Variables that are overwritten in every step before being read (IVARs in the nuXmv mapping):
		// their values do not affect the behavior, so they are excluded from the state fingerprints of TLC
		val overwrittenVariables = newLinkedHashSet
		if (xSts.messageQueueGroup.variables.empty) { // Synchronous XSTS or simplifiable asynchronous adapter
			overwrittenVariables += xSts.systemInEventVariableGroup.variables
			overwrittenVariables += xSts.systemInEventParameterVariableGroup.variables
					.filter[it.environmentResettable] // Persistent parameters keep their values
		}
		overwrittenVariables += variables.filter[it.transient]
		val viewVariables = variables.filter[!overwrittenVariables.contains(it)].toList
		
		val serializedVariables = <String>newArrayList
		for (variable : variables) {
			serializedVariables += '''
				«variable.type.serializeApalacheType.typeAnnotation»
				«variable.serializeName», \* «variable.type.serializeType»'''.toString
		}
		for (inputVariable : inputVariables) {
			serializedVariables += '''
				«inputVariable.type.serializeApalacheType.typeAnnotation»
				«inputVariable.serializeInputName», \* «inputVariable.serializeName» after the in-event action'''.toString
		}
		// Removing the comma after the last variable
		val lastVariable = serializedVariables.remove(serializedVariables.size - 1)
		val commaIndex = lastVariable.indexOf(", \\*")
		serializedVariables += lastVariable.substring(0, commaIndex) + lastVariable.substring(commaIndex + 1)
		
		// Local variables are initialized by their declaration actions
		val initialRecordFields = variables.map['''«it.serializeName» |-> «it.serializeInitialValue»'''.toString] +
				localVariables.map['''«it.serializeName» |-> «it.serializeDefaultValue»'''.toString]
		val currentRecordFields = variables.map['''«it.serializeName» |-> «it.serializeName»'''.toString] +
				localVariables.map['''«it.serializeName» |-> «it.serializeDefaultValue»'''.toString]
		// Apalache type annotations
		val recordFieldTypes = (variables + localVariables).map['''«it.serializeName»: «it.type.serializeApalacheType»'''.toString]
		val stateVariableTypes = (variables + inputVariables).map[it.type.serializeApalacheType]
		val viewVariableTypes = viewVariables.map[it.type.serializeApalacheType]
		
		val initRecordName = nextRecordName
		val inEventRecordName = nextRecordName
		val outEventRecordName = nextRecordName
		val transitionRecordName = nextRecordName
		
		val initAssignments = variables.serializeVariableAssignments(initRecordName, false) +
				inputVariables.serializeInputVariableAssignments(initRecordName, false)
		val nextAssignments = variables.serializeVariableAssignments(transitionRecordName, true) +
				inputVariables.serializeInputVariableAssignments(inEventRecordName, true)
		
		val symbolicInEventRecordName = nextRecordName
		val symbolicOutEventRecordName = nextRecordName
		val symbolicTransitionRecordName = nextRecordName
		val symbolicNextAssignments = variables.serializeVariableAssignments(symbolicTransitionRecordName, true) +
				inputVariables.serializeInputVariableAssignments(symbolicInEventRecordName, true)

		val model = '''
			---------------------------- MODULE «moduleName» ----------------------------
			\* Generated by Gamma from the «xSts.name» XSTS
			EXTENDS Integers, Sequences, TLC
			
			VARIABLES
				«serializedVariables.join(System.lineSeparator)»
			
			\* Type of the records storing the global and local variables (Apalache type annotation)
			\* @typeAlias: «RECORD_TYPE_ALIAS» = { «recordFieldTypes.join(", ")» };
			«TYPE_ALIASES» == TRUE

			«IF !stateVariableTypes.empty»«stateVariableTypes.tupleType.typeAnnotation»«ENDIF»
			«VARS» == <<«FOR variable : variables.map[it.serializeName] + inputVariables.map[it.serializeInputName] SEPARATOR ', '»«variable»«ENDFOR»>>
			
			\* Variables affecting the behavior (inputs and transient variables are overwritten in every step before being read)
			«IF !viewVariableTypes.empty»«viewVariableTypes.tupleType.typeAnnotation»«ENDIF»
			«VIEW» == <<«FOR variable : viewVariables SEPARATOR ', '»«variable.serializeName»«ENDFOR»>>
			
			\* Records storing the global and local variables during the execution of an XSTS step
			
			«recordType.typeAnnotation»
			«INITIAL_RECORD» == [
				«initialRecordFields.join("," + System.lineSeparator)»
			]
			
			«recordType.typeAnnotation»
			«CURRENT_RECORD» == [
				«currentRecordFields.join("," + System.lineSeparator)»
			]
			
			\* XSTS actions: each operator returns the set of records reachable from the input record (used by TLC)
			
			«initializingAction.serializeActionOperator(INIT_ACTION)»
			
			«inEventAction.serializeActionOperator(IN_EVENT_ACTION)»
			
			«outEventAction.serializeActionOperator(OUT_EVENT_ACTION)»
			
			«transitions.serializeTransitionOperator(TRANSITION_ACTION)»
			
			\* XSTS actions: each operator holds iff its continuation holds for a record reachable from the input record (used by Apalache)
			\* The nondeterministic choices (havocked values and indexes of the chosen branches) are existentially quantified

			«inEventAction.serializePredicateOperator(IN_EVENT_PREDICATE)»

			«outEventAction.serializePredicateOperator(OUT_EVENT_PREDICATE)»

			«transitions.serializeTransitionPredicateOperator(TRANSITION_PREDICATE)»

			\* Specification
			
			«INIT» ==
				\E «initRecordName» \in «INIT_ACTION»(«INITIAL_RECORD») :
					«initAssignments.join(" /\\" + System.lineSeparator)»
			
			«NEXT» ==
				\E «inEventRecordName» \in «IN_EVENT_ACTION»(«CURRENT_RECORD») :
					\E «outEventRecordName» \in «OUT_EVENT_ACTION»(«inEventRecordName») :
						\E «transitionRecordName» \in «TRANSITION_ACTION»(«outEventRecordName») :
							«nextAssignments.join(" /\\" + System.lineSeparator)»
			
			«SPEC» == «INIT» /\ [][«NEXT»]_«VARS»«IF Configuration.ADD_WEAK_FAIRNESS» /\ WF_«VARS»(«NEXT»)«ENDIF»
			
			\* Next-state relation equivalent to «NEXT» in the predicate encoding (used by Apalache)
			«SYMBOLIC_NEXT» ==
				LET
					«continuationType.typeAnnotation»
					«AFTER_IN_EVENT»(«symbolicInEventRecordName») ==
						LET
							«continuationType.typeAnnotation»
							«AFTER_OUT_EVENT»(«symbolicOutEventRecordName») ==
								LET
									«continuationType.typeAnnotation»
									«ASSIGN_NEXT»(«symbolicTransitionRecordName») ==
										«symbolicNextAssignments.join(" /\\" + System.lineSeparator)»
								IN «TRANSITION_PREDICATE»(«symbolicOutEventRecordName», «ASSIGN_NEXT»)
						IN «OUT_EVENT_PREDICATE»(«symbolicInEventRecordName», «AFTER_OUT_EVENT»)
				IN «IN_EVENT_PREDICATE»(«CURRENT_RECORD», «AFTER_IN_EVENT»)

			=============================================================================
		'''
		
		expressionSerializer.clearNames

		return model
	}

	// Record names: the indexes are global, so no bound identifier is shadowed
	
	protected def nextRecordName() {
		return (recordIndex++).recordName
	}
	
	protected def nextHavocName() {
		return (havocIndex++).havocName
	}

	protected def nextChoiceName() {
		return (choiceIndex++).choiceName
	}

	protected def getTupleType(Iterable<String> types) {
		return '''<<«types.join(', ')»>>'''.toString
	}

	//

	protected def serializeInitialValue(VariableDeclaration variable) {
		val initialValue = variable.expression
		// Initial values referring to other variables cannot be evaluated in the initial record
		if (initialValue !== null && initialValue.getSelfAndAllContentsOfType(DirectReferenceExpression)
				.forall[!(it.declaration instanceof VariableDeclaration)]) {
			return initialValue.serialize(null)
		}
		return variable.serializeDefaultValue
	}
	
	protected def serializeDefaultValue(VariableDeclaration variable) {
		return variable.defaultExpression.serialize(null)
	}

	protected def serializeInputName(VariableDeclaration variable) {
		return variable.serializeName.customizeInputVariableName
	}
	
	protected def serializeVariableAssignments(List<VariableDeclaration> variables,
			String recordName, boolean isPrimed) {
		val prime = isPrimed ? "'" : ""
		return variables.map['''«it.serializeName»«prime» = «recordName».«it.serializeName»'''.toString]
	}
	
	protected def serializeInputVariableAssignments(List<VariableDeclaration> variables,
			String recordName, boolean isPrimed) {
		val prime = isPrimed ? "'" : ""
		return variables.map['''«it.serializeInputName»«prime» = «recordName».«it.serializeName»'''.toString]
	}
	
	protected def serializeActionOperator(Action action, String operatorName) {
		val inputRecordName = nextRecordName
		return '''
			«setOperatorType.typeAnnotation»
			«operatorName»(«inputRecordName») ==
				«action.serializeSet(inputRecordName)»
		'''
	}

	protected def serializeTransitionOperator(List<? extends XTransition> transitions, String operatorName) {
		val inputRecordName = nextRecordName
		val serializedTransitions = transitions.map[it.action.serializeSet(inputRecordName)]
		return '''
			«setOperatorType.typeAnnotation»
			«operatorName»(«inputRecordName») ==
				«IF transitions.empty»{«inputRecordName»}«ELSE»«serializedTransitions.join(" \\cup" + System.lineSeparator)»«ENDIF»
		'''
	}

	// Relational mapping: Action x Record -> Set of records

	protected def dispatch String serializeSet(Action action, String recordName) {
		if (action.deterministic) {
			return '''{«action.serializeRecord(recordName)»}'''
		}
		throw new IllegalArgumentException("Not supported action: " + action)
	}

	protected def dispatch String serializeSet(SequentialAction action, String recordName) {
		return action.actions.relevantActions.serializeSequenceSet(0, recordName)
	}

	protected def dispatch String serializeSet(ParallelAction action, String recordName) {
		// Parallel branches access disjoint variables (or are independent), so they can be sequentialized
		return action.actions.relevantActions.serializeSequenceSet(0, recordName)
	}

	protected def dispatch String serializeSet(OrthogonalAction action, String recordName) {
		return action.actions.relevantActions.serializeSequenceSet(0, recordName)
	}

	protected def dispatch String serializeSet(NonDeterministicAction action, String recordName) {
		val actions = action.actions
		if (actions.empty) {
			return '''{«recordName»}'''
		}
		val serializedActions = actions.map[it.serializeSet(recordName)]
		return '''
			(
				«serializedActions.join(" \\cup" + System.lineSeparator)»
			)'''
	}

	protected def dispatch String serializeSet(IfAction action, String recordName) {
		if (action.deterministic) {
			return '''{«action.serializeRecord(recordName)»}'''
		}
		val ^else = action.^else
		return '''
			(IF «action.condition.serialize(recordName)»
				THEN «action.then.serializeSet(recordName)»
				ELSE «IF ^else === null»{«recordName»}«ELSE»«^else.serializeSet(recordName)»«ENDIF»)'''
	}

	protected def dispatch String serializeSet(AssumeAction action, String recordName) {
		return '''(IF «action.assumption.serialize(recordName)» THEN {«recordName»} ELSE {})'''
	}

	protected def dispatch String serializeSet(HavocAction action, String recordName) {
		val lhs = action.lhs
		val values = lhs.havocValues
		val havocName = nextHavocName
		return '''{«lhs.serializeUpdate(recordName, havocName)» : «havocName» \in {«FOR value : values SEPARATOR ', '»«value.serialize(null)»«ENDFOR»}}'''
	}

	protected def String serializeSequenceSet(List<? extends Action> actions, int index, String recordName) {
		if (index >= actions.size) {
			return '''{«recordName»}'''
		}
		val action = actions.get(index)
		if (action.deterministic) {
			// Collecting the maximal deterministic subsequence
			var lastIndex = index
			while (lastIndex + 1 < actions.size && actions.get(lastIndex + 1).deterministic) {
				lastIndex++
			}
			val deterministicActions = actions.subList(index, lastIndex + 1)
			val definitions = <String>newArrayList
			var inputRecordName = recordName
			for (deterministicAction : deterministicActions) {
				val outputRecordName = nextRecordName
				definitions += '''«outputRecordName» == «deterministicAction.serializeRecord(inputRecordName)»'''.toString
				inputRecordName = outputRecordName
			}
			val lastRecordName = inputRecordName
			return '''
				(LET
					«FOR definition : definitions»
						«definition»
					«ENDFOR»
				IN «actions.serializeSequenceSet(lastIndex + 1, lastRecordName)»)'''
		}
		// Nondeterministic action
		if (index == actions.size - 1) {
			return action.serializeSet(recordName)
		}
		val outputRecordName = nextRecordName
		// Parenthesized, as the parser of Apalache does not accept 'UNION {...} \cup UNION {...}'
		return '''
			(UNION {
				«actions.serializeSequenceSet(index + 1, outputRecordName)» :
					«outputRecordName» \in «action.serializeSet(recordName)»
			})'''
	}

	// Symbolic (guarded function) mapping for Apalache: an action is mapped to existentially quantified
	// parameters (havocked values and indexes of the chosen branches), named intermediate records, a guard and a
	// resulting record. The continuation is called only once per operator: calling it in every branch would lead to
	// an exponential blowup, as Apalache inlines every call of the (continuation) operators.

	protected def serializePredicateOperator(Action action, String operatorName) {
		val inputRecordName = nextRecordName
		val context = new SymbolicContext
		val guardedResult = action.encode(inputRecordName, context)
		return context.serializePredicateOperator(operatorName, inputRecordName, guardedResult)
	}

	protected def serializeTransitionPredicateOperator(List<? extends XTransition> transitions, String operatorName) {
		val inputRecordName = nextRecordName
		val context = new SymbolicContext
		val guardedResult = transitions.map[it.action].encodeChoice(inputRecordName, context)
		return context.serializePredicateOperator(operatorName, inputRecordName, guardedResult)
	}

	protected def serializePredicateOperator(SymbolicContext context, String operatorName,
			String inputRecordName, Pair<String, String> guardedResult) {
		val guard = guardedResult.key
		val result = guardedResult.value
		val body = '''«IF guard != TRUE»(«guard») /\ «ENDIF»«CONTINUATION»(«result»)'''
		val letBody = context.definitions.serializeLet(body)
		val predicate = context.parameters.empty ? letBody : '''
			\E «context.parameters.join(', ')» :
				«letBody»'''
		return '''
			«predicateOperatorType.typeAnnotation»
			«operatorName»(«inputRecordName», «CONTINUATION»(_)) ==
				«predicate»
		'''
	}

	protected def serializeLet(List<String> definitions, String body) {
		if (definitions.empty) {
			return body
		}
		return '''
			LET
				«FOR definition : definitions»
					«definition»
				«ENDFOR»
			IN «body»'''
	}

	/**
	 * Returns the guard and the resulting record of the action applied to the given record;
	 * the parameters and intermediate records are added to the context.
	 */
	protected def dispatch Pair<String, String> encode(Action action, String recordName, SymbolicContext context) {
		if (action.deterministic) {
			return TRUE -> action.serializeRecord(recordName)
		}
		throw new IllegalArgumentException("Not supported action: " + action)
	}

	protected def dispatch Pair<String, String> encode(SequentialAction action, String recordName, SymbolicContext context) {
		return action.actions.relevantActions.encodeSequence(recordName, context)
	}

	protected def dispatch Pair<String, String> encode(ParallelAction action, String recordName, SymbolicContext context) {
		// Parallel branches access disjoint variables (or are independent), so they can be sequentialized
		return action.actions.relevantActions.encodeSequence(recordName, context)
	}

	protected def dispatch Pair<String, String> encode(OrthogonalAction action, String recordName, SymbolicContext context) {
		return action.actions.relevantActions.encodeSequence(recordName, context)
	}

	protected def dispatch Pair<String, String> encode(NonDeterministicAction action, String recordName, SymbolicContext context) {
		return action.actions.encodeChoice(recordName, context)
	}

	protected def dispatch Pair<String, String> encode(IfAction action, String recordName, SymbolicContext context) {
		if (action.deterministic) {
			return TRUE -> action.serializeRecord(recordName)
		}
		val condition = action.condition.serialize(recordName)
		val then = action.then.encode(recordName, context)
		val ^else = action.^else
		val elseResult = (^else === null) ? (TRUE -> recordName) : ^else.encode(recordName, context)
		val guard = (then.key == TRUE && elseResult.key == TRUE) ? TRUE :
				'''(IF «condition» THEN «then.key» ELSE «elseResult.key»)'''.toString
		return guard -> '''(IF «condition» THEN «then.value» ELSE «elseResult.value»)'''.toString
	}

	protected def dispatch Pair<String, String> encode(AssumeAction action, String recordName, SymbolicContext context) {
		return '''(«action.assumption.serialize(recordName)»)'''.toString -> recordName
	}

	protected def dispatch Pair<String, String> encode(HavocAction action, String recordName, SymbolicContext context) {
		val lhs = action.lhs
		val values = lhs.havocValues
		val havocName = nextHavocName
		context.parameters += '''«havocName» \in {«FOR value : values SEPARATOR ', '»«value.serialize(null)»«ENDFOR»}'''.toString
		return TRUE -> lhs.serializeUpdate(recordName, havocName)
	}

	protected def Pair<String, String> encodeSequence(List<? extends Action> actions, String recordName, SymbolicContext context) {
		val guards = <String>newArrayList
		var currentRecordName = recordName
		for (action : actions) {
			val guardedResult = action.encode(currentRecordName, context)
			if (guardedResult.key != TRUE) {
				guards += guardedResult.key
			}
			val result = guardedResult.value
			if (result.isRecordName) { // E.g., assumptions do not change the record
				currentRecordName = result
			}
			else {
				val outputRecordName = nextRecordName
				context.definitions += '''«outputRecordName» == «result»'''.toString
				currentRecordName = outputRecordName
			}
		}
		val guard = guards.empty ? TRUE : '''(«guards.join(' /\\ ')»)'''.toString
		return guard -> currentRecordName
	}

	protected def Pair<String, String> encodeChoice(List<? extends Action> actions, String recordName, SymbolicContext context) {
		if (actions.empty) {
			return TRUE -> recordName
		}
		if (actions.size == 1) {
			return actions.head.encode(recordName, context)
		}
		// Eager evaluation (each branch is encoded once): the encoding adds parameters and definitions to the context
		val guardedResults = <Pair<String, String>>newArrayList
		for (action : actions) {
			guardedResults += action.encode(recordName, context)
		}
		val choiceName = nextChoiceName
		context.parameters += '''«choiceName» \in 1..«actions.size»'''.toString
		val guards = <String>newArrayList
		for (var i = 0; i < guardedResults.size; i++) {
			val guard = guardedResults.get(i).key
			guards += (guard == TRUE) ? '''«choiceName» = «i + 1»'''.toString :
					'''(«choiceName» = «i + 1» /\ «guard»)'''.toString
		}
		var result = guardedResults.last.value
		for (var i = guardedResults.size - 2; i >= 0; i--) {
			result = '''(IF «choiceName» = «i + 1» THEN «guardedResults.get(i).value» ELSE «result»)'''.toString
		}
		return '''(«guards.join(' \\/ ')»)'''.toString -> result
	}

	static class SymbolicContext {
		public final List<String> parameters = newArrayList // E.g., 'hv__0 \in {0, 1}'
		public final List<String> definitions = newArrayList // E.g., 'st__5 == [st__4 EXCEPT !.a = 1]'
	}

	// Functional mapping of deterministic actions: Action x Record -> Record

	protected def dispatch String serializeRecord(Action action, String recordName) {
		throw new IllegalArgumentException("Not supported action: " + action)
	}

	protected def dispatch String serializeRecord(EmptyAction action, String recordName) '''«recordName»'''

	protected def dispatch String serializeRecord(OpaqueAction action, String recordName) '''«recordName»'''

	protected def dispatch String serializeRecord(AssignmentAction action, String recordName) {
		return action.lhs.serializeUpdate(recordName, action.rhs.serialize(recordName))
	}

	protected def dispatch String serializeRecord(VariableDeclarationAction action, String recordName) {
		val variable = action.variableDeclaration
		val initialValue = variable.expression
		val serializedValue = (initialValue === null) ?
			variable.defaultExpression.serialize(null) : initialValue.serialize(recordName)
		return '''[«recordName» EXCEPT !.«variable.serializeName» = «serializedValue»]'''
	}

	protected def dispatch String serializeRecord(AssertAction action, String recordName) {
		return '''(IF Assert(«action.assertion.serialize(recordName)», "XSTS assertion violated") THEN «recordName» ELSE «recordName»)'''
	}

	protected def dispatch String serializeRecord(IfAction action, String recordName) {
		val ^else = action.^else
		return '''
			(IF «action.condition.serialize(recordName)»
				THEN «action.then.serializeRecord(recordName)»
				ELSE «IF ^else === null»«recordName»«ELSE»«^else.serializeRecord(recordName)»«ENDIF»)'''
	}

	protected def dispatch String serializeRecord(MultiaryAction action, String recordName) {
		// Sequential, parallel and orthogonal actions (nondeterministic ones are never deterministic)
		val actions = action.actions.relevantActions
		if (actions.empty) {
			return recordName
		}
		val definitions = <String>newArrayList
		var inputRecordName = recordName
		for (subaction : actions) {
			val outputRecordName = nextRecordName
			definitions += '''«outputRecordName» == «subaction.serializeRecord(inputRecordName)»'''.toString
			inputRecordName = outputRecordName
		}
		return '''
			(LET
				«FOR definition : definitions»
					«definition»
				«ENDFOR»
			IN «inputRecordName»)'''
	}

	protected def getHavocValues(ReferenceExpression lhs) {
		val variable = lhs.declaration as VariableDeclaration
		var type = variable.type
		for (index : lhs.indexes) { // Havocking an array element
			type = (type.typeDefinition as ArrayTypeDefinition).elementType
		}
		return type.createSet(variable)
	}

	protected def serializeUpdate(ReferenceExpression lhs, String recordName, String value) {
		val variable = lhs.declaration
		val indexes = lhs.indexes
		return '''[«recordName» EXCEPT !.«variable.serializeName»«FOR index : indexes»[«index.serializeIndex(recordName)»]«ENDFOR» = «value»]'''
	}

	//

	// Empty and opaque actions do not change the record
	protected def getRelevantActions(List<? extends Action> actions) {
		return actions.filter[!(it instanceof EmptyAction) && !(it instanceof OpaqueAction)].toList
	}
	
	protected def boolean isDeterministic(Action action) {
		return action.getSelfAndAllContentsOfType(Action).forall[
			!(it instanceof HavocAction) && !(it instanceof AssumeAction) && !(it instanceof NonDeterministicAction)
		]
	}

}
