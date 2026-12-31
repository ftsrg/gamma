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
package hu.bme.mit.gamma.expression.language.scoping;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.eclipse.xtext.common.services.Ecore2XtextTerminalConverters;
import org.eclipse.xtext.conversion.IValueConverter;
import org.eclipse.xtext.conversion.ValueConverter;
import org.eclipse.xtext.conversion.ValueConverterException;
import org.eclipse.xtext.nodemodel.INode;

/**
 * Value converters of the Gamma languages: in addition to the terminal converters, the segments of possibly
 * qualified names (~package::member or global::package::member, and ~region::node, see
 * GammaQualifiedNameConverter) are converted like IDs, e.g., keywords are escaped by '^'.
 */
public class GammaValueConverterService extends Ecore2XtextTerminalConverters {

	protected PossiblyQualifiedNameValueConverter possiblyQualifiedNameValueConverter;

	@ValueConverter(rule = "PossiblyQualifiedName")
	public IValueConverter<String> PossiblyQualifiedName() {
		if (possiblyQualifiedNameValueConverter == null) {
			possiblyQualifiedNameValueConverter = new PossiblyQualifiedNameValueConverter(ID());
		}
		return possiblyQualifiedNameValueConverter;
	}

	// Qualified names of state nodes (~region::node), ignored in grammars without state nodes
	@ValueConverter(rule = "PossiblyQualifiedStateNodeName")
	public IValueConverter<String> PossiblyQualifiedStateNodeName() {
		return PossiblyQualifiedName();
	}

	public static class PossiblyQualifiedNameValueConverter implements IValueConverter<String> {

		protected final IValueConverter<String> idValueConverter;

		public PossiblyQualifiedNameValueConverter(IValueConverter<String> idValueConverter) {
			this.idValueConverter = idValueConverter;
		}

		protected String getPrefix(String name) {
			if (name.startsWith(GammaQualifiedNameConverter.PREFIX)) {
				return GammaQualifiedNameConverter.PREFIX;
			}
			if (name.startsWith(GammaQualifiedNameConverter.GLOBAL_PREFIX)) {
				return GammaQualifiedNameConverter.GLOBAL_PREFIX;
			}
			return "";
		}

		protected List<String> getSegments(String name, String prefix) {
			String unprefixedName = name.substring(prefix.length());
			return List.of(
				unprefixedName.split(Pattern.quote(GammaQualifiedNameConverter.DELIMITER), -1));
		}

		@Override
		public String toValue(String string, INode node) throws ValueConverterException {
			if (string == null) {
				return null;
			}
			String prefix = getPrefix(string);
			List<String> segments = new ArrayList<String>();
			for (String segment : getSegments(string, prefix)) {
				segments.add(
					idValueConverter.toValue(segment, node));
			}
			return prefix + String.join(GammaQualifiedNameConverter.DELIMITER, segments);
		}

		@Override
		public String toString(String value) throws ValueConverterException {
			if (value == null) {
				throw new ValueConverterException("Names cannot be null", null, null);
			}
			String prefix = getPrefix(value);
			List<String> segments = new ArrayList<String>();
			for (String segment : getSegments(value, prefix)) {
				segments.add(
					idValueConverter.toString(segment));
			}
			return prefix + String.join(GammaQualifiedNameConverter.DELIMITER, segments);
		}

	}

}
