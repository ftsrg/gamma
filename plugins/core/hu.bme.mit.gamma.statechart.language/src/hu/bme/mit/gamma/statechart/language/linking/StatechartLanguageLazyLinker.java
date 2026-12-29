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
package hu.bme.mit.gamma.statechart.language.linking;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.InternalEList;
import org.eclipse.xtext.diagnostics.IDiagnosticConsumer;
import org.eclipse.xtext.linking.lazy.LazyLinker;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;

import hu.bme.mit.gamma.statechart.interface_.ImportAlias;
import hu.bme.mit.gamma.statechart.interface_.InterfaceModelPackage;
import hu.bme.mit.gamma.statechart.interface_.Package;

/**
 * Sets the aliased packages of the parsed import aliases (import "lib.gcd" as lib), i.e., the import preceding the
 * alias, which is not set by the grammar (the package is referred to by the import list of the package).
 */
public class StatechartLanguageLazyLinker extends LazyLinker {

	@Override
	protected void afterModelLinked(EObject model, IDiagnosticConsumer diagnosticsConsumer) {
		super.afterModelLinked(model, diagnosticsConsumer);
		if (model instanceof Package _package) {
			linkImportAliases(_package);
		}
	}

	protected void linkImportAliases(Package _package) {
		if (_package.getImportAliases().isEmpty()) {
			return;
		}
		List<INode> importNodes = NodeModelUtils.findNodesForFeature(_package,
				InterfaceModelPackage.Literals.PACKAGE__IMPORTS);
		// Proxies (not resolved, so the imported resources are loaded lazily)
		List<Package> imports = ((InternalEList<Package>) _package.getImports()).basicList();
		for (ImportAlias importAlias : _package.getImportAliases()) {
			INode aliasNode = NodeModelUtils.getNode(importAlias);
			if (aliasNode == null) {
				continue; // Not parsed
			}
			// The alias belongs to the last import before it
			int index = -1;
			for (int i = 0; i < importNodes.size(); i++) {
				if (importNodes.get(i).getTotalOffset() < aliasNode.getTotalOffset()) {
					index = i;
				}
			}
			if (0 <= index && index < imports.size() && importNodes.size() == imports.size()) {
				boolean deliver = importAlias.eDeliver();
				try {
					importAlias.eSetDeliver(false);
					importAlias.setImportedPackage(
							imports.get(index));
				} finally {
					importAlias.eSetDeliver(deliver);
				}
			}
		}
	}

}
