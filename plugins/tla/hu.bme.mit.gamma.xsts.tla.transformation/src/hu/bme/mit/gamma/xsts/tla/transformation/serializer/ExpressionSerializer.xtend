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

import hu.bme.mit.gamma.expression.model.AndExpression
import hu.bme.mit.gamma.expression.model.ArrayAccessExpression
import hu.bme.mit.gamma.expression.model.ArrayLiteralExpression
import hu.bme.mit.gamma.expression.model.Declaration
import hu.bme.mit.gamma.expression.model.DecimalLiteralExpression
import hu.bme.mit.gamma.expression.model.DirectReferenceExpression
import hu.bme.mit.gamma.expression.model.DivExpression
import hu.bme.mit.gamma.expression.model.DivideExpression
import hu.bme.mit.gamma.expression.model.EnumerationLiteralExpression
import hu.bme.mit.gamma.expression.model.EqualityExpression
import hu.bme.mit.gamma.expression.model.ExistsExpression
import hu.bme.mit.gamma.expression.model.Expression
import hu.bme.mit.gamma.expression.model.FalseExpression
import hu.bme.mit.gamma.expression.model.ForallExpression
import hu.bme.mit.gamma.expression.model.IfThenElseExpression
import hu.bme.mit.gamma.expression.model.ImplyExpression
import hu.bme.mit.gamma.expression.model.InequalityExpression
import hu.bme.mit.gamma.expression.model.IntegerLiteralExpression
import hu.bme.mit.gamma.expression.model.IntegerRangeLiteralExpression
import hu.bme.mit.gamma.expression.model.LessEqualExpression
import hu.bme.mit.gamma.expression.model.ModExpression
import hu.bme.mit.gamma.expression.model.NotExpression
import hu.bme.mit.gamma.expression.model.OpaqueExpression
import hu.bme.mit.gamma.expression.model.OrExpression
import hu.bme.mit.gamma.expression.model.RationalLiteralExpression
import hu.bme.mit.gamma.expression.model.RecordAccessExpression
import hu.bme.mit.gamma.expression.model.RecordLiteralExpression
import hu.bme.mit.gamma.expression.model.SelectExpression
import hu.bme.mit.gamma.expression.model.TrueExpression
import hu.bme.mit.gamma.expression.model.TupleLiteralExpression
import hu.bme.mit.gamma.expression.model.UnaryPlusExpression
import hu.bme.mit.gamma.expression.model.VariableDeclaration
import hu.bme.mit.gamma.expression.model.XorExpression
import java.util.Map

import static extension hu.bme.mit.gamma.xsts.tla.transformation.util.Namings.*

class ExpressionSerializer extends hu.bme.mit.gamma.expression.util.ExpressionSerializer {
	// Singleton
	public static final ExpressionSerializer INSTANCE = new ExpressionSerializer
	protected new() {}
	//

	// Variables are fields of the record (see ModelSerializer) that is bound to this name
	protected String recordName = null
	// Local variables are renamed as TLA+ does not support shadowing
	protected final Map<Declaration, String> names = newHashMap

	//

	def String serialize(Expression expression, String recordName) {
		val previousRecordName = this.recordName
		try {
			this.recordName = recordName
			return expression.serialize
		} finally {
			this.recordName = previousRecordName
		}
	}

	def void registerName(Declaration declaration, String name) {
		names.put(declaration, name)
	}

	def void clearNames() {
		names.clear
	}

	def String serializeName(Declaration declaration) {
		val name = names.get(declaration)
		if (name !== null) {
			return name
		}
		return declaration.name.customizeName
	}

	//

	override String serialize(Expression expression) {
		return super.serialize(expression)
	}

	override String _serialize(DirectReferenceExpression expression) {
		val declaration = expression.declaration
		val name = declaration.serializeName
		if (declaration instanceof VariableDeclaration && recordName !== null) {
			return '''«recordName».«name»'''
		}
		return name
	}

	override String _serialize(EnumerationLiteralExpression expression) '''«expression.reference.customizeEnumLiteralName»'''

	override String _serialize(TrueExpression expression) '''TRUE'''

	override String _serialize(FalseExpression expression) '''FALSE'''

	override String _serialize(OpaqueExpression expression) '''«expression.expression»'''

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

	// Note that TLA+ % always returns a non-negative value
	override String _serialize(ModExpression expression) '''(«expression.leftOperand.serialize» % «expression.rightOperand.serialize»)'''

	override String _serialize(UnaryPlusExpression expression) '''(«expression.operand.serialize»)'''

	override String _serialize(IfThenElseExpression expression) '''(IF «expression.condition.serialize» THEN «expression.then.serialize» ELSE «expression.^else.serialize»)'''

	override String _serialize(IntegerRangeLiteralExpression expression) {
		val left = expression.leftInclusive ? expression.leftOperand.serialize : '''(«expression.leftOperand.serialize» + 1)'''
		val right = expression.rightInclusive ? expression.rightOperand.serialize : '''(«expression.rightOperand.serialize» - 1)'''
		return '''(«left»..«right»)'''
	}

	// Arrays are mapped to tuples (indexed from 1)

	override String _serialize(ArrayAccessExpression expression) '''«expression.operand.serialize»[«expression.index.serializeIndex»]'''

	def String serializeIndex(Expression index, String recordName) {
		val previousRecordName = this.recordName
		try {
			this.recordName = recordName
			return index.serializeIndex
		} finally {
			this.recordName = previousRecordName
		}
	}

	def String serializeIndex(Expression index) {
		if (index instanceof IntegerLiteralExpression) {
			return index.value.intValue.tlaIndex.toString
		}
		return '''(«index.serialize») + 1'''
	}

	override String _serialize(ArrayLiteralExpression expression) '''<<«FOR operand : expression.operands SEPARATOR ', '»«operand.serialize»«ENDFOR»>>'''

	// Not supported elements: XSTS does not contain complex types and TLC does not support real numbers

	override String _serialize(DecimalLiteralExpression expression) {
		throw new IllegalArgumentException("TLC does not support decimal numbers: " + expression.value)
	}

	override String _serialize(RationalLiteralExpression expression) {
		throw new IllegalArgumentException("TLC does not support rational numbers: " + expression)
	}

	override String _serialize(RecordAccessExpression expression) {
		throw new IllegalArgumentException("Not supported expression: " + expression)
	}

	override String _serialize(RecordLiteralExpression expression) {
		throw new IllegalArgumentException("Not supported expression: " + expression)
	}

	override String _serialize(TupleLiteralExpression expression) {
		throw new IllegalArgumentException("Not supported expression: " + expression)
	}

	override String _serialize(SelectExpression expression) {
		throw new IllegalArgumentException("Not supported expression: " + expression)
	}

	override String _serialize(ForallExpression expression) {
		throw new IllegalArgumentException("Not supported expression: " + expression)
	}

	override String _serialize(ExistsExpression expression) {
		throw new IllegalArgumentException("Not supported expression: " + expression)
	}

}
