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
package hu.bme.mit.gamma.tla.verification

import hu.bme.mit.gamma.querygenerator.serializer.TlaPropertySerializer
import hu.bme.mit.gamma.verification.util.AbstractVerification

class TlaVerification extends AbstractVerification {
	// Singleton
	public static final TlaVerification INSTANCE = new TlaVerification
	protected new() {}
	//

	override protected getTraceabilityFileName(String fileName) {
		return fileName.unfoldedPackageFileName
	}

	protected override createVerifier(Long timeout) {
		return new TlaVerifier(timeout)
	}

	override getDefaultArguments() {
		return #[
			TlaVerifier.DEFAULT_ARGUMENTS // Breadth-first search: shortest counterexamples
		]
	}

	// TLC command line arguments, e.g., "-workers auto", "-dfid 10", "-depth 100", "-fp 1"
	override protected getArgumentPattern() {
		return "(\\s*-[A-Za-z]+(\\s+[A-Za-z0-9_.=,]+)?)*\\s*"
	}

	override protected createPropertySerializer() {
		return TlaPropertySerializer.INSTANCE
	}

	override getBackendName() {
		return "TLC" // Must be parsable by GenmodelDerivedFeatures.getAnalysisLanguage
	}

}
