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
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.eclipse.emf.ecore.EObject;

import hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures;
import hu.bme.mit.gamma.expression.model.ArrayLiteralExpression;
import hu.bme.mit.gamma.expression.model.BooleanTypeDefinition;
import hu.bme.mit.gamma.expression.model.DecimalLiteralExpression;
import hu.bme.mit.gamma.expression.model.DecimalTypeDefinition;
import hu.bme.mit.gamma.expression.model.Declaration;
import hu.bme.mit.gamma.expression.model.ValueBoundVariableDeclarationAnnotation;
import hu.bme.mit.gamma.expression.model.VariableDeclaration;
import hu.bme.mit.gamma.expression.model.VariableDeclarationAnnotation;
import hu.bme.mit.gamma.expression.model.EnumerationLiteralDefinition;
import hu.bme.mit.gamma.expression.model.EnumerationLiteralExpression;
import hu.bme.mit.gamma.expression.model.EnumerationTypeDefinition;
import hu.bme.mit.gamma.expression.model.Expression;
import hu.bme.mit.gamma.expression.model.ExpressionModelFactory;
import hu.bme.mit.gamma.expression.model.IntegerLiteralExpression;
import hu.bme.mit.gamma.expression.model.IntegerTypeDefinition;
import hu.bme.mit.gamma.expression.model.RationalTypeDefinition;
import hu.bme.mit.gamma.expression.model.SubrangeTypeDefinition;
import hu.bme.mit.gamma.expression.model.Type;
import hu.bme.mit.gamma.expression.model.TypeDeclaration;
import hu.bme.mit.gamma.expression.model.TypeDefinition;
import hu.bme.mit.gamma.expression.model.TypeReference;

/**
 * Value handling of the XSTS interpreter.
 * <p>
 * Values are represented as {@link Boolean}, {@link BigInteger} (integers), {@link BigDecimal}
 * (decimals and rationals), {@link EnumerationLiteralDefinition} (enumeration literals) and
 * {@link ArrayValue} (arrays). Integer division and modulo follow the Euclidean (SMT-LIB)
 * semantics, as in the verification back-ends.
 */
public final class Values {

	/** Subrange types with at most this many values are offered as a finite domain. */
	public static final int MAX_FINITE_DOMAIN_SIZE = 256;

	private static final MathContext DECIMAL_CONTEXT = MathContext.DECIMAL128;
	private static final ExpressionModelFactory factory = ExpressionModelFactory.eINSTANCE;

	private Values() {}

	// Type checks and conversions

	public static boolean isNumber(Object value) {
		return value instanceof BigInteger || value instanceof BigDecimal;
	}

	public static boolean asBoolean(Object value) {
		if (value instanceof Boolean bool) {
			return bool;
		}
		throw new IllegalArgumentException("Not a Boolean value: " + toString(value));
	}

	public static BigInteger asInteger(Object value) {
		if (value instanceof BigInteger integer) {
			return integer;
		}
		if (value instanceof BigDecimal decimal) {
			try {
				return decimal.toBigIntegerExact();
			} catch (ArithmeticException e) {
				// Handled below
			}
		}
		throw new IllegalArgumentException("Not an integer value: " + toString(value));
	}

	public static int asIndex(Object value) {
		return asInteger(value).intValueExact();
	}

	public static BigDecimal asDecimal(Object value) {
		if (value instanceof BigDecimal decimal) {
			return decimal;
		}
		if (value instanceof BigInteger integer) {
			return new BigDecimal(integer);
		}
		throw new IllegalArgumentException("Not a numeric value: " + toString(value));
	}

	public static ArrayValue asArray(Object value) {
		if (value instanceof ArrayValue array) {
			return array;
		}
		throw new IllegalArgumentException("Not an array value: " + toString(value));
	}

	public static BigDecimal normalize(BigDecimal decimal) {
		return decimal.signum() == 0 ? BigDecimal.ZERO : decimal.stripTrailingZeros();
	}

	/**
	 * Converts a value to the representation expected by the given type, e.g., integers assigned
	 * to decimal variables become decimals.
	 */
	public static Object coerce(Object value, Type type) {
		TypeDefinition typeDefinition = ExpressionModelDerivedFeatures.getTypeDefinition(type);
		if (typeDefinition instanceof DecimalTypeDefinition ||
				typeDefinition instanceof RationalTypeDefinition) {
			if (isNumber(value)) {
				return normalize(asDecimal(value));
			}
		}
		else if (typeDefinition instanceof IntegerTypeDefinition ||
				typeDefinition instanceof SubrangeTypeDefinition) {
			if (isNumber(value)) {
				return asInteger(value);
			}
		}
		return value;
	}

