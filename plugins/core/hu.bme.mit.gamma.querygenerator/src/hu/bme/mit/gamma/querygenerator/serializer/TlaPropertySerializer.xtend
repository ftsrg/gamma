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
package hu.bme.mit.gamma.querygenerator.serializer

import hu.bme.mit.gamma.property.model.AtomicFormula
import hu.bme.mit.gamma.property.model.BinaryOperandLogicalPathFormula
import hu.bme.mit.gamma.property.model.BinaryOperandPathFormula
import hu.bme.mit.gamma.property.model.BinaryPathOperator
import hu.bme.mit.gamma.property.model.QuantifiedFormula
import hu.bme.mit.gamma.property.model.StateFormula
import hu.bme.mit.gamma.property.model.UnaryLogicalOperator
import hu.bme.mit.gamma.property.model.UnaryOperandLogicalPathFormula
import hu.bme.mit.gamma.property.model.UnaryOperandPathFormula
import hu.bme.mit.gamma.property.model.UnaryPathOperator

import static com.google.common.base.Preconditions.checkArgument

/**
 * Serializes LTL properties into TLA+ temporal formulas.
 * The (single, outermost) path quantifier is kept as a prefix ("A f" or "E f"),
 * which is handled by the TLC verifier (E f is checked as ~A~f).
 * TLA+ is stuttering-insensitive: the next (X) operator is not supported.
 */
class TlaPropertySerializer extends ThetaPropertySerializer {
	// Singleton
	public static final TlaPropertySerializer INSTANCE = new TlaPropertySerializer
	protected new() {
		super.serializer = new TlaPropertyExpressionSerializer(TlaReferenceSerializer.INSTANCE)
	}
	//


	override serialize(StateFormula formula) {
		checkArgument(formula.isValidFormula, "Not supported property for TLA+: " + formula)
		val serializedFormula = formula.serializeFormula
		return serializedFormula
	}

	protected override isValidFormula(StateFormula formula) {
		val quantifiedFormulas = formula.getSelfAndAllContentsOfType(QuantifiedFormula)
		if (quantifiedFormulas.size > 1) {
			return false // Only LTL properties are supported
		}
		if (!quantifiedFormulas.empty && !(formula instanceof QuantifiedFormula)) {
			return false // The quantifier must be the outermost element
		}
		if (formula.getSelfAndAllContentsOfType(BinaryOperandPathFormula).size > 0) {
			return false // U, R, W, B are not supported
		}
		if (formula.getSelfAndAllContentsOfType(UnaryOperandPathFormula).exists[
				it.operator != UnaryPathOperator.FUTURE && it.operator != UnaryPathOperator.GLOBAL]) {
			return false // X is not supported
		}
		return true
	}

	//

	protected override dispatch String serializeFormula(AtomicFormula formula) {
		return '''(«formula.expression.serialize»)'''
	}

	protected override dispatch String serializeFormula(QuantifiedFormula formula) {
		val quantifier = formula.quantifier
		val pathFormula = formula.formula
		return '''«quantifier.transform» «pathFormula.serializeFormula»'''
	}

	protected override dispatch String serializeFormula(UnaryOperandPathFormula formula) {
		val operator = formula.operator
		val operand = formula.operand
		return '''«operator.transform»(«operand.serializeFormula»)'''
	}

	protected override dispatch String serializeFormula(UnaryOperandLogicalPathFormula formula) {
		val operator = formula.operator
		val operand = formula.operand
		return '''«operator.transform»(«operand.serializeFormula»)'''
	}

	protected override dispatch String serializeFormula(BinaryOperandPathFormula formula) {
		throw new IllegalArgumentException("Not supported operator: " + formula.operator)
	}

	protected override dispatch String serializeFormula(BinaryOperandLogicalPathFormula formula) {
		val operator = formula.operator
		val leftOperand = formula.leftOperand.serializeFormula
		val rightOperand = formula.rightOperand.serializeFormula
		return switch (operator) {
			case AND: {
				'''((«leftOperand») /\ («rightOperand»))'''
			}
			case IMPLY: {
				'''((«leftOperand») => («rightOperand»))'''
			}
			case OR: {
				'''((«leftOperand») \/ («rightOperand»))'''
			}
			case XOR: {
				'''((«leftOperand») # («rightOperand»))'''
			}
			default:
				throw new IllegalArgumentException("Not supported operator: " + operator)
		}
	}

	//

	protected override String transform(UnaryPathOperator operator) {
		switch (operator) {
			case FUTURE: {
				return '''<>'''
			}
			case GLOBAL: {
				return '''[]'''
			}
			default:
				throw new IllegalArgumentException("Not supported operator: " + operator)
		}
	}

	protected override String transform(UnaryLogicalOperator operator) {
		switch (operator) {
			case NOT: {
				return '''~'''
			}
			default:
				throw new IllegalArgumentException("Not supported operator: " + operator)
		}
	}

	protected override String transform(BinaryPathOperator operator) {
		throw new IllegalArgumentException("Not supported operator: " + operator)
	}

}
