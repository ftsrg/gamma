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
package hu.bme.mit.gamma.codegeneration.java.util

import hu.bme.mit.gamma.statechart.interface_.AbstractPort
import hu.bme.mit.gamma.statechart.interface_.Component
import hu.bme.mit.gamma.statechart.interface_.CompositePort
import hu.bme.mit.gamma.statechart.interface_.Port
import java.util.Collections
import java.util.List
import java.util.Map

import static extension hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures.*

/**
 * Component inheritance in Java code generation. The code is generated from flattened (unfolded) components,
 * which do not have supertypes anymore (see the SupertypeUnfolder of the transformation utilities); their
 * original direct supertypes (also flattened) are given separately.
 * <p>
 * The generated API (the port owner interface) of a subtype extends that of its supertype and declares only
 * its own ports and composite ports, while the generated class of a concrete subtype implements every
 * (also the inherited) port. Abstract components are generated only an API (interface), and no class.
 * Inherited ports are recognized by name, as port names are unique in a supertype hierarchy.
 */
class ComponentSupertypes {

	public static final ComponentSupertypes NONE = new ComponentSupertypes(<Component, Component>emptyMap)

	final Map<Component, Component> supertypes

	/**
	 * @param supertypes the original direct supertype of the flattened subtypes
	 */
	new(Map<? extends Component, ? extends Component> supertypes) {
		val supertypeMap = <Component, Component>newHashMap
		supertypeMap.putAll(supertypes)
		this.supertypes = Collections.unmodifiableMap(supertypeMap)
	}

	/**
	 * Returns the original direct supertype of the given (flattened) component, or null if it has none.
	 */
	def Component getOriginalSupertype(Component component) {
		return supertypes.get(component)
	}

	/**
	 * Returns the original direct and indirect supertypes of the given component (the nearest first).
	 */
	def List<Component> getOriginalSupertypes(Component component) {
		val originalSupertypes = <Component>newArrayList
		var supertype = component.originalSupertype
		while (supertype !== null && !originalSupertypes.contains(supertype)) {
			originalSupertypes += supertype
			supertype = supertype.originalSupertype
		}
		return originalSupertypes
	}

	def boolean hasOriginalSupertype(Component component) {
		return component.originalSupertype !== null
	}

	/**
	 * Returns whether the given port of the given (flattened) component is inherited from its supertype.
	 */
	def boolean isInherited(Component component, AbstractPort port) {
		val supertype = component.originalSupertype
		if (supertype === null) {
			return false
		}
		val name = port.name
		// The supertype is flattened, too, so it contains its inherited ports
		return supertype.ports.exists[it.name == name] || supertype.compositePorts.exists[it.name == name]
	}

	/**
	 * Returns the given ports of the given component that are not inherited.
	 */
	def List<Port> getOwnPorts(Component component, Iterable<? extends Port> ports) {
		val ownPorts = <Port>newArrayList
		for (port : ports) {
			if (!component.isInherited(port)) {
				ownPorts += port
			}
		}
		return ownPorts
	}

	/**
	 * Returns the composite ports of the given component that are not inherited.
	 */
	def List<CompositePort> getOwnCompositePorts(Component component) {
		return component.allCompositePorts.filter[!component.isInherited(it)].toList
	}

}
