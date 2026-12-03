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

/**
 * Serializes types in the type system of Apalache (Snowcat), e.g., for '\* @type: Seq(Int);' annotations.
 * Enumeration literals are mapped to strings and arrays to sequences (that can be indexed by arbitrary expressions).
 */
class ApalacheTypeSerializer {
	// Singleton
	public static final ApalacheTypeSerializer INSTANCE = new ApalacheTypeSerializer
	protected new() {}
	//

	def dispatch String serializeApalacheType(Type type) {
		throw new IllegalArgumentException("Not supported type: " + type)
	}

	def dispatch String serializeApalacheType(TypeReference type) '''«type.reference.type.serializeApalacheType»'''

	def dispatch String serializeApalacheType(BooleanTypeDefinition type) '''Bool'''

	def dispatch String serializeApalacheType(IntegerTypeDefinition type) '''Int'''

	def dispatch String serializeApalacheType(SubrangeTypeDefinition type) '''Int'''

	def dispatch String serializeApalacheType(EnumerationTypeDefinition type) '''Str'''

	def dispatch String serializeApalacheType(ArrayTypeDefinition type) '''Seq(«type.elementType.serializeApalacheType»)'''

}
