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
package hu.bme.mit.gamma.transformation.util.preprocessor

import hu.bme.mit.gamma.expression.model.OverridableElement
import hu.bme.mit.gamma.statechart.composite.AbstractInstancePortReference
import hu.bme.mit.gamma.statechart.composite.AsynchronousAdapter
import hu.bme.mit.gamma.statechart.composite.ComponentInstance
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceElementReferenceExpression
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceReferenceExpression
import hu.bme.mit.gamma.statechart.composite.CompositeComponent
import hu.bme.mit.gamma.statechart.composite.CompositeModelPackage
import hu.bme.mit.gamma.statechart.interface_.Component
import hu.bme.mit.gamma.statechart.interface_.InterfaceModelPackage
import hu.bme.mit.gamma.statechart.interface_.Package
import hu.bme.mit.gamma.statechart.phase.InstanceVariableReference
import hu.bme.mit.gamma.statechart.phase.PhaseModelPackage
import hu.bme.mit.gamma.statechart.statechart.StatechartDefinition
import hu.bme.mit.gamma.statechart.statechart.StatechartModelPackage
import hu.bme.mit.gamma.util.GammaEcoreUtil
import java.util.Collection
import java.util.Collections
import java.util.List
import java.util.Map
import java.util.Set
import org.eclipse.emf.common.util.ECollections
import org.eclipse.emf.ecore.EClass
import org.eclipse.emf.ecore.EObject
import org.eclipse.emf.ecore.EReference
import org.eclipse.emf.ecore.resource.ResourceSet
import org.eclipse.emf.ecore.util.EcoreUtil

import static com.google.common.base.Preconditions.checkNotNull
import static com.google.common.base.Preconditions.checkState

import static extension hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures.*

/**
 * Unfolds (flattens) component inheritance: the elements inherited from the supertypes (parameters, ports,
 * composite ports, functions, variables, timeouts, regions, transitions, invariants, instances, bindings,
 * channels, execution lists, etc.) are copied into the subtypes, the references to the inherited elements are
 * retargeted to these copies, and the supertype references are removed.
 * <p>
 * Similarly to {@link ModelUnfolder}, the components are modified in place, so the models have to be cloned
 * beforehand if the original ones must be kept.
 * <p>
 * Inheritance semantics:
 * <ul>
 * <li>The inherited elements precede the own ones (the farthest supertype first), in accordance with the order
 * of inherited parameters; for example, inherited instances precede the own ones in the default execution order.</li>
 * <li>Exception: the own transitions precede the inherited ones (the nearest supertype first), i.e., in terms of
 * order-based transition priority, the transitions of a subtype take precedence over the inherited ones
 * (otherwise, own transitions overlapping with inherited ones would be dead, and transitions added to an inherited
 * choice would follow its inherited else transition).</li>
 * <li>An <i>override</i> transition of a subtype replaces the inherited transitions with the same source state,
 * trigger and guard, i.e., they are not inherited.</li>
 * <li>Similarly, an <i>override</i> function of a subtype replaces the inherited functions of the same kind (lambda
 * or procedure) with the same name, parameter types and return type; the calls of the overridden functions,
 * also in the inherited elements, are retargeted to the overriding function (dynamic binding).</li>
 * <li>Similarly, an <i>override</i> component instance of a composite subtype replaces the inherited instance of the
 * same kind with the same name, if its type is the same component or a subtype of it (the arguments can differ): the
 * references to the overridden instance (e.g., in port bindings, channels and execution lists) are retargeted to
 * the overriding instance, which takes the position of the overridden one (in the default execution order).</li>
 * <li>Execution lists (and initial execution lists) are inherited only if the subtype does not declare one:
 * a declared execution list replaces the inherited one.</li>
 * <li>Single-valued features (e.g., the capacity of asynchronous statecharts) are inherited only if they are not
 * specified by the subtype; statechart settings (e.g., the transition priority) are not inherited, as they must
 * be the same in the subtype and the supertype (see the validation rules).</li>
 * <li>Annotations are inherited if the subtype does not specify an annotation of the same kind.</li>
 * <li>The <i>abstract</i> attribute of the subtype is kept.</li>
 * </ul>
 * References to the inherited elements of a subtype via component instances are retargeted, too, if the
 * subtype is unfolded by the same unfolder, e.g., references in instance port references (in port bindings and
 * channels), in component instance references (in execution lists), in component instance element references
 * (e.g., in property packages, see {@link #retargetReferences(EObject, Component)}) and in instance variable
 * references (in the variable bindings of mission phase annotations).
 */
