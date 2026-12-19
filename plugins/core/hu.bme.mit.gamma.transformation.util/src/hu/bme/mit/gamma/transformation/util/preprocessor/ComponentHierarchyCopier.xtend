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
package hu.bme.mit.gamma.transformation.util.preprocessor

import hu.bme.mit.gamma.statechart.composite.ComponentInstance
import hu.bme.mit.gamma.statechart.interface_.Component
import hu.bme.mit.gamma.statechart.interface_.Package
import hu.bme.mit.gamma.util.GammaEcoreUtil
import java.util.Map
import java.util.Set
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl

import static com.google.common.base.Preconditions.checkState

import static extension hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures.*

/**
 * Copies the package of a component together with the packages of the components it (transitively) depends on via
 * component instances and supertypes, so these models can be modified (e.g., preprocessed) without affecting the
 * original models, which can be shared, e.g., by the tasks of a genmodel.
 * <p>
 * The copies are placed into resources (of a new resource set) with the URIs of the original resources, so
 * references to their elements that are not copied, e.g., type declarations, are serialized as references
 * to the original models.
 */
class ComponentHierarchyCopier {
	// Singleton
	public static final ComponentHierarchyCopier INSTANCE = new ComponentHierarchyCopier
	protected new() {}
	//

	protected final extension GammaEcoreUtil ecoreUtil = GammaEcoreUtil.INSTANCE

	/**
	 * Returns the copy of the given component, see {@link #copyComponentHierarchy(Package)}.
	 */
	def Component copyComponentHierarchy(Component component) {
		val gammaPackage = component.containingPackage
		val index = gammaPackage.components.indexOf(component)
		checkState(index >= 0, component.name + " is not contained by a package")
		val copiedPackage = gammaPackage.copyComponentHierarchy.get(gammaPackage)
		return copiedPackage.components.get(index)
	}

	/**
	 * Returns the original -> copy mapping of the given package and the packages of the components it
	 * (transitively) depends on.
	 */
	def Map<Package, Package> copyComponentHierarchy(Package gammaPackage) {
		return gammaPackage.componentHierarchyPackages.copyPackages
	}

	/**
	 * Copies the given packages with a single copier (references between them are retargeted to the copies)
	 * and returns the original -> copy mapping.
	 */
	def Map<Package, Package> copyPackages(Set<Package> packages) {
		val copies = packages.cloneAll
		val resourceSet = new ResourceSetImpl
		for (original : packages) {
			val resource = original.eResource
			if (resource !== null) {
				val copy = copies.get(original)
				resourceSet.createResource(copy, resource.URI)
			}
		}
		return copies
	}

	/**
	 * Returns the given package and the packages of the components the components of the given package
	 * (transitively) depend on via component instances (also the ones in the mission phase annotations of
	 * statecharts) and supertypes.
	 */
	def Set<Package> getComponentHierarchyPackages(Package gammaPackage) {
		val packages = <Package>newLinkedHashSet(gammaPackage)
		val visitedComponents = <Component>newHashSet
		val components = <Component>newLinkedList
		components += gammaPackage.components
		while (!components.empty) {
			val component = components.removeFirst
			if (visitedComponents.add(component)) {
				val dependencies = <Component>newArrayList
				dependencies += component.supertypes
				try {
					dependencies += component.containedComponents.map[it.typeOrNull].filterNull
				} catch (IllegalArgumentException e) {
					// Not known component kind
				}
				// Instances outside the composite structure, e.g., in the mission phase annotations of statecharts
				dependencies += component.getAllContentsOfType(ComponentInstance).map[it.typeOrNull].filterNull
				for (dependency : dependencies) {
					val dependencyPackage = dependency.containingPackage
					if (dependencyPackage !== null) {
						packages += dependencyPackage
					}
					components += dependency
				}
			}
		}
		return packages
	}

	protected def Component getTypeOrNull(ComponentInstance instance) {
		try {
			return instance.derivedType
		} catch (IllegalArgumentException e) {
			return null // Unresolved type
		}
	}

}
