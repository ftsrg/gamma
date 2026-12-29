/********************************************************************************
 * Copyright (c) 2018-2026 Contributors to the Gamma project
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
import org.eclipse.xtext.CrossReference;
import org.eclipse.xtext.GrammarUtil;
import org.eclipse.xtext.conversion.IValueConverterService;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.serializer.diagnostic.ISerializationDiagnostic.Acceptor;

import com.google.inject.Inject;

import hu.bme.mit.gamma.language.util.serialization.GammaLanguageCrossReferenceSerializer;
import hu.bme.mit.gamma.statechart.interface_.ImportAlias;
import hu.bme.mit.gamma.statechart.interface_.InterfaceModelPackage;
import hu.bme.mit.gamma.statechart.interface_.Package;


public class StatechartLanguageCrossReferenceSerializer extends GammaLanguageCrossReferenceSerializer {

	@Inject
	protected IValueConverterService valueConverterService;

	@Override
	public Class<? extends EObject> getContext() {
		return Package.class;
	}

	@Override
	public Class<? extends EObject> getTarget() {
		return Package.class;
	}

	/**
	 * Serializes the alias of an import after the path of the imported package (import "lib.gcd" as lib), as the
	 * aliases are not serialized on their own (see StatechartLanguageTransientValueService), so they cannot be
	 * associated with wrong imports.
	 */
	@Override
	public String serializeCrossRef(EObject semanticObject, CrossReference crossref, EObject target, INode node,
			Acceptor errors) {
		String serializedReference = super.serializeCrossRef(semanticObject, crossref, target, node, errors);
		if (serializedReference != null && semanticObject instanceof Package importer &&
				GrammarUtil.getReference(crossref, semanticObject.eClass()) ==
					InterfaceModelPackage.Literals.PACKAGE__IMPORTS) {
			ImportAlias importAlias = getImportAlias(importer, target);
			if (importAlias != null && importAlias.getName() != null) {
				return serializedReference + " as " + valueConverterService.toString(importAlias.getName(), "ID");
			}
		}
		return serializedReference;
	}

	protected ImportAlias getImportAlias(Package importer, EObject importedPackage) {
		for (ImportAlias importAlias : importer.getImportAliases()) {
			// The imported package can be an unresolvable proxy
			Object aliasedPackage = importAlias.eGet(
					InterfaceModelPackage.Literals.IMPORT_ALIAS__IMPORTED_PACKAGE, false);
			if (aliasedPackage == importedPackage || importAlias.getImportedPackage() == importedPackage) {
				return importAlias;
			}
		}
		return null;
	}

}
