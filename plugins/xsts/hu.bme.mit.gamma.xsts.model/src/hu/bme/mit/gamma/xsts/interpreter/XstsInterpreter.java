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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import org.eclipse.emf.ecore.EObject;

import hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures;
import hu.bme.mit.gamma.expression.model.ArrayAccessExpression;
import hu.bme.mit.gamma.expression.model.ArrayTypeDefinition;
import hu.bme.mit.gamma.expression.model.Declaration;
import hu.bme.mit.gamma.expression.model.DirectReferenceExpression;
import hu.bme.mit.gamma.expression.model.Expression;
import hu.bme.mit.gamma.expression.model.IntegerLiteralExpression;
import hu.bme.mit.gamma.expression.model.IntegerRangeLiteralExpression;
import hu.bme.mit.gamma.expression.model.ParameterDeclaration;
import hu.bme.mit.gamma.expression.model.ReferenceExpression;
import hu.bme.mit.gamma.expression.model.Type;
import hu.bme.mit.gamma.expression.model.TypeDefinition;
import hu.bme.mit.gamma.expression.model.VariableDeclaration;
import hu.bme.mit.gamma.xsts.model.Action;
import hu.bme.mit.gamma.xsts.model.AssertAction;
import hu.bme.mit.gamma.xsts.model.AssignmentAction;
import hu.bme.mit.gamma.xsts.model.AssumeAction;
import hu.bme.mit.gamma.xsts.model.EmptyAction;
import hu.bme.mit.gamma.xsts.model.HavocAction;
import hu.bme.mit.gamma.xsts.model.IfAction;
import hu.bme.mit.gamma.xsts.model.LoopAction;
import hu.bme.mit.gamma.xsts.model.NonDeterministicAction;
import hu.bme.mit.gamma.xsts.model.ParallelAction;
import hu.bme.mit.gamma.xsts.model.SequentialAction;
import hu.bme.mit.gamma.xsts.model.VariableDeclarationAction;
import hu.bme.mit.gamma.xsts.model.XSTS;
import hu.bme.mit.gamma.xsts.model.XTransition;

/**
 * Interprets the actions of an {@link XSTS}.
 * <p>
 * An action is executed atomically: either an execution path through it satisfies all
 * assumptions, or the execution is blocked and the state is left unchanged. Nondeterminism is
 * resolved by a {@link ChoiceResolver}, which is offered only the branches and values that let
 * the execution complete. This is decided by a lookahead over the rest of the action that explores
 * every branch and every value of finite (Boolean, enumeration, small subrange) havocs. It is
 * optimistic at unbounded havocs (it assumes that some value will be acceptable there) and beyond
 * an exploration budget (see {@link #setLookaheadBudget(int)}); in these cases, an execution can
 * still get blocked after a choice. Unbounded havocs get suggested values from the constants of the
 * model once the resolver's first proposal has been rejected (see {@link ValueChoice}).
 * <p>
 * Supported actions: sequential, nondeterministic, assume, assignment, havoc, if, local variable
 * declaration, loop, assert and empty actions. Parallel actions are not supported yet; orthogonal
 * and unordered actions, as well as function calls, are expected to be transformed away by the
 * XSTS transformation (with function inlining enabled).
 * <p>
 * The interpreter does not change its input states and is not thread-safe.
 */
public class XstsInterpreter {

	public static final int DEFAULT_MAX_VALUE_ATTEMPTS = 16;
	public static final int MAX_SUGGESTED_VALUES = 64;
	public static final int DEFAULT_LOOKAHEAD_BUDGET = 4096;

	protected final XSTS xSts;
	protected final List<VariableDeclaration> globalVariables;
	protected final ExpressionInterpreter evaluator = ExpressionInterpreter.INSTANCE;
	protected int maxValueAttempts = DEFAULT_MAX_VALUE_ATTEMPTS;
	protected int lookaheadBudget = DEFAULT_LOOKAHEAD_BUDGET;
	private int remainingLookaheadBudget;
	protected Set<BigInteger> modelConstants; // Lazily computed

