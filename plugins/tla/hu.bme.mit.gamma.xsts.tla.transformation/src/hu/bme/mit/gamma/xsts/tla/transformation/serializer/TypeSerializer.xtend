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
import hu.bme.mit.gamma.expression.model.BooleanTypeDefinition
import hu.bme.mit.gamma.expression.model.EnumerationTypeDefinition
import hu.bme.mit.gamma.expression.model.IntegerTypeDefinition
import hu.bme.mit.gamma.expression.model.SubrangeTypeDefinition
import hu.bme.mit.gamma.expression.model.Type
import hu.bme.mit.gamma.expression.model.TypeReference
import hu.bme.mit.gamma.expression.util.ExpressionEvaluator

import static extension hu.bme.mit.gamma.xsts.tla.transformation.util.Namings.*

class TypeSerializer {
	// Singleton
	public static final TypeSerializer INSTANCE = new TypeSerializer
	protected new() {}
	//
	protected final extension ExpressionEvaluator expressionEvaluator = ExpressionEvaluator.INSTANCE

	// TLA+ is untyped: types are serialized as sets (e.g., for TypeOK-like comments)

	def dispatch String serializeType(Type type) {
		throw new IllegalArgumentException("Not supported type: " + type)
	}

	def dispatch String serializeType(TypeReference type) '''«type.reference.type.serializeType»'''

	def dispatch String serializeType(BooleanTypeDefinition type) '''BOOLEAN'''

	def dispatch String serializeType(IntegerTypeDefinition type) '''Int'''

	def dispatch String serializeType(SubrangeTypeDefinition type) '''(«type.lowerBound.evaluate»..«type.upperBound.evaluate»)'''

	def dispatch String serializeType(EnumerationTypeDefinition type) '''{«FOR literal : type.literals SEPARATOR ', '»«literal.customizeEnumLiteralName»«ENDFOR»}'''

	def dispatch String serializeType(ArrayTypeDefinition type) '''[1..«type.size.evaluate» -> «type.elementType.serializeType»]'''

}
