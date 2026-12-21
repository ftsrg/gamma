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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import hu.bme.mit.gamma.expression.model.AddExpression;
import hu.bme.mit.gamma.expression.model.AndExpression;
import hu.bme.mit.gamma.expression.model.ArrayAccessExpression;
import hu.bme.mit.gamma.expression.model.ArrayLiteralExpression;
import hu.bme.mit.gamma.expression.model.ConstantDeclaration;
import hu.bme.mit.gamma.expression.model.DecimalLiteralExpression;
import hu.bme.mit.gamma.expression.model.Declaration;
import hu.bme.mit.gamma.expression.model.DirectReferenceExpression;
import hu.bme.mit.gamma.expression.model.DivExpression;
import hu.bme.mit.gamma.expression.model.DivideExpression;
import hu.bme.mit.gamma.expression.model.EnumerationLiteralExpression;
import hu.bme.mit.gamma.expression.model.EqualityExpression;
import hu.bme.mit.gamma.expression.model.Expression;
import hu.bme.mit.gamma.expression.model.FalseExpression;
import hu.bme.mit.gamma.expression.model.FunctionAccessExpression;
import hu.bme.mit.gamma.expression.model.GreaterEqualExpression;
import hu.bme.mit.gamma.expression.model.GreaterExpression;
import hu.bme.mit.gamma.expression.model.IfThenElseExpression;
import hu.bme.mit.gamma.expression.model.ImplyExpression;
import hu.bme.mit.gamma.expression.model.InequalityExpression;
import hu.bme.mit.gamma.expression.model.IntegerLiteralExpression;
import hu.bme.mit.gamma.expression.model.LambdaDeclaration;
import hu.bme.mit.gamma.expression.model.LessEqualExpression;
import hu.bme.mit.gamma.expression.model.LessExpression;
import hu.bme.mit.gamma.expression.model.ModExpression;
import hu.bme.mit.gamma.expression.model.MultiplyExpression;
import hu.bme.mit.gamma.expression.model.NotExpression;
import hu.bme.mit.gamma.expression.model.OrExpression;
import hu.bme.mit.gamma.expression.model.ParameterDeclaration;
import hu.bme.mit.gamma.expression.model.RationalLiteralExpression;
import hu.bme.mit.gamma.expression.model.SubtractExpression;
import hu.bme.mit.gamma.expression.model.TrueExpression;
import hu.bme.mit.gamma.expression.model.UnaryMinusExpression;
import hu.bme.mit.gamma.expression.model.UnaryPlusExpression;
import hu.bme.mit.gamma.expression.model.XorExpression;

/**
 * Evaluates Gamma expressions as they appear in XSTS models over an {@link Environment}
 * (typically an {@link XstsState}).
 */
public class ExpressionInterpreter {
	// Singleton
	public static final ExpressionInterpreter INSTANCE = new ExpressionInterpreter();
	protected ExpressionInterpreter() {}
	//

	public boolean evaluateBoolean(Expression expression, Environment environment) {
		return Values.asBoolean(
				evaluate(expression, environment));
	}

	public Object evaluate(Expression expression, Environment environment) {
		if (expression == null) {
			throw new IllegalArgumentException("Missing expression");
		}
		return switch (expression) {
			// Literals
			case TrueExpression it -> true;
			case FalseExpression it -> false;
			case IntegerLiteralExpression it -> it.getValue();
			case DecimalLiteralExpression it -> Values.normalize(it.getValue());
			case RationalLiteralExpression it -> Values.normalize(
					new BigDecimal(it.getNumerator()).divide(
							new BigDecimal(it.getDenominator()), MathContext.DECIMAL128));
			case EnumerationLiteralExpression it -> it.getReference();
			case ArrayLiteralExpression it -> new ArrayValue(
					evaluateAll(it.getOperands(), environment));
			// References
			case DirectReferenceExpression it -> evaluateReference(it.getDeclaration(), environment);
			case ArrayAccessExpression it -> Values.asArray(
					evaluate(it.getOperand(), environment))
						.get(Values.asIndex(evaluate(it.getIndex(), environment)));
			case FunctionAccessExpression it -> evaluateFunctionAccess(it, environment);
			case IfThenElseExpression it -> evaluateBoolean(it.getCondition(), environment) ?
					evaluate(it.getThen(), environment) : evaluate(it.getElse(), environment);
			// Logic
			case NotExpression it -> !evaluateBoolean(it.getOperand(), environment);
			case AndExpression it -> evaluateAnd(it.getOperands(), environment);
			case OrExpression it -> evaluateOr(it.getOperands(), environment);
			case XorExpression it -> evaluateXor(it.getOperands(), environment);
			case ImplyExpression it -> !evaluateBoolean(it.getLeftOperand(), environment) ||
					evaluateBoolean(it.getRightOperand(), environment);
			// Predicates
			case EqualityExpression it -> Values.areEqual(
					evaluate(it.getLeftOperand(), environment), evaluate(it.getRightOperand(), environment));
			case InequalityExpression it -> !Values.areEqual(
					evaluate(it.getLeftOperand(), environment), evaluate(it.getRightOperand(), environment));
			case LessExpression it -> compare(it.getLeftOperand(), it.getRightOperand(), environment) < 0;
			case LessEqualExpression it -> compare(it.getLeftOperand(), it.getRightOperand(), environment) <= 0;
			case GreaterExpression it -> compare(it.getLeftOperand(), it.getRightOperand(), environment) > 0;
			case GreaterEqualExpression it -> compare(it.getLeftOperand(), it.getRightOperand(), environment) >= 0;
			// Arithmetic
			case AddExpression it -> evaluateAll(it.getOperands(), environment).stream()
					.reduce(Values::add).orElseThrow();
			case MultiplyExpression it -> evaluateAll(it.getOperands(), environment).stream()
					.reduce(Values::multiply).orElseThrow();
			case SubtractExpression it -> Values.subtract(
					evaluate(it.getLeftOperand(), environment), evaluate(it.getRightOperand(), environment));
			case DivideExpression it -> Values.divide(
					evaluate(it.getLeftOperand(), environment), evaluate(it.getRightOperand(), environment));
			case DivExpression it -> Values.euclideanDivide(
					Values.asInteger(evaluate(it.getLeftOperand(), environment)),
					Values.asInteger(evaluate(it.getRightOperand(), environment)));
			case ModExpression it -> Values.euclideanModulo(
					Values.asInteger(evaluate(it.getLeftOperand(), environment)),
					Values.asInteger(evaluate(it.getRightOperand(), environment)));
			case UnaryMinusExpression it -> Values.negate(evaluate(it.getOperand(), environment));
			case UnaryPlusExpression it -> evaluate(it.getOperand(), environment);
			default -> throw new UnsupportedOperationException(
					"Expression not supported by the XSTS interpreter: " + expression.eClass().getName());
		};
	}