	public XstsInterpreter(XSTS xSts) {
		this.xSts = xSts;
		this.globalVariables = List.copyOf(xSts.getVariableDeclarations());
	}

	public XSTS getXsts() {
		return xSts;
	}

	/**
	 * How many values an unbounded havoc choice is asked for before giving up.
	 */
	public void setMaxValueAttempts(int maxValueAttempts) {
		this.maxValueAttempts = maxValueAttempts;
	}

	/**
	 * How many alternatives (branches and finite havoc values) one lookahead may explore before
	 * it assumes the rest to be completable.
	 */
	public void setLookaheadBudget(int lookaheadBudget) {
		this.lookaheadBudget = lookaheadBudget;
	}

	// Entry points

	/**
	 * The state in which every variable has its declared initial value (or the default value of its
	 * type), before any initializing action.
	 */
	public XstsState createDefaultState() {
		XstsState state = new XstsState();
		for (VariableDeclaration variable : globalVariables) {
			state.setValue(variable,
					getInitialValue(variable, state));
		}
		return state;
	}

	/**
	 * Executes the initializing actions of the XSTS (variable initialization, configuration
	 * initialization and entry events) from the default state.
	 */
	public ExecutionResult initialize(ChoiceResolver resolver) {
		return execute(resolver, createDefaultState(),
				getAction(xSts.getVariableInitializingTransition()),
				getAction(xSts.getConfigurationInitializingTransition()),
				getAction(xSts.getEntryEventTransition()));
	}

	/**
	 * Executes the environmental actions of the XSTS (in-event and out-event transitions).
	 */
	public ExecutionResult executeEnvironment(XstsState state, ChoiceResolver resolver) {
		return execute(resolver, state,
				getAction(xSts.getInEventTransition()),
				getAction(xSts.getOutEventTransition()));
	}

	/**
	 * Executes one of the transitions of the XSTS (nondeterministically, if there are more).
	 */
	public ExecutionResult executeTransition(XstsState state, ChoiceResolver resolver) {
		Configuration configuration = new Configuration(state.copy());
		configuration.push(getTransitionFrame());
		return run(configuration, state, resolver);
	}

	/**
	 * Executes the environmental actions and then one of the transitions as a single atomic step,
	 * as in the verification back-ends: the environment only makes choices (e.g., in-event
	 * parameters) after which a transition can complete.
	 */
	public ExecutionResult executeCycle(XstsState state, ChoiceResolver resolver) {
		Configuration configuration = new Configuration(state.copy());
		configuration.push(getTransitionFrame());
		for (Action action : new Action[] { getAction(xSts.getOutEventTransition()),
				getAction(xSts.getInEventTransition()) }) {
			if (action != null) {
				configuration.push(new ActionFrame(action));
			}
		}
		return run(configuration, state, resolver);
	}

	protected Frame getTransitionFrame() {
		List<Action> transitionActions = xSts.getTransitions().stream()
				.map(XTransition::getAction)
				.toList();
		return (transitionActions.size() == 1) ? new ActionFrame(transitionActions.get(0)) :
			new ChoiceFrame(xSts, transitionActions);
	}

	/**
	 * Executes the given actions in sequence, as one atomic step.
	 */
	public ExecutionResult execute(ChoiceResolver resolver, XstsState state, Action... actions) {
		Configuration configuration = new Configuration(state.copy());
		for (int i = actions.length - 1; i >= 0; i--) {
			if (actions[i] != null) {
				configuration.push(new ActionFrame(actions[i]));
			}
		}
		return run(configuration, state, resolver);
	}

	// Execution with choices

