/********************************************************************************
 * Copyright (c) 2018-2020 Contributors to the Gamma project
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * SPDX-License-Identifier: EPL-1.0
 ********************************************************************************/
package hu.bme.mit.gamma.statechart.phase.transformation

import hu.bme.mit.gamma.expression.model.NamedElement
import hu.bme.mit.gamma.statechart.composite.ComponentInstance
import hu.bme.mit.gamma.statechart.phase.History

class Namings {
	
	/**
	 * Returns the name of the entry state of the inlined regions, which is suffixed with the name of the instance
	 * (see {@link #getName(NamedElement, ComponentInstance)}) together with the other inlined state nodes.
	 */
	static def getEntryStateName(History history) {
		switch (history) {
			case NO_HISTORY: {
				return "Init"
			}
			case SHALLOW_HISTORY : {
				return "ShallowHistoryInit"
			}
			case DEEP_HISTORY : {
				return "DeepHistoryInit"
			}
			default:
				throw new IllegalArgumentException("Not known history: " + history)
		}
	}
	
	static def getName(NamedElement element, ComponentInstance instance) {
		return element.getName + "Of" + instance.name
	}
	
}