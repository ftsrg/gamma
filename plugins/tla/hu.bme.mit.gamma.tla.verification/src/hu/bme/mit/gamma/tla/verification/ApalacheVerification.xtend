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

class ApalacheVerification extends AbstractVerification {
	// Singleton
	public static final ApalacheVerification INSTANCE = new ApalacheVerification
	protected new() {}
	//

	override protected getTraceabilityFileName(String fileName) {
		return fileName.unfoldedPackageFileName
	}

	protected override createVerifier(Long timeout) {
		return new ApalacheVerifier(timeout)
	}

	override getDefaultArguments() {
		return #[
			ApalacheVerifier.DEFAULT_ARGUMENTS // Bound of the bounded model checking
		]
	}

	// Apalache 'check' arguments, e.g., "--length=20", "--smt-encoding=arrays", "--algo=offline"
	override protected getArgumentPattern() {
		return "(\\s*--[A-Za-z-]+(=[A-Za-z0-9_.,:=-]+)?)*\\s*"
	}

	override protected createPropertySerializer() {
		return TlaPropertySerializer.INSTANCE
	}

	override getBackendName() {
		return "Apalache" // Must be parsable by GenmodelDerivedFeatures.getAnalysisLanguage
	}

}
