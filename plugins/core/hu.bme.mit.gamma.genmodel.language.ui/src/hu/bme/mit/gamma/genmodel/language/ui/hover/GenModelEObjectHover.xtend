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
package hu.bme.mit.gamma.genmodel.language.ui.hover

import com.google.inject.Inject
import hu.bme.mit.gamma.genmodel.language.documentation.GenModelDocumentationProvider
import hu.bme.mit.gamma.genmodel.language.documentation.KeywordDocumentation
import org.eclipse.emf.ecore.EObject
import org.eclipse.jface.text.IRegion
import org.eclipse.jface.text.ITextViewer
import org.eclipse.jface.text.Region
import org.eclipse.xtext.resource.XtextResource
import org.eclipse.xtext.ui.editor.hover.DispatchingEObjectTextHover
import org.eclipse.xtext.util.Tuples

/**
 * Extends the default hover with the documentation of the genmodel keywords, e.g., 'optimize-model',
 * provided by the platform-independent {@link GenModelDocumentationProvider}.
 */
class GenModelEObjectHover extends DispatchingEObjectTextHover {

	@Inject GenModelKeywordHoverProvider keywordHoverProvider

	protected final extension GenModelDocumentationProvider documentationProvider =
			GenModelDocumentationProvider.INSTANCE

	// Set by getXtextElementAt and used by the subsequent getHoverInfo call (on the same thread)
	protected final ThreadLocal<KeywordDocumentation> keywordDocumentation = new ThreadLocal

	override protected getXtextElementAt(XtextResource resource, int offset) {
		val documentation = resource.getKeywordDocumentation(offset)
		keywordDocumentation.set(documentation)
		if (documentation !== null) {
			return Tuples.create(documentation.element,
					new Region(documentation.offset, documentation.length) as IRegion)
		}
		return super.getXtextElementAt(resource, offset)
	}

	override protected getXtextElementAt(XtextResource resource, IRegion region) {
		val documentation = resource.getKeywordDocumentation(region.offset)
		keywordDocumentation.set(documentation)
		if (documentation !== null) {
			return Tuples.create(documentation.element,
					new Region(documentation.offset, documentation.length) as IRegion)
		}
		return super.getXtextElementAt(resource, region)
	}

	override getHoverInfo(EObject element, ITextViewer viewer, IRegion region) {
		val documentation = keywordDocumentation.get
		if (documentation === null || documentation.element !== element) {
			return super.getHoverInfo(element, viewer, region)
		}
		keywordDocumentation.remove
		val html = '''<b>«documentation.keyword»</b>«documentation.documentation.toHtml»'''
		val creatorProvider = keywordHoverProvider.getHoverInfo(element, html, viewer, region)
		lastCreatorProvider = creatorProvider
		return creatorProvider.info
	}

}
