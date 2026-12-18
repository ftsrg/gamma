/********************************************************************************
 * Copyright (c) 2018 Contributors to the Gamma project
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * SPDX-License-Identifier: EPL-1.0
 ********************************************************************************/
package hu.bme.mit.gamma.genmodel.language.ui

import hu.bme.mit.gamma.genmodel.language.ui.hover.GenModelEObjectHover
import org.eclipse.xtend.lib.annotations.FinalFieldsConstructor
import org.eclipse.xtext.ui.editor.hover.IEObjectHover

/**
 * Use this class to register components to be used within the Eclipse IDE.
 */
@FinalFieldsConstructor
class GenModelUiModule extends AbstractGenModelUiModule {
	
	// Documentation of keywords in hovers
	override Class<? extends IEObjectHover> bindIEObjectHover() {
		return GenModelEObjectHover
	}
	
}
