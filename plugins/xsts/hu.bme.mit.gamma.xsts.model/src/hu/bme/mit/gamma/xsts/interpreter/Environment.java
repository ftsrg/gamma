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

import java.util.Map;

import hu.bme.mit.gamma.expression.model.Declaration;

/**
 * Binds declarations to values during expression evaluation.
 */
public interface Environment {

	boolean isBound(Declaration declaration);

	Object getValue(Declaration declaration);

	/**
	 * Returns an environment in which the given bindings (e.g., function parameters) hide the
	 * bindings of this environment.
	 */
	default Environment extend(Map<? extends Declaration, ?> bindings) {
		Environment parent = this;
		return new Environment() {
			@Override
			public boolean isBound(Declaration declaration) {
				return bindings.containsKey(declaration) || parent.isBound(declaration);
			}

			@Override
			public Object getValue(Declaration declaration) {
				if (bindings.containsKey(declaration)) {
					return bindings.get(declaration);
				}
				return parent.getValue(declaration);
			}
		};
	}

}
