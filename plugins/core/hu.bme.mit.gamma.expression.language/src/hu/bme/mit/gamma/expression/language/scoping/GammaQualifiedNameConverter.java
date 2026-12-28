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

import org.eclipse.xtext.naming.IQualifiedNameConverter;
import org.eclipse.xtext.naming.QualifiedName;

/**
 * Converts qualified names to and from their textual form, e.g., ~package::member (or global::package::member);
 * see the QualifiedName rule of the expression language. Names with a single segment have no prefix.
 */
public class GammaQualifiedNameConverter extends IQualifiedNameConverter.DefaultImpl {

	public static final String DELIMITER = "::";
	public static final String PREFIX = "~";
	public static final String GLOBAL_PREFIX = "global" + DELIMITER;

	@Override
	public String getDelimiter() {
		return DELIMITER;
	}

	@Override
	public QualifiedName toQualifiedName(String qualifiedNameAsString) {
		String name = qualifiedNameAsString;
		if (name != null) {
			if (name.startsWith(PREFIX)) {
				name = name.substring(PREFIX.length());
			}
			else if (name.startsWith(GLOBAL_PREFIX)) {
				name = name.substring(GLOBAL_PREFIX.length());
			}
		}
		return super.toQualifiedName(name);
	}

	@Override
	public String toString(QualifiedName qualifiedName) {
		String name = super.toString(qualifiedName);
		return (qualifiedName.getSegmentCount() > 1) ? PREFIX + name : name;
	}

}