	protected ExecutionResult run(Configuration configuration, XstsState input, ChoiceResolver resolver) {
		List<AssertAction> failedAssertions = configuration.failedAssertions;
		while (true) {
			configuration.clearJournal(); // No lookahead is in progress here
			Stop stop = advance(configuration);
			switch (stop) {
				case Done done -> {
					return new ExecutionResult(ExecutionResult.Status.COMPLETED,
							configuration.state.restrictTo(globalVariables), failedAssertions, null);
				}
				case Blocked blocked -> {
					return new ExecutionResult(ExecutionResult.Status.BLOCKED,
							input.copy(), failedAssertions, blocked.reason());
				}
				case BranchPoint branchPoint -> {
					List<Action> enabledBranches = new ArrayList<Action>();
					for (Action branch : branchPoint.branches()) {
						if (isCompletableAfter(configuration,
								() -> configuration.push(new ActionFrame(branch)))) {
							enabledBranches.add(branch);
						}
					}
					if (enabledBranches.isEmpty()) {
						return new ExecutionResult(ExecutionResult.Status.BLOCKED, input.copy(),
								failedAssertions, "No branch of the choice is enabled");
					}
					Action chosenBranch = (enabledBranches.size() == 1) ? enabledBranches.get(0) :
						resolver.chooseBranch(new BranchChoice(
								branchPoint.source(), enabledBranches, configuration.state.copy()));
					if (enabledBranches.stream().noneMatch(it -> it == chosenBranch)) {
						throw new IllegalStateException("The choice resolver returned a branch " +
								"that is not among the enabled ones: " + chosenBranch);
					}
					configuration.push(new ActionFrame(chosenBranch));
				}
				case HavocPoint havocPoint -> {
					HavocAction havoc = havocPoint.havoc();
					Optional<Object> value = chooseValue(configuration, havoc, resolver);
					if (value.isEmpty()) {
						return new ExecutionResult(ExecutionResult.Status.BLOCKED, input.copy(),
								failedAssertions, "No value of the havocked variable lets the execution complete: " +
										getVariable(havoc.getLhs()).getName());
					}
					assign(configuration, havoc.getLhs(), value.get());
				}
			}
		}
	}

	protected Optional<Object> chooseValue(Configuration configuration, HavocAction havoc,
			ChoiceResolver resolver) {
		ReferenceExpression target = havoc.getLhs();
		Declaration variable = getVariable(target);
		Type type = getType(target);
		Optional<List<Object>> domain = Values.getFiniteDomain(type, evaluator);
		if (domain.isPresent()) {
			List<Object> acceptableValues = new ArrayList<Object>();
			for (Object value : domain.get()) {
				if (isAcceptable(configuration, target, value)) {
					acceptableValues.add(value);
				}
			}
			if (acceptableValues.isEmpty()) {
				return Optional.empty();
			}
			if (acceptableValues.size() == 1) {
				return Optional.of(acceptableValues.get(0));
			}
			Object chosenValue = resolver.chooseValue(new ValueChoice(havoc, target, variable, type,
					acceptableValues, null, null, List.of(), List.of(), configuration.state.copy()));
			if (acceptableValues.stream().noneMatch(it -> Values.areEqual(it, chosenValue))) {
				throw new IllegalStateException("The choice resolver returned a value " +
						"that is not among the acceptable ones: " + Values.toString(chosenValue));
			}
			return Optional.of(chosenValue);
		}
		// Unbounded domain: the resolver proposes values until one is acceptable
		BigInteger[] bounds = Values.isIntegerType(type) ?
				Values.getIntegerBounds(variable, type, evaluator) : new BigInteger[2];
		List<Object> suggestedValues = List.of();
		List<Object> rejectedValues = new ArrayList<Object>();
		for (int i = 0; i < maxValueAttempts; i++) {
			Object proposedValue = Values.coerce(
					resolver.chooseValue(new ValueChoice(havoc, target, variable, type, List.of(),
							bounds[0], bounds[1], suggestedValues, rejectedValues, configuration.state.copy())),
					type);
			if (isAcceptable(configuration, target, proposedValue)) {
				return Optional.of(proposedValue);
			}
			rejectedValues.add(proposedValue);
			if (i == 0) {
				suggestedValues = getSuggestedValues(configuration, target, type, bounds);
			}
		}
		throw new IllegalStateException("No acceptable value for " + variable.getName() +
				" after " + maxValueAttempts + " attempts; rejected: " + rejectedValues.stream()
					.map(Values::toString).toList());
	}