class SupertypeUnfolder {
	//
	protected final Trace trace = new Trace

	protected final extension GammaEcoreUtil ecoreUtil = GammaEcoreUtil.INSTANCE
	protected final extension ComponentHierarchyCopier componentHierarchyCopier = ComponentHierarchyCopier.INSTANCE
	//

	/**
	 * Unfolds the components of the given package in place, see {@link #unfold(Collection)}.
	 */
	def unfold(Package gammaPackage) {
		return gammaPackage.components.unfold
	}

	/**
	 * Unfolds the given component in place, see {@link #unfold(Collection)}.
	 */
	def unfold(Component component) {
		return #[component].unfold
	}

	/**
	 * Unfolds the given components in place: the inherited elements of the subtypes are copied into the subtypes,
	 * and the references to inherited elements in the given components (also those via instances of unfolded subtypes)
	 * are retargeted to the copies.
	 * <p>
	 * Subtypes and their supertypes can be unfolded in any order, also in subsequent calls of the same unfolder;
	 * however, references via instances of subtypes are retargeted only if the subtypes are already unfolded
	 * (references in other models, e.g., property packages, can be retargeted afterwards using
	 * {@link #retargetReferences(EObject, Component)}).
	 *
	 * @return the trace of all the unfoldings performed by this unfolder
	 */
	def unfold(Iterable<? extends Component> components) {
		// Collecting the subtypes before unfolding, as unfolding removes the supertype references
		val subtypes = components.filter[it.hasSupertype]
		for (subtype : subtypes) {
			subtype.unfoldSupertypes
		}
		for (component : components) {
			component.retargetReferences(component)
		}
		
		return trace
	}

	/**
	 * Unfolds the components of all the packages in the given resource set in place, after resolving all the
	 * references, e.g., in a resource set loaded only for code generation.
	 */
	def unfold(ResourceSet resourceSet) {
		EcoreUtil.resolveAll(resourceSet)
		val components = resourceSet.resources.flatMap[it.contents].filter(Package)
				.flatMap[it.components]
		return components.unfold
	}
	
	def getTrace() {
		return trace
	}
	
	// Unfolding copies of the models
	
	/**
	 * Unfolds copies of the given package and the packages of the components it (transitively) depends on via
	 * component instances and supertypes, leaving the original models intact.
	 * <p>
	 * The copies are placed into resources (of a new resource set) with the URIs of the original resources, so
	 * references to their elements that are not unfolded, e.g., type declarations, are serialized as references
	 * to the original models.
	 * 
	 * @return the copy of the given package, or the given package itself if no component in its hierarchy has
	 * a supertype (in which case nothing is copied)
	 */
	def Package unfoldCopy(Package gammaPackage) {
		val packages = gammaPackage.componentHierarchyPackages
		if (packages.forall[it.components.forall[!it.hasSupertype]]) {
			return gammaPackage
		}
		val copies = packages.copyPackages // References between the copied packages are retargeted to the copies
		
		val components = copies.values.flatMap[it.components]
		components.unfold
		
		return copies.get(gammaPackage)
	}
	
	/**
	 * Returns the unfolded copy of the given component, see {@link #unfoldCopy(Package)}.
	 */
	def Component unfoldCopy(Component component) {
		val gammaPackage = component.containingPackage
		val index = gammaPackage.components.indexOf(component)
		checkState(index >= 0, component.name + " is not contained by a package")
		val unfoldedPackage = gammaPackage.unfoldCopy
		return unfoldedPackage.components.get(index)
	}
	

	// Copying the inherited elements

