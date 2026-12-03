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

import hu.bme.mit.gamma.expression.model.Expression
import hu.bme.mit.gamma.querygenerator.TlaQueryGenerator
import hu.bme.mit.gamma.statechart.interface_.Component
import hu.bme.mit.gamma.statechart.interface_.Package
import hu.bme.mit.gamma.statechart.interface_.SchedulingConstraintAnnotation
import hu.bme.mit.gamma.theta.verification.XstsBackAnnotator
import hu.bme.mit.gamma.trace.model.Cycle
import hu.bme.mit.gamma.trace.model.ExecutionTrace
import hu.bme.mit.gamma.trace.model.Step
import hu.bme.mit.gamma.trace.model.TraceModelFactory
import hu.bme.mit.gamma.trace.util.TraceUtil
import hu.bme.mit.gamma.util.GammaEcoreUtil
import hu.bme.mit.gamma.verification.util.TraceBuilder
import java.util.List
import java.util.Scanner
import java.util.logging.Logger
import java.util.regex.Pattern
import org.eclipse.emf.ecore.EObject

import static com.google.common.base.Preconditions.checkState

import static extension hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures.*
import static extension hu.bme.mit.gamma.xsts.tla.transformation.util.Namings.*

/**
 * Back-annotates TLC counterexamples/witnesses, e.g.,
 * <pre>
 * State 1: &lt;Initial predicate&gt;
 * /\ main_region_Main = "Red"
 * /\ a = &lt;&lt;0, 0&gt;&gt;
 *
 * State 2: &lt;Next line 50, col 3 to line 60, col 20 of module Model&gt;
 * ...
 * Back to state 2: &lt;Next ...&gt;
 * </pre>
 * Every TLC state corresponds to a stable state of the XSTS; the input values of the
 * XSTS steps are stored in the variables with the {@link Namings#INPUT_VARIABLE_POSTFIX}.
 * Already parsed states (e.g., of Apalache counterexamples, see {@link ItfTraceParser})
 * can also be back-annotated: the values must be in TLA+ syntax.
 */
class TraceBackAnnotator {

	protected final Pattern STATE = Pattern.compile("^State\\s+(\\d+)\\s*:(.*)$")
	protected final Pattern BACK_TO_STATE = Pattern.compile("^Back to state\\s*:?\\s*(\\d+).*$")
	protected final Pattern SINGLE_ASSIGNMENT = Pattern.compile("^[A-Za-z0-9_]+ = .*$")
	protected final String ASSIGNMENT_PREFIX = "/\\ "
	protected final String STUTTERING = "Stuttering"
	protected final List<String> TRACE_ENDS = #["states generated", "Finished in", "The depth of the complete state graph"]

	protected final Scanner traceScanner // TLC output (or null)
	protected final List<List<Pair<String, String>>> parsedStates // Already parsed states (or null)
	protected final Integer parsedLoopStateIndex
	protected final TlaQueryGenerator tlaQueryGenerator
	protected final extension XstsBackAnnotator xStsBackAnnotator
	protected static final Object engineSynchronizationObject = new Object // For the VIATRA engine in the query generator

	protected final Package gammaPackage
	protected final Component component
	protected final Expression schedulingConstraint

	protected final boolean sortTrace
	// Auxiliary objects
	protected final extension TraceModelFactory trFact = TraceModelFactory.eINSTANCE
	protected final extension TraceUtil traceUtil = TraceUtil.INSTANCE
	protected final extension TraceBuilder traceBuilder = TraceBuilder.INSTANCE
	protected final extension GammaEcoreUtil gammaEcoreUtil = GammaEcoreUtil.INSTANCE

	protected final Logger logger = Logger.getLogger("GammaLogger")

	new(Package gammaPackage, Scanner traceScanner) {
		this(gammaPackage, traceScanner, true)
	}

	new(Package gammaPackage, Scanner traceScanner, boolean sortTrace) {
		this(gammaPackage, traceScanner, null, null, sortTrace)
	}

	/**
	 * @param states the states of the trace: lists of (variable, value in TLA+ syntax) pairs
	 * @param loopStateIndex the 1-based index of the state the last state loops back to (or null)
	 */
	new(Package gammaPackage, List<List<Pair<String, String>>> states, Integer loopStateIndex) {
		this(gammaPackage, null, states, loopStateIndex, true)
	}