	/**
	 * Acceptable values for an unbounded numeric havoc among the integer constants of the model
	 * and the known bounds, e.g., message identifiers or indexes constrained by later assumptions.
	 */
	protected List<Object> getSuggestedValues(Configuration configuration, ReferenceExpression target,
			Type type, BigInteger[] bounds) {
		if (!Values.isNumericType(type)) {
			return List.of();
		}
		Set<BigInteger> candidates = new TreeSet<BigInteger>(
				Comparator.comparing(BigInteger::abs).thenComparing(Comparator.naturalOrder()));
		candidates.addAll(getModelConstants());
		for (BigInteger bound : bounds) {
			if (bound != null) {
				candidates.add(bound);
			}
		}
		List<Object> suggestedValues = new ArrayList<Object>();
		for (BigInteger candidate : candidates) {
			if (suggestedValues.size() >= MAX_SUGGESTED_VALUES) {
				break;
			}
			if ((bounds[0] == null || bounds[0].compareTo(candidate) <= 0) &&
					(bounds[1] == null || candidate.compareTo(bounds[1]) <= 0)) {
				Object value = Values.coerce(candidate, type);
				if (isAcceptable(configuration, target, value)) {
					suggestedValues.add(value);
				}
			}
		}
		return suggestedValues;
	}

	protected Set<BigInteger> getModelConstants() {
		if (modelConstants == null) {
			modelConstants = new HashSet<BigInteger>();
			xSts.eAllContents().forEachRemaining(it -> {
				if (it instanceof IntegerLiteralExpression literal) {
					BigInteger value = literal.getValue();
					modelConstants.add(value);
					modelConstants.add(value.add(BigInteger.ONE));
					modelConstants.add(value.subtract(BigInteger.ONE));
				}
			});
		}
		return modelConstants;
	}

	protected boolean isAcceptable(Configuration configuration, ReferenceExpression target, Object value) {
		return isCompletableAfter(configuration,
				() -> assign(configuration, target, value));
	}

	// Lookahead

	/**
	 * Decides whether the configuration can complete after the given change, exploring every
	 * branch and every value of finite havocs. Unbounded havocs, and everything beyond the
	 * exploration budget, are assumed to have an acceptable continuation. The configuration is
	 * restored afterwards.
	 */
	protected boolean isCompletableAfter(Configuration configuration, Runnable change) {
		Mark mark = configuration.mark();
		boolean recordAssertions = configuration.recordAssertions;
		configuration.recordAssertions = false; // Assertions are checked on the executed path only
		remainingLookaheadBudget = lookaheadBudget;
		try {
			change.run();
			return explore(configuration);
		} finally {
			configuration.restore(mark);
			configuration.recordAssertions = recordAssertions;
		}
	}

	/**
	 * Depth-first search for a completing path; changes the configuration (the caller restores it).
	 */
	private boolean explore(Configuration configuration) {
		Stop stop = advance(configuration);
		return switch (stop) {
			case Done done -> true;
			case Blocked blocked -> false;
			case HavocPoint havocPoint -> {
				ReferenceExpression target = havocPoint.havoc().getLhs();
				Optional<List<Object>> domain = Values.getFiniteDomain(getType(target), evaluator);
				if (domain.isEmpty()) {
					yield true;
				}
				Mark mark = configuration.mark();
				for (Object value : domain.get()) {
					if (--remainingLookaheadBudget < 0) {
						yield true; // Optimistic beyond the budget
					}
					configuration.restore(mark);
					assign(configuration, target, value);
					if (explore(configuration)) {
						yield true;
					}
				}
				yield false;
			}
			case BranchPoint branchPoint -> {
				Mark mark = configuration.mark();
				for (Action branch : branchPoint.branches()) {
					if (--remainingLookaheadBudget < 0) {
						yield true; // Optimistic beyond the budget
					}
					configuration.restore(mark);
					configuration.push(new ActionFrame(branch));
					if (explore(configuration)) {
						yield true;
					}
				}
				yield false;
			}
		};
	}

	// Deterministic steps

