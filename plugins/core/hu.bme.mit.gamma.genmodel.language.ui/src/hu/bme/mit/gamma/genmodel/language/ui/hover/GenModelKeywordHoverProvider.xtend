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

import org.eclipse.emf.ecore.EObject
import org.eclipse.jface.text.IRegion
import org.eclipse.jface.text.ITextViewer
import org.eclipse.xtext.ui.editor.hover.IEObjectHoverProvider.IInformationControlCreatorProvider
import org.eclipse.xtext.ui.editor.hover.IEObjectHoverProvider.IInformationControlCreatorProvider2
import org.eclipse.xtext.ui.editor.hover.html.DefaultEObjectHoverProvider

/**
 * Shows the given (keyword documentation) HTML in the same hover controls (styling, presenter on F2, etc.)
 * as the default hovers.
 */
class GenModelKeywordHoverProvider extends DefaultEObjectHoverProvider {

	protected final ThreadLocal<String> keywordHtml = new ThreadLocal

	/**
	 * Returns a hover showing the given HTML for the given element (containing the hovered keyword).
	 */
	def IInformationControlCreatorProvider getHoverInfo(EObject element, String html,
			ITextViewer viewer, IRegion region) {
		val creatorProvider = super.getHoverInfo(element, viewer, region)
		val keywordInfo = { // Not 'info', as it would refer to getInfo in the anonymous class
			keywordHtml.set(html)
			try {
				creatorProvider.info // Computing it now, as the HTML is needed
			} finally {
				keywordHtml.remove
			}
		}
		return new IInformationControlCreatorProvider2 {
			override getHoverControlCreator() {
				return creatorProvider.hoverControlCreator
			}
			override getInformationPresenterControlCreator() {
				return (creatorProvider as IInformationControlCreatorProvider2)
						.informationPresenterControlCreator
			}
			override getInfo() {
				return keywordInfo
			}
		}
	}

	override protected getHoverInfoAsHtml(EObject element) {
		val html = keywordHtml.get
		if (html !== null) {
			return html
		}
		return super.getHoverInfoAsHtml(element)
	}

}
