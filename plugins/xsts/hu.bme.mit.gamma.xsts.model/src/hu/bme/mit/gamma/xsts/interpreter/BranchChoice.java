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

import java.util.List;

import org.eclipse.emf.ecore.EObject;

import hu.bme.mit.gamma.xsts.model.Action;

/**
 * A nondeterministic choice between branches. Only the enabled branches (those that can complete
 * the current execution) are offered, and only if there are at least two of them.
 *
 * @param source the {@link hu.bme.mit.gamma.xsts.model.NonDeterministicAction} or, for the
 * choice between the transitions of an XSTS, the {@link hu.bme.mit.gamma.xsts.model.XSTS}
 * @param options the enabled branches, in model order
 * @param state the state at the choice point (read-only)
 */
public record BranchChoice(EObject source, List<Action> options, XstsState state) {

	public BranchChoice {
		options = List.copyOf(options);
	}

}
