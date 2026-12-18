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
package hu.bme.mit.gamma.genmodel.language.documentation

import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.List
import java.util.Properties
import org.eclipse.emf.ecore.EClass
import org.eclipse.emf.ecore.EEnumLiteral
import org.eclipse.emf.ecore.EObject
import org.eclipse.emf.ecore.EStructuralFeature
import org.eclipse.xtext.AbstractElement
import org.eclipse.xtext.Action
import org.eclipse.xtext.Alternatives
import org.eclipse.xtext.Assignment
import org.eclipse.xtext.EnumLiteralDeclaration
import org.eclipse.xtext.GrammarUtil
import org.eclipse.xtext.Group
import org.eclipse.xtext.Keyword
import org.eclipse.xtext.ParserRule
import org.eclipse.xtext.nodemodel.util.NodeModelUtils
import org.eclipse.xtext.resource.XtextResource
import org.eclipse.xtend.lib.annotations.Data

/**
 * Provides the documentation of the keywords of the genmodel language, independently of the editor:
 * <ul>
 * <li>keywords introducing elements, e.g., 'verification' or 'state-coverage', are documented by the
 * element type ('<i>EClass</i>' key), and</li>
 * <li>setting keywords, e.g., 'optimize-model' in 'optimize-model : true', are documented by the feature
 * set by the setting ('<i>EClass</i>.<i>feature</i>' key); the feature is the first one assigned after
 * the ':' following the keyword in the grammar.</li>
 * <li>enumeration literal keywords, e.g., 'racing', are documented by the literal ('<i>EEnum</i>.<i>LITERAL</i>'
 * key).</li>
 * </ul>
 * The documentation is stored in GenModelDocumentation.properties (UTF-8); a key is looked up for the type
 * of the element and then for its supertypes, so a setting can be documented for a specific task, or for all
 * the tasks having the feature. The texts are plain text, where `code` denotes code and empty lines
 * separate paragraphs (similarly to Markdown).
 */
class GenModelDocumentationProvider {
	//
	public static final String DOCUMENTATION_FILE_NAME = "GenModelDocumentation.properties"
	protected final Properties documentations = new Properties
	// Singleton
	public static final GenModelDocumentationProvider INSTANCE = new GenModelDocumentationProvider
	protected new() {
		documentations.load
	}
	//

