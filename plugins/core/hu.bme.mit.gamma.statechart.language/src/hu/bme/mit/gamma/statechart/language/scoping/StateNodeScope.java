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
package hu.bme.mit.gamma.statechart.language.scoping;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.EObjectDescription;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.scoping.IScope;

import hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures;
import hu.bme.mit.gamma.statechart.statechart.StateNode;
import hu.bme.mit.gamma.statechart.statechart.StatechartModelPackage;

/**
 * Extends a scope of state nodes with their qualified names, i.e., the names of their containing regions and states
 * (e.g., ~main::A::inner::B, see the PossiblyQualifiedStateNodeName rule and GammaQualifiedNameConverter), which can
 * omit the outermost regions and states (e.g., ~inner::B). Simple names are resolved by the extended scope.
 */
public class StateNodeScope implements IScope {

	protected final IScope delegate;
	protected final List<? extends StateNode> stateNodes; // Referable state nodes in priority order

	public StateNodeScope(IScope delegate, List<? extends StateNode> stateNodes) {
		this.delegate = delegate;
		this.stateNodes = stateNodes;
	}

	public static boolean isStateNodeReference(EReference reference) {
		return reference == StatechartModelPackage.Literals.TRANSITION__SOURCE_STATE ||
				reference == StatechartModelPackage.Literals.TRANSITION__TARGET_STATE;
	}

	// Paths

	/**
	 * Returns the path of the given state node: the names of its containing regions and states starting from the
	 * outermost region, and its own name, e.g., [main, A, inner, B].
	 */
	public static List<String> getPath(StateNode stateNode) {
		return StatechartModelDerivedFeatures.getStatePath(stateNode);
	}

	/**
	 * Returns whether the path of the given state node ends with the given segments.
	 */
	public static boolean matches(StateNode stateNode, List<String> segments) {
		List<String> path = getPath(stateNode);
		int offset = path.size() - segments.size();
		return offset >= 0 && path.subList(offset, path.size()).equals(segments);
	}

	/**
	 * Returns the given path in the language, e.g., ~inner::B, or B for a single name.
	 */
	public static String getQualifiedName(List<String> path) {
		return (path.size() > 1 ? "~" : "") + String.join("::", path);
	}

	public static List<StateNode> getMatches(List<? extends StateNode> stateNodes, List<String> segments) {
		List<StateNode> matches = new ArrayList<StateNode>();
		for (StateNode stateNode : stateNodes) {
			if (matches(stateNode, segments)) {
				matches.add(stateNode);
			}
		}
		return matches;
	}

	/**
	 * Returns the shortest end of the path of the given state node that refers to only this state node.
	 */
	public static List<String> getShortestUniquePath(StateNode stateNode, List<? extends StateNode> stateNodes) {
		List<String> path = getPath(stateNode);
		for (int length = 1; length < path.size(); length++) {
			List<String> segments = path.subList(path.size() - length, path.size());
			List<StateNode> matches = getMatches(stateNodes, segments);
			if (matches.size() == 1 && matches.get(0) == stateNode) {
				return new ArrayList<String>(segments);
			}
		}
		return path;
	}

	protected List<IEObjectDescription> getPathElements(QualifiedName name) {
		List<IEObjectDescription> elements = new ArrayList<IEObjectDescription>();
		for (StateNode match : getMatches(stateNodes, name.getSegments())) {
			elements.add(EObjectDescription.create(name, match));
		}
		return elements;
	}

	protected boolean isSame(IEObjectDescription description, EObject object) {
		return description != null && description.getEObjectOrProxy() == object;
	}

	// IScope

	@Override
	public IEObjectDescription getSingleElement(QualifiedName name) {
		if (name.getSegmentCount() > 1) {
			List<IEObjectDescription> elements = getPathElements(name);
			return elements.isEmpty() ? null : elements.get(0); // Ambiguous paths are reported by validation
		}
		return delegate.getSingleElement(name);
	}

	@Override
	public Iterable<IEObjectDescription> getElements(QualifiedName name) {
		if (name.getSegmentCount() > 1) {
			return getPathElements(name);
		}
		return delegate.getElements(name);
	}

	@Override
	public IEObjectDescription getSingleElement(EObject object) {
		for (IEObjectDescription element : getElements(object)) {
			return element;
		}
		return null;
	}

	/**
	 * Returns the simple name of the given state node if it refers to the state node unambiguously, otherwise, its
	 * shortest unambiguous qualified name (e.g., for the serializer).
	 */
	@Override
	public Iterable<IEObjectDescription> getElements(EObject object) {
		List<IEObjectDescription> elements = new ArrayList<IEObjectDescription>();
		if (!(object instanceof StateNode stateNode) || !stateNodes.contains(stateNode)) {
			delegate.getElements(object).forEach(elements::add);
			return elements;
		}
		String name = stateNode.getName();
		QualifiedName simpleName = QualifiedName.create(name);
		if (getMatches(stateNodes, List.of(name)).size() == 1 &&
				isSame(delegate.getSingleElement(simpleName), stateNode)) {
			elements.add(EObjectDescription.create(simpleName, stateNode));
		}
		List<String> path = getShortestUniquePath(stateNode, stateNodes);
		if (path.size() > 1) {
			elements.add(EObjectDescription.create(QualifiedName.create(path), stateNode));
		}
		if (elements.isEmpty()) { // E.g., a unique simple name shadowed in the extended scope
			elements.add(EObjectDescription.create(QualifiedName.create(getPath(stateNode)), stateNode));
		}
		return elements;
	}

	@Override
	public Iterable<IEObjectDescription> getAllElements() {
		List<IEObjectDescription> elements = new ArrayList<IEObjectDescription>();
		delegate.getAllElements().forEach(elements::add);
		for (StateNode stateNode : stateNodes) {
			List<String> path = getShortestUniquePath(stateNode, stateNodes);
			if (path.size() > 1) {
				elements.add(EObjectDescription.create(QualifiedName.create(path), stateNode));
			}
		}
		return elements;
	}

}
