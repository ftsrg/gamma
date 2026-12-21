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

import hu.bme.mit.gamma.xsts.model.AssertAction;

/**
 * The outcome of executing an XSTS action.
 *
 * @param status whether the execution completed or got blocked by an assumption
 * @param state the state after the execution (global variables only); the input state if blocked
 * @param failedAssertions the assert actions whose assertion did not hold during the execution
 * @param message a diagnostic message for blocked executions, otherwise null
 */
public record ExecutionResult(Status status, XstsState state,
		List<AssertAction> failedAssertions, String message) {

	public enum Status {
		/** The action completed. */
		COMPLETED,
		/** No execution path satisfies the assumptions (e.g., no transition is enabled). */
		BLOCKED
	}

	public ExecutionResult {
		failedAssertions = List.copyOf(failedAssertions);
	}

	public boolean isCompleted() {
		return status == Status.COMPLETED;
	}

	public boolean isBlocked() {
		return status == Status.BLOCKED;
	}

}