	// Equality and comparison

	public static boolean areEqual(Object left, Object right) {
		if (isNumber(left) && isNumber(right)) {
			return compare(left, right) == 0;
		}
		return Objects.equals(left, right);
	}

	public static int hashCodeOf(Object value) {
		if (isNumber(value)) {
			return normalize(asDecimal(value)).hashCode();
		}
		return Objects.hashCode(value);
	}

	public static int compare(Object left, Object right) {
		if (left instanceof BigInteger leftInteger && right instanceof BigInteger rightInteger) {
			return leftInteger.compareTo(rightInteger);
		}
		return asDecimal(left).compareTo(asDecimal(right));
	}

	// Arithmetic

	public static Object add(Object left, Object right) {
		if (left instanceof BigInteger leftInteger && right instanceof BigInteger rightInteger) {
			return leftInteger.add(rightInteger);
		}
		return normalize(asDecimal(left).add(asDecimal(right)));
	}

	public static Object subtract(Object left, Object right) {
		if (left instanceof BigInteger leftInteger && right instanceof BigInteger rightInteger) {
			return leftInteger.subtract(rightInteger);
		}
		return normalize(asDecimal(left).subtract(asDecimal(right)));
	}

	public static Object multiply(Object left, Object right) {
		if (left instanceof BigInteger leftInteger && right instanceof BigInteger rightInteger) {
			return leftInteger.multiply(rightInteger);
		}
		return normalize(asDecimal(left).multiply(asDecimal(right)));
	}

	/** Integer operands: Euclidean division; otherwise decimal division. */
	public static Object divide(Object left, Object right) {
		if (left instanceof BigInteger leftInteger && right instanceof BigInteger rightInteger) {
			return euclideanDivide(leftInteger, rightInteger);
		}
		BigDecimal divisor = asDecimal(right);
		if (divisor.signum() == 0) {
			throw new ArithmeticException("Division by zero");
		}
		return normalize(asDecimal(left).divide(divisor, DECIMAL_CONTEXT));
	}

	public static BigInteger euclideanDivide(BigInteger left, BigInteger right) {
		BigInteger[] quotientAndRemainder = left.divideAndRemainder(right);
		BigInteger quotient = quotientAndRemainder[0];
		if (quotientAndRemainder[1].signum() < 0) {
			// The remainder must be non-negative
			quotient = (right.signum() > 0) ? quotient.subtract(BigInteger.ONE) : quotient.add(BigInteger.ONE);
		}
		return quotient;
	}

	public static BigInteger euclideanModulo(BigInteger left, BigInteger right) {
		BigInteger remainder = left.mod(right.abs());
		return remainder;
	}

	public static Object negate(Object value) {
		if (value instanceof BigInteger integer) {
			return integer.negate();
		}
		return normalize(asDecimal(value).negate());
	}

	// Domains

	/**
	 * Returns the values of the given type if it is finite and small enough to offer as options;
	 * an empty optional otherwise (e.g., unbounded integers and arrays).
	 */
	public static Optional<List<Object>> getFiniteDomain(Type type, ExpressionInterpreter evaluator) {
		TypeDefinition typeDefinition = ExpressionModelDerivedFeatures.getTypeDefinition(type);
		if (typeDefinition instanceof BooleanTypeDefinition) {
			return Optional.of(List.of(false, true));
		}
		if (typeDefinition instanceof EnumerationTypeDefinition enumeration) {
			return Optional.of(List.copyOf(enumeration.getLiterals()));
		}
		if (typeDefinition instanceof SubrangeTypeDefinition subrange) {
			try {
				BigInteger lower = asInteger(evaluator.evaluate(subrange.getLowerBound(), XstsState.EMPTY));
				BigInteger upper = asInteger(evaluator.evaluate(subrange.getUpperBound(), XstsState.EMPTY));
				BigInteger size = upper.subtract(lower).add(BigInteger.ONE);
				if (size.signum() > 0 && size.compareTo(BigInteger.valueOf(MAX_FINITE_DOMAIN_SIZE)) <= 0) {
					List<Object> values = new ArrayList<Object>();
					for (BigInteger i = lower; i.compareTo(upper) <= 0; i = i.add(BigInteger.ONE)) {
						values.add(i);
					}
					return Optional.of(values);
				}
			} catch (RuntimeException e) {
				// Bounds that cannot be evaluated statically: treated as unbounded
			}
		}
		return Optional.empty();
	}