	protected List<Object> evaluateAll(List<? extends Expression> expressions, Environment environment) {
		List<Object> values = new ArrayList<Object>(expressions.size());
		for (Expression expression : expressions) {
			values.add(
					evaluate(expression, environment));
		}
		return values;
	}

	protected Object evaluateReference(Declaration declaration, Environment environment) {
		if (environment.isBound(declaration)) {
			return environment.getValue(declaration);
		}
		// Constants and parameters with default values are evaluated on the fly
		if (declaration instanceof ConstantDeclaration constant && constant.getExpression() != null) {
			return evaluate(constant.getExpression(), XstsState.EMPTY);
		}
		if (declaration instanceof ParameterDeclaration parameter && parameter.getExpression() != null) {
			return evaluate(parameter.getExpression(), XstsState.EMPTY);
		}
		throw new IllegalArgumentException("No value for " + declaration.getName());
	}

	protected Object evaluateFunctionAccess(FunctionAccessExpression access, Environment environment) {
		if (access.getOperand() instanceof DirectReferenceExpression reference &&
				reference.getDeclaration() instanceof LambdaDeclaration lambda) {
			List<ParameterDeclaration> parameters = lambda.getParameterDeclarations();
			List<Expression> arguments = access.getArguments();
			Map<Declaration, Object> bindings = new HashMap<Declaration, Object>();
			for (int i = 0; i < parameters.size(); i++) {
				ParameterDeclaration parameter = parameters.get(i);
				Expression argument = (i < arguments.size()) ? arguments.get(i) : parameter.getExpression();
				if (argument == null) {
					throw new IllegalArgumentException("No argument for " + parameter.getName());
				}
				Environment argumentEnvironment = (i < arguments.size()) ? environment : XstsState.EMPTY;
				bindings.put(parameter,
						Values.coerce(evaluate(argument, argumentEnvironment), parameter.getType()));
			}
			Expression body = lambda.getExpression();
			if (body == null) {
				throw new UnsupportedOperationException("Function without a body: " + lambda.getName());
			}
			return evaluate(body, environment.extend(bindings));
		}
		throw new UnsupportedOperationException("Only lambda functions are supported: " + access);
	}

	protected boolean evaluateAnd(List<? extends Expression> operands, Environment environment) {
		for (Expression operand : operands) {
			if (!evaluateBoolean(operand, environment)) {
				return false;
			}
		}
		return true;
	}

	protected boolean evaluateOr(List<? extends Expression> operands, Environment environment) {
		for (Expression operand : operands) {
			if (evaluateBoolean(operand, environment)) {
				return true;
			}
		}
		return false;
	}

	protected boolean evaluateXor(List<? extends Expression> operands, Environment environment) {
		boolean result = false;
		for (Expression operand : operands) {
			result ^= evaluateBoolean(operand, environment);
		}
		return result;
	}

	protected int compare(Expression left, Expression right, Environment environment) {
		return Values.compare(
				evaluate(left, environment), evaluate(right, environment));
	}

	protected BigInteger evaluateInteger(Expression expression, Environment environment) {
		return Values.asInteger(
				evaluate(expression, environment));
	}

}
