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

import hu.bme.mit.gamma.xsts.model.Action;

/**
 * Resolves the nondeterminism of an XSTS execution. How a decision is made (asking the user,
 * random values, replaying recorded decisions, etc.) is up to the implementations.
 * <p>
 * The interpreter only calls a resolver when there is a real choice: forced decisions (a single
 * enabled branch or a single acceptable value) are taken without asking.
 */
public interface ChoiceResolver {

	/**
	 * @return one of {@link BranchChoice#options()}
	 */
	Action chooseBranch(BranchChoice choice);

	/**
	 * @return one of {@link ValueChoice#options()} if the choice is bounded, otherwise any value of
	 * {@link ValueChoice#type()} in the representation described in {@link Values}
	 */
	Object chooseValue(ValueChoice choice);

}
