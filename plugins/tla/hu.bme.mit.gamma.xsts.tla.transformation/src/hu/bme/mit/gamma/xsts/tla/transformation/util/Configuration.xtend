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
package hu.bme.mit.gamma.xsts.tla.transformation.util

class Configuration {

	// Weak fairness on Next: needed for liveness (e.g., <>p) properties, as TLA+ specifications are stuttering-insensitive
	public static final boolean ADD_WEAK_FAIRNESS = true

}
