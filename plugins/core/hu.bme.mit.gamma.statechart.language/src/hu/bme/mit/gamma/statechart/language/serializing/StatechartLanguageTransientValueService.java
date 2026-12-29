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
package hu.bme.mit.gamma.statechart.language.serializing;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.xtext.serializer.sequencer.LegacyTransientValueService;

import hu.bme.mit.gamma.statechart.interface_.InterfaceModelPackage;

/**
 * The import aliases are serialized together with the imports by StatechartLanguageCrossReferenceSerializer (the
 * generic serializer cannot associate them with the right imports).
 */
public class StatechartLanguageTransientValueService extends LegacyTransientValueService {

	@Override
	public ListTransient isListTransient(EObject semanticObject, EStructuralFeature feature) {
		if (feature == InterfaceModelPackage.Literals.PACKAGE__IMPORT_ALIASES) {
			return ListTransient.YES;
		}
		return super.isListTransient(semanticObject, feature);
	}

}