	protected def void unfoldSupertypes(Component subtype) {
		val supertypes = subtype.supertypes // The nearest first
		subtype.checkSupertypes(supertypes)

		val copier = new ReferencePreservingCopier
		// The farthest supertype first, as the inherited elements precede the own ones
		val farthestFirstSupertypes = supertypes.reverseView

		// Overridden inherited elements (not copied) -> overriding elements (the nearest ones)
		val overridingElements = <EObject, OverridableElement>newLinkedHashMap

		val eClass = subtype.eClass
		val containments = eClass.EAllContainments
		for (containment : containments.filter[it.changeable && !it.derived]) {
			if (containment.many) {
				val ownElements = subtype.eGet(containment) as List<EObject>
				val List<? extends EObject> inheritedElements = switch (containment) {
					case InterfaceModelPackage.Literals.COMPONENT__ANNOTATIONS:
						supertypes.getInheritedAnnotations(ownElements).toList
					case CompositeModelPackage.Literals.SCHEDULABLE_COMPOSITE_COMPONENT__INITIAL_EXECUTION_LIST,
					case CompositeModelPackage.Literals.SCHEDULABLE_COMPOSITE_COMPONENT__EXECUTION_LIST: {
						// A declared execution list replaces the inherited one (the nearest one)
						if (ownElements.empty) {
							supertypes.map[it.eGet(containment) as List<EObject>].findFirst[!it.empty] ?: #[]
						}
						else {
							#[]
						}
					}
					case StatechartModelPackage.Literals.STATECHART_DEFINITION__TRANSITIONS:
						// The own transitions take precedence (the nearest supertype first), see the class comment
						supertypes.flatMap[it.eGet(containment) as List<EObject>].toList
					default:
						farthestFirstSupertypes.flatMap[it.eGet(containment) as List<EObject>].toList
				}
				
				// Removing overridden elements
				val notOverriddenInheritedElements = subtype.removeOverriddenElements(
						inheritedElements, overridingElements)
				
				val copies = copier.copyAll(notOverriddenInheritedElements)
				
				if (containment == StatechartModelPackage.Literals.STATECHART_DEFINITION__TRANSITIONS) {
					ownElements += copies
				}
				else {
					ownElements.addAll(0, copies)
					if (CompositeModelPackage.Literals.COMPONENT_INSTANCE.isSuperTypeOf(containment.EReferenceType)) {
						ownElements.placeOverridingInstances(inheritedElements, overridingElements, copier)
					}
				}
			}
			else if (subtype.eGet(containment) === null) {
				// Single-valued features are inherited only if not specified by the subtype (the nearest one)
				val inheritedElement = supertypes.map[it.eGet(containment) as EObject]
						.findFirst[it !== null]
				if (inheritedElement !== null) {
					subtype.eSet(containment,
							copier.copy(inheritedElement))
				}
			}
		}
		copier.copyReferences // The references are retargeted later (context-dependently)

		subtype.supertype = null

		// Tracing: the inherited elements are mapped to their copies
		val originalSupertypes = newArrayList
		originalSupertypes += supertypes
		val mapping = <EObject, EObject>newHashMap
		mapping += copier
		// Overridden elements are mapped to their overriding elements, so the references to them are retargeted,
		// e.g., the calls of overridden functions in the inherited elements (dynamic binding)
		for (overridingEntry : overridingElements.entrySet) {
			val overridingElement = overridingEntry.value
			mapping += overridingEntry.key -> (copier.get(overridingElement) ?: // Inherited overriding element
					overridingElement) // Own overriding element
		}
		// Only the farthest supertype can be an already unfolded one (as unfolding removes the supertype reference)
		val farthestSupertype = supertypes.last
		if (trace.isUnfolded(farthestSupertype)) {
			originalSupertypes += trace.getOriginalSupertypes(farthestSupertype)
			// The elements of an already unfolded supertype include copies of elements inherited from its
			// original supertypes; the references to the original elements must be retargeted, too
			for (inheritedEntry : trace.getMapping(farthestSupertype).entrySet) {
				val copy = copier.get(inheritedEntry.value) ?:
						mapping.get(inheritedEntry.value) // Overridden in the subtype
				if (copy !== null) {
					mapping += inheritedEntry.key -> copy
				}
			}
		}
		trace.put(subtype, originalSupertypes, mapping)
	}
	
