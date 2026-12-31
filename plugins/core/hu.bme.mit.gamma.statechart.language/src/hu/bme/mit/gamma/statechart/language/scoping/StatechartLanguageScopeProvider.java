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
package hu.bme.mit.gamma.statechart.language.scoping;

import static com.google.common.base.Preconditions.checkState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.Scopes;
import org.eclipse.xtext.scoping.impl.SimpleScope;
import org.eclipse.xtext.xbase.lib.Functions.Function1;
import org.eclipse.xtext.xbase.lib.IterableExtensions;

import com.google.common.base.Objects;
import com.google.common.collect.Iterables;

import hu.bme.mit.gamma.action.model.Action;
import hu.bme.mit.gamma.expression.model.Declaration;
import hu.bme.mit.gamma.expression.model.ExpressionModelPackage;
import hu.bme.mit.gamma.expression.model.ParameterDeclaration;
import hu.bme.mit.gamma.expression.model.ParametricElement;
import hu.bme.mit.gamma.expression.model.TypeDeclaration;
import hu.bme.mit.gamma.statechart.composite.AbstractInstancePortReference;
import hu.bme.mit.gamma.statechart.composite.AsynchronousAdapter;
import hu.bme.mit.gamma.statechart.composite.AsynchronousComponent;
import hu.bme.mit.gamma.statechart.composite.AsynchronousComponentInstance;
import hu.bme.mit.gamma.statechart.composite.CascadeCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.ComponentInstance;
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceElementReferenceExpression;
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceEventParameterReferenceExpression;
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceEventReferenceExpression;
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceReferenceExpression;
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceStateReferenceExpression;
import hu.bme.mit.gamma.statechart.composite.CompositeComponent;
import hu.bme.mit.gamma.statechart.composite.CompositeModelPackage;
import hu.bme.mit.gamma.statechart.composite.ControlSpecification;
import hu.bme.mit.gamma.statechart.composite.MessageQueue;
import hu.bme.mit.gamma.statechart.composite.SchedulableCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.ScheduledAsynchronousCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.SynchronousComponent;
import hu.bme.mit.gamma.statechart.composite.SynchronousComponentInstance;
import hu.bme.mit.gamma.statechart.contract.AdaptiveContractAnnotation;
import hu.bme.mit.gamma.statechart.contract.ContractModelPackage;
import hu.bme.mit.gamma.statechart.contract.ScenarioContractAnnotation;
import hu.bme.mit.gamma.statechart.contract.StateContractAnnotation;
import hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures;
import hu.bme.mit.gamma.statechart.interface_.AbstractPort;
import hu.bme.mit.gamma.statechart.interface_.Component;
import hu.bme.mit.gamma.statechart.interface_.Event;
import hu.bme.mit.gamma.statechart.interface_.EventAnyPortParameterReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.EventParameterReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.EventReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.Interface;
import hu.bme.mit.gamma.statechart.interface_.InterfaceModelPackage;
import hu.bme.mit.gamma.statechart.interface_.InterfaceParameterReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.InterfaceRealization;
import hu.bme.mit.gamma.statechart.interface_.Package;
import hu.bme.mit.gamma.statechart.interface_.Port;
import hu.bme.mit.gamma.statechart.interface_.PortDeclarationReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.PortReferenceExpression;
import hu.bme.mit.gamma.statechart.phase.InstanceVariableReference;
import hu.bme.mit.gamma.statechart.phase.MissionPhaseStateAnnotation;
import hu.bme.mit.gamma.statechart.phase.PhaseModelPackage;
import hu.bme.mit.gamma.statechart.statechart.AnyPortEventReference;
import hu.bme.mit.gamma.statechart.statechart.CompositeElement;
import hu.bme.mit.gamma.statechart.statechart.EventAnyPortReference;
import hu.bme.mit.gamma.statechart.statechart.PortEventReference;
import hu.bme.mit.gamma.statechart.statechart.RaiseEventAction;
import hu.bme.mit.gamma.statechart.statechart.Region;
import hu.bme.mit.gamma.statechart.statechart.State;
import hu.bme.mit.gamma.statechart.statechart.StateNode;
import hu.bme.mit.gamma.statechart.statechart.StateReferenceExpression;
import hu.bme.mit.gamma.statechart.statechart.StatechartDefinition;
import hu.bme.mit.gamma.statechart.statechart.StatechartModelPackage;
import hu.bme.mit.gamma.statechart.statechart.Transition;
import hu.bme.mit.gamma.statechart.util.StatechartUtil;