	public static boolean isIntegerType(Type type) {
		TypeDefinition typeDefinition = ExpressionModelDerivedFeatures.getTypeDefinition(type);
		return typeDefinition instanceof IntegerTypeDefinition ||
				typeDefinition instanceof SubrangeTypeDefinition;
	}

	public static boolean isNumericType(Type type) {
		TypeDefinition typeDefinition = ExpressionModelDerivedFeatures.getTypeDefinition(type);
		return isIntegerType(type) || typeDefinition instanceof DecimalTypeDefinition ||
				typeDefinition instanceof RationalTypeDefinition;
	}

	/**
	 * Returns the known inclusive bounds {lower, upper} of an integer value from its subrange type
	 * and from the value bound annotation of its variable; an element is null if it is unbounded.
	 */
	public static BigInteger[] getIntegerBounds(Declaration variable, Type type,
			ExpressionInterpreter evaluator) {
		BigInteger[] bounds = new BigInteger[2];
		TypeDefinition typeDefinition = ExpressionModelDerivedFeatures.getTypeDefinition(type);
		if (typeDefinition instanceof SubrangeTypeDefinition subrange) {
			restrictBounds(bounds, subrange.getLowerBound(), subrange.getUpperBound(), evaluator);
		}
		if (variable instanceof VariableDeclaration variableDeclaration &&
				variableDeclaration.getType() == type) {
			for (VariableDeclarationAnnotation annotation : variableDeclaration.getAnnotations()) {
				if (annotation instanceof ValueBoundVariableDeclarationAnnotation valueBound) {
					restrictBounds(bounds, valueBound.getLowerBound(), valueBound.getUpperBound(), evaluator);
				}
			}
		}
		return bounds;
	}

	private static void restrictBounds(BigInteger[] bounds, Expression lower, Expression upper,
			ExpressionInterpreter evaluator) {
		BigInteger lowerValue = evaluateBound(lower, evaluator);
		if (lowerValue != null && (bounds[0] == null || bounds[0].compareTo(lowerValue) < 0)) {
			bounds[0] = lowerValue;
		}
		BigInteger upperValue = evaluateBound(upper, evaluator);
		if (upperValue != null && (bounds[1] == null || upperValue.compareTo(bounds[1]) < 0)) {
			bounds[1] = upperValue;
		}
	}

	private static BigInteger evaluateBound(Expression bound, ExpressionInterpreter evaluator) {
		if (bound == null) {
			return null;
		}
		try {
			return asInteger(evaluator.evaluate(bound, XstsState.EMPTY));
		} catch (RuntimeException e) {
			return null; // E.g., infinity
		}
	}

	// Expressions

	/**
	 * Creates a literal expression representing the given value.
	 */
	public static Expression toExpression(Object value) {
		if (value instanceof Boolean bool) {
			return bool ? factory.createTrueExpression() : factory.createFalseExpression();
		}
		if (value instanceof BigInteger integer) {
			IntegerLiteralExpression literal = factory.createIntegerLiteralExpression();
			literal.setValue(integer);
			return literal;
		}
		if (value instanceof BigDecimal decimal) {
			DecimalLiteralExpression literal = factory.createDecimalLiteralExpression();
			literal.setValue(decimal);
			return literal;
		}
		if (value instanceof EnumerationLiteralDefinition enumerationLiteral) {
			EnumerationLiteralExpression literal = factory.createEnumerationLiteralExpression();
			literal.setReference(enumerationLiteral);
			EObject enumeration = enumerationLiteral.eContainer();
			if (enumeration != null && enumeration.eContainer() instanceof TypeDeclaration typeDeclaration) {
				TypeReference typeReference = factory.createTypeReference();
				typeReference.setReference(typeDeclaration);
				literal.setTypeReference(typeReference);
			}
			return literal;
		}
		if (value instanceof ArrayValue array) {
			ArrayLiteralExpression literal = factory.createArrayLiteralExpression();
			for (Object element : array.elements()) {
				literal.getOperands().add(toExpression(element));
			}
			return literal;
		}
		throw new IllegalArgumentException("Not a value: " + value);
	}

	public static String toString(Object value) {
		if (value instanceof EnumerationLiteralDefinition literal) {
			return literal.getName();
		}
		if (value instanceof BigDecimal decimal) {
			return decimal.toPlainString();
		}
		return String.valueOf(value);
	}

}