	/**
	 * Returns the given inherited elements without the ones overridden by the override elements (transitions and
	 * functions, see StatechartModelDerivedFeatures#isOverriddenBy) of the subtype or of nearer supertypes, and
	 * puts the overridden elements and their overriding elements (the nearest ones) into the given map. Considering
	 * the nearer supertypes makes the result independent of the unfolding order: if the subtype is unfolded before
	 * its nearer supertypes, the elements of farther supertypes are inherited directly.
	 */
	protected def Collection<? extends EObject> removeOverriddenElements(Component subtype,
			Collection<? extends EObject> elements, Map<EObject, OverridableElement> overridingElements) {
		val overridableElements = elements.filter(OverridableElement).toList
		if (overridableElements.empty) {
			return elements
		}
		for (component : subtype.selfAndSupertypes) { // The subtype first, then the nearest supertypes
			val overridingCandidates = component.overridableElements.filter[it.override].toList
			if (!overridingCandidates.empty) {
				for (element : overridableElements.reject[overridingElements.containsKey(it)]) {
					val overridingElement = element.getOverridingElement(overridingCandidates)
					if (overridingElement !== null) {
						overridingElements += element -> overridingElement
					}
				}
			}
		}
		return elements.reject[overridingElements.containsKey(it)].toList
	}
	
	protected def List<OverridableElement> getOverridableElements(Component component) {
		val overridableElements = <OverridableElement>newArrayList
		overridableElements += component.functionDeclarations
		if (component instanceof StatechartDefinition) {
			overridableElements += component.allTransitions
		}
		if (component instanceof CompositeComponent) {
			overridableElements += component.derivedComponents
		}
		return overridableElements
	}
	
	/**
	 * Moves the overriding instances (own instances or copies of the ones of nearer supertypes) to the positions of
	 * the instances they override, so the default execution order of the inherited instances is kept, independently
	 * of the unfolding order. The given elements must start with the copies of the not overridden inherited elements
	 * (in the order of the given inherited elements).
	 */
	protected def void placeOverridingInstances(List<EObject> elements, List<? extends EObject> inheritedElements,
			Map<EObject, OverridableElement> overridingElements, Map<EObject, EObject> copies) {
		val placedElements = <EObject>newHashSet
		var index = 0
		for (inheritedElement : inheritedElements) {
			val overridingElement = overridingElements.get(inheritedElement)
			val element = if (overridingElement !== null) {
				copies.get(overridingElement) ?: overridingElement // Copy of an inherited one or an own one
			}
			else {
				copies.get(inheritedElement)
			}
			if (element !== null && placedElements.add(element)) {
				ECollections.move(elements, index, element) // Moving in place (not removing from the container)
				index++
			}
		}
	}
	
	protected def void checkSupertypes(Component subtype, List<Component> supertypes) {
		val farthestSupertype = supertypes.last
		checkState(farthestSupertype.supertype === null,
				"The supertype hierarchy of " + subtype.name + " is circular")
		for (component : subtype.selfAndSupertypes) {
			checkState(!component.eIsProxy, "A supertype of " + subtype.name + " cannot be resolved")
			checkState(component.eClass == subtype.eClass, subtype.name + " and its supertype " +
					component.name + " are not of the same kind")
			checkState(!(component instanceof AsynchronousAdapter),
					"Adapters cannot take part in inheritance: " + component.name)
			checkState(!component.contractStatechart,
					"Contract statecharts cannot take part in inheritance: " + component.name)
		}
	}
	
	protected def getInheritedAnnotations(List<Component> supertypes, List<EObject> ownAnnotations) {
		val inheritedAnnotations = newArrayList
		val specifiedKinds = <EClass>newHashSet
		specifiedKinds += ownAnnotations.map[it.eClass]
		for (supertype : supertypes) { // The nearest first
			val annotations = supertype.annotations.filter[!specifiedKinds.contains(it.eClass)].toList
			inheritedAnnotations.addAll(0, annotations) // The farthest supertype first
			specifiedKinds += annotations.map[it.eClass]
		}
		return inheritedAnnotations
	}

	// Retargeting the references to inherited elements