	/**
	 * Executes the configuration until it completes, gets blocked or reaches a nondeterministic
	 * action.
	 */
	protected Stop advance(Configuration configuration) {
		while (configuration.continuation != null) {
			Frame frame = configuration.pop();
			switch (frame) {
				case ActionFrame actionFrame -> {
					Stop stop = step(configuration, actionFrame.action());
					if (stop != null) {
						return stop;
					}
				}
				case LoopFrame loopFrame -> {
					if (loopFrame.next().compareTo(loopFrame.last()) <= 0) {
						LoopAction loop = loopFrame.loop();
						ParameterDeclaration parameter = loop.getIterationParameterDeclaration();
						configuration.setValue(parameter, loopFrame.next());
						configuration.push(new LoopFrame(loop, loopFrame.next().add(BigInteger.ONE), loopFrame.last()));
						configuration.push(new ActionFrame(loop.getAction()));
					}
				}
				case ChoiceFrame choiceFrame -> {
					return new BranchPoint(choiceFrame.source(), choiceFrame.branches());
				}
			}
		}
		return new Done();
	}

	/**
	 * Executes a single action; returns null if the execution can go on deterministically.
	 */
	protected Stop step(Configuration configuration, Action action) {
		XstsState state = configuration.state;
		switch (action) {
			case SequentialAction sequential -> {
				List<Action> subactions = sequential.getActions();
				for (int i = subactions.size() - 1; i >= 0; i--) {
					configuration.push(new ActionFrame(subactions.get(i)));
				}
			}
			case NonDeterministicAction choice -> {
				return new BranchPoint(choice, List.copyOf(choice.getActions()));
			}
			case AssumeAction assume -> {
				if (!evaluator.evaluateBoolean(assume.getAssumption(), state)) {
					return new Blocked("An assumption does not hold");
				}
			}
			case AssignmentAction assignment -> {
				assign(configuration, assignment.getLhs(),
						evaluator.evaluate(assignment.getRhs(), state));
			}
			case HavocAction havoc -> {
				return new HavocPoint(havoc);
			}
			case IfAction ifAction -> {
				if (evaluator.evaluateBoolean(ifAction.getCondition(), state)) {
					configuration.push(new ActionFrame(ifAction.getThen()));
				}
				else if (ifAction.getElse() != null) {
					configuration.push(new ActionFrame(ifAction.getElse()));
				}
			}
			case VariableDeclarationAction declarationAction -> {
				VariableDeclaration variable = declarationAction.getVariableDeclaration();
				configuration.setValue(variable,
						getInitialValue(variable, state));
			}
			case LoopAction loop -> {
				IntegerRangeLiteralExpression range = loop.getRange();
				BigInteger first = Values.asInteger(evaluator.evaluate(range.getLeftOperand(), state));
				BigInteger last = Values.asInteger(evaluator.evaluate(range.getRightOperand(), state));
				if (!range.isLeftInclusive()) {
					first = first.add(BigInteger.ONE);
				}
				if (!range.isRightInclusive()) {
					last = last.subtract(BigInteger.ONE);
				}
				configuration.push(new LoopFrame(loop, first, last));
			}
			case AssertAction assertion -> {
				if (configuration.recordAssertions &&
						!evaluator.evaluateBoolean(assertion.getAssertion(), state)) {
					configuration.failedAssertions.add(assertion);
				}
			}
			case EmptyAction empty -> {}
			case ParallelAction parallel -> throw new UnsupportedOperationException(
					"Parallel actions (par) are not supported by the XSTS interpreter yet");
			default -> throw new UnsupportedOperationException(
					"Action not supported by the XSTS interpreter: " + action.eClass().getName());
		}
		return null;
	}

	protected void assign(Configuration configuration, ReferenceExpression target, Object value) {
		XstsState state = configuration.state;
		Object coercedValue = Values.coerce(value, getType(target));
		if (target instanceof DirectReferenceExpression reference) {
			configuration.setValue(reference.getDeclaration(), coercedValue);
		}
		else if (target instanceof ArrayAccessExpression access) {
			ReferenceExpression arrayReference = (ReferenceExpression) access.getOperand();
			ArrayValue array = Values.asArray(evaluator.evaluate(arrayReference, state));
			int index = Values.asIndex(evaluator.evaluate(access.getIndex(), state));
			assign(configuration, arrayReference, array.with(index, coercedValue));
		}
		else {
			throw new UnsupportedOperationException("Not supported assignment target: " +
					target.eClass().getName());
		}
	}