	protected new(Package gammaPackage, Scanner traceScanner, List<List<Pair<String, String>>> states,
			Integer loopStateIndex, boolean sortTrace) {
		this.gammaPackage = gammaPackage
		this.traceScanner = traceScanner
		this.parsedStates = states
		this.parsedLoopStateIndex = loopStateIndex
		this.sortTrace = sortTrace
		this.component = gammaPackage.firstComponent
		val schedulingConstraintAnnotation = gammaPackage.annotations
				.filter(SchedulingConstraintAnnotation).head
		if (schedulingConstraintAnnotation !== null) {
			this.schedulingConstraint = schedulingConstraintAnnotation.schedulingConstraint
		}
		else {
			this.schedulingConstraint = null
		}
		synchronized (engineSynchronizationObject) { // Due to the VIATRA engine
			this.tlaQueryGenerator = new TlaQueryGenerator(component)
		}
		this.xStsBackAnnotator = new XstsBackAnnotator(tlaQueryGenerator, TlaArrayParser.INSTANCE)
	}

	def ExecutionTrace synchronizeAndExecute() {
		synchronized (engineSynchronizationObject) {
			return execute
		}
	}

	def ExecutionTrace execute() {
		// Parsing the TLC states
		val tlcTrace = (traceScanner !== null) ? parseTlcTrace : (parsedStates -> parsedLoopStateIndex)
		val states = tlcTrace.key
		val loopStateIndex = tlcTrace.value // 1-based index of the state the last state loops back to (or null)
		if (states.empty) {
			// No counterexample
			return null
		}

		// Creating the trace component
		val trace = createExecutionTrace => [
			it.component = this.component
			it.import = this.gammaPackage
			it.name = this.component.name + "Trace"
		]
		trace.addTimeUnitAnnotation
		val topComponentArguments = gammaPackage.topComponentArguments
		// Note that the top component does not contain parameter declarations anymore due to the preprocessing
		checkState(topComponentArguments.size == component.parameterDeclarations.size,
			"The number of top component arguments and top component parameters are not equal: " +
				topComponentArguments.size + " - " + component.parameterDeclarations.size)
		trace.arguments += topComponentArguments.map[it.clone]

		// Initial state
		var Step step = trace.addNewStep
		step.actions += createReset
		for (assignment : states.head) {
			BackAnnotatorState.STATE_CHECK.parse(assignment.key, assignment.value, step)
		}

		// Subsequent states: each one is reached by an XSTS step
		val stepStates = newArrayList
		stepStates += states.tail
		if (loopStateIndex !== null) {
			stepStates += states.get(loopStateIndex - 1) // Transition back to the loop state
		}
		var EObject stepContainer = trace
		for (var i = 0; i < stepStates.size; i++) {
			val stateIndex = i + 2 // 1-based index of the target state of the step
			if (loopStateIndex !== null && stateIndex == loopStateIndex + 1) {
				val cycle = createCycle
				trace.cycle = cycle
				stepContainer = cycle
			}
			step.checkStates // Checking the previous step

			step = stepContainer.addNewStep
			if (schedulingConstraint !== null) {
				step.addTimeElapse(schedulingConstraint)
			}
			val state = stepStates.get(i)
			// Inputs: the values right after the in-event action
			for (assignment : state.filter[state.isInputVariable(it.key)]) {
				BackAnnotatorState.ENVIRONMENT_CHECK.parse(assignment.key.getOriginalNameOfInputVariable,
						assignment.value, step)
			}
			step.checkInEvents
			step.addSchedulingIfNeeded
			// The resulting stable state
			for (assignment : state.filter[!state.isInputVariable(it.key)]) {
				BackAnnotatorState.STATE_CHECK.parse(assignment.key, assignment.value, step)
			}
		}
		// Checking the last state
		step.checkStates

		trace.removeInternalEventRaiseActs
		trace.removeTransientVariableReferences // They always have default values
		trace.addUnraisedEventNegations

		if (sortTrace) {
			trace.sortInstanceStates
		}

		return trace
	}