	/**
	 * Retargets the references to inherited elements (in the given root and its contents) to their copies in the
	 * subtypes unfolded by this unfolder, also the references via component instances.
	 * <p>
	 * The root context is the component whose elements and instances can be referenced in the root without
	 * (preceding) instance references, e.g., the component itself, or the component of a property package
	 * (in which case the first instances of component instance references can refer to any (also
	 * indirectly contained) instance).
	 */
	def void retargetReferences(EObject root, Component rootContext) {
		val objects = root.getSelfAndAllContentsOfType(EObject)
		// The references to instances are retargeted first, as the elements referenced via instances (e.g., ports in
		// port bindings) are looked up in the types of the retargeted (e.g., overriding) instances
		objects.retargetReferences(rootContext, true)
		objects.retargetReferences(rootContext, false)
	}

	protected def void retargetReferences(List<EObject> objects, Component rootContext, boolean instanceReferences) {
		for (object : objects) {
			for (reference : object.eClass.EAllReferences
					.filter[!it.containment && !it.container && it.changeable && !it.derived]
					.filter[CompositeModelPackage.Literals.COMPONENT_INSTANCE.isSuperTypeOf(it.EReferenceType) ===
						instanceReferences]) {
				if (object.eIsSet(reference)) {
					if (reference.many) {
						val values = object.eGet(reference) as List<EObject>
						for (var i = 0; i < values.size; i++) {
							val value = values.get(i)
							val copy = object.getCopy(reference, value, rootContext)
							if (copy !== null) {
								values.set(i, copy)
							}
						}
					}
					else {
						val element = object.eGet(reference) as EObject
						val copy = object.getCopy(reference, element, rootContext)
						if (copy !== null) {
							object.eSet(reference, copy)
						}
					}
				}
			}
		}
	}

	/**
	 * Returns the copy of the given referenced inherited element based on the context of the reference,
	 * or null if the element does not have to be retargeted.
	 */
	protected def EObject getCopy(EObject object, EReference reference, EObject value, Component rootContext) {
		if (!trace.isInherited(value)) {
			return null // Not an inherited element of an unfolded subtype
		}
		// References via component instances
		if (object instanceof AbstractInstancePortReference) {
			if (reference != CompositeModelPackage.Literals.ABSTRACT_INSTANCE_PORT_REFERENCE__INSTANCE) {
				return trace.get(object.instance.typeOrNull, value) // Port of the instance
			}
		}
		else if (object instanceof ComponentInstanceReferenceExpression) {
			val parent = object.parent
			if (parent !== null) {
				return trace.get(parent.componentInstance.typeOrNull, value) // Instance of the parent instance
			}
			// The first instance can be an indirectly contained instance of the root context
			return rootContext.getCopyInHierarchy(value)
		}
		else if (object instanceof ComponentInstanceElementReferenceExpression) {
			val instance = object.instance
			if (instance !== null) {
				return trace.get(instance.lastInstance.typeOrNull, value) // Element of the last instance
			}
		}
		else if (object instanceof InstanceVariableReference) { // In the mission phase annotations of statecharts
			if (reference != PhaseModelPackage.Literals.INSTANCE_VARIABLE_REFERENCE__INSTANCE) {
				return trace.get(object.instance.typeOrNull, value) // Variable of the instance
			}
		}
		else {
			// Control specifications and message queues can refer to the ports of the wrapped component
			val adapter = object.getSelfOrContainerOfType(AsynchronousAdapter)
			if (adapter !== null) {
				val copy = trace.get(adapter.wrappedComponent.typeOrNull, value)
				if (copy !== null) {
					return copy
				}
			}
		}
		// Own (inherited) element of the root context
		return trace.get(rootContext, value)
	}