public class StatechartLanguageScopeProvider extends AbstractStatechartLanguageScopeProvider {

	public StatechartLanguageScopeProvider() {
		super.util = StatechartUtil.INSTANCE;
	}
	
	/**
	 * Returns the scope of the given reference, in which the members of the own and imported packages can be referred
	 * to by their qualified names, too (e.g., ~package::member), see {@link PackageMemberScope}, and the state nodes
	 * of transitions by their paths (e.g., main.A.inner.B), see {@link StateNodeScope}.
	 */
	@Override
	public IScope getScope(final EObject context, final EReference reference) {
		IScope scope = getUnqualifiedScope(context, reference);
		if (StateNodeScope.isStateNodeReference(reference) && context instanceof Transition) {
			// Only for the transition itself, not for the recursive calls building the scope
			StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(context);
			if (statechart != null) {
				return new StateNodeScope(scope,
						StatechartModelDerivedFeatures.getAllStateNodesWithInherited(statechart));
			}
		}
		if (PackageMemberScope.isPackageMemberReference(reference)) {
			Package containingPackage = ecoreUtil.getSelfOrContainerOfType(context, Package.class);
			if (containingPackage != null) {
				List<Package> packages = getPackagesInResolutionOrder(containingPackage);
				return new PackageMemberScope(scope, packages, reference.getEReferenceType());
			}
		}
		return scope;
	}

	// Package members

	/**
	 * Returns the given package and its imports in the order in which the simple names of their members are resolved:
	 * the members of the own package shadow the same-named members of the imported packages, and the members of an
	 * import shadow the same-named members of the subsequent imports (the same order is used for every kind of
	 * package member, i.e., components, interfaces, type declarations, constants and functions).
	 */
	protected List<Package> getPackagesInResolutionOrder(Package _package) {
		return new ArrayList<Package>(
				StatechartModelDerivedFeatures.getSelfAndImports(_package)); // Own package, then the imports in order
	}

	/**
	 * Returns the members of the package containing the given context and of its imports in resolution order
	 * (see {@link #getPackagesInResolutionOrder(Package)}), so the first member with a given name is visible.
	 */
	protected <T> List<T> getPackageMembers(EObject context,
			java.util.function.Function<? super Package, ? extends Collection<? extends T>> getMembers) {
		Package _package = StatechartModelDerivedFeatures.getContainingPackage(context);
		List<T> members = new ArrayList<T>();
		for (Package resolvedPackage : getPackagesInResolutionOrder(_package)) {
			members.addAll(
					getMembers.apply(resolvedPackage));
		}
		return members;
	}

