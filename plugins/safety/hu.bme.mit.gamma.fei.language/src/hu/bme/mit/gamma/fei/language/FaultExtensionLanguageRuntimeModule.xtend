/********************************************************************************
 * Copyright (c) 2023 Contributors to the Gamma project
 * 
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 * 
 * SPDX-License-Identifier: EPL-1.0
 ********************************************************************************/
package hu.bme.mit.gamma.fei.language

import hu.bme.mit.gamma.fei.language.linking.FaultExtensionLanguageLinker
import hu.bme.mit.gamma.expression.language.scoping.GammaValueConverterService

class FaultExtensionLanguageRuntimeModule extends AbstractFaultExtensionLanguageRuntimeModule {
	
	// Needed for importing
	override bindILinkingService() {
		return FaultExtensionLanguageLinker
	}
	
	override bindIValueConverterService() {
		return GammaValueConverterService
	}
}