	protected def void load(Properties properties) {
		val stream = GenModelDocumentationProvider.getResourceAsStream(DOCUMENTATION_FILE_NAME)
		if (stream === null) {
			return
		}
		try {
			properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8))
		} finally {
			stream.close
		}
	}

	/**
	 * Returns the documentation of the keyword at the given offset of the given resource, or null if there is
	 * no documented keyword there.
	 */
	def KeywordDocumentation getKeywordDocumentation(XtextResource resource, int offset) {
		val rootNode = resource?.parseResult?.rootNode
		if (rootNode === null) {
			return null
		}
		val leaf = NodeModelUtils.findLeafNodeAtOffset(rootNode, offset)
		if (leaf === null || leaf.hidden) {
			return null
		}
		val grammarElement = leaf.grammarElement
		if (!(grammarElement instanceof Keyword || grammarElement instanceof EnumLiteralDeclaration)) {
			return null
		}
		val element = NodeModelUtils.findActualSemanticObjectFor(leaf)
		val documentation = element.getDocumentation(grammarElement as AbstractElement)
		if (documentation === null) {
			return null
		}
		return new KeywordDocumentation(leaf.text, documentation, element, leaf.offset, leaf.length)
	}
	
	/**
	 * Returns the documentation of the given keyword (or enumeration literal declaration) in the context of
	 * the given (semantic) element containing it, or null if the keyword is not documented.
	 */
	def String getDocumentation(EObject element, AbstractElement grammarElement) {
		val container = grammarElement?.eContainer
		if (grammarElement instanceof EnumLiteralDeclaration) {
			return grammarElement.enumLiteral.documentation
		}
		if (container instanceof EnumLiteralDeclaration) {
			return container.enumLiteral.documentation
		}
		if (element === null || !(grammarElement instanceof Keyword)) {
			return null
		}
		val keyword = grammarElement as Keyword
		val eClass = element.eClass
		if (keyword.settingKeyword) {
			val assignment = keyword.settingAssignment
			if (assignment === null) {
				return eClass.documentation // E.g., 'component' : ComponentName(...) in a ComponentReference
			}
			val feature = eClass.getEStructuralFeature(assignment.feature)
			if (feature === null) {
				return null
			}
			return eClass.getDocumentation(feature)
		}
		if (keyword.introducingKeyword) {
			return eClass.documentation
		}
		return null
	}

	/**
	 * Returns the documentation of the given type (or its nearest documented supertype), or null.
	 */
	def String getDocumentation(EClass eClass) {
		return eClass.typeHierarchy.map[documentations.getProperty(it.name)]
				.findFirst[it !== null]
	}

	/**
	 * Returns the documentation of the given feature in the context of the given type (or its nearest supertype
	 * for which the feature is documented), or null.
	 */
	def String getDocumentation(EClass eClass, EStructuralFeature feature) {
		return eClass.typeHierarchy.map[documentations.getProperty(it.name + "." + feature.name)]
				.findFirst[it !== null]
	}

	/**
	 * Returns the documentation of the given enumeration literal, or null.
	 */
	def String getDocumentation(EEnumLiteral literal) {
		if (literal === null) {
			return null
		}
		return documentations.getProperty(literal.EEnum.name + "." + literal.name)
	}
	
	/**
	 * Returns all the documentation entries (key-text pairs).
	 */
	def getDocumentations() {
		return documentations.stringPropertyNames.toSet.toMap([it], [documentations.getProperty(it)])
	}
	
	// Formatting
	
	/**
	 * Converts a documentation text into HTML: `code` is converted into code, paragraphs into paragraphs,
	 * and lines starting with '- ' into list items.
	 */
	def String toHtml(String documentation) {
		if (documentation === null) {
			return null
		}
		val html = new StringBuilder
		for (paragraph : documentation.split("\\n\\s*\\n")) {
			val lines = paragraph.split("\\n")
			val items = lines.filter[it.startsWith("- ")].toList
			val text = lines.reject[it.startsWith("- ")].join(" ")
			if (!text.blank) {
				html.append("<p>" + text.formatInline + "</p>")
			}
			if (!items.empty) {
				html.append("<ul>")
				for (item : items) {
					html.append("<li>" + item.substring(2).formatInline + "</li>")
				}
				html.append("</ul>")
			}
		}
		return html.toString
	}
	
	protected def formatInline(String text) {
		val escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
		return escaped.replaceAll("`([^`]*)`", "<code>$1</code>")
	}
	
	// Grammar analysis

	/**
	 * Returns whether the keyword introduces a setting, i.e., it is followed by a ':' (e.g., 'optimize' : ...) or
	 * directly by the assignment of the value (e.g., 'include' inclusions+=...).
	 */
	protected def isSettingKeyword(Keyword keyword) {
		return keyword.settingValueElements !== null
	}
	
	/**
	 * Returns the first assignment of the value of the setting, or null if there is none (e.g., if the value is
	 * parsed by an unassigned rule call).
	 */
	protected def Assignment getSettingAssignment(Keyword keyword) {
		for (element : keyword.settingValueElements) {
			val assignment = element.firstAssignment
			if (assignment !== null) {
				return assignment
			}
		}
		return null
	}
	
	/**
	 * Returns the grammar elements parsing the value of the setting introduced by the keyword (e.g., the ones
	 * after the ':'), or null if the keyword does not introduce a setting. Supported forms:
	 * <ul>
	 * <li>'keyword' ':' ..., where the keyword can be one of alternative keywords (e.g., 'optimize' |
	 * 'optimize-traces') or assigned (e.g., variableLists+='variables'),</li>
	 * <li>'keyword' assignment ... (e.g., 'include' inclusions+=...), possibly with alternative assignments, and</li>
	 * <li>'keyword' 'keyword2' ... followed by one of the above (e.g., 'parallel' 'exec' ...).</li>
	 * </ul>
	 */
	protected def List<AbstractElement> getSettingValueElements(Keyword keyword) {
		val element = keyword.settingElement
		val container = element.eContainer
		if (!(container instanceof Group)) {
			return null
		}
		val elements = (container as Group).elements
		var index = elements.indexOf(element) + 1
		while (index < elements.size && elements.get(index).isWordKeyword) {
			index++ // Skipping further keywords, e.g., 'exec' in 'parallel' 'exec'
		}
		if (index >= elements.size) {
			return null
		}
		val next = elements.get(index)
		if (next instanceof Keyword && (next as Keyword).value == ":") {
			return elements.subList(index + 1, elements.size)
		}
		if (next instanceof Assignment ||
				next instanceof Alternatives && (next as Alternatives).elements.head instanceof Assignment) {
			return elements.subList(index, elements.size)
		}
		return null
	}
	
	protected def isWordKeyword(EObject element) {
		return element instanceof Keyword && (element as Keyword).value.matches(".*[A-Za-z].*")
	}
	
	/**
	 * Returns whether the keyword is (one of) the first keyword(s) of its rule, e.g., 'verification' in
	 * {Verification} 'verification' '{' ... '}'. Punctuation keywords, e.g., '{', are not considered.
	 */
	protected def isIntroducingKeyword(Keyword keyword) {
		if (!keyword.isWordKeyword) {
			return false
		}
		val rule = GrammarUtil.containingRule(keyword)
		if (!(rule instanceof ParserRule) || GrammarUtil.isDatatypeRule(rule as ParserRule)) {
			return false // E.g., 'true' in BOOLEAN: 'true' | 'false'
		}
		val alternatives = rule.alternatives
		val firstElement = (alternatives instanceof Group) ?
				alternatives.elements.findFirst[!(it instanceof Action)] : alternatives
		return firstElement == keyword ||
				firstElement instanceof Alternatives && (firstElement as Alternatives).elements.contains(keyword)
	}

	protected def AbstractElement getSettingElement(Keyword keyword) {
		var AbstractElement element = keyword
		while (element.eContainer instanceof Alternatives || element.eContainer instanceof Assignment) {
			element = element.eContainer as AbstractElement // Alternative or assigned setting keywords
		}
		return element
	}

	protected def AbstractElement getNextSibling(AbstractElement element) {
		val container = element.eContainer
		if (container instanceof Group) {
			val elements = container.elements
			val index = elements.indexOf(element)
			if (index + 1 < elements.size) {
				return elements.get(index + 1)
			}
		}
		return null
	}

	protected def Assignment getFirstAssignment(EObject element) {
		if (element instanceof Assignment) {
			return element
		}
		return element.eAllContents.filter(Assignment).head
	}

	/**
	 * Returns the given type and its supertypes, the nearer ones first.
	 */
	protected def List<EClass> getTypeHierarchy(EClass eClass) {
		val List<EClass> types = newArrayList(eClass)
		for (var i = 0; i < types.size; i++) {
			for (supertype : types.get(i).ESuperTypes) {
				if (!types.contains(supertype)) {
					types += supertype
				}
			}
		}
		return types
	}

}

@Data
class KeywordDocumentation {
	String keyword
	String documentation
	EObject element // The semantic element containing the keyword
	int offset
	int length
}