	protected def parse(BackAnnotatorState backAnnotatorState, String id, String value, Step step) {
		// Strings (enum literals) are unwrapped; arrays are handled by the array parser
		val parsedValue = id.isArray(value) ? value : value.unwrapString
		switch (backAnnotatorState) {
			case STATE_CHECK: {
				val potentialStateString = '''«id» == «parsedValue»'''
				if (tlaQueryGenerator.isSourceState(potentialStateString)) {
					potentialStateString.parseState(step)
				}
				else if (tlaQueryGenerator.isDelay(id)) {
					step.addTimeElapse(Integer.valueOf(parsedValue))
				}
				else if (tlaQueryGenerator.isSourceVariable(id)) {
					id.parseVariable(parsedValue, step)
				}
				else if (id.isSchedulingVariable) {
					id.addScheduling(parsedValue, step)
				}
				else if (tlaQueryGenerator.isSourceOutEvent(id)) {
					id.parseOutEvent(parsedValue, step)
				}
				else if (tlaQueryGenerator.isSourceOutEventParameter(id)) {
					id.parseOutEventParameter(parsedValue, step)
				}
				// Synchronous in-event parameter: only if it is persistent
				else if (tlaQueryGenerator.isSynchronousSourceInEventParameter(id)) {
					id.parseSynchronousInEventParameter(parsedValue, step)
				}
				// Checking if an asynchronous in-event is still stored in the queue
				else if (tlaQueryGenerator.isAsynchronousSourceMessageQueue(id)) {
					id.handleStoredAsynchronousInEvents(parsedValue)
				}
			}
			case ENVIRONMENT_CHECK: {
				// Synchronous in-event
				if (tlaQueryGenerator.isSynchronousSourceInEvent(id)) {
					id.parseSynchronousInEvent(parsedValue, step)
				}
				// Synchronous in-event parameter
				else if (tlaQueryGenerator.isSynchronousSourceInEventParameter(id)) {
					id.parseSynchronousInEventParameter(parsedValue, step)
				}
				// Asynchronous in-event
				else if (tlaQueryGenerator.isAsynchronousSourceMessageQueue(id)) {
					id.parseAsynchronousInEvent(parsedValue, step)
				}
				// Asynchronous in-event parameter
				else if (tlaQueryGenerator.isAsynchronousSourceInEventParameter(id)) {
					id.parseAsynchronousInEventParameter(parsedValue, step)
				}
			}
			default:
				throw new IllegalArgumentException("Not known state: " + backAnnotatorState)
		}
	}

	// TLC output parsing

	protected def Pair<List<List<Pair<String, String>>>, Integer> parseTlcTrace() {
		val states = <List<Pair<String, String>>>newArrayList
		var Integer loopStateIndex = null

		var List<Pair<String, String>> state = null
		var String id = null
		var StringBuilder value = null
		var finished = false
		while (traceScanner.hasNextLine && !finished) {
			val line = traceScanner.nextLine
			val trimmedLine = line.trim
			val stateMatcher = STATE.matcher(trimmedLine)
			val backToStateMatcher = BACK_TO_STATE.matcher(trimmedLine)
			if (TRACE_ENDS.exists[trimmedLine.contains(it)]) {
				finished = true
			}
			else if (stateMatcher.matches) {
				state.addAssignment(id, value)
				id = null
				if (stateMatcher.group(2).contains(STUTTERING)) {
					state = null // Stuttering in the last state: nothing to back-annotate
					finished = true
				}
				else {
					state = newArrayList
					states += state
				}
			}
			else if (backToStateMatcher.matches) {
				state.addAssignment(id, value)
				id = null
				state = null
				loopStateIndex = Integer.valueOf(backToStateMatcher.group(1))
				finished = true
			}
			else if (trimmedLine.startsWith(ASSIGNMENT_PREFIX) ||
					(state === null || state.empty) && id === null && SINGLE_ASSIGNMENT.matcher(trimmedLine).matches) {
				if (state === null) { // E.g., "Invariant is violated by the initial state"
					state = newArrayList
					states += state
				}
				state.addAssignment(id, value)
				val assignment = trimmedLine.startsWith(ASSIGNMENT_PREFIX) ?
						trimmedLine.substring(ASSIGNMENT_PREFIX.length) : trimmedLine
				val split = assignment.split(" = ", 2)
				id = split.get(0).trim
				value = new StringBuilder(split.get(1).trim)
			}
			else if (!trimmedLine.empty && id !== null && Character.isWhitespace(line.charAt(0))) {
				value.append(" " + trimmedLine) // Values can be broken into multiple lines
			}
			else if (trimmedLine.empty) {
				state.addAssignment(id, value)
				id = null
			}
		}
		state.addAssignment(id, value)

		return states -> loopStateIndex
	}

	// The original variable must also be present (an XSTS variable name could also end with the postfix)
	protected def isInputVariable(List<Pair<String, String>> state, String id) {
		if (!id.isInputVariableName) {
			return false
		}
		val originalId = id.getOriginalNameOfInputVariable
		return state.exists[it.key == originalId]
	}
	
	protected def addAssignment(List<Pair<String, String>> state, String id, StringBuilder value) {
		if (state !== null && id !== null && value !== null &&
				!state.exists[it.key == id] /* Avoiding duplicates when called multiple times */) {
			state += id -> value.toString
		}
	}

	//

	protected def addNewStep(EObject container) {
		val step = createStep
		switch (container) {
			ExecutionTrace: {
				container.steps += step
				return step
			}
			Cycle: {
				container.steps += step
				return step
			}
			default:
				throw new IllegalArgumentException("Not known object: " + container)
		}
	}

	//

	enum BackAnnotatorState {STATE_CHECK, ENVIRONMENT_CHECK}

}