	// Auxiliary

	protected Object getInitialValue(VariableDeclaration variable, XstsState state) {
		Expression initialValue = variable.getExpression();
		if (initialValue == null) {
			return FirstOptionChoiceResolver.getDefaultValue(variable.getType());
		}
		return Values.coerce(
				evaluator.evaluate(initialValue, state), variable.getType());
	}

	protected Declaration getVariable(ReferenceExpression reference) {
		if (reference instanceof DirectReferenceExpression directReference) {
			return directReference.getDeclaration();
		}
		if (reference instanceof ArrayAccessExpression access) {
			return getVariable((ReferenceExpression) access.getOperand());
		}
		throw new UnsupportedOperationException("Not supported reference: " + reference.eClass().getName());
	}

	protected Type getType(ReferenceExpression reference) {
		if (reference instanceof DirectReferenceExpression directReference) {
			return directReference.getDeclaration().getType();
		}
		if (reference instanceof ArrayAccessExpression access) {
			TypeDefinition arrayType = ExpressionModelDerivedFeatures.getTypeDefinition(
					getType((ReferenceExpression) access.getOperand()));
			return ((ArrayTypeDefinition) arrayType).getElementType();
		}
		throw new UnsupportedOperationException("Not supported reference: " + reference.eClass().getName());
	}

	protected static Action getAction(XTransition transition) {
		return (transition == null) ? null : transition.getAction();
	}

	// Execution configurations: a state and the rest of the work (an immutable stack of frames).
	// Variable updates are journaled, so a lookahead can roll the configuration back to a mark
	// instead of copying the state.

	protected static final class Configuration {
		final XstsState state;
		Continuation continuation;
		final List<AssertAction> failedAssertions = new ArrayList<AssertAction>();
		/** False during lookahead: assertions are only checked on the executed path. */
		boolean recordAssertions = true;
		private final List<JournalEntry> journal = new ArrayList<JournalEntry>();

		Configuration(XstsState state) {
			this.state = state;
		}

		void setValue(Declaration declaration, Object value) {
			journal.add(new JournalEntry(declaration,
					state.isBound(declaration) ? state.getValue(declaration) : null));
			state.setValue(declaration, value);
		}

		Mark mark() {
			return new Mark(journal.size(), continuation);
		}

		void restore(Mark mark) {
			for (int i = journal.size() - 1; i >= mark.journalSize(); i--) {
				JournalEntry entry = journal.remove(i);
				if (entry.oldValue() == null) {
					state.removeValue(entry.declaration());
				}
				else {
					state.setValue(entry.declaration(), entry.oldValue());
				}
			}
			continuation = mark.continuation();
		}

		/** Only valid when no mark is in use. */
		void clearJournal() {
			journal.clear();
		}

		void push(Frame frame) {
			continuation = new Continuation(frame, continuation);
		}

		Frame pop() {
			Frame head = continuation.head();
			continuation = continuation.tail();
			return head;
		}
	}

	protected record JournalEntry(Declaration declaration, Object oldValue) {}
	protected record Mark(int journalSize, Continuation continuation) {}
	protected record Continuation(Frame head, Continuation tail) {}

	protected sealed interface Frame permits ActionFrame, LoopFrame, ChoiceFrame {}
	protected record ActionFrame(Action action) implements Frame {}
	protected record LoopFrame(LoopAction loop, BigInteger next, BigInteger last) implements Frame {}
	protected record ChoiceFrame(EObject source, List<Action> branches) implements Frame {}

	protected sealed interface Stop permits Done, Blocked, BranchPoint, HavocPoint {}
	protected record Done() implements Stop {}
	protected record Blocked(String reason) implements Stop {}
	protected record BranchPoint(EObject source, List<Action> branches) implements Stop {}
	protected record HavocPoint(HavocAction havoc) implements Stop {}

}