	protected def EObject getCopyInHierarchy(Component component, EObject value) {
		val copy = trace.get(component, value)
		if (copy !== null) {
			return copy
		}
		// The instance can be referenced via (possibly multiple) contained instances of unfolded subtypes,
		// and as it is via instances of the declaring component and its subtypes that are not unfolded
		val declaringComponent = value.getContainerOfType(Component)
		val referencedElements = newLinkedHashSet
		val selfAndSupertypes_ = component?.selfAndSupertypes ?: #[]
		if (selfAndSupertypes_.contains(declaringComponent)) {
			referencedElements += value
		}
		val allInstances_ = component.allInstancesWithInherited.map[it.typeOrNull].filterNull
		for (type : allInstances_) {
			val instanceCopy = trace.get(type, value)
			if (instanceCopy !== null) {
				referencedElements += instanceCopy
			}
			else if (type.selfAndSupertypes.contains(declaringComponent)) {
				referencedElements += value
			}
		}
		checkState(referencedElements.size <= 1, "The reference to " + (value as ComponentInstance).name +
				" is ambiguous in " + component?.name + " as multiple contained components inherit it; " +
					"use a qualified instance reference")
		val referencedElement = referencedElements.head
		return (referencedElement !== value) ? referencedElement : null
	}

	protected def Component getTypeOrNull(ComponentInstance instance) {
		try {
			return instance.derivedType
		} catch (IllegalArgumentException e) {
			return null // Unresolved type
		}
	}

	/**
	 * Copies the references as they are (instead of retargeting the references to copied elements),
	 * as the references to inherited elements are retargeted later, depending on their context
	 * (e.g., references via instances of supertypes must not be retargeted).
	 */
	protected static class ReferencePreservingCopier extends EcoreUtil.Copier {

		new() {
			super(true /* Resolve proxies */, true /* Use original references */)
		}

		override protected copyReference(EReference eReference, EObject eObject, EObject copyEObject) {
			if (eObject.eIsSet(eReference)) {
				val element = eObject.eGet(eReference, resolveProxies)
				copyEObject.eSet(eReference, element)
			}
		}

	}

	static class Trace {
		//
		final Map<Component, List<Component>> originalSupertypes = newLinkedHashMap
		final Map<Component, Map<EObject, EObject>> mappings = newLinkedHashMap
		final Set<EObject> inheritedElements = newHashSet
		//

		protected def put(Component subtype, List<Component> supertypes, Map<EObject, EObject> mapping) {
			checkNotNull(subtype)
			checkState(!subtype.isUnfolded, subtype.name + " is already unfolded")
			val unmodifiableSupertypes = Collections.unmodifiableList(supertypes)
			originalSupertypes.put(subtype, unmodifiableSupertypes)
			val unmodifiableMapping = Collections.unmodifiableMap(mapping)
			mappings.put(subtype, unmodifiableMapping)
			inheritedElements += mapping.keySet
		}

		def isUnfolded(Component component) {
			return mappings.containsKey(component)
		}

		def getUnfoldedComponents() {
			return Collections.unmodifiableSet(mappings.keySet)
		}

		/**
		 * Returns the original (direct and indirect) supertypes of the given unfolded subtype (the nearest first).
		 */
		def getOriginalSupertypes(Component subtype) {
			checkState(subtype.isUnfolded, subtype.name + " is not unfolded")
			return originalSupertypes.get(subtype)
		}

		/**
		 * Returns the original direct supertypes of the unfolded subtypes.
		 */
		def Map<Component, Component> getDirectSupertypes() {
			val directSupertypes = <Component, Component>newLinkedHashMap
			for (subtype : originalSupertypes.keySet) {
				directSupertypes += subtype -> originalSupertypes.get(subtype).head
			}
			return directSupertypes
		}
		
		/**
		 * Returns the mapping of the (directly and indirectly contained) inherited elements to their copies
		 * in the given unfolded subtype.
		 */
		def getMapping(Component subtype) {
			checkState(subtype.isUnfolded, subtype.name + " is not unfolded")
			return mappings.get(subtype)
		}

		/**
		 * Returns whether the given element is inherited by an unfolded subtype.
		 */
		def isInherited(EObject element) {
			return inheritedElements.contains(element)
		}

		/**
		 * Returns the copy of the given inherited element in the given subtype, or null if the subtype
		 * is not unfolded or does not inherit the element.
		 */
		def <T extends EObject> T get(Component subtype, T inheritedElement) {
			val mapping = mappings.get(subtype)
			if (mapping === null) {
				return null
			}
			return mapping.get(inheritedElement) as T
		}

	}

}