	protected IScope getUnqualifiedScope(final EObject context, final EReference reference) {

		// Statechart

		try {
			// Inheritance
			if (reference == InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE) {
				// Only components of the same kind can be supertypes
				List<Component> components = getPackageMembers(context, Package::getComponents).stream()
						.filter(it -> it != context && it.eClass() == context.eClass()).toList();
				return Scopes.scopeFor(components);
			}
			// Adaptive
			if (context instanceof AdaptiveContractAnnotation &&
					reference == ContractModelPackage.Literals.ADAPTIVE_CONTRACT_ANNOTATION__MONITORED_COMPONENT ||
					context instanceof ScenarioContractAnnotation && // Scenario contract
					reference == ContractModelPackage.Literals.SCENARIO_CONTRACT_ANNOTATION__MONITORED_COMPONENT) {
				List<Component> allComponents = getPackageMembers(context, Package::getComponents);
				// If we want to merge adaptive scenario and behavior descriptions, it makes sense to monitor the parent statechart
				// StatechartDefinition parentStatechart = StatechartModelDerivedFeatures.getContainingStatechart(context);
				// allComponents.remove(parentStatechart);
				return Scopes.scopeFor(allComponents);
			}
			if (context instanceof StateContractAnnotation &&
					reference == ContractModelPackage.Literals.STATE_CONTRACT_ANNOTATION__CONTRACT_STATECHART) {
				StatechartDefinition parentStatechart = StatechartModelDerivedFeatures.getContainingStatechart(context);
				List<Component> allComponents = getPackageMembers(context, Package::getComponents).stream()
						.filter(it -> it instanceof StatechartDefinition && it != parentStatechart).toList();
				return Scopes.scopeFor(allComponents);
			}
			// Phase
			if (context instanceof InstanceVariableReference &&
					reference == PhaseModelPackage.Literals.INSTANCE_VARIABLE_REFERENCE__VARIABLE) {
				MissionPhaseStateAnnotation container = ecoreUtil.getContainerOfType(context, MissionPhaseStateAnnotation.class);
				ComponentInstance instance = container.getComponent();
				Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
				if (type instanceof StatechartDefinition statechart) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getVariableDeclarationsWithInherited(statechart));
				}
			}
			// Transitions
			if (reference == StatechartModelPackage.Literals.TRANSITION__TARGET_STATE) {
				if (context instanceof Transition transition) { // Start
					StateNode sourceState = transition.getSourceState();
					Region parentRegion = StatechartModelDerivedFeatures.getParentRegion(sourceState);
					IScope parentScope = getParentScope(parentRegion.eContainer(), reference);
					IScope scope = getScope(parentRegion, StatechartModelPackage.Literals.TRANSITION__SOURCE_STATE); // Reusing code
					StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(transition);
					if (StatechartModelDerivedFeatures.hasSupertype(statechart)) {
						// The state nodes of the statechart and its supertypes (with a lower priority)
						IScope hierarchyScope = Scopes.scopeFor(
								StatechartModelDerivedFeatures.getAllStateNodesWithInherited(statechart));
						return embedScopes(
								List.of(hierarchyScope, parentScope, scope));
					}
					return embedScopes(
							List.of(parentScope, scope));
				}
				if (context instanceof StatechartDefinition statechartDefinition) { // End
					Collection<StateNode> allStateNodes = StatechartModelDerivedFeatures.getAllStateNodes(statechartDefinition);
					return  Scopes.scopeFor(allStateNodes);
				}
				if (context instanceof Region region) { // Middle
					IScope parentScope = getParentScope(context, reference);
					List<StateNode> stateNodes = region.getStateNodes();
					return Scopes.scopeFor(stateNodes, parentScope);
				}
				else { // Middle (state element)
					return getParentScope(context, reference);
				}
			}
			if (reference == StatechartModelPackage.Literals.TRANSITION__SOURCE_STATE) {
				if (context instanceof Transition) {
					StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(context);
					if (StatechartModelDerivedFeatures.hasSupertype(statechart)) {
						// The state nodes of the supertypes have a lower priority (farthest supertype first)
						List<Component> hierarchy = new ArrayList<Component>(
								StatechartModelDerivedFeatures.getSelfAndSupertypes(statechart));
						Collections.reverse(hierarchy);
						List<IScope> scopes = new ArrayList<IScope>();
						for (Component component : hierarchy) {
							scopes.add(
									getScope(component, reference));
						}
						return embedScopes(scopes);
					}
					return getScope(statechart, reference);
				}
				if (context instanceof CompositeElement composite) {
					List<Region> regions = composite.getRegions();
					List<IScope> scopes = new ArrayList<IScope>();
					for (Region region : regions) {
						IScope scope = getScope(region, reference);
						scopes.add(scope);
					}
					return embedScopes(scopes);
				}
				if (context instanceof Region region) {
					List<StateNode> stateNodes = region.getStateNodes();
					List<IScope> scopes = new ArrayList<IScope>();
					for (State state : StatechartModelDerivedFeatures.getStates(region)) {
						IScope scope = getScope(state, reference);
						scopes.add(scope);
					}
					IScope parentScope = embedScopes(scopes);
					return Scopes.scopeFor(stateNodes, parentScope);
				}
			}
			if (reference == StatechartModelPackage.Literals.TIMEOUT_ACTION__TIMEOUT_DECLARATION ||
					reference == StatechartModelPackage.Literals.TIMEOUT_EVENT_REFERENCE__TIMEOUT ||
					reference == StatechartModelPackage.Literals.TIMEOUT_REFERENCE_EXPRESSION__TIMEOUT) {
				StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(context);
				if (StatechartModelDerivedFeatures.hasSupertype(statechart)) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getTimeoutDeclarationsWithInherited(statechart));
				}
			}
			// Ports of statecharts (default scoping cannot see inherited ones)
			if (reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT &&
					!(context instanceof AbstractInstancePortReference)) {
				Component component = StatechartModelDerivedFeatures.getContainingComponent(context);
				if (component instanceof StatechartDefinition statechart &&
						StatechartModelDerivedFeatures.hasSupertype(statechart)) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getAllPortsWithInherited(statechart));
				}
			}
			//
			if (context instanceof RaiseEventAction raiseEventAction && 
					reference == InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT) {
				Port port = raiseEventAction.getPort();
				// Not only in events are returned as less-aware users tend to write in events on actions
				return Scopes.scopeFor(
						StatechartModelDerivedFeatures.getOutputEvents(port),
							Scopes.scopeFor(StatechartModelDerivedFeatures.getAllEvents(port)));
			}
			/* Without such scoping rules, the following exception is thrown:
			 * Caused By: org.eclipse.xtext.conversion.ValueConverterException: ID 'Test.testIn.testInValue'
			 * contains invalid characters: '.' (0x2e) */
			// Valueof
			if (context instanceof EventParameterReferenceExpression &&
					reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT) {
				Component component = StatechartModelDerivedFeatures.getContainingComponent(context);				
				List<Port> allPorts = StatechartModelDerivedFeatures.getAllPortsWithInherited(component);
				return Scopes.scopeFor(allPorts);
			}
			if ((context instanceof EventParameterReferenceExpression || context instanceof PortEventReference)  &&
					reference == InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT) {
				PortReferenceExpression portReferenceExpression = (PortReferenceExpression) context;
				Port port = portReferenceExpression.getPort();
				checkState(port != null);
				List<Event> inputEvents = StatechartModelDerivedFeatures.getInputEvents(port);
				List<Event> parentInputEvents = StatechartModelDerivedFeatures.getParentInputEvents(port);
				List<Event> allEvents = StatechartModelDerivedFeatures.getAllEvents(port); // Guarantee
				inputEvents.removeAll(parentInputEvents);
				IScope scopes = embedScopes2(
						List.of(allEvents, parentInputEvents, inputEvents));
				return scopes;
			}
			if (context instanceof EventAnyPortParameterReferenceExpression expression &&
					reference == InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT) {
				Interface _interface = expression.getInterface();
				List<Event> events = StatechartModelDerivedFeatures.getEvents(_interface);
				List<Event> parentEvents = StatechartModelDerivedFeatures.getParentEvents(_interface);
				IScope scopes = embedScopes2(
						List.of(parentEvents, events));
				return scopes;
			}
			if (context instanceof EventReferenceExpression expression &&
					reference == ExpressionModelPackage.Literals.ABSTRACT_DIRECT_REFERENCE_EXPRESSION__DECLARATION) {
				Event event = expression.getEvent();
				List<ParameterDeclaration> parameterDeclarations = event.getParameterDeclarations();
				return Scopes.scopeFor(parameterDeclarations);
			}
			if (reference == StatechartModelPackage.Literals.STATE_REFERENCE_EXPRESSION__REGION) {
				StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(context);
				Collection<Region> allRegions = StatechartModelDerivedFeatures.getAllRegionsWithInherited(statechart);
				return Scopes.scopeFor(allRegions);
			}
			if (context instanceof StateReferenceExpression stateReferenceExpression &&
					reference == StatechartModelPackage.Literals.STATE_REFERENCE_EXPRESSION__STATE) {
				Region region = stateReferenceExpression.getRegion();
				List<State> states = StatechartModelDerivedFeatures.getStates(region);
				return Scopes.scopeFor(states);
			}
			if (context instanceof InterfaceParameterReferenceExpression interfaceParameterReferenceExpression) {
				if (reference == ExpressionModelPackage.Literals.ABSTRACT_DIRECT_REFERENCE_EXPRESSION__DECLARATION) {
					Event event = interfaceParameterReferenceExpression.getEvent();					
					checkState(event != null);
					return Scopes.scopeFor(
							event.getParameterDeclarations());
				}
				else if (reference == InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT) {
					Interface _interface = StatechartModelDerivedFeatures.getContainingInterface(interfaceParameterReferenceExpression);	
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getAllEvents(_interface));
				}
			}
			
			// Composite system

			// Ports
			if (context instanceof InterfaceRealization &&
					reference == InterfaceModelPackage.Literals.INTERFACE_REALIZATION__INTERFACE ||
					reference == StatechartModelPackage.Literals.EVENT_ANY_PORT_REFERENCE__INTERFACE || 
					reference == InterfaceModelPackage.Literals.EVENT_ANY_PORT_PARAMETER_REFERENCE_EXPRESSION__INTERFACE) {
				List<Interface> interfaces = getPackageMembers(context, Package::getInterfaces);
				return Scopes.scopeFor(interfaces);
			}
			if (reference == InterfaceModelPackage.Literals.INTERFACE__PARENTS) {
				List<Interface> interfaces = getPackageMembers(context, Package::getInterfaces).stream()
						.filter(it -> it != context).toList();
				return Scopes.scopeFor(interfaces);
			}
			if (reference == CompositeModelPackage.Literals.PORT_BINDING__COMPOSITE_SYSTEM_PORT) {
				// Valid in the case of mission phase statecharts?
				Component type = ecoreUtil.getSelfOrContainerOfType(context, Component.class);
				List<Port> ports = StatechartModelDerivedFeatures.getAllPortsWithInherited(type);
				return Scopes.scopeFor(ports);
			}
			if (reference == CompositeModelPackage.Literals.COMPOSITE_PORT_BINDING__COMPOSITE_SYSTEM_PORT) {
				Component type = ecoreUtil.getSelfOrContainerOfType(context, Component.class);
				if (StatechartModelDerivedFeatures.hasSupertype(type)) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getAllCompositePortsWithInherited(type));
				}
			}
			if (reference == InterfaceModelPackage.Literals.COMPOSITE_PORT__PORTS) {
				Component type = ecoreUtil.getSelfOrContainerOfType(context, Component.class);
				if (StatechartModelDerivedFeatures.hasSupertype(type)) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getAllAbstractPortsWithInherited(type));
				}
			}
			if (reference == CompositeModelPackage.Literals.ABSTRACT_INSTANCE_PORT_REFERENCE__INSTANCE) {
				Component type = ecoreUtil.getSelfOrContainerOfType(context, Component.class);
				if (StatechartModelDerivedFeatures.hasSupertype(type)) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getInstancesWithInherited(type));
				}
			}
			if (context instanceof AbstractInstancePortReference portInstance && 
					(reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT || reference == CompositeModelPackage.Literals.INSTANCE_COMPOSITE_PORT_REFERENCE__COMPOSITE_PORT)) {
				ComponentInstance instance = portInstance.getInstance();
				Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
				if (type == null) {
					return super.getScope(context, reference); 
				}
				List<? extends AbstractPort> ports = (reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT) ?
						StatechartModelDerivedFeatures.getAllPortsWithInherited(type) :
						StatechartModelDerivedFeatures.getAllCompositePortsWithInherited(type);
				return Scopes.scopeFor(ports);
			}
			if (context instanceof CompositeComponent component &&
					(reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT || reference == CompositeModelPackage.Literals.INSTANCE_COMPOSITE_PORT_REFERENCE__COMPOSITE_PORT)) {
				// If the branch above does not handle it
				List<? extends ComponentInstance> components = StatechartModelDerivedFeatures.getInstancesWithInherited(component);
				Collection<AbstractPort> ports = new HashSet<AbstractPort>();
				components.stream().map(it -> StatechartModelDerivedFeatures.getDerivedType(it))
								.map(type -> reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT ?
										StatechartModelDerivedFeatures.getAllPortsWithInherited(type) :
										StatechartModelDerivedFeatures.getAllCompositePortsWithInherited(type))
								.forEach(it -> ports.addAll(it));
				return Scopes.scopeFor(ports); 
			}
			// Types
			if (context instanceof SynchronousComponentInstance && reference == CompositeModelPackage.Literals.SYNCHRONOUS_COMPONENT_INSTANCE__TYPE) {
				EObject container = context.eContainer();
				List<Component> components = getPackageMembers(context, Package::getComponents).stream()
						.filter(it -> it instanceof SynchronousComponent && it != container).toList();
				return Scopes.scopeFor(components);
			}
			if (context instanceof AsynchronousComponentInstance && reference == CompositeModelPackage.Literals.ASYNCHRONOUS_COMPONENT_INSTANCE__TYPE) {
				EObject container = context.eContainer();
				List<Component> components = getPackageMembers(context, Package::getComponents).stream()
						.filter(it -> it instanceof AsynchronousComponent && it != container).toList();
				return Scopes.scopeFor(components);
			}
			if (reference == CompositeModelPackage.Literals.COMPONENT_INSTANCE_REFERENCE_EXPRESSION__COMPONENT_INSTANCE) {
				// Execution list
				if (context instanceof CascadeCompositeComponent cascade) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getInstancesWithInherited(cascade));
				}
				if (context instanceof ScheduledAsynchronousCompositeComponent scheduled) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getInstancesWithInherited(scheduled));
				}
				// Execution list elements of subtypes (default scoping cannot see the inherited instances)
				EObject container = context.eContainer();
				EStructuralFeature containingFeature = context.eContainingFeature();
				if (container instanceof SchedulableCompositeComponent schedulable &&
						(containingFeature == CompositeModelPackage.Literals.SCHEDULABLE_COMPOSITE_COMPONENT__EXECUTION_LIST ||
							containingFeature == CompositeModelPackage.Literals.SCHEDULABLE_COMPOSITE_COMPONENT__INITIAL_EXECUTION_LIST) &&
						StatechartModelDerivedFeatures.hasSupertype(schedulable)) {
					return Scopes.scopeFor(
							StatechartModelDerivedFeatures.getInstancesWithInherited(schedulable));
				}
			}
			
			// Asynchronous adapter-specific rules
			if ((context instanceof PortEventReference || context instanceof AnyPortEventReference)
					&& reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT) {
				AsynchronousAdapter wrapper = ecoreUtil.getContainerOfType(context, AsynchronousAdapter.class);
				if (wrapper != null) {
					// Derived feature "allPorts" does not work all the time
					Collection<Port> ports = StatechartModelDerivedFeatures.getAllPorts(wrapper);
					return Scopes.scopeFor(ports);
				}
			}
			if ((context instanceof MessageQueue || context instanceof ControlSpecification) &&
					reference == InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT) {
				AsynchronousAdapter wrapper = ecoreUtil.getContainerOfType(context, AsynchronousAdapter.class);
				return Scopes.scopeFor(
						StatechartModelDerivedFeatures.getAllPorts(wrapper));
			}
			if ((context instanceof MessageQueue || context instanceof ControlSpecification) &&
					reference == InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT) {
				AsynchronousAdapter wrapper = ecoreUtil.getContainerOfType(context, AsynchronousAdapter.class);
				Collection<Event> events = new HashSet<Event>();
				List<Port> ports = StatechartModelDerivedFeatures.getAllPorts(wrapper);
				ports.stream()
						.forEach(it -> events.addAll(StatechartModelDerivedFeatures.getInputEvents(it)));
				return Scopes.scopeFor(events);
			}
			if (reference == InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT) {
				// If the branch above does not work
				Collection<Event> inputEvents = new ArrayList<Event>();
				Collection<Event> allEvents = new ArrayList<Event>();
				// Not only in events are returned as less-aware users tend to write out events on triggers
				StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(context);
				List<Port> statechartPorts = StatechartModelDerivedFeatures.getAllPortsWithInherited(statechart);
				
				List<Port> ports = new ArrayList<Port>();
				if (context instanceof PortEventReference portEventReference) {
					ports.add(
							portEventReference.getPort());
				}
				else if (context instanceof EventAnyPortReference eventAnyPortReference) {
					Interface interface_ = eventAnyPortReference.getInterface();
					if (interface_ != null) {
						List<Event> events = StatechartModelDerivedFeatures.getEvents(interface_);
						List<Event> allEvents2 = StatechartModelDerivedFeatures.getAllEvents(interface_);
						return embedScopes2(
								List.of(allEvents2, events));
					}
					else {
						ports.addAll(statechartPorts);
					}
				}
				else {
					ports.addAll(statechartPorts);
				}
				
				for (Port port : ports) {
					inputEvents.addAll(
							StatechartModelDerivedFeatures.getInputEvents(port));
					allEvents.addAll(
							StatechartModelDerivedFeatures.getAllEvents(port));
				}
				return Scopes.scopeFor(inputEvents,
						Scopes.scopeFor(allEvents));
			}
			if (reference == ExpressionModelPackage.Literals.ABSTRACT_DIRECT_REFERENCE_EXPRESSION__DECLARATION) {
				// 0. Interface declarations
				PortDeclarationReferenceExpression portDeclarationReference = ecoreUtil.getSelfOrContainerOfType(context, PortDeclarationReferenceExpression.class);
				if (portDeclarationReference != null) {
					Port port = portDeclarationReference.getPort();
					Interface _interface = StatechartModelDerivedFeatures.getInterface(port);
					Collection<Declaration> declarations = new ArrayList<Declaration>();
					declarations.addAll(
							_interface.getVariableDeclarations());
					declarations.addAll(
							_interface.getFunctionDeclarations());
					return Scopes.scopeFor(declarations);
				}
				// 1. Local declarations
				Action actionContainer = ecoreUtil.getSelfOrContainerOfType(context, Action.class);
				if (actionContainer != null) {
					// Super takes care of the parent scopes
					IScope scope = super.getScope(actionContainer, reference);
					return scope;
				}
				// 2. Variable declarations < parameter declarations < constant declarations - function declarations
				IScope scope = IScope.NULLSCOPE;
				ParametricElement element = ecoreUtil.getSelfOrContainerOfType(context, ParametricElement.class);
				if (element != null) {
					IScope parentScope = super.getScope(context, reference); // Parameters and constants
					if (element instanceof Component component && StatechartModelDerivedFeatures.hasSupertype(component)) {
						// Inherited parameters, variables and function implementations
						Collection<Declaration> inheritedDeclarations = new ArrayList<Declaration>();
						for (Component supertype : StatechartModelDerivedFeatures.getSupertypes(component)) {
							inheritedDeclarations.addAll(
									supertype.getParameterDeclarations());
							inheritedDeclarations.addAll(
									supertype.getFunctionDeclarations());
							if (supertype instanceof StatechartDefinition superStatechart) {
								inheritedDeclarations.addAll(
										superStatechart.getVariableDeclarations());
							}
						}
						parentScope = Scopes.scopeFor(inheritedDeclarations, parentScope);
					}
					if (element instanceof StatechartDefinition statechart) {
						Collection<Declaration> declarations = new ArrayList<Declaration>();
						declarations.addAll(
								statechart.getVariableDeclarations());
						declarations.addAll(
								statechart.getFunctionDeclarations());
						
						// Direct references to port declarations
//						declarations.addAll(
//								StatechartModelDerivedFeatures.getAllInterfaceVariableDeclarations(statechart));
//						declarations.addAll(
//								StatechartModelDerivedFeatures.getAllInterfaceFunctionDeclarations(statechart));
						
						scope = Scopes.scopeFor(declarations, parentScope);
					}
					else {
						scope = parentScope;
					}
				}
				// 3. Imports
				Package containingPackage = StatechartModelDerivedFeatures.getContainingPackage(context);
				// Earlier imports are stronger (see getPackagesInResolutionOrder): in each iteration, the scope built
				// so far becomes the inner scope and the next import becomes its parent
				List<Package> imports = StatechartModelDerivedFeatures.getImportedPackages(containingPackage);
				for (Package _import : imports) {
					IScope parent = super.getScope(_import, reference);
					scope = new SimpleScope(parent, scope.getAllElements());
				}
				// 4. Interface declarations
				if (context instanceof Interface _interface) {
					Collection<Declaration> declarations = new ArrayList<Declaration>();
					declarations.addAll(
							_interface.getFunctionDeclarations());
					scope = Scopes.scopeFor(declarations);
				}
				
				return scope;
			}
		} catch (NullPointerException e) {
			// Nullptr exception is thrown if the scope turns out to be empty
			// This can be due to modeling error of the user, e.g., there are no in events on the specified ports
			return super.getScope(context, reference);
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		return super.getScope(context, reference);
	}
	
	//
	
	protected IScope handleTypeDeclarationAndComponentInstanceElementReferences(EObject context,
			EReference reference, Collection<? extends Package> packages, Component component) {
		IScope typeScope = handleTypeDeclarationReferences(context, reference, packages);
		if (typeScope != null) {
			return typeScope;
		}
		IScope componentInstanceElementScope = handleComponentInstanceElementReferences(context, reference, component);
		if (componentInstanceElementScope != null) {
			return componentInstanceElementScope;
		}
		
		return null;
	}

	protected IScope handleTypeDeclarationReferences(EObject context, EReference reference,
			Collection<? extends Package> packages) {
		boolean _equals = Objects.equal(reference, ExpressionModelPackage.Literals.TYPE_REFERENCE__REFERENCE);
		if (_equals) {
			Function1<Package, List<TypeDeclaration>> _function = (Package it) -> {	return it.getTypeDeclarations(); };
			Iterable<TypeDeclaration> typeDeclarations = Iterables.<TypeDeclaration>concat(IterableExtensions.map(packages, _function));
			return Scopes.scopeFor(typeDeclarations);
		}
		
		return null;
	}

	protected IScope handleComponentInstanceElementReferences(EObject context, EReference reference, Component component) {
		if (Objects.equal(reference, CompositeModelPackage.Literals.COMPONENT_INSTANCE_REFERENCE_EXPRESSION__COMPONENT_INSTANCE)) {
			ComponentInstanceReferenceExpression instanceContainer = this.ecoreUtil
					.getSelfOrContainerOfType(context, ComponentInstanceReferenceExpression.class);
			ComponentInstanceReferenceExpression _parent = null;
			if (instanceContainer != null) {
				_parent = StatechartModelDerivedFeatures.getParent(instanceContainer);
			}
			ComponentInstanceReferenceExpression parent = _parent;
			List<ComponentInstance> instances = null;
			if (parent == null) {
				instances = StatechartModelDerivedFeatures.getAllInstancesWithInherited(component);
			}
			else {
				instances = StatechartModelDerivedFeatures.getInstancesWithInherited(
						StatechartModelDerivedFeatures.getDerivedType(parent.getComponentInstance()));
			}
			
			return Scopes.scopeFor(instances);
		}
		if (context instanceof ComponentInstanceElementReferenceExpression instanceElementReference) {
			ComponentInstance instance = StatechartModelDerivedFeatures.getLastInstance(instanceElementReference.getInstance());
			Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
			if (type != null) {
				if (type instanceof StatechartDefinition statechart) {
					boolean _equals_1 = Objects.equal(reference, StatechartModelPackage.Literals.STATE_REFERENCE_EXPRESSION__REGION);
					if (_equals_1) {
						return Scopes.scopeFor(StatechartModelDerivedFeatures.getAllRegionsWithInherited(statechart));
					}
					boolean _equals_2 = Objects.equal(reference, StatechartModelPackage.Literals.STATE_REFERENCE_EXPRESSION__STATE);
					if (_equals_2) {
						ComponentInstanceStateReferenceExpression stateConfigurationReference = (ComponentInstanceStateReferenceExpression) context;
						Region region = stateConfigurationReference.getRegion();
						return Scopes.scopeFor(StatechartModelDerivedFeatures.getStates(region));
					}
					boolean _equals_3 = Objects.equal(reference, ExpressionModelPackage.Literals.ABSTRACT_DIRECT_REFERENCE_EXPRESSION__DECLARATION);
					if (_equals_3) {
						if (context instanceof ComponentInstanceEventParameterReferenceExpression eventParameterReference) {
							Event event = eventParameterReference.getEvent();
							return Scopes.scopeFor(event.getParameterDeclarations());
						}
						return Scopes.scopeFor(StatechartModelDerivedFeatures.getVariableDeclarationsWithInherited(statechart));
					}
					if (Objects.equal(reference, InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT)) {
						return Scopes.scopeFor(StatechartModelDerivedFeatures.getAllPortsWithInherited(statechart));
					}
					if (Objects.equal(reference, InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT)) {
						if (context instanceof ComponentInstanceEventReferenceExpression eventReference) {
							Port port = eventReference.getPort();
							boolean _eIsProxy = port.eIsProxy();
							boolean _not = (!_eIsProxy);
							if (_not) {
								return Scopes.scopeFor(StatechartModelDerivedFeatures.getAllEvents(port));
							}
						}
						if (context instanceof ComponentInstanceEventParameterReferenceExpression eventParameterReference) {
							Port port_1 = eventParameterReference.getPort();
							boolean _eIsProxy_1 = port_1.eIsProxy();
							boolean _not_1 = !_eIsProxy_1;
							if (_not_1) {
								return Scopes.scopeFor(StatechartModelDerivedFeatures.getOutputEvents(port_1));
							}
						}
					}
				}
				else if (type instanceof AsynchronousAdapter adapter) {
					if (Objects.equal(reference, CompositeModelPackage.Literals.MESSAGE_QUEUE_REFERENCE_EXPRESSION__QUEUE)) {
						return Scopes.scopeFor(adapter.getMessageQueues());
					}
				}
			}
		}
		
		return null;
	}
	
}