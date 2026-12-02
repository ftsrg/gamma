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

import hu.bme.mit.gamma.expression.model.AndExpression
import hu.bme.mit.gamma.expression.model.ArrayAccessExpression
import hu.bme.mit.gamma.expression.model.ArrayLiteralExpression
import hu.bme.mit.gamma.expression.model.DivExpression
import hu.bme.mit.gamma.expression.model.DivideExpression
import hu.bme.mit.gamma.expression.model.EnumerationLiteralExpression
import hu.bme.mit.gamma.expression.model.EqualityExpression
import hu.bme.mit.gamma.expression.model.Expression
import hu.bme.mit.gamma.expression.model.FalseExpression
import hu.bme.mit.gamma.expression.model.IfThenElseExpression
import hu.bme.mit.gamma.expression.model.ImplyExpression
import hu.bme.mit.gamma.expression.model.InequalityExpression
import hu.bme.mit.gamma.expression.model.IntegerLiteralExpression
import hu.bme.mit.gamma.expression.model.LessEqualExpression
import hu.bme.mit.gamma.expression.model.ModExpression
import hu.bme.mit.gamma.expression.model.NotExpression
import hu.bme.mit.gamma.expression.model.OrExpression
import hu.bme.mit.gamma.expression.model.TrueExpression
import hu.bme.mit.gamma.expression.model.UnaryPlusExpression
import hu.bme.mit.gamma.expression.model.XorExpression
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceQueueSizeExpression

import static hu.bme.mit.gamma.xsts.transformation.util.QueueNamings.*

import static extension hu.bme.mit.gamma.xsts.tla.transformation.util.Namings.*

class TlaPropertyExpressionSerializer extends ThetaPropertyExpressionSerializer {

	new(AbstractReferenceSerializer referenceSerializer) {
		super(referenceSerializer)
	}

	override String serialize(Expression expression) {
		return super.serialize(expression)
	}

	// Enumeration literals are mapped to TLA+ strings
	override String _serialize(EnumerationLiteralExpression expression) '''«expression.reference.customizeEnumLiteralName»'''

	override String _serialize(TrueExpression expression) '''TRUE'''

	override String _serialize(FalseExpression expression) '''FALSE'''

	override String _serialize(NotExpression expression) '''(~(«expression.operand.serialize»))'''

	override String _serialize(OrExpression expression) '''(«FOR operand : expression.operands SEPARATOR ' \\/ '»(«operand.serialize»)«ENDFOR»)'''

	override String _serialize(XorExpression expression) {
		// '#' is not associative in TLA+, so the operands are nested explicitly
		val operands = expression.operands
		var xor = '''(«operands.head.serialize»)'''
		for (operand : operands.tail) {
			xor = '''(«xor» # («operand.serialize»))'''
		}
		return xor
	}

	override String _serialize(AndExpression expression) '''(«FOR operand : expression.operands SEPARATOR ' /\\ '»(«operand.serialize»)«ENDFOR»)'''

	override String _serialize(ImplyExpression expression) '''((«expression.leftOperand.serialize») => («expression.rightOperand.serialize»))'''

	override String _serialize(EqualityExpression expression) '''(«expression.leftOperand.serialize» = «expression.rightOperand.serialize»)'''

	override String _serialize(InequalityExpression expression) '''(«expression.leftOperand.serialize» # «expression.rightOperand.serialize»)'''

	override String _serialize(LessEqualExpression expression) '''(«expression.leftOperand.serialize» =< «expression.rightOperand.serialize»)'''

	override String _serialize(DivideExpression expression) '''(«expression.leftOperand.serialize» \div «expression.rightOperand.serialize»)'''

	override String _serialize(DivExpression expression) '''(«expression.leftOperand.serialize» \div «expression.rightOperand.serialize»)'''

	override String _serialize(ModExpression expression) '''(«expression.leftOperand.serialize» % «expression.rightOperand.serialize»)'''

	override String _serialize(UnaryPlusExpression expression) '''(«expression.operand.serialize»)'''

	override String _serialize(IfThenElseExpression expression) '''(IF «expression.condition.serialize» THEN «expression.then.serialize» ELSE «expression.^else.serialize»)'''

	// Arrays are mapped to tuples (indexed from 1)

	override String _serialize(ArrayAccessExpression expression) {
		val index = expression.index
		val serializedIndex = (index instanceof IntegerLiteralExpression) ?
				index.value.intValue.tlaIndex.toString : '''(«index.serialize») + 1'''
		return '''«expression.operand.serialize»[«serializedIndex»]'''
	}

	override String _serialize(ArrayLiteralExpression expression) '''<<«FOR operand : expression.operands SEPARATOR ', '»«operand.serialize»«ENDFOR»>>'''

	// Unique - do not delete!

	protected override get1CapacityQueueEmptyExpression(ComponentInstanceQueueSizeExpression expression) {
		val instance = expression.instance
		val queue = expression.queue
		val queueName = queue.getId(instance)
		return '''«queueName» = «emptyLiteralName.customizeEnumLiteralName»'''
				.createOpaqueExpression
	}

}
