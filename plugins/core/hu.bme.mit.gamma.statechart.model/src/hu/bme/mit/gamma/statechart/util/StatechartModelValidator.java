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
package hu.bme.mit.gamma.statechart.util;

import java.math.BigInteger;
import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import hu.bme.mit.gamma.action.model.Action;
import hu.bme.mit.gamma.action.model.ActionModelPackage;
import hu.bme.mit.gamma.action.model.AssignmentStatement;
import hu.bme.mit.gamma.action.model.Branch;
import hu.bme.mit.gamma.action.model.ExpressionStatement;
import hu.bme.mit.gamma.action.model.ProcedureDeclaration;
import hu.bme.mit.gamma.action.util.ActionModelValidator;
import hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures;
import hu.bme.mit.gamma.expression.model.ArgumentedElement;
import hu.bme.mit.gamma.expression.model.ArrayTypeDefinition;
import hu.bme.mit.gamma.expression.model.BooleanTypeDefinition;
import hu.bme.mit.gamma.expression.model.DecimalTypeDefinition;
import hu.bme.mit.gamma.expression.model.Declaration;
import hu.bme.mit.gamma.expression.model.DirectReferenceExpression;
import hu.bme.mit.gamma.expression.model.ElseExpression;
import hu.bme.mit.gamma.expression.model.EnumerationLiteralDefinition;
import hu.bme.mit.gamma.expression.model.EnumerationLiteralExpression;
import hu.bme.mit.gamma.expression.model.EnumerationTypeDefinition;
import hu.bme.mit.gamma.expression.model.Expression;
import hu.bme.mit.gamma.expression.model.ExpressionModelPackage;
import hu.bme.mit.gamma.expression.model.FunctionAccessExpression;
import hu.bme.mit.gamma.expression.model.FunctionDeclaration;
import hu.bme.mit.gamma.expression.model.IntegerTypeDefinition;
import hu.bme.mit.gamma.expression.model.NamedElement;
import hu.bme.mit.gamma.expression.model.OverridableElement;
import hu.bme.mit.gamma.expression.model.ParameterDeclaration;
import hu.bme.mit.gamma.expression.model.RationalTypeDefinition;
import hu.bme.mit.gamma.expression.model.RecordTypeDefinition;
import hu.bme.mit.gamma.expression.model.ReferenceExpression;
import hu.bme.mit.gamma.expression.model.Type;
import hu.bme.mit.gamma.expression.model.TypeDeclaration;
import hu.bme.mit.gamma.expression.model.TypeDefinition;
import hu.bme.mit.gamma.expression.model.TypeReference;
import hu.bme.mit.gamma.expression.model.VariableDeclaration;
import hu.bme.mit.gamma.statechart.composite.AbstractAsynchronousCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.AbstractSynchronousCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.AsynchronousAdapter;
import hu.bme.mit.gamma.statechart.composite.AsynchronousComponent;
import hu.bme.mit.gamma.statechart.composite.AsynchronousComponentInstance;
import hu.bme.mit.gamma.statechart.composite.AsynchronousCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.BroadcastChannel;
import hu.bme.mit.gamma.statechart.composite.CascadeCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.Channel;
import hu.bme.mit.gamma.statechart.composite.ComponentInstance;
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceReferenceExpression;
import hu.bme.mit.gamma.statechart.composite.CompositeChannel;
import hu.bme.mit.gamma.statechart.composite.CompositeComponent;
import hu.bme.mit.gamma.statechart.composite.CompositeModelPackage;
import hu.bme.mit.gamma.statechart.composite.CompositePortBinding;
import hu.bme.mit.gamma.statechart.composite.ControlSpecification;
import hu.bme.mit.gamma.statechart.composite.EventPassing;
import hu.bme.mit.gamma.statechart.composite.InstanceCompositePortReference;
import hu.bme.mit.gamma.statechart.composite.InstancePortReference;
import hu.bme.mit.gamma.statechart.composite.MessageQueue;
import hu.bme.mit.gamma.statechart.composite.PortBinding;
import hu.bme.mit.gamma.statechart.composite.SchedulableCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.ScheduledAsynchronousCompositeComponent;
import hu.bme.mit.gamma.statechart.composite.SimpleChannel;
import hu.bme.mit.gamma.statechart.composite.SynchronousComponent;
import hu.bme.mit.gamma.statechart.composite.SynchronousComponentInstance;
import hu.bme.mit.gamma.statechart.contract.AdaptiveContractAnnotation;
import hu.bme.mit.gamma.statechart.contract.ContractModelPackage;
import hu.bme.mit.gamma.statechart.contract.ScenarioContractAnnotation;
import hu.bme.mit.gamma.statechart.contract.StateContractAnnotation;
import hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures;
import hu.bme.mit.gamma.statechart.interface_.AbstractPort;
import hu.bme.mit.gamma.statechart.interface_.AnyTrigger;
import hu.bme.mit.gamma.statechart.interface_.Clock;
import hu.bme.mit.gamma.statechart.interface_.Component;
import hu.bme.mit.gamma.statechart.interface_.CompositePort;
import hu.bme.mit.gamma.statechart.interface_.Event;
import hu.bme.mit.gamma.statechart.interface_.EventDirection;
import hu.bme.mit.gamma.statechart.interface_.EventParameterReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.EventTrigger;
import hu.bme.mit.gamma.statechart.interface_.Import;
import hu.bme.mit.gamma.statechart.interface_.Interface;
import hu.bme.mit.gamma.statechart.interface_.InterfaceModelPackage;
import hu.bme.mit.gamma.statechart.interface_.InterfaceRealization;
import hu.bme.mit.gamma.statechart.interface_.OccurrenceReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.Package;
import hu.bme.mit.gamma.statechart.interface_.Persistency;
import hu.bme.mit.gamma.statechart.interface_.Port;
import hu.bme.mit.gamma.statechart.interface_.PortDeclarationReferenceExpression;
import hu.bme.mit.gamma.statechart.interface_.RealizationMode;
import hu.bme.mit.gamma.statechart.interface_.SimpleTrigger;
import hu.bme.mit.gamma.statechart.interface_.TimeSpecification;
import hu.bme.mit.gamma.statechart.interface_.Trigger;
import hu.bme.mit.gamma.statechart.phase.History;
import hu.bme.mit.gamma.statechart.phase.InstanceVariableReference;
import hu.bme.mit.gamma.statechart.phase.MissionPhaseStateAnnotation;
import hu.bme.mit.gamma.statechart.phase.PhaseModelPackage;
import hu.bme.mit.gamma.statechart.phase.VariableBinding;
import hu.bme.mit.gamma.statechart.statechart.AbstractTransition;
import hu.bme.mit.gamma.statechart.statechart.AnyPortEventReference;
import hu.bme.mit.gamma.statechart.statechart.AsynchronousStatechartDefinition;
import hu.bme.mit.gamma.statechart.statechart.ChoiceState;
import hu.bme.mit.gamma.statechart.statechart.ClockTickReference;
import hu.bme.mit.gamma.statechart.statechart.ComplexTrigger;
import hu.bme.mit.gamma.statechart.statechart.EntryState;
import hu.bme.mit.gamma.statechart.statechart.ForkState;
import hu.bme.mit.gamma.statechart.statechart.InitialState;
import hu.bme.mit.gamma.statechart.statechart.JoinState;
import hu.bme.mit.gamma.statechart.statechart.MergeState;
import hu.bme.mit.gamma.statechart.statechart.OnCycleTrigger;
import hu.bme.mit.gamma.statechart.statechart.OpaqueTrigger;
import hu.bme.mit.gamma.statechart.statechart.OrthogonalRegionSchedulingOrder;
import hu.bme.mit.gamma.statechart.statechart.PortEventReference;
import hu.bme.mit.gamma.statechart.statechart.PseudoState;
import hu.bme.mit.gamma.statechart.statechart.RaiseEventAction;
import hu.bme.mit.gamma.statechart.statechart.Region;
import hu.bme.mit.gamma.statechart.statechart.SchedulingOrder;
import hu.bme.mit.gamma.statechart.statechart.SetTimeoutAction;
import hu.bme.mit.gamma.statechart.statechart.State;
import hu.bme.mit.gamma.statechart.statechart.StateNode;
import hu.bme.mit.gamma.statechart.statechart.StateReferenceExpression;
import hu.bme.mit.gamma.statechart.statechart.StatechartDefinition;
import hu.bme.mit.gamma.statechart.statechart.StatechartModelPackage;
import hu.bme.mit.gamma.statechart.statechart.TimeoutDeclaration;
import hu.bme.mit.gamma.statechart.statechart.Transition;
import hu.bme.mit.gamma.statechart.statechart.TransitionIdAnnotation;
import hu.bme.mit.gamma.statechart.statechart.TransitionPriority;

public class StatechartModelValidator extends ActionModelValidator {
	// Singleton
	public static final StatechartModelValidator INSTANCE = new StatechartModelValidator();
	protected StatechartModelValidator() {
		super.typeDeterminator = ExpressionTypeDeterminator.INSTANCE; // For state reference
		super.expressionUtil = StatechartUtil.INSTANCE; // For getDeclaration
	}
	//
	
	protected final StatechartUtil statechartUtil = StatechartUtil.INSTANCE;
	
	// Some elements must have globally unique names

	public Collection<ValidationResultMessage> checkRegionNameUniqueness(StatechartDefinition statechart) {
		// Regions are identified by their names (e.g., in-state(region.state), and in the derived models and code), so
		// states are identified by their region and state names: states with the same name are allowed in different
		// regions (inherited regions are checked by checkInheritedNameClashes)
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Set<String> regionNames = new HashSet<String>();
		for (Region region : ecoreUtil.getAllContentsOfType(statechart, Region.class)) {
			if (!regionNames.add(region.getName())) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"Region names must be unique in a statechart",
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME, region)));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTransitionNameUniqueness(StatechartDefinition statechart) {
		List<TransitionIdAnnotation> transitionIdAnnotations = ecoreUtil.getAllContentsOfType(
				statechart, TransitionIdAnnotation.class);
		return checkNameUniqueness(transitionIdAnnotations);
	}
	
	// Not supported elements

	public Collection<ValidationResultMessage> checkComponentSepratation(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Package parentPackage = StatechartModelDerivedFeatures.getContainingPackage(component);
		int index = parentPackage.getComponents().indexOf(component);
		if (!parentPackage.getInterfaces().isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Components cannot be defined in package containing an interface", 
						new ReferenceInfo(InterfaceModelPackage.Literals.PACKAGE__COMPONENTS, index, parentPackage)));
		}
		if (!parentPackage.getTypeDeclarations().isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Components cannot be defined in package containing a type declaration",
						new ReferenceInfo(InterfaceModelPackage.Literals.PACKAGE__COMPONENTS, index, parentPackage)));
		}

		return validationResultMessages;
	}

	// Component inheritance: subtypes inherit the signature (ports, composite ports, parameters)
	// and the behavior of their supertypes; inherited elements cannot be redeclared, only transitions, functions
	// and component instances can be overridden (using the override keyword)

	public Collection<ValidationResultMessage> checkSupertype(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		Component supertype = component.getSupertype();
		if (supertype == null) {
			return validationResultMessages;
		}
		if (component instanceof AsynchronousAdapter) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Adapters cannot have a supertype",
						new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE)));
			return validationResultMessages;
		}
		Component referringSubtype = StatechartModelDerivedFeatures.getReferringSubtype(component);
		if (referringSubtype != null) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"This component is in a supertype circle, referred by " + referringSubtype.getName() +
						", but components must have an acyclical supertype hierarchy",
							new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE)));
			return validationResultMessages;
		}
		if (component.eClass() != supertype.eClass()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"A component can only extend a component of the same kind, but " + supertype.getName() +
						" is of kind " + supertype.eClass().getName() + " and this component is of kind " + component.eClass().getName(),
							new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE)));
			return validationResultMessages;
		}
		if (StatechartModelDerivedFeatures.isContractStatechart(component) || StatechartModelDerivedFeatures.isContractStatechart(supertype)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Contract statecharts cannot take part in inheritance",
						new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE)));
		}
		if (component instanceof StatechartDefinition statechart &&
				supertype instanceof StatechartDefinition superStatechart) {
			validationResultMessages.addAll(
					checkInheritedStatechartSettings(statechart, superStatechart));
		}

		return validationResultMessages;
	}

	private Collection<ValidationResultMessage> checkInheritedStatechartSettings(
			StatechartDefinition statechart, StatechartDefinition supertype) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		// The settings are inherited, so the subtype must specify the same (also non-default) values
		List<EAttribute> settings = List.of(
				StatechartModelPackage.Literals.STATECHART_DEFINITION__SCHEDULING_ORDER,
				StatechartModelPackage.Literals.STATECHART_DEFINITION__ORTHOGONAL_REGION_SCHEDULING_ORDER,
				StatechartModelPackage.Literals.STATECHART_DEFINITION__TRANSITION_PRIORITY,
				StatechartModelPackage.Literals.STATECHART_DEFINITION__GUARD_EVALUATION);
		List<String> settingNames = List.of(
				"@RegionSchedule", "@OrthogonalRegionSchedule", "@TransitionPriority", "@GuardEvaluation");
		for (int i = 0; i < settings.size(); i++) {
			EAttribute setting = settings.get(i);
			Object value = statechart.eGet(setting);
			Object superValue = supertype.eGet(setting);
			if (value != superValue) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						settingNames.get(i) + " must be the same as that of supertype " + supertype.getName() + ": " + superValue,
							new ReferenceInfo(setting)));
			}
		}
		if (statechart instanceof AsynchronousStatechartDefinition asynchronousStatechart &&
				supertype instanceof AsynchronousStatechartDefinition asynchronousSupertype) {
			Expression capacity = asynchronousStatechart.getCapacity();
			Expression superCapacity = asynchronousSupertype.getCapacity();
			boolean areEqual = true;
			if (capacity == null || superCapacity == null) {
				areEqual = capacity == superCapacity;
			}
			else {
				try {
					areEqual = expressionEvaluator.evaluateInteger(capacity) ==
							expressionEvaluator.evaluateInteger(superCapacity);
				} catch (Exception e) {
					// Not evaluable here, e.g., it refers to parameters
				}
			}
			if (!areEqual) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"The capacity must be the same as that of supertype " + supertype.getName(),
							new ReferenceInfo(StatechartModelPackage.Literals.ASYNCHRONOUS_STATECHART_DEFINITION__CAPACITY)));
			}
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkAbstractComponent(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (component instanceof AsynchronousAdapter && component.isAbstract()) {
			// Adapters cannot have supertypes, so they cannot be supertypes either (same kind)
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Adapters cannot be abstract, as they can be neither instantiated nor extended",
						new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__ABSTRACT)));
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkInheritedNameClashes(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		List<Component> supertypes = StatechartModelDerivedFeatures.getSupertypes(component);
		if (supertypes.isEmpty()) {
			return validationResultMessages;
		}
		// Ports and composite ports share a namespace, as composite ports refer to abstract ports
		validationResultMessages.addAll(
			checkInheritedNameClashes(component, supertypes, "port", it -> {
				List<NamedElement> ports = new ArrayList<NamedElement>(it.getPorts());
				ports.addAll(it.getCompositePorts());
				return ports;
			}));
		// Declarations referred to by name
		validationResultMessages.addAll(
			checkInheritedNameClashes(component, supertypes, "declaration", it -> {
				List<NamedElement> declarations = new ArrayList<NamedElement>(it.getParameterDeclarations());
				declarations.addAll(it.getFunctionDeclarations());
				if (it instanceof StatechartDefinition statechart) {
					declarations.addAll(statechart.getVariableDeclarations());
				}
				return declarations;
			}));
		// Statechart elements
		if (component instanceof StatechartDefinition) {
			validationResultMessages.addAll(
				checkInheritedNameClashes(component, supertypes, "timeout",
					it -> (it instanceof StatechartDefinition statechart) ?
							statechart.getTimeoutDeclarations() : List.of()));
			validationResultMessages.addAll(
				checkInheritedNameClashes(component, supertypes, "region",
					it -> ecoreUtil.getAllContentsOfType(it, Region.class)));
			// States are identified by their region and state names (see checkRegionNameUniqueness)
			validationResultMessages.addAll(
				checkInheritedNameClashes(component, supertypes, "pseudo state",
					it -> ecoreUtil.getAllContentsOfType(it, PseudoState.class)));
			validationResultMessages.addAll(
				checkInheritedNameClashes(component, supertypes, "transition",
					it -> ecoreUtil.getAllContentsOfType(it, TransitionIdAnnotation.class)));
		}
		// Composite elements
		if (component instanceof CompositeComponent) {
			validationResultMessages.addAll(
				checkInheritedNameClashes(component, supertypes, "component instance",
					it -> (it instanceof CompositeComponent composite) ?
							StatechartModelDerivedFeatures.getDerivedComponents(composite) : List.of()));
		}

		return validationResultMessages;
	}

	private Collection<ValidationResultMessage> checkInheritedNameClashes(Component component,
			List<Component> supertypes, String kind,
			Function<Component, Collection<? extends NamedElement>> elementProvider) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		Map<String, Component> inheritedNames = new HashMap<String, Component>();
		for (Component supertype : supertypes) {
			for (NamedElement inheritedElement : elementProvider.apply(supertype)) {
				inheritedNames.putIfAbsent(inheritedElement.getName(), supertype);
			}
		}
		for (NamedElement element : elementProvider.apply(component)) {
			if (element instanceof OverridableElement overridableElement && overridableElement.isOverride()) {
				continue; // See the override checks
			}
			Component supertype = inheritedNames.get(element.getName());
			if (supertype != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"This " + kind + " name is already used by an element inherited from " + supertype.getName() +
							"; inherited elements cannot be redeclared (only overridden, if they are transitions, functions " +
								"or component instances)",
								new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME, element)));
			}
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkInheritedPortBindings(CompositeComponent composite) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		List<Component> supertypes = StatechartModelDerivedFeatures.getSupertypes(composite);
		if (composite.isAbstract() || supertypes.isEmpty()) {
			return validationResultMessages;
		}
		List<PortBinding> portBindings = StatechartModelDerivedFeatures.getAllUnfoldedPortBindingsWithInherited(composite);
		List<CompositePortBinding> compositePortBindings = StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(
				composite, CompositePortBinding.class);
		List<CompositePort> compositePorts = StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(
				composite, CompositePort.class);
		List<String> unboundPortNames = new ArrayList<String>();
		for (Component supertype : supertypes) {
			for (Port port : supertype.getPorts()) {
				boolean isBound = portBindings.stream().anyMatch(it -> it.getCompositeSystemPort() == port) ||
						compositePorts.stream().anyMatch( // Referenced by a composite port
							it -> StatechartModelDerivedFeatures.getAllPorts(it).contains(port));
				if (!isBound) {
					unboundPortNames.add(port.getName());
				}
			}
			for (CompositePort compositePort : supertype.getCompositePorts()) {
				if (compositePortBindings.stream().noneMatch(it -> it.getCompositeSystemPort() == compositePort)) {
					unboundPortNames.add(compositePort.getName());
				}
			}
		}
		if (!unboundPortNames.isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"The following inherited system ports are not connected to any ports of an instance: " + unboundPortNames,
						new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE)));
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkPortBindingsWithInheritedChannels(CompositeComponent composite) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		// Own channels are checked against inherited bindings in the channel-related rules
		for (Component supertype : StatechartModelDerivedFeatures.getSupertypes(composite)) {
			if (!(supertype instanceof CompositeComponent compositeSupertype)) {
				continue;
			}
			List<Channel> inheritedChannels = StatechartModelDerivedFeatures.getAllUnfoldedChannels(compositeSupertype);
			for (PortBinding portBinding : composite.getPortBindings()) {
				validationResultMessages.addAll(
					checkPortBindingWithInheritedChannels(portBinding.getInstancePortReference(), inheritedChannels, supertype,
						new ReferenceInfo(CompositeModelPackage.Literals.PORT_BINDING__INSTANCE_PORT_REFERENCE, portBinding)));
			}
			for (CompositePortBinding compositePortBinding : composite.getCompositePortBindings()) {
				for (PortBinding portBinding : StatechartModelDerivedFeatures.getUnfoldedPortBindings(compositePortBinding)) {
					validationResultMessages.addAll(
						checkPortBindingWithInheritedChannels(portBinding.getInstancePortReference(), inheritedChannels, supertype,
							new ReferenceInfo(CompositeModelPackage.Literals.COMPOSITE_PORT_BINDING__INSTANCE_PORT_REFERENCE, compositePortBinding)));
				}
			}
		}

		return validationResultMessages;
	}

	private Collection<ValidationResultMessage> checkPortBindingWithInheritedChannels(InstancePortReference port,
			List<Channel> inheritedChannels, Component supertype, ReferenceInfo referenceInfo) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		for (Channel channel : inheritedChannels) {
			InstancePortReference providedPort = channel.getProvidedPort();
			// Broadcast ports can be used in multiple places
			boolean isInProvidedPort = !StatechartModelDerivedFeatures.isBroadcast(providedPort.getPort()) &&
					StatechartModelDerivedFeatures.equals(providedPort, port);
			boolean isInRequiredPort = StatechartModelDerivedFeatures.getRequiredPorts(channel).stream()
					.anyMatch(it -> StatechartModelDerivedFeatures.equals(it, port));
			if (isInProvidedPort || isInRequiredPort) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						port.getInstance().getName() + "." + port.getPort().getName() + " is included in a channel inherited from " +
							supertype.getName() + "; a port of an instance can be included either in a channel or a port binding",
								referenceInfo));
				return validationResultMessages; // A single message per port
			}
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkTransitionOverride(Transition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(transition);
		if (!transition.isOverride() || statechart == null) {
			return validationResultMessages;
		}
		// Inherited transitions with the same source, trigger and guard (also from the supertypes of supertypes)
		boolean overridesAny = StatechartModelDerivedFeatures.getTransitionsWithInherited(statechart).stream()
				.filter(it -> StatechartModelDerivedFeatures.getContainingStatechart(it) != statechart)
				.anyMatch(it -> StatechartModelDerivedFeatures.isOverriddenBy(it, transition));
		if (!overridesAny) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"This transition does not override any inherited transition (with the same source, trigger and guard)",
						new ReferenceInfo(ExpressionModelPackage.Literals.OVERRIDABLE_ELEMENT__OVERRIDE)));
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkFunctionDefinitions(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (component.isAbstract()) {
			// Abstract components can declare functions without a body, which are implemented by their subtypes
			return validationResultMessages;
		}
		for (FunctionDeclaration function : component.getFunctionDeclarations()) {
			if (!StatechartModelDerivedFeatures.hasDefinition(function)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"The functions of concrete components must have a body (only abstract components can declare " +
							"functions without a body)",
								new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME, function)));
			}
		}
		// Inherited functions without a body that are not overridden by the component or a nearer supertype
		List<FunctionDeclaration> overridingFunctions = StatechartModelDerivedFeatures
				.getFunctionDeclarationsWithInherited(component).stream()
					.filter(it -> it.isOverride()).toList();
		for (Component supertype : StatechartModelDerivedFeatures.getSupertypes(component)) {
			for (FunctionDeclaration inheritedFunction : supertype.getFunctionDeclarations()) {
				if (!StatechartModelDerivedFeatures.hasDefinition(inheritedFunction) &&
						!StatechartModelDerivedFeatures.isOverriddenViaSupertypeByAny(inheritedFunction, overridingFunctions)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							"The function " + inheritedFunction.getName() + " inherited from " + supertype.getName() +
								" has no body; concrete components must implement it by overriding",
									new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE)));
				}
			}
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkInstanceOverride(ComponentInstance instance) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (!instance.isOverride()) {
			return validationResultMessages;
		}
		if (!(instance.eContainer() instanceof CompositeComponent composite) ||
				!StatechartModelDerivedFeatures.getDerivedComponents(composite).contains(instance)) {
			// E.g., instances wrapped by adapters or in mission phase annotations
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Only the instances of composite components can override inherited instances",
						new ReferenceInfo(ExpressionModelPackage.Literals.OVERRIDABLE_ELEMENT__OVERRIDE)));
			return validationResultMessages;
		}
		// The nearest inherited instance with the same name must be overridden (it overrides the farther ones);
		// otherwise, e.g., if only a farther one were overridden, the nearer one would also be inherited
		Optional<ComponentInstance> nearestInheritedInstance = StatechartModelDerivedFeatures.getSupertypes(composite)
				.stream() // The nearest supertype first
				.filter(it -> it instanceof CompositeComponent)
				.flatMap(it -> StatechartModelDerivedFeatures.getDerivedComponents((CompositeComponent) it).stream())
				.map(it -> (ComponentInstance) it)
				.filter(it -> it.getName().equals(instance.getName()))
				.findFirst();
		if (nearestInheritedInstance.isPresent() &&
				StatechartModelDerivedFeatures.isOverriddenBy(nearestInheritedInstance.get(), instance)) {
			return validationResultMessages;
		}
		if (nearestInheritedInstance.isPresent()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"This instance does not match the inherited instance with the same name: overriding instances " +
						"must be of the same kind (synchronous or asynchronous) and their type must be the type of " +
							"the inherited instance or its subtype",
								new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		else {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"This instance does not override any inherited instance (with the same name and a compatible type)",
						new ReferenceInfo(ExpressionModelPackage.Literals.OVERRIDABLE_ELEMENT__OVERRIDE)));
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkFunctionOverride(FunctionDeclaration function) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (!function.isOverride()) {
			return validationResultMessages;
		}
		if (!(function.eContainer() instanceof Component component)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Only the functions of components can override inherited functions",
						new ReferenceInfo(ExpressionModelPackage.Literals.OVERRIDABLE_ELEMENT__OVERRIDE)));
			return validationResultMessages;
		}
		List<Component> supertypes = StatechartModelDerivedFeatures.getSupertypes(component);
		List<FunctionDeclaration> inheritedFunctions = supertypes.stream()
				.flatMap(it -> it.getFunctionDeclarations().stream()).toList();
		boolean overridesAny = inheritedFunctions.stream()
				.anyMatch(it -> StatechartModelDerivedFeatures.isOverriddenBy(it, function));
		if (overridesAny) {
			return validationResultMessages;
		}
		// Inherited declarations with the same name (as they share a namespace)
		boolean isNameInherited = supertypes.stream().anyMatch(it ->
				it.getParameterDeclarations().stream().anyMatch(declaration -> declaration.getName().equals(function.getName())) ||
				it.getFunctionDeclarations().stream().anyMatch(declaration -> declaration.getName().equals(function.getName())) ||
				it instanceof StatechartDefinition statechart && statechart.getVariableDeclarations().stream()
						.anyMatch(declaration -> declaration.getName().equals(function.getName())));
		if (isNameInherited) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"This function does not match the inherited declaration with the same name: overriding functions " +
						"must have the same kind (lambda or procedure), parameter types and return type",
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		else {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"This function does not override any inherited function (with the same name and signature)",
						new ReferenceInfo(ExpressionModelPackage.Literals.OVERRIDABLE_ELEMENT__OVERRIDE)));
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkTransitionsOfInheritedStateNodes(Transition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(transition);
		if (statechart == null) {
			return validationResultMessages;
		}
		List<StatechartDefinition> hierarchy = StatechartModelDerivedFeatures.getSelfAndSupertypes(statechart).stream()
				.filter(it -> it instanceof StatechartDefinition)
				.map(it -> (StatechartDefinition) it).toList();
		StateNode source = transition.getSourceState();
		StateNode target = transition.getTargetState();
		boolean isSourceInherited = false;
		boolean isTargetInherited = false;
		if (source != null) {
			StatechartDefinition sourceStatechart = StatechartModelDerivedFeatures.getContainingStatechart(source);
			if (sourceStatechart != statechart) {
				if (hierarchy.contains(sourceStatechart)) {
					isSourceInherited = true;
				}
				else {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							"Transitions can connect only state nodes of their statechart and its supertypes",
								new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__SOURCE_STATE)));
				}
			}
		}
		if (target != null) {
			StatechartDefinition targetStatechart = StatechartModelDerivedFeatures.getContainingStatechart(target);
			if (targetStatechart != statechart) {
				if (hierarchy.contains(targetStatechart)) {
					isTargetInherited = true;
				}
				else {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							"Transitions can connect only state nodes of their statechart and its supertypes",
								new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE)));
				}
			}
		}

		if (isSourceInherited) {
			// The existing node and transition rules handle the transitions defined in the statechart of the node
			if (source instanceof EntryState || source instanceof MergeState || source instanceof JoinState) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Inherited entry, merge and join nodes must not have additional outgoing transitions",
							new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__SOURCE_STATE)));
			}
			StatechartDefinition sourceStatechart = StatechartModelDerivedFeatures.getContainingStatechart(source);
			List<Transition> outgoingTransitions = hierarchy.stream()
					.flatMap(it -> it.getTransitions().stream())
					.filter(it -> it != transition && it.getSourceState() == source).toList();
			List<Transition> addedOutgoingTransitions = outgoingTransitions.stream()
					.filter(it -> StatechartModelDerivedFeatures.getContainingStatechart(it) != sourceStatechart).toList();
			if (transition.getGuard() instanceof ElseExpression &&
					addedOutgoingTransitions.stream().anyMatch(it -> it.getGuard() instanceof ElseExpression)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Only a single transition with and else expression can go out of a certain node",
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__GUARD)));
			}
			if (source instanceof State && StatechartModelDerivedFeatures.isUnguardedTimedTransition(transition) &&
					outgoingTransitions.stream().anyMatch(it -> StatechartModelDerivedFeatures.isUnguardedTimedTransition(it))) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"The source state has multiple transitions with occluding timing specifications",
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
			}
			if (checkTransitionDeterminism(transition,
					getNotOverriddenTransitions(transition, addedOutgoingTransitions)) != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING,
						"This transitions is in a non-deterministic relation with other transitions from the same source",
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
			}
		}
		if (isTargetInherited) {
			if (target instanceof ChoiceState || target instanceof ForkState) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Inherited choice and fork nodes must not have additional incoming transitions",
							new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE)));
			}
		}

		return validationResultMessages;
	}


	/**
	 * Checks the inherited state nodes and timeouts in the context of the given statechart, as its transitions and
	 * actions can add incoming and outgoing transitions to inherited nodes and set inherited timeouts. Only the messages
	 * caused by the given statechart are reported, i.e., those that are not reported in the context of its supertype.
	 * Messages related to own transitions and actions are reported on them, others are reported on the statechart.
	 */
	public Collection<ValidationResultMessage> checkInheritedStateNodes(StatechartDefinition statechart) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (!(statechart.getSupertype() instanceof StatechartDefinition supertype) ||
				StatechartModelDerivedFeatures.getSupertypes(statechart).contains(statechart)) {
			return validationResultMessages; // Erroneous supertypes are reported by other rules
		}
		Set<StateNode> ownNodes = new HashSet<StateNode>(
				StatechartModelDerivedFeatures.getAllStateNodes(statechart));
		for (StateNode node : StatechartModelDerivedFeatures.getAllStateNodesWithInherited(statechart)) {
			if (ownNodes.contains(node)) {
				continue;
			}
			Collection<ValidationResultMessage> supertypeMessages = checkStateNode(node, supertype);
			for (ValidationResultMessage message : checkStateNode(node, statechart)) {
				if (supertypeMessages.stream().noneMatch(it -> isSame(it, message))) {
					validationResultMessages.add(
						relocateInheritedElementMessage(message, statechart, "node " + node.getName()));
				}
			}
		}
		for (TimeoutDeclaration timeout : StatechartModelDerivedFeatures.getTimeoutDeclarationsWithInherited(statechart)) {
			if (statechart.getTimeoutDeclarations().contains(timeout)) {
				continue;
			}
			Collection<ValidationResultMessage> supertypeMessages = checkTimeoutDeclaration(timeout, supertype);
			for (ValidationResultMessage message : checkTimeoutDeclaration(timeout, statechart)) {
				if (supertypeMessages.stream().noneMatch(it -> isSame(it, message))) {
					validationResultMessages.add(
						relocateInheritedElementMessage(message, statechart, "timeout " + timeout.getName()));
				}
			}
		}
		return distinct(validationResultMessages);
	}
	
	private Collection<ValidationResultMessage> checkStateNode(StateNode node, StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		validationResultMessages.addAll(
				checkNodeReachability(node, context));
		if (node instanceof EntryState entry) {
			validationResultMessages.addAll(
					checkEntryNodes(entry, context));
		}
		if (node instanceof PseudoState pseudoState) {
			validationResultMessages.addAll(
					checkPseudoNodeAcyclicity(pseudoState, context));
		}
		if (node instanceof ChoiceState choice) {
			validationResultMessages.addAll(
					checkChoiceNodes(choice, context));
		}
		else if (node instanceof ForkState fork) {
			validationResultMessages.addAll(
					checkForkNodes(fork, context));
		}
		else if (node instanceof MergeState merge) {
			validationResultMessages.addAll(
					checkMergeNodes(merge, context));
		}
		else if (node instanceof JoinState join) {
			validationResultMessages.addAll(
					checkJoinNodes(join, context));
		}
		return validationResultMessages;
	}
	
	/**
	 * Messages related to elements of the statechart (e.g., own transitions) are kept, others (related to
	 * the inherited element or elements of supertypes) are reported on the statechart.
	 */
	private ValidationResultMessage relocateInheritedElementMessage(ValidationResultMessage message,
			StatechartDefinition statechart, String inheritedElement) {
		EObject source = message.getReferenceInfo().getSource();
		if (source != null && ecoreUtil.getSelfOrContainerOfType(source, Component.class) == statechart) {
			return message;
		}
		return new ValidationResultMessage(message.getResult(),
				"Inherited " + inheritedElement + ": " + message.getResultText(),
					new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME));
	}
	
	private boolean isSame(ValidationResultMessage lhs, ValidationResultMessage rhs) {
		ReferenceInfo lhsInfo = lhs.getReferenceInfo();
		ReferenceInfo rhsInfo = rhs.getReferenceInfo();
		return lhs.getResult() == rhs.getResult() && Objects.equals(lhs.getResultText(), rhs.getResultText()) &&
				lhsInfo.getReference() == rhsInfo.getReference() && lhsInfo.getSource() == rhsInfo.getSource() &&
					Objects.equals(lhsInfo.getIndex(), rhsInfo.getIndex());
	}
	
	private Collection<ValidationResultMessage> distinct(Collection<ValidationResultMessage> messages) {
		List<ValidationResultMessage> distinctMessages = new ArrayList<ValidationResultMessage>();
		for (ValidationResultMessage message : messages) {
			if (distinctMessages.stream().noneMatch(it -> isSame(it, message))) {
				distinctMessages.add(message);
			}
		}
		return distinctMessages;
	}


	/**
	 * Inherited parameters precede the own ones, so an own parameter without a default argument cannot follow an
	 * inherited parameter with a default argument (the own parameters are checked by checkDefaultArguments).
	 */
	public Collection<ValidationResultMessage> checkInheritedDefaultArguments(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		List<Component> supertypes = StatechartModelDerivedFeatures.getSupertypes(component);
		if (supertypes.isEmpty() || supertypes.contains(component)) {
			return validationResultMessages;
		}
		boolean hasInheritedDefault = supertypes.stream().flatMap(it -> it.getParameterDeclarations().stream())
				.anyMatch(it -> it.getExpression() != null);
		if (!hasInheritedDefault) {
			return validationResultMessages;
		}
		List<ParameterDeclaration> parameterDeclarations = component.getParameterDeclarations();
		for (int i = 0; i < parameterDeclarations.size(); i++) {
			ParameterDeclaration parameterDeclaration = parameterDeclarations.get(i);
			if (parameterDeclaration.getExpression() == null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"A parameter declaration with default argument cannot be followed by one without a default argument; " +
							"inherited parameters precede the own ones",
								new ReferenceInfo(ExpressionModelPackage.Literals.PARAMETRIC_ELEMENT__PARAMETER_DECLARATIONS, i)));
			}
			else {
				break; // The rest is checked by checkDefaultArguments
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkComponentInstanceType(ComponentInstance instance) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		Component type = null;
		try {
			type = StatechartModelDerivedFeatures.getDerivedType(instance);
		} catch (IllegalArgumentException e) {
			// Unresolved type, reported by the linker
		}
		if (type != null && type.isAbstract()) {
			EStructuralFeature typeFeature = instance.eClass().getEStructuralFeature("type");
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Abstract components cannot be instantiated: " + type.getName(),
						new ReferenceInfo((typeFeature != null) ? typeFeature :
							ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}

		return validationResultMessages;
	}

	/**
	 * Reports an error if the given component, referred to through the given feature
	 * by an element that executes it (e.g., code generation), is abstract.
	 */
	protected Collection<ValidationResultMessage> checkNonAbstractComponent(Component component,
			EStructuralFeature feature) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (component != null && component.isAbstract()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Abstract components cannot be referred to here: " + component.getName(),
						new ReferenceInfo(feature)));
		}

		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkUnsupportedTriggers(OpaqueTrigger trigger) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		validationResultMessages.add(
			new ValidationResultMessage(ValidationResult.ERROR, "Not supported trigger", 
				new ReferenceInfo(StatechartModelPackage.Literals.OPAQUE_TRIGGER__TRIGGER)));
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkComplexTriggers(ComplexTrigger trigger) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Component component = StatechartModelDerivedFeatures.getContainingComponent(trigger);
		if (StatechartModelDerivedFeatures.isAsynchronousStatechart(component)) {
			AbstractTransition abstractTransition = ecoreUtil.getContainerOfType(trigger, AbstractTransition.class);
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"Asynchronous statecharts do not support complex triggers",
						new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER, abstractTransition)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkUnsupportedVariableTypes(VariableDeclaration variable) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Type type = variable.getType();
		TypeDefinition typeDefinition = StatechartModelDerivedFeatures.getTypeDefinitionOrNull(type);
		if (!(typeDefinition instanceof IntegerTypeDefinition ||
				typeDefinition instanceof BooleanTypeDefinition || 
				typeDefinition instanceof RationalTypeDefinition ||
				typeDefinition instanceof DecimalTypeDefinition ||
				typeDefinition instanceof EnumerationTypeDefinition ||
				typeDefinition instanceof ArrayTypeDefinition ||
				typeDefinition instanceof RecordTypeDefinition)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"This type is not supported in the statechart language", 
						new ReferenceInfo(ExpressionModelPackage.Literals.DECLARATION__TYPE)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkUnsupportedExpressionStatements(
			ExpressionStatement expressionStatement) {
		return Collections.singletonList(
			new ValidationResultMessage(ValidationResult.ERROR, 
				"Expression statements are not supported in the statechart language",
					new ReferenceInfo(ActionModelPackage.Literals.EXPRESSION_STATEMENT__EXPRESSION)));
	}
	
	// Expressions
	
	public Collection<ValidationResultMessage> checkArgumentTypes(ArgumentedElement element) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (element instanceof FunctionAccessExpression) {
			// Function calls are validated (once) by checkFunctionAccessExpression in every language
			return validationResultMessages;
		}
		if (element instanceof RaiseEventAction raiseEvent &&
				StatechartModelDerivedFeatures.isUnresolved(raiseEvent.getEvent())) {
			// The unresolved event is reported by the linker; its parameters are unknown
			return validationResultMessages;
		}
		try {
			List<ParameterDeclaration> parameterDeclarations = (element instanceof ComponentInstance instance) ?
					// Inherited parameters precede the own ones
					StatechartModelDerivedFeatures.getAllParameterDeclarationsWithInherited(StatechartModelDerivedFeatures.getDerivedType(instance)) :
						StatechartModelDerivedFeatures.getParameterDeclarations(element);
			validationResultMessages.addAll(
					super.checkArgumentTypes(element, parameterDeclarations));
		} catch (IllegalArgumentException e) {
			// Invalid model
		}
		return validationResultMessages;
	}
	
	// Interfaces
	
	public Collection<ValidationResultMessage> checkInternalEvents(Interface _interface) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		List<Event> events = StatechartModelDerivedFeatures.getAllEvents(_interface);
		List<Event> internalEvents = StatechartModelDerivedFeatures.getAllInternalEvents(_interface);
		if (!internalEvents.isEmpty() && events.size() != internalEvents.size()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"If an interface contains internal events, it cannot contain other kind of events", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkInterfaceInheritance(Interface gammaInterface) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		for (Interface parent : gammaInterface.getParents()) {
			Interface parentInterface = getParentInterfaces(gammaInterface, parent);
			if (parentInterface != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"This interface is in a parent circle, referred by " + parentInterface.getName() +
							", but interfaces must have an acyclical parent hierarchy", 
								new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
		}
		return validationResultMessages;
	}
	
	private Interface getParentInterfaces(Interface initialInterface, Interface actualInterface) {
		if (initialInterface == actualInterface) {
			return initialInterface;
		}
		List<Interface> parents = actualInterface.getParents();
		for (Interface parent : parents) {
			if (parent == initialInterface) {
				return actualInterface;
			}
		}
		for (Interface parent : parents) {
			Interface parentInterface = getParentInterfaces(initialInterface, parent);
			if (parentInterface != null) {
				return parentInterface;
			}
		}
		return null;
	}
	
	public Collection<ValidationResultMessage> checkEventPersistency(Event event) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (event.getPersistency() == Persistency.PERSISTENT) {
			if (event.getParameterDeclarations().isEmpty()) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A persistent event must have at least one parameter", 
							new ReferenceInfo(InterfaceModelPackage.Literals.EVENT__PERSISTENCY)));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkParameterName(Event event) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
//		if (event.getParameterDeclarations().size() == 1) {
//			final ParameterDeclaration parameterDeclaration = event.getParameterDeclarations().get(0);
//			if (!parameterDeclaration.getName().equals(event.getName() + "Value")) {
//				validationResultMessages.add(
//					new ValidationResultMessage(ValidationResult.INFO,
//						"This parameter should be named " + event.getName() + "Value to be consistent with Yakindu",
//							new ReferenceInfo(ExpressionModelPackage.Literals.PARAMETRIC_ELEMENT__PARAMETER_DECLARATIONS)));
//			}
//		}
		return validationResultMessages;
	}
	
	// Statechart adaptive contract
	
	public Collection<ValidationResultMessage> checkStateAnnotation(StateContractAnnotation annotation) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(annotation);
		if (!StatechartModelDerivedFeatures.isAdaptiveContract(statechart)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"States with state contracts can be defined only in adaptive contract statecharts",
						new ReferenceInfo(ContractModelPackage.Literals.STATE_CONTRACT_ANNOTATION__CONTRACT_STATECHART)));
		}
		// Contract statecharts are executed
		validationResultMessages.addAll(
			checkNonAbstractComponent(annotation.getContractStatechart(),
				ContractModelPackage.Literals.STATE_CONTRACT_ANNOTATION__CONTRACT_STATECHART));

//		if (annotation.isSetToSelf() && annotation.isHasHistory()) {
//			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR, 
//				"A state contract is either set to self or has histroy", 
//					new ReferenceInfo(ContractModelPackage.Literals.STATE_CONTRACT_ANNOTATION__CONTRACT_STATECHART)));
//		}
		
		StatechartDefinition contractStatechart = annotation.getContractStatechart();
		
		State parentState = ecoreUtil.getContainerOfType(annotation, State.class);
		List<StateContractAnnotation> otherStateContractAnnotations = javaUtil
				.filterIntoList(parentState.getAnnotations(), StateContractAnnotation.class);
		otherStateContractAnnotations.remove(annotation);
		for (StateContractAnnotation stateContractAnnotation : otherStateContractAnnotations) {
			if (stateContractAnnotation.getContractStatechart() == contractStatechart &&
					stateContractAnnotation.isHasHistory() == annotation.isHasHistory()) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"This annotation refers to the same contract statechart with the same history as another one", 
							new ReferenceInfo(ContractModelPackage.Literals.STATE_CONTRACT_ANNOTATION__CONTRACT_STATECHART)));
			}
		}
		
		Set<SimpleTrigger> adaptiveStateTriggers = StatechartModelDerivedFeatures.getAllSimpleTriggers(parentState);
		List<Trigger> unwrappedAdaptiveTriggers = statechartUtil.unwrapAnyTriggers(adaptiveStateTriggers);
		Set<SimpleTrigger> contractTriggers = StatechartModelDerivedFeatures.getAllSimpleTriggers(contractStatechart);
		List<Trigger> unwrappedContractTriggers = statechartUtil.unwrapAnyTriggers(contractTriggers);
		
		for (Trigger trigger : unwrappedContractTriggers) {
			if (trigger instanceof EventTrigger _eventTrigger) {
				EventTrigger eventTrigger = ecoreUtil.clone(_eventTrigger);
				OccurrenceReferenceExpression eventReference = eventTrigger.getEventReference();
				if (eventReference instanceof PortEventReference portEventReference) {
					Port contractPort = portEventReference.getPort();
					// Port tracing
					Optional<Port> optionalAdaptivePort = statechart.getPorts().stream()
							.filter(it -> it.getName().equals(contractPort.getName()))
							.findFirst();
					
					if (optionalAdaptivePort.isPresent()) {
						Port adaptivePort = optionalAdaptivePort.get();
						if (!StatechartModelDerivedFeatures.isInternal(adaptivePort)) {
							portEventReference.setPort(adaptivePort);
							
							boolean hasSameTrigger = unwrappedAdaptiveTriggers.stream()
									.filter(it -> ecoreUtil.helperEquals(it, eventTrigger))
									.count() > 0;
							if (hasSameTrigger) {
								Event event = portEventReference.getEvent();
								validationResultMessages.add(
									new ValidationResultMessage(ValidationResult.ERROR,
									"The triggers of transitions leaving this adaptive state and the contract statechart must be disjunct, " +
										"but transitions are triggered by '" + adaptivePort.getName() + "." + event.getName() + "' in both sets",
											new ReferenceInfo(ContractModelPackage.Literals.STATE_CONTRACT_ANNOTATION__CONTRACT_STATECHART)));
							}
						}
					}
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkStatechartAnnotation(AdaptiveContractAnnotation annotation) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Component component = StatechartModelDerivedFeatures.getContainingComponent(annotation);
		Component monitoredComponent = annotation.getMonitoredComponent();
		if (!StatechartModelDerivedFeatures.areInterfacesEqual(component, monitoredComponent)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
				"The contained ports of the monitored component are not equal to that of the adaptive statechart", 
					new ReferenceInfo(ContractModelPackage.Literals.ADAPTIVE_CONTRACT_ANNOTATION__MONITORED_COMPONENT)));
		}
		return validationResultMessages;
	}
	
	// Statechart mission phase
	
	public Collection<ValidationResultMessage> checkMissionPhaseStateAnnotation(MissionPhaseStateAnnotation annotation) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		ComponentInstance component = annotation.getComponent();
		Component type = StatechartModelDerivedFeatures.getDerivedType(component);
		if (!(type instanceof StatechartDefinition)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.INFO,
					"If the phase state definition does not refer to a statechart definition as type, " +
						"the model cannot be merged into a single statechart model", 
							new ReferenceInfo(component)));
			if (annotation.getHistory() != History.NO_HISTORY) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"If the phase state definition does not refer to a statechart definition as type, there can be no history", 
							new ReferenceInfo(component)));
			}
		}
		
		List<VariableBinding> variableBindings = annotation.getVariableBindings();
		for (int i = 0; i < variableBindings.size() - 1; i++) {
			VariableBinding lhs = variableBindings.get(i);
			InstanceVariableReference lhsVariableReference = lhs.getInstanceVariableReference();
			VariableDeclaration lhsInstanceVariable = lhsVariableReference.getVariable();
			for (int j = i + 1; j < variableBindings.size(); j++) {
				VariableBinding rhs = variableBindings.get(j);
				InstanceVariableReference rhsVariableReference = rhs.getInstanceVariableReference();
				VariableDeclaration rhsInstanceVariable = rhsVariableReference.getVariable();
				if (lhsInstanceVariable == rhsInstanceVariable) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							"More than one statechart variable is bound to this instance variable", 
								new ReferenceInfo(PhaseModelPackage.Literals.VARIABLE_BINDING__INSTANCE_VARIABLE_REFERENCE, lhs)));
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkVaraibleBindings(VariableBinding variableBinding) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		VariableDeclaration statechartVariable = variableBinding.getStatechartVariable();
		InstanceVariableReference variableReference = variableBinding.getInstanceVariableReference();
		VariableDeclaration variable = variableReference.getVariable();
		validationResultMessages.addAll(
				checkTypeAndTypeConformance(statechartVariable.getType(), variable.getType(),
				new ReferenceInfo(PhaseModelPackage.Literals.VARIABLE_BINDING__INSTANCE_VARIABLE_REFERENCE)));
		return validationResultMessages;
	}
	
	// Statechart
	
	public Collection<ValidationResultMessage> checkStatechartScheduling(StatechartDefinition statechart) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (statechart.getOrthogonalRegionSchedulingOrder() != OrthogonalRegionSchedulingOrder.SEQUENTIAL) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"If the scheduling of orthogonal regions is not sequential, performance issues during formal verification may arise",
						new ReferenceInfo(StatechartModelPackage.Literals.STATECHART_DEFINITION__ORTHOGONAL_REGION_SCHEDULING_ORDER)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkStateReference(StateReferenceExpression reference) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Region region = reference.getRegion();
		hu.bme.mit.gamma.statechart.statechart.State state = reference.getState();
		if (region != StatechartModelDerivedFeatures.getParentRegion(state)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"The state is not contained by this region", 
						new ReferenceInfo(StatechartModelPackage.Literals.STATE_REFERENCE_EXPRESSION__STATE)));
		}
		StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(region);
		StateNode source = StatechartModelDerivedFeatures.getContainingOrSourceStateNode(reference);
		Region parentRegion = StatechartModelDerivedFeatures.getParentRegion(source);
		StatechartDefinition parentStatechart = StatechartModelDerivedFeatures.getContainingStatechart(parentRegion);
		// States of the supertypes are inherited, so they can be referenced, too
		StatechartDefinition referencingStatechart = StatechartModelDerivedFeatures.getContainingStatechart(reference);
		if (statechart != parentStatechart && !StatechartModelDerivedFeatures
				.getSelfAndSupertypes(referencingStatechart).contains(statechart)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"The referenced state must be in the same state machine component", 
						new ReferenceInfo(StatechartModelPackage.Literals.STATE_REFERENCE_EXPRESSION__STATE)));
		}
		if (region == parentRegion) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"The referenced state should not be in the same region", 
						new ReferenceInfo(StatechartModelPackage.Literals.STATE_REFERENCE_EXPRESSION__STATE)));
		}
		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkImportAliases(Package _package) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Set<String> notAliasedPackageNames = new HashSet<String>();
		for (Import _import : _package.getImports()) {
			Package importedPackage = _import.getImportedPackage();
			if (!StatechartModelDerivedFeatures.hasAlias(_import) && importedPackage != null) {
				notAliasedPackageNames.add(importedPackage.getName());
			}
		}
		// Qualifiers must be unique: an alias cannot be the name of the own package or of a non-aliased import
		Set<String> aliases = new HashSet<String>();
		for (Import _import : _package.getImports()) {
			if (!StatechartModelDerivedFeatures.hasAlias(_import)) {
				continue;
			}
			String alias = _import.getAlias();
			ReferenceInfo aliasInfo = new ReferenceInfo(InterfaceModelPackage.Literals.IMPORT__ALIAS, _import);
			if (!aliases.add(alias)) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The alias '" + alias + "' is used for multiple imports", aliasInfo));
			}
			if (Objects.equals(alias, _package.getName())) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The alias '" + alias + "' is the name of this package", aliasInfo));
			}
			if (notAliasedPackageNames.contains(alias)) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The alias '" + alias + "' is the name of an imported package without an alias", aliasInfo));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkImports(Package _package) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		EObject rootContainer = EcoreUtil.getRootContainer(_package);
		
		Collection<Interface> usedInterfaces = new HashSet<Interface>();
		Collection<Component> usedComponents = new HashSet<Component>();
		
		Collection<Declaration> usedDeclarations =
			ecoreUtil.getAllContentsOfType(rootContainer, DirectReferenceExpression.class)
				.stream().map(it -> it.getDeclaration()).collect(Collectors.toSet());
		Collection<TypeDeclaration> usedTypeDeclarations =
			ecoreUtil.getAllContentsOfType(rootContainer, TypeReference.class)
				.stream().map(it -> it.getReference()).collect(Collectors.toSet());
		Collection<EnumerationLiteralDefinition> usedEnumLiterals =
			ecoreUtil.getAllContentsOfType(rootContainer, EnumerationLiteralExpression.class)
				.stream().map(it -> it.getReference()).collect(Collectors.toSet());
		
		// Collecting the used components and interfaces
		for (Interface _interface : _package.getInterfaces()) {
			usedInterfaces.addAll(_interface.getParents());
		}
		for (Component component : _package.getComponents()) {
			for (Port port : component.getPorts()) {
				usedInterfaces.add(port.getInterfaceRealization().getInterface());
			}
			Component supertype = component.getSupertype();
			if (supertype != null) {
				usedComponents.add(supertype);
			}
			if (component instanceof CompositeComponent) {
				Collection<? extends ComponentInstance> derivedComponents =
						StatechartModelDerivedFeatures.getDerivedComponents((CompositeComponent) component);
				for (ComponentInstance componentInstance : derivedComponents) {
					usedComponents.add(
							StatechartModelDerivedFeatures.getDerivedType(componentInstance));
				}
			}
			if (component instanceof AsynchronousAdapter) {
				AsynchronousAdapter asynchronousAdapter = (AsynchronousAdapter) component;
				usedComponents.add(asynchronousAdapter.getWrappedComponent().getType());
			}
		}
		ecoreUtil.getAllContentsOfType(_package, AdaptiveContractAnnotation.class).stream()
			.forEach(it -> usedComponents.add(it.getMonitoredComponent()));
		ecoreUtil.getAllContentsOfType(_package, ScenarioContractAnnotation.class).stream()
			.forEach(it -> usedComponents.add(it.getMonitoredComponent()));
		ecoreUtil.getAllContentsOfType(_package, StateContractAnnotation.class).stream()
			.forEach(it -> usedComponents.add(it.getContractStatechart()));
		for (MissionPhaseStateAnnotation annotation : ecoreUtil.getAllContentsOfType(
				_package, MissionPhaseStateAnnotation.class)) {
			ComponentInstance component = annotation.getComponent();
			usedComponents.add(
					StatechartModelDerivedFeatures.getDerivedType(component));
		}
		// Checking the imports
		for (Import _import : _package.getImports()) {
			Package importedPackage = _import.getImportedPackage();
			if (importedPackage == null) {
				continue;
			}
			Collection<Interface> interfaces = new HashSet<Interface>(importedPackage.getInterfaces());
			interfaces.retainAll(usedInterfaces);
			
			Collection<Component> components = new HashSet<Component>(importedPackage.getComponents());
			components.retainAll(usedComponents);
			
			Collection<Declaration> declarations = new HashSet<Declaration>(importedPackage.getConstantDeclarations());
			declarations.addAll(
					importedPackage.getFunctionDeclarations());
			declarations.retainAll(usedDeclarations);
			
			Collection<TypeDeclaration> typeDeclarations = new HashSet<TypeDeclaration>(importedPackage.getTypeDeclarations());
			typeDeclarations.retainAll(usedTypeDeclarations);
			
			EObject root = ecoreUtil.getRoot(importedPackage);
			Collection<EnumerationLiteralDefinition> enumDefinitions = ecoreUtil.
					getAllContentsOfType(root, EnumerationLiteralDefinition.class);
			enumDefinitions.retainAll(usedEnumLiterals);
			
			if (interfaces.isEmpty() && components.isEmpty() && declarations.isEmpty() &&
					typeDeclarations.isEmpty() && enumDefinitions.isEmpty()) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"No component or interface or type declaration from this imported package is used", 
							new ReferenceInfo(InterfaceModelPackage.Literals.IMPORT__IMPORTED_PACKAGE, _import)));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkRegionEntries(Region region) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		List<StateNode> entries = region.getStateNodes().stream()
				.filter(it -> it instanceof EntryState).toList();
		if (entries.isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"A region must have at least one entry node", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		for (StateNode entry : entries) {
			Class<? extends StateNode> clazz = entry.getClass();
			long count = entries.stream().filter(it -> clazz.isInstance(it)).count();
			if (count > 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A region must have at most one entry node of a certain type", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME, entry)));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkUnusedDeclarations(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (component.isAbstract()) {
			// Declarations of abstract components can be used by their subtypes
			return validationResultMessages;
		}
		List<Declaration> declarations = ecoreUtil.getAllContentsOfType(component, Declaration.class);
		
		Set<Declaration> usedDeclarations = new HashSet<Declaration>();
		usedDeclarations.addAll(
				ecoreUtil.getAllContentsOfType(component, DirectReferenceExpression.class).stream()
					.map(it -> it.getDeclaration()).toList());
		usedDeclarations.addAll(
				ecoreUtil.getAllContentsOfType(component, VariableBinding.class).stream()
						.map(it -> it.getStatechartVariable()).toList());
		// Overriding functions are used if the overridden functions are used, e.g., in inherited transitions
		List<Component> supertypes = StatechartModelDerivedFeatures.getSupertypes(component);
		if (!supertypes.isEmpty()) {
			Set<Declaration> usedInheritedDeclarations = supertypes.stream()
					.flatMap(it -> ecoreUtil.getAllContentsOfType(it, DirectReferenceExpression.class).stream())
					.map(it -> it.getDeclaration()).collect(Collectors.toSet());
			List<FunctionDeclaration> inheritedFunctions = supertypes.stream()
					.flatMap(it -> it.getFunctionDeclarations().stream()).toList();
			for (FunctionDeclaration function : component.getFunctionDeclarations()) {
				if (inheritedFunctions.stream().anyMatch(it -> usedInheritedDeclarations.contains(it) &&
						StatechartModelDerivedFeatures.isOverriddenBy(it, function))) {
					usedDeclarations.add(function);
				}
			}
		}
		
		List<FunctionDeclaration> functionImplementations = StatechartModelDerivedFeatures.getFunctionImplementations(component);
		
		Set<Declaration> unusedDeclarations = new HashSet<Declaration>(declarations);
		unusedDeclarations.removeAll(usedDeclarations);
		unusedDeclarations.removeAll(functionImplementations);
		
		for (Declaration declaration : unusedDeclarations) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"This declaration is unused", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME, declaration)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkUnusedTimeoutDeclarations(TimeoutDeclaration declaration) {
		return checkTimeoutDeclaration(declaration, StatechartModelDerivedFeatures.getContainingStatechart(declaration));
	}
	
	/**
	 * Checks the settings of the given timeout in the given statechart and its supertypes; subtypes can also set
	 * inherited timeouts, see checkInheritedStateNodes.
	 */
	protected Collection<ValidationResultMessage> checkTimeoutDeclaration(TimeoutDeclaration declaration,
			StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (context == null) {
			return validationResultMessages;
		}
		Collection<SetTimeoutAction> timeoutSettings = StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(
				context, SetTimeoutAction.class).stream()
					.filter(it -> it.getTimeoutDeclaration() == declaration)
					.collect(Collectors.toCollection(LinkedHashSet::new));
		if (timeoutSettings.isEmpty() && !context.isAbstract()) {
			// Timeouts of abstract components can be set by their subtypes
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"This declaration is not used", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		if (timeoutSettings.size() > 1) {
			List<TimeSpecification> times = timeoutSettings.stream()
					.map(it -> it.getTime()).toList();
			if (!ecoreUtil.allHelperEquals(times)) {
				// Time evaluation and comparison could be added here
				for (SetTimeoutAction timeoutSetting : timeoutSettings) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"This timeout declaration is set more than once", 
								new ReferenceInfo(StatechartModelPackage.Literals.TIMEOUT_ACTION__TIMEOUT_DECLARATION,
									timeoutSetting)));
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTimeSpecifications(TimeSpecification timeSpecification) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		try {
			Expression _value = timeSpecification.getValue();
			int value = expressionEvaluator.evaluateInteger(_value);
			if (value <= 0) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Time specifications must have positive values: " + value, 
							new ReferenceInfo(InterfaceModelPackage.Literals.TIME_SPECIFICATION__VALUE)));
			}
		} catch (IllegalArgumentException e) {
			// Untransformable expression, it contains variable declarations
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortEventParameterReference(EventParameterReferenceExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Port port = expression.getPort();
		Event event = expression.getEvent();
		if (event.getPersistency() == Persistency.TRANSIENT) {
			Transition transition = ecoreUtil.getContainerOfType(expression, Transition.class);
			if (transition != null) {
				Collection<Transition> transitions = StatechartModelDerivedFeatures.getSelfAndPrecedingTransitions(transition);
				// Only actual PortRventReferences are returned (no AnyPortEventReferences) even if they are in a NOT trigger
				Collection<PortEventReference> references =	StatechartModelDerivedFeatures.getPortEventReferences(transitions);
				if (references.stream().noneMatch(it -> it.getPort() == port && it.getEvent() == event)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING,
							"None of the corresponding transitions are triggered by this specific port-event combination", 
								new ReferenceInfo(InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT)));
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTransitionPriority(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(transition);
		BigInteger priority = transition.getPriority();
		if (priority != null && !priority.equals(BigInteger.ZERO) &&
				statechart.getTransitionPriority() != TransitionPriority.VALUE_BASED) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"The transition priority setting is not set to value-based, it is set to " +
						 statechart.getTransitionPriority() + " therefore this priority specification has no effect",  
							new ReferenceInfo(CompositeModelPackage.Literals.PRIORITIZED_ELEMENT__PRIORITY)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkStateInvariants(State state) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<Expression> invariants = state.getInvariants();
		for (Expression invariant : invariants) {
			if (!typeDeterminator.isBoolean(invariant)) {
				int index = invariants.indexOf(invariant);
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"A state invariant must be a boolean expression",  
							new ReferenceInfo(StatechartModelPackage.Literals.STATE__INVARIANTS, index)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkElseTransitionPriority(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (StatechartModelDerivedFeatures.isElse(transition)) {
			StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(transition);
			TransitionPriority priority = statechart.getTransitionPriority();
			if (priority == TransitionPriority.ORDER_BASED) {
				StateNode source = StatechartModelDerivedFeatures.getSourceNode(transition);
				// In the context of the statechart of the transition (it can go out of an inherited node)
				List<AbstractTransition> outgoingTransitions = StatechartModelDerivedFeatures
						.getOutgoingAndInternalTransitions(source, statechart);
				int size = outgoingTransitions.size();
				AbstractTransition lastOutgoingTransition = (size > 0) ? outgoingTransitions.get(size - 1) : transition;
				if (lastOutgoingTransition != transition) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING,
							"This is an else transition, and its priority is bigger than some other transitions " +
								"going out of the same state, as the transition priority is set to " + TransitionPriority.ORDER_BASED,
									new ReferenceInfo(CompositeModelPackage.Literals.PRIORITIZED_ELEMENT__PRIORITY)));
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTransitionTriggers(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (!StatechartModelDerivedFeatures.needsTrigger(transition)) {
			return validationResultMessages;
		}
		Trigger trigger = transition.getTrigger();
		if (trigger == null) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"This transition must have a trigger",  
						new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTransitionTriggers(ElseExpression elseExpression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		EObject container = elseExpression.eContainer();
		if (!(container instanceof Transition) && !(container instanceof Branch)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Else expressions must be atomic guards in the expression", 
						new ReferenceInfo(elseExpression.eContainingFeature(), container)));
		}
		if (container instanceof Transition transition) {
			if (transition.getTrigger() != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Else expressions cannot be used with triggers", 
							new ReferenceInfo(elseExpression.eContainingFeature(), container)));
			}
			StateNode node = transition.getSourceState();
			List<Transition> outgoingTransitions = new ArrayList<Transition>(
					StatechartModelDerivedFeatures.getOutgoingTransitions(node));
			outgoingTransitions.remove(transition);
			if (outgoingTransitions.stream().anyMatch(it -> it.getGuard() instanceof ElseExpression)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Only a single transition with and else expression can go out of a certain node", 
							new ReferenceInfo(elseExpression.eContainingFeature(), container)));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTransitionEventTriggers(PortEventReference portEventReference) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		EObject eventTrigger = portEventReference.eContainer();
		if (eventTrigger instanceof EventTrigger) {
			Transition transition = ecoreUtil.getContainerOfType(eventTrigger, Transition.class);
			if (transition != null) {
				// If it is a transition trigger
				Port port = portEventReference.getPort();
				Event event = portEventReference.getEvent();
				List<Event> inputEvents = StatechartModelDerivedFeatures.getInputEvents(port);
				if (!inputEvents.contains(event)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"This event is not an in event",
								new ReferenceInfo(InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT)));
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTransitionGuards(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Expression guard = transition.getGuard();
		if (guard != null) {
			if (!typeDeterminator.isBoolean(guard)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"This guard is not a boolean expression",
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__GUARD)));
				return validationResultMessages;
			}
			for (DirectReferenceExpression reference :
					ecoreUtil.getAllContentsOfType(guard, DirectReferenceExpression.class)) {
				Declaration declaration = reference.getDeclaration();
				if (declaration instanceof ProcedureDeclaration procedure) {
					if (!StatechartModelDerivedFeatures.isLambda(procedure)) {
						validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.ERROR, 
								"Currently, procedure declarations cannot be referenced from guards", 
										new ReferenceInfo(reference)));
					}
				}
			}
		}
		return validationResultMessages;
	}
	
	public  Collection<ValidationResultMessage> checkInitialTransition(Transition transition){
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		StateNode source = transition.getSourceState();
		StateNode target = transition.getTargetState();
		if (source instanceof InitialState && target instanceof PseudoState) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"If a transition from an initial state enters a pseudostate, then it might cause an error during XSTS transformation",
						new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTransitionEventRaisings(RaiseEventAction raiseEvent) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Port port = raiseEvent.getPort();
		Event event = raiseEvent.getEvent();
		if (StatechartModelDerivedFeatures.isUnresolved(port) || StatechartModelDerivedFeatures.isUnresolved(event)) {
			// Unresolved references are reported by the linker
			return validationResultMessages;
		}
		List<ParameterDeclaration> parameterDeclarations = event.getParameterDeclarations();
		// Must not throw exceptions for invalid argument lists: an exception would prevent
		// the subsequent checks of this element from running, depending on the (unspecified) order of checks
		List<Expression> arguments = ExpressionModelDerivedFeatures.getAllArgumentsWithNullFiltered(event, raiseEvent);
		List<Event> outputEvents = StatechartModelDerivedFeatures.getOutputEvents(port);
		if (!outputEvents.contains(event)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"This event is not an out event",
						new ReferenceInfo(InterfaceModelPackage.Literals.EVENT_REFERENCE_EXPRESSION__EVENT)));
			return validationResultMessages;
		}
		if (arguments.size() != parameterDeclarations.size()) {
			// Reported (once) by checkArgumentTypes(ArgumentedElement)
			return validationResultMessages;
		}
		if (!arguments.isEmpty()) {
			EObject eContainer = raiseEvent.eContainer();
			for (EObject raiseEventObject : ecoreUtil.getContentsOfType(eContainer, RaiseEventAction.class).stream()
					.filter(it -> eContainer.eContents().indexOf(it) > eContainer.eContents().indexOf(raiseEvent))
					.toList()) {
				RaiseEventAction otherRaiseEvent = (RaiseEventAction) raiseEventObject;
				if (otherRaiseEvent.eContainmentFeature() == raiseEvent.eContainmentFeature() &&
							otherRaiseEvent.getPort() == port &&
							otherRaiseEvent.getEvent() == event &&
						!ExpressionModelDerivedFeatures.getAllArgumentsWithNullFiltered(event, otherRaiseEvent).isEmpty()) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING, 
							"This event raise argument is overriden by other event raise arguments", 
								new ReferenceInfo(ExpressionModelPackage.Literals.ARGUMENTED_ELEMENT__ARGUMENTS)));
				}
			}
		}
		if (!arguments.isEmpty() && !parameterDeclarations.isEmpty()) {
			for (int i = 0; i < arguments.size() && i < parameterDeclarations.size(); ++i) {
				ParameterDeclaration parameterDeclaration = parameterDeclarations.get(i);
				Expression argument = arguments.get(i);
				checkTypeAndExpressionConformance(parameterDeclaration.getType(), argument,
						new ReferenceInfo(ExpressionModelPackage.Literals.ARGUMENTED_ELEMENT__ARGUMENTS, i));
			}
		}
		return validationResultMessages;
	}
	
	// State node rules: subtypes can add incoming transitions to inherited states, merge, join and entry nodes, and
	// outgoing transitions to inherited states, choice and fork nodes. Therefore, these rules are evaluated in the context
	// of a statechart (the transitions of the statechart and its supertypes are considered); the rules checking
	// requirements that subtypes can still satisfy (completeness) are not evaluated in the context of abstract statecharts.
	// The inherited nodes are also checked in the context of the subtypes, see checkInheritedStateNodes.
	
	public Collection<ValidationResultMessage> checkNodeReachability(StateNode node) {
		return checkNodeReachability(node, StatechartModelDerivedFeatures.getContainingStatechart(node));
	}
	
	protected Collection<ValidationResultMessage> checkNodeReachability(StateNode node, StatechartDefinition context) {
		// These nodes do not need incoming transitions
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (node instanceof EntryState || context == null || context.isAbstract()) {
			// Subtypes of abstract statecharts can add incoming transitions
			return validationResultMessages;
		}
		if (!hasIncomingTransition(node, context) || (!StatechartModelDerivedFeatures.getIncomingTransitions(node, context).isEmpty()
				&& allTransitionsAreLoop(node, context))) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"This node is unreachable", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		return validationResultMessages;
	}
	
	public boolean hasIncomingTransition(StateNode node) {
		return hasIncomingTransition(node, null);
	}
	
	protected boolean hasIncomingTransition(StateNode node, StatechartDefinition context) {
		boolean hasIncomingTransition = !StatechartModelDerivedFeatures.getIncomingTransitions(node, context).isEmpty();
		if (hasIncomingTransition) {
			return true;
		}
		// Checking child nodes of composite state node with incoming transitions 
		if (node instanceof hu.bme.mit.gamma.statechart.statechart.State stateNode) {
			Set<StateNode> childNodes = new HashSet<StateNode>();
			stateNode.getRegions().stream()
					.map(it -> it.getStateNodes()).forEach(it -> childNodes.addAll(it));
			for (StateNode childNode : childNodes) {
				if (hasIncomingTransition(childNode, context)) {
					return true;
				}
			}
		}
		return false;
	}
	
	public boolean allTransitionsAreLoop(StateNode node) {
		return allTransitionsAreLoop(node, null);
	}
	
	protected boolean allTransitionsAreLoop(StateNode node, StatechartDefinition context) {
		Collection<Transition> incomingTransitions = new ArrayList<Transition>(
				StatechartModelDerivedFeatures.getIncomingTransitions(node, context));
		Collection<Transition> outgoingTransitions = StatechartModelDerivedFeatures.getOutgoingTransitions(node, context);
		if (incomingTransitions.size() != outgoingTransitions.size()) {
			return false;
		}
		incomingTransitions.removeAll(outgoingTransitions);
		if (!incomingTransitions.isEmpty()) {
			return false;
		}
		// The incoming and outgoing transitions are the same
		for (Transition outgoingTransition : outgoingTransitions) {
			if (!StatechartModelDerivedFeatures.isLoop(outgoingTransition)) {
				return false;
			}
		}
		return true;
	}
	
	public Collection<ValidationResultMessage> checkEntryNodes(EntryState entry) {
		return checkEntryNodes(entry, StatechartModelDerivedFeatures.getContainingStatechart(entry));
	}
	
	protected Collection<ValidationResultMessage> checkEntryNodes(EntryState entry, StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Region parentRegion = StatechartModelDerivedFeatures.getParentRegion(entry);
		List<Transition> incomingTransitions = StatechartModelDerivedFeatures.getIncomingTransitions(entry, context);
		List<Transition> outgoingTransitions = StatechartModelDerivedFeatures.getOutgoingTransitions(entry, context);
		for (Transition incomingTransition : incomingTransitions) {
			StateNode source = incomingTransition.getSourceState();
			if (!(source instanceof EntryState) && StatechartModelDerivedFeatures.getParentRegion(source) == parentRegion) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Entry nodes must not have incoming transitions from non-entry nodes in the same region", 
							getNodeOrInheritedTransitionReferenceInfo(entry, incomingTransition,
								StatechartModelPackage.Literals.TRANSITION__TARGET_STATE)));
			}
			if (source instanceof EntryState && StatechartModelDerivedFeatures.getParentRegion(source) != parentRegion) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Entry nodes must not have incoming transitions from entry nodes in other regions", 
							getNodeOrInheritedTransitionReferenceInfo(entry, incomingTransition,
								StatechartModelPackage.Literals.TRANSITION__TARGET_STATE)));
			}
		}
		validationResultMessages = distinct(validationResultMessages); // A single message on the node
		if (outgoingTransitions.size() != 1) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Entry nodes must have a single outgoing transition", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		else {
			// A single transition
			for (Transition transition : outgoingTransitions) {
				StateNode target = transition.getTargetState();
				if (StatechartModelDerivedFeatures.getParentRegion(target) != parentRegion) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"Transitions going out from entry nodes must be targeted to a node in the region of the entry node", 
								new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE, transition)));
				}
			}
		}
		return validationResultMessages;
	}
	
	/**
	 * Messages about the transitions of a node are reported on the node, unless the transition is contained by
	 * another statechart (subtype), in which case it is reported on the transition.
	 */
	private ReferenceInfo getNodeOrInheritedTransitionReferenceInfo(StateNode node, Transition transition,
			EStructuralFeature transitionFeature) {
		if (StatechartModelDerivedFeatures.getContainingStatechart(transition) !=
				StatechartModelDerivedFeatures.getContainingStatechart(node)) {
			return new ReferenceInfo(transitionFeature, transition);
		}
		return new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME);
	}
	
	public Collection<ValidationResultMessage> checkEntryNodeTransitions(Transition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (!(transition.getSourceState() instanceof EntryState)) {
			return validationResultMessages;
		}
		if (transition.getTrigger() != null) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Entry node transitions must not have triggers", 
						new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
		}
		if (transition.getGuard() != null) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Entry node transitions must not have guards", 
						new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__GUARD)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPseudoNodeAcyclicity(PseudoState node) {
		return checkPseudoNodeAcyclicity(node, StatechartModelDerivedFeatures.getContainingStatechart(node));
	}
	
	protected Collection<ValidationResultMessage> checkPseudoNodeAcyclicity(PseudoState node, StatechartDefinition context) {
		return checkPseudoNodeAcyclicity(node, new HashSet<PseudoState>(), context);
	}
	
	private Collection<ValidationResultMessage> checkPseudoNodeAcyclicity(PseudoState node, Set<PseudoState> visitedNodes,
			StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		visitedNodes.add(node);
		for (Transition outgoingTransition : StatechartModelDerivedFeatures.getOutgoingTransitions(node, context)) {
			StateNode target = outgoingTransition.getTargetState();
			if (target instanceof PseudoState pseudoState) {
				if (visitedNodes.contains(pseudoState)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"This transition creates a forbidden circle of pseudo nodes", 
								new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE, outgoingTransition)));
					return validationResultMessages;
				}
				visitedNodes.add(pseudoState);
				validationResultMessages.addAll(
						checkPseudoNodeAcyclicity(pseudoState, visitedNodes, context));
			}
			// Node is removed as only directed cycles are erroneous, indirected ones are permitted
			visitedNodes.remove(target);
		}
		// Node is removed as only directed cycles are erroneous, indirected ones are permitted
		visitedNodes.remove(node);
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkChoiceNodes(ChoiceState choice) {
		return checkChoiceNodes(choice, StatechartModelDerivedFeatures.getContainingStatechart(choice));
	}
	
	protected Collection<ValidationResultMessage> checkChoiceNodes(ChoiceState choice, StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Collection<Transition> incomingTransitions = StatechartModelDerivedFeatures.getIncomingTransitions(choice, context);
		int incomingTransitionSize = incomingTransitions.size();
		if (incomingTransitionSize != 1) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Choice nodes must have a single incoming transition", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		if (isCompletenessChecked(context)) { // Subtypes can add outgoing transitions
			Collection<Transition> outgoingTransitions = StatechartModelDerivedFeatures.getOutgoingTransitions(choice, context);
			int outgoingTransitionSize = outgoingTransitions.size();
			if (outgoingTransitionSize == 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"Choice nodes should have at least two outgoing transitions", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
			else if (outgoingTransitionSize < 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A choice node must have at least one outgoing transition", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkForkNodes(ForkState fork) {
		return checkForkNodes(fork, StatechartModelDerivedFeatures.getContainingStatechart(fork));
	}
	
	protected Collection<ValidationResultMessage> checkForkNodes(ForkState fork, StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Collection<Transition> incomingTransitions = StatechartModelDerivedFeatures.getIncomingTransitions(fork, context);
		int incomingTransitionSize = incomingTransitions.size();
		if (incomingTransitionSize != 1) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Fork nodes must have a single incoming transition", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		Collection<Transition> outgoingTransitions = StatechartModelDerivedFeatures.getOutgoingTransitions(fork, context);
		if (isCompletenessChecked(context)) { // Subtypes can add outgoing transitions
			int outgoingTransitionSize = outgoingTransitions.size();
			if (outgoingTransitionSize == 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"Fork nodes should have at least two outgoing transitions", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
			else if (outgoingTransitionSize < 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A fork node must have at least one outgoing transition", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
		}
		// Targets of fork nodes must always be in distinct regions
		Set<Region> targetedRegions = new HashSet<Region>();
		for (Transition transition : outgoingTransitions) {
			StateNode target = transition.getTargetState();
			Region region = StatechartModelDerivedFeatures.getParentRegion(target);
			if (targetedRegions.contains(region) || targetedRegions.stream().anyMatch(it -> 
					ecoreUtil.containsOneOtherTransitively(region, it))) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Targets of outgoing transitions of fork nodes must be in distinct regions", 
							new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE, transition)));
			}
			else {
				targetedRegions.add(region);
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkMergeNodes(MergeState merge) {
		return checkMergeNodes(merge, StatechartModelDerivedFeatures.getContainingStatechart(merge));
	}
	
	protected Collection<ValidationResultMessage> checkMergeNodes(MergeState merge, StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (isCompletenessChecked(context)) { // Subtypes can add incoming transitions
			Collection<Transition> incomingTransitions = StatechartModelDerivedFeatures.getIncomingTransitions(merge, context);
			int incomingTransitionSize = incomingTransitions.size();
			if (incomingTransitionSize == 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"Merge nodes should have at least two incoming transitions", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
			else if (incomingTransitionSize < 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A merge node must have at least one incoming transition", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
		}
		Collection<Transition> outgoingTransitions = StatechartModelDerivedFeatures.getOutgoingTransitions(merge, context);
		int outgoingTransitionSize = outgoingTransitions.size();
		if (outgoingTransitionSize != 1) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Merge nodes must have a single outgoing transition", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkJoinNodes(JoinState join) {
		return checkJoinNodes(join, StatechartModelDerivedFeatures.getContainingStatechart(join));
	}
	
	protected Collection<ValidationResultMessage> checkJoinNodes(JoinState join, StatechartDefinition context) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Collection<Transition> incomingTransitions = StatechartModelDerivedFeatures.getIncomingTransitions(join, context);
		if (isCompletenessChecked(context)) { // Subtypes can add incoming transitions
			int incomingTransitionSize = incomingTransitions.size();
			if (incomingTransitionSize == 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"Join nodes should have at least two incoming transitions", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
			else if (incomingTransitionSize < 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A join node must have at least one incoming transition", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
		}
		Collection<Transition> outgoingTransitions = StatechartModelDerivedFeatures.getOutgoingTransitions(join, context);
		int outgoingTransitionSize = outgoingTransitions.size();
		if (outgoingTransitionSize != 1) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Join nodes must have a single outgoing transition", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		// Sources of join nodes must always be in distinct regions
		Set<Region> sourceRegions = new HashSet<Region>();
		for (Transition transition : incomingTransitions) {
			Region region = StatechartModelDerivedFeatures.getParentRegion(transition.getSourceState());
			if (sourceRegions.contains(region) || sourceRegions.stream().anyMatch(it -> 
					ecoreUtil.containsOneOtherTransitively(region, it))) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Sources of incoming transitions of join nodes must be in distinct regions", 
							new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE, transition)));
			}
			else {
				sourceRegions.add(region);
			}
		}
		return validationResultMessages;
	}
	
	/**
	 * Requirements that subtypes can still satisfy by adding transitions are not checked in abstract statecharts.
	 */
	private boolean isCompletenessChecked(StatechartDefinition context) {
		return context != null && !context.isAbstract();
	}
	
	public Collection<ValidationResultMessage> checkPseudoNodeTransitions(Transition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		StateNode source = transition.getSourceState();
		StateNode target = transition.getTargetState();
		Trigger trigger = transition.getTrigger();
		Expression guard = transition.getGuard();
		if (source instanceof ChoiceState) {
			if (trigger == null && guard == null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"Transitions from choice nodes should have a trigger or a guard if deterministic behavior is expected", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__GUARD)));
			}
		}
		if (source instanceof ForkState) {
			if (trigger != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Transitions from fork nodes must not have triggers", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
				
			}
			if (guard != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Transitions from fork nodes must not have guards", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__GUARD)));
			}
		}
		if (source instanceof MergeState) {
			if (trigger != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Transitions from merge nodes must not have triggers", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
				
			}
			if (guard != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Transitions from merge nodes must not have guards", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__GUARD)));
			}
		}
		if (source instanceof JoinState) {
			if (trigger != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Transitions from join nodes must not have triggers", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
			}
			if (guard != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Transitions from join nodes must not have guards", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__GUARD)));
			}
		}
		if (target instanceof JoinState) {
			if (!(source instanceof PseudoState) &&	!transition.getEffects().isEmpty()) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Transitions targeted to join nodes must not have actions", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__EFFECTS)));
			}
		}
		if ((source instanceof EntryState || source instanceof ChoiceState ||
				source instanceof ForkState) && target instanceof JoinState) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Transitions cannot connect entry, choice or fork states to join states", 
						new ReferenceInfo(StatechartModelPackage.Literals.TRANSITION__TARGET_STATE)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTimeoutTransitions(
			hu.bme.mit.gamma.statechart.statechart.State state) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		boolean multipleTimedTransitions = StatechartModelDerivedFeatures.getOutgoingTransitions(state).stream()
			.filter(it -> it.getTrigger() instanceof EventTrigger && 
				((EventTrigger) it.getTrigger()).getEventReference() instanceof ClockTickReference &&
				it.getGuard() == null).count() > 1;
		if (multipleTimedTransitions) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"This state has multiple transitions with occluding timing specifications", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkOutgoingTransitionDeterminism(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		AbstractTransition nonDeterministicTransition = checkTransitionDeterminism(transition);
		if (nonDeterministicTransition != null) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"This transitions is in a non-deterministic relation with other transitions from the same source", 
						new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
		}
		return validationResultMessages;
	}
	
	public AbstractTransition checkTransitionDeterminism(AbstractTransition transition) {
		List<AbstractTransition> siblingTransitions = StatechartModelDerivedFeatures.getSiblingTransitions(transition);
		return checkTransitionDeterminism(transition,
				getNotOverriddenTransitions(transition, siblingTransitions));
	}
	
	/**
	 * Returns the given transitions without the ones overridden in the context of the given transition, i.e., by an
	 * override transition of its statechart or of a supertype, which is a subtype of the statechart of the overridden
	 * transition (these transitions are not inherited, see the SupertypeUnfolder).
	 */
	protected List<AbstractTransition> getNotOverriddenTransitions(AbstractTransition transition,
			Collection<? extends AbstractTransition> transitions) {
		StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(transition);
		List<Transition> overridingTransitions = (statechart == null) ? List.of() :
			StatechartModelDerivedFeatures.getTransitionsWithInherited(statechart).stream()
				.filter(it -> it.isOverride()).toList();
		return transitions.stream()
				.filter(it -> !StatechartModelDerivedFeatures.isOverriddenViaSupertypeByAny(it, overridingTransitions))
				.collect(Collectors.toList());
	}
	
	public AbstractTransition checkTransitionDeterminism(AbstractTransition transition,
			Collection<? extends AbstractTransition> transitions) {
		Trigger potentialTrigger = transition.getTrigger();
		Expression guard = transition.getGuard();
		
		for (AbstractTransition siblingTransition : transitions) {
			Trigger siblingTrigger = siblingTransition.getTrigger();
			Expression siblingGuard = siblingTransition.getGuard();
			boolean oneIsUnguarded = guard == null || siblingGuard == null;
			if (potentialTrigger instanceof EventTrigger trigger) {
				OccurrenceReferenceExpression eventReference = trigger.getEventReference();
				if (eventReference instanceof PortEventReference portEventReference) {
					if (isTransitionTriggeredByPortEvent(siblingTransition,
							portEventReference.getPort(), portEventReference.getEvent())
								&& oneIsUnguarded) {
						return siblingTransition;
					}
				}
				else if (eventReference instanceof AnyPortEventReference portEventReference) {
					if (isTransitionTriggeredByPortEvent(siblingTransition, portEventReference.getPort())
							&& oneIsUnguarded) {
						return siblingTransition;
					}
				}
			}
			if ((potentialTrigger instanceof OnCycleTrigger && siblingTrigger instanceof OnCycleTrigger ||
					potentialTrigger instanceof AnyTrigger && siblingTrigger instanceof AnyTrigger)
						&& oneIsUnguarded) {
				return siblingTransition;
			}
		}
		
		return null;
	}
	
	public boolean isTransitionTriggeredByPortEvent(AbstractTransition transition, Port port, Event event) {
		Trigger trigger = transition.getTrigger();
		if (trigger instanceof AnyTrigger) {
			return true;
		}
		if (trigger instanceof EventTrigger eventTrigger) {
			OccurrenceReferenceExpression eventReference = eventTrigger.getEventReference();
			if (eventReference instanceof PortEventReference candidateEventReference) {
				if (candidateEventReference.getPort() == port && candidateEventReference.getEvent() == event) {
					return true;
				}
			}
			else if (eventReference instanceof AnyPortEventReference candidateEventReference) {
				if (candidateEventReference.getPort() == port) {
					return true;
				}
			}
		}
		return false;
	}
	
	public boolean isTransitionTriggeredByPortEvent(AbstractTransition transition, Port port) {
		Trigger trigger = transition.getTrigger();
		if (trigger instanceof AnyTrigger) {
			return true;
		}
		if (trigger instanceof EventTrigger eventTrigger) {
			OccurrenceReferenceExpression eventReference = eventTrigger.getEventReference();
			if (eventReference instanceof PortEventReference candidateEventReference) {
				if (candidateEventReference.getPort() == port) {
					return true;
				}
			}
			else if (eventReference instanceof AnyPortEventReference candidateEventReference) {
				if (candidateEventReference.getPort() == port) {
					return true;
				}
			}
		}
		return false;
	}
	
	public Collection<ValidationResultMessage> checkTransitionOcclusion(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		StatechartDefinition statechart = StatechartModelDerivedFeatures.getContainingStatechart(transition);
		SchedulingOrder schedulingOrder = statechart.getSchedulingOrder();
		if (schedulingOrder == SchedulingOrder.TOP_DOWN) {
			StateNode sourceState = StatechartModelDerivedFeatures.getSourceNode(transition);
			// In the context of the statechart of the transition (its source can be an inherited node)
			Collection<Transition> parentTransitions = StatechartModelDerivedFeatures
					.getOutgoingTransitionsOfAncestors(sourceState, statechart);
			AbstractTransition nonDeterministicTransition = checkTransitionDeterminism(transition, parentTransitions);
			if (nonDeterministicTransition != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"This transitions is occluded by a higher level transition", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__TRIGGER)));
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkParallelTransitionAssignments(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		AbstractTransition sameTriggerParallelTransition = getSameTriggedTransitionOfParallelRegions(transition);
		Declaration declaration = getSameVariableOfAssignments(transition, sameTriggerParallelTransition);
		if (declaration != null) {
			StateNode source = StatechartModelDerivedFeatures.getSourceNode(sameTriggerParallelTransition);
			StateNode target = StatechartModelDerivedFeatures.getTargetNode(sameTriggerParallelTransition);
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"Both this transition and the transition between " + source.getName() + " and " +
						target.getName() + " assign value to the same variable " + declaration.getName(),
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__EFFECTS)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkParallelEventRaisings(AbstractTransition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		AbstractTransition sameTriggerParallelTransition = getSameTriggedTransitionOfParallelRegions(transition);
		Entry<Port, Event> portEvent = getSameEventOfParameteredRaisings(transition, sameTriggerParallelTransition);
		if (portEvent != null) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"Both this and transition between " + StatechartModelDerivedFeatures.getSourceNode(sameTriggerParallelTransition).getName() + 
						" and " + StatechartModelDerivedFeatures.getTargetNode(sameTriggerParallelTransition).getName() + " raises the same event " +
						portEvent.getValue().getName() + " with potentionally overwriting parameters", 
							new ReferenceInfo(StatechartModelPackage.Literals.ABSTRACT_TRANSITION__EFFECTS)));
		}
		return validationResultMessages;
	}
	
	public AbstractTransition getSameTriggedTransitionOfParallelRegions(AbstractTransition transition) {
		StateNode sourceState = StatechartModelDerivedFeatures.getSourceNode(transition);
		Region parentRegion = (Region) sourceState.eContainer();
		if (parentRegion.eContainer() instanceof hu.bme.mit.gamma.statechart.statechart.State) {
			hu.bme.mit.gamma.statechart.statechart.State parentState =
					StatechartModelDerivedFeatures.getParentState(parentRegion);
			Collection<Region> siblingRegions = new HashSet<Region>(
					parentState.getRegions());
			siblingRegions.remove(parentRegion);
			// In the context of the statechart of the transition (subtypes can add transitions to inherited nodes)
			Collection<AbstractTransition> parallelTransitions = getTransitionsOfSiblingRegions(siblingRegions,
					StatechartModelDerivedFeatures.getContainingStatechart(transition));
			return checkTransitionDeterminism(transition, parallelTransitions);
		}
		return null;
	}
	
	public Collection<AbstractTransition> getTransitionsOfSiblingRegions(Collection<Region> siblingRegions) {
		return getTransitionsOfSiblingRegions(siblingRegions, null);
	}
	
	protected Collection<AbstractTransition> getTransitionsOfSiblingRegions(Collection<Region> siblingRegions,
			StatechartDefinition context) {
		Collection<AbstractTransition> siblingTransitions = new HashSet<AbstractTransition>();
		siblingRegions.stream().map(it -> it.getStateNodes()).forEach(it -> it.stream()
				.map(node -> StatechartModelDerivedFeatures.getOutgoingAndInternalTransitions(node, context))
				.forEach(sibling -> siblingTransitions.addAll(sibling)));
		return siblingTransitions;
	}
	
	public Declaration getSameVariableOfAssignments(AbstractTransition lhs, AbstractTransition rhs) {
		for (Action action : lhs.getEffects()) {
			if (action instanceof AssignmentStatement assignment) {
				ReferenceExpression lhs2 = assignment.getLhs();
				if (lhs2 instanceof DirectReferenceExpression reference) {
					Declaration declaration = reference.getDeclaration();
					for (Action rhsAction: rhs.getEffects()) {
						if (rhsAction instanceof AssignmentStatement rhsAssignment) {
							ReferenceExpression lhs3 = rhsAssignment.getLhs();
							if (lhs3 instanceof DirectReferenceExpression rhsReference) {
								if (rhsReference.getDeclaration() == declaration) {
									return declaration;
								}
							}
						}
					}
				}
			}
		}
		return null;
	}
	
	public Entry<Port, Event> getSameEventOfParameteredRaisings(AbstractTransition lhs, AbstractTransition rhs) {
		for (Action action : lhs.getEffects()) {
			if (action instanceof RaiseEventAction lhsRaiseEvent) {
				for (Action raiseEvent : rhs.getEffects().stream().filter(it -> it instanceof RaiseEventAction)
						.collect(Collectors.toSet())) {
					RaiseEventAction rhsRaiseEvent = (RaiseEventAction) raiseEvent;
					Event event = lhsRaiseEvent.getEvent();
					if (lhsRaiseEvent.getPort() == rhsRaiseEvent.getPort() && 
							event == rhsRaiseEvent.getEvent()) {
						// Not throwing exceptions for invalid argument lists (reported by other checks)
						List<Expression> arguments = ExpressionModelDerivedFeatures.getAllArgumentsWithNullFiltered(event, lhsRaiseEvent);
						List<Expression> arguments2 = ExpressionModelDerivedFeatures.getAllArgumentsWithNullFiltered(event, rhsRaiseEvent);
						if (!arguments.isEmpty() && !arguments2.isEmpty()) {
							return new SimpleEntry<Port, Event>(
									lhsRaiseEvent.getPort(), event);
						}
					}
				}
			}
		}
		return null;
	}
	
	public Collection<ValidationResultMessage> checkTransitionOrientation(Transition transition) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (StatechartModelDerivedFeatures.isSameRegion(transition) ||
				StatechartModelDerivedFeatures.isToLower(transition) ||
				StatechartModelDerivedFeatures.isToHigher(transition) || 
				(!StatechartModelDerivedFeatures.isOrthogonal(transition) &&
					StatechartModelDerivedFeatures.isToHigherAndLower(transition))) {
			// These transitions are permitted
			return validationResultMessages;
		}
		
		validationResultMessages.add(
			new ValidationResultMessage(ValidationResult.ERROR, 
				"The orientation of this transition is incorrect as the source and target are in orthogonal regions", 
					new ReferenceInfo(transition)));
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTimeSpecification(TimeSpecification timeSpecification) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (!typeDeterminator.isInteger(timeSpecification.getValue())) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Time values must be of type integer", 
					new ReferenceInfo(InterfaceModelPackage.Literals.TIME_SPECIFICATION__VALUE)));
		}
		return validationResultMessages;
	}
	
	// Composite system
	
	public Collection<ValidationResultMessage> checkName(Package _package) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		String name = _package.getName();
		String lowerCaseName = name.toLowerCase();
		if (!lowerCaseName.equals(name)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.INFO, 
					"Package names in the generated code will not contain uppercase letters", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkCircularDependencies(Component component) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Component referringComponent = StatechartModelDerivedFeatures.getReferringSubcomponent(component);
		if (referringComponent != null) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"This component is in a dependency circle, referred by component " + referringComponent.getName() +
					"; composite systems must have an acyclical dependency hierarchy",
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		// Subtypes inherit the contained instances of their supertypes
		else if (StatechartModelDerivedFeatures.getReferringSubtype(component) == null) { // Pure supertype circles are reported in checkSupertype
			Component referringComponentWithInheritance = StatechartModelDerivedFeatures.getReferringComponentWithInheritance(component);
			if (referringComponentWithInheritance != null) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"This component is in a dependency circle (considering inheritance), referred by component " +
							referringComponentWithInheritance.getName() + "; composite systems must have an acyclical dependency hierarchy",
								new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
		}
		return validationResultMessages;
	}

	
	public Collection<ValidationResultMessage> checkMultipleImports(Package gammaPackage) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Set<Package> importedPackages = new HashSet<Package>();
		importedPackages.add(gammaPackage);
		for (Import _import : gammaPackage.getImports()) {
			Package importedPackage = _import.getImportedPackage();
			if (importedPackage == null) {
				continue;
			}
			if (importedPackages.contains(importedPackage)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"Package " + importedPackage.getName() + " is already imported",
							new ReferenceInfo(InterfaceModelPackage.Literals.IMPORT__IMPORTED_PACKAGE, _import)));
			}
			importedPackages.add(importedPackage);
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkParameters(ComponentInstance instance) {
		Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
		// Inherited parameters precede the own ones
		return super.checkArgumentTypes(instance, StatechartModelDerivedFeatures.getAllParameterDeclarationsWithInherited(type));
	}
	
	public Collection<ValidationResultMessage> checkComponentInstanceArguments(ComponentInstance instance) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		try {
			Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
			// Inherited parameters precede the own ones
			List<ParameterDeclaration> parameters = StatechartModelDerivedFeatures.getAllParameterDeclarationsWithInherited(type);
			List<Expression> arguments = ExpressionModelDerivedFeatures.getAllArguments(parameters, instance.getArguments());
			for (int i = 0; i < parameters.size(); ++i) {
				ParameterDeclaration parameter = parameters.get(i);
				Expression argument = arguments.get(i);
				Type declarationType = parameter.getType();
				if (!typeDeterminator.equalsType(declarationType, argument)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"The types of the declaration and the right hand side expression are not the same: " +
								typeDeterminator.print(declarationType) + " and " + typeDeterminator.print(argument),
									new ReferenceInfo(ExpressionModelPackage.Literals.ARGUMENTED_ELEMENT__ARGUMENTS, i)));
				} 
			}
		} catch (Exception exception) {
			// There is a type error on a lower level, no need to display the error message on this level too
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkComponentInstances(ComponentInstance instance) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Component type = StatechartModelDerivedFeatures.getContainingComponent(instance);
		EObject container = instance.eContainer();
		if (type instanceof AsynchronousAdapter || !(container instanceof CompositeComponent)) {
			// Not checking AsynchronousAdapters or port bindings not contained by CompositeComponents
			return validationResultMessages;
		}
		if (type.isAbstract()) {
			// Abstract components can leave ports unconnected
			return validationResultMessages;
		}
		// Inherited ports of the type and bindings and channels of the supertypes are considered, too
		Collection<Port> unusedPorts = StatechartModelDerivedFeatures.getUnusedPortsWithInherited(instance, type);
		if (!unusedPorts.isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"The following ports are used neither in a system port binding nor a channel: " +
						unusedPorts.stream().map(it -> it.getName()).collect(Collectors.toSet()),
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		return validationResultMessages;
	}
	
	/**
	 * The ports of inherited instances can be bound and connected in the subtypes, so they are checked in the context
	 * of every non-abstract subtype (in addition to the check in the context of the declaring component).
	 */
	public Collection<ValidationResultMessage> checkInheritedComponentInstances(CompositeComponent composite) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (composite.isAbstract() || !StatechartModelDerivedFeatures.hasSupertype(composite)) {
			return validationResultMessages;
		}
		List<ComponentInstance> ownInstances = StatechartModelDerivedFeatures.getInstances(composite);
		// Overridden instances are replaced by the overriding ones
		for (ComponentInstance instance : StatechartModelDerivedFeatures.getNotOverriddenInstancesWithInherited(composite)) {
			if (ownInstances.contains(instance)) {
				continue; // Checked by checkComponentInstances
			}
			try {
				Collection<Port> unusedPorts = StatechartModelDerivedFeatures.getUnusedPortsWithInherited(instance, composite);
				if (!unusedPorts.isEmpty()) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING, 
							"The following ports of inherited instance " + instance.getName() +
								" are used neither in a system port binding nor a channel: " +
									unusedPorts.stream().map(it -> it.getName()).collect(Collectors.toSet()),
										new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
				}
			} catch (IllegalArgumentException e) {
				// Unresolved type, reported by the linker
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortBindingUniqueness(PortBinding portBinding) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Port systemPort = portBinding.getCompositeSystemPort();
		InstancePortReference instancePortReference = portBinding.getInstancePortReference();
		Port instancePort = instancePortReference.getPort();
		ComponentInstance instance = instancePortReference.getInstance();
		EObject container = portBinding.eContainer();
		List<PortBinding> portBindings = (container instanceof CompositeComponent composite) ?
				StatechartModelDerivedFeatures.getAllUnfoldedPortBindingsWithInherited(composite) : // Considering composite port bindings and inherited bindings, too
					ecoreUtil.getContentsOfType(container, PortBinding.class); // E.g., phase annotations
		List<Event> outputEvents = StatechartModelDerivedFeatures.getOutputEvents(systemPort);
		if (!outputEvents.isEmpty() && // Valid for only input ports
				portBindings.stream().filter(it -> it.getCompositeSystemPort() == systemPort).count() > 1) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"This system port is connected to multiple ports of instances",
						new ReferenceInfo(CompositeModelPackage.Literals.PORT_BINDING__COMPOSITE_SYSTEM_PORT)));
		}
		if (portBindings.stream().filter(it -> it.getInstancePortReference().getPort() == instancePort &&
				it.getInstancePortReference().getInstance() == instance).count() > 1) {
			// Erroneous even for broadcast ports as "outwards" port binding should be trivial (single path)
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Multiple system ports are connected to the port of this instance",
						new ReferenceInfo(CompositeModelPackage.Literals.PORT_BINDING__INSTANCE_PORT_REFERENCE)));
		}
		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkPortBindingUniqueness(CompositePortBinding compositePortBinding) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (!(compositePortBinding.eContainer() instanceof CompositeComponent composite)) {
			return validationResultMessages;
		}
		// The same rules as for simple port bindings, applied to the contained simple ports
		List<PortBinding> portBindings = StatechartModelDerivedFeatures.getAllUnfoldedPortBindingsWithInherited(composite); // Considering inherited bindings, too
		for (PortBinding unfoldedPortBinding : StatechartModelDerivedFeatures.getUnfoldedPortBindings(compositePortBinding)) {
			Port systemPort = unfoldedPortBinding.getCompositeSystemPort();
			InstancePortReference instancePortReference = unfoldedPortBinding.getInstancePortReference();
			List<Event> outputEvents = StatechartModelDerivedFeatures.getOutputEvents(systemPort);
			if (!outputEvents.isEmpty() && // Valid for only input ports
					portBindings.stream().filter(it -> it.getCompositeSystemPort() == systemPort).count() > 1) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"System port " + systemPort.getName() + " is connected to multiple ports of instances",
							new ReferenceInfo(CompositeModelPackage.Literals.COMPOSITE_PORT_BINDING__COMPOSITE_SYSTEM_PORT)));
			}
			if (portBindings.stream().filter(it -> StatechartModelDerivedFeatures.equals(
					it.getInstancePortReference(), instancePortReference)).count() > 1) {
				// Erroneous even for broadcast ports as "outwards" port binding should be trivial (single path)
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Multiple system ports are connected to port " + instancePortReference.getInstance().getName() + "." + instancePortReference.getPort().getName(),
							new ReferenceInfo(CompositeModelPackage.Literals.COMPOSITE_PORT_BINDING__INSTANCE_PORT_REFERENCE)));
			}
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkPortBinding(PortBinding portBinding) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		InterfaceRealization compositeInterfaceRealization = portBinding
				.getCompositeSystemPort().getInterfaceRealization();
		InterfaceRealization instanceInterfaceRealization = portBinding
				.getInstancePortReference()	.getPort().getInterfaceRealization();
		RealizationMode systemPortRealizationMode = compositeInterfaceRealization.getRealizationMode();
		RealizationMode instancePortRealizationMode = instanceInterfaceRealization.getRealizationMode();
		Interface systemPortInterface = compositeInterfaceRealization.getInterface();
		Interface instancePortInterface = instanceInterfaceRealization.getInterface(); 
		if (systemPortRealizationMode != instancePortRealizationMode) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Ports can be connected only if their interface types match and this is not realized in this case: " +
						systemPortRealizationMode.getName() + " -> " + instancePortRealizationMode.getName(),
							new ReferenceInfo(CompositeModelPackage.Literals.PORT_BINDING__INSTANCE_PORT_REFERENCE)));
		}	
		if (systemPortInterface != instancePortInterface) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Ports can be connected only if their interfaces match and this is not realized in this case: " + 
						systemPortInterface.getName() + " -> " + instancePortInterface.getName(),
							new ReferenceInfo(CompositeModelPackage.Literals.PORT_BINDING__INSTANCE_PORT_REFERENCE)));
		}	
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortBinding(CompositePortBinding portBinding) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		CompositePort compositeSystemPort = portBinding.getCompositeSystemPort();
		InstanceCompositePortReference instancePortReference = portBinding.getInstancePortReference();
		CompositePort compositePort = instancePortReference.getCompositePort();
		if (!StatechartModelDerivedFeatures.areBindable(compositeSystemPort, compositePort)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Ports can be connected only if their interface types match and this is not realized in this case: " +
						compositeSystemPort.getName() + " -> " + compositePort.getName(),
							new ReferenceInfo(CompositeModelPackage.Literals.COMPOSITE_PORT_BINDING__INSTANCE_PORT_REFERENCE)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortBinding(AbstractPort port) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Component container = StatechartModelDerivedFeatures.getContainingComponent(port);
		if (container instanceof CompositeComponent componentDefinition && !container.isAbstract()) { // Abstract components can leave ports unconnected
			for (PortBinding binding : componentDefinition.getPortBindings()) {
				if (binding.getCompositeSystemPort() == port) {
					return validationResultMessages;
				}
			}
			for (CompositePortBinding binding : componentDefinition.getCompositePortBindings()) {
				if (binding.getCompositeSystemPort() == port) {
					return validationResultMessages;
				}
			}
			// Referenced by a composite port
			if (port instanceof Port) {
				if (container.getCompositePorts().stream()
						.map(it -> StatechartModelDerivedFeatures.getAllPorts(it))
						.anyMatch(it -> it.contains(port))) {
					return validationResultMessages;
				}
			}
			
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"This system port is not connected to any ports of an instance",
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkInstancePortReference(InstancePortReference reference) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		ComponentInstance instance = reference.getInstance();
		if (instance == null) {
			return validationResultMessages;
		}
		Port port = reference.getPort();
		Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
		Collection<Port> ports = StatechartModelDerivedFeatures.getAllPortsWithInherited(type); // Inherited ports, too
		if (!ports.contains(port)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"The specified port is not on instance " + instance.getName(),
						new ReferenceInfo(InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortBindingWithSimpleChannel(SimpleChannel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		CompositeComponent root = StatechartModelDerivedFeatures.getContainingCompositeComponent(channel);
		Collection<PortBinding> portDefinitions = StatechartModelDerivedFeatures.getAllUnfoldedPortBindingsWithInherited(root);
		for (PortBinding portDefinition : portDefinitions) {
			// Broadcast ports can be used in multiple places
			InstancePortReference providedPort = channel.getProvidedPort();
			InstancePortReference instancePortReference = portDefinition.getInstancePortReference();
			if (!StatechartModelDerivedFeatures.isBroadcast(providedPort.getPort()) &&
					StatechartModelDerivedFeatures.equals(providedPort, instancePortReference)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A port of an instance can be included either in a channel or a port binding",
							new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
			}
			if (StatechartModelDerivedFeatures.equals(
					channel.getRequiredPort(), instancePortReference)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A port of an instance can be included either in a channel or a port binding",
							new ReferenceInfo(CompositeModelPackage.Literals.SIMPLE_CHANNEL__REQUIRED_PORT)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortBindingWithBroadcastChannel(BroadcastChannel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		CompositeComponent parentComponent = StatechartModelDerivedFeatures.getContainingCompositeComponent(channel);
		Collection<PortBinding> portDefinitions = StatechartModelDerivedFeatures.getAllUnfoldedPortBindingsWithInherited(parentComponent);
		for (PortBinding portDefinition : portDefinitions) {
			for (InstancePortReference output : channel.getRequiredPorts()) {
				if (StatechartModelDerivedFeatures.equals(output, portDefinition.getInstancePortReference())) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							"A port of an instance can be included either in a channel or a port binding",
								new ReferenceInfo(CompositeModelPackage.Literals.BROADCAST_CHANNEL__REQUIRED_PORTS)));
				}
			}
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkPortBindingWithCompositeChannel(CompositeChannel compositeChannel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		CompositeComponent parentComponent = StatechartModelDerivedFeatures.getContainingCompositeComponent(compositeChannel);
		Collection<PortBinding> portDefinitions = StatechartModelDerivedFeatures.getAllUnfoldedPortBindingsWithInherited(parentComponent);
		// The same rules as for simple channels, applied to the contained simple ports
		for (Channel channel : StatechartModelDerivedFeatures.getUnfoldedChannels(compositeChannel)) {
			InstancePortReference providedPort = channel.getProvidedPort();
			// Broadcast ports can be used in multiple places
			if (!StatechartModelDerivedFeatures.isBroadcast(providedPort.getPort()) &&
					portDefinitions.stream().anyMatch(it -> StatechartModelDerivedFeatures.equals(providedPort, it.getInstancePortReference()))) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						providedPort.getInstance().getName() + "." + providedPort.getPort().getName() + " can be included either in a channel or a port binding",
							new ReferenceInfo(compositeChannel)));
			}
			for (InstancePortReference requiredPort : StatechartModelDerivedFeatures.getRequiredPorts(channel)) {
				if (portDefinitions.stream().anyMatch(it -> StatechartModelDerivedFeatures.equals(requiredPort, it.getInstancePortReference()))) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							requiredPort.getInstance().getName() + "." + requiredPort.getPort().getName() + " can be included either in a channel or a port binding",
								new ReferenceInfo(compositeChannel)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkChannelProvidedPorts(Channel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		CompositeComponent parentComponent = StatechartModelDerivedFeatures.getContainingCompositeComponent(channel);
		// Ports inside asynchronous components can be connected to multiple ports
		if (parentComponent instanceof AbstractAsynchronousCompositeComponent) {
			return validationResultMessages;
		}
		
		// Checking provided instance ports in different channels
		Collection<InstancePortReference> instancePortReferences =
				StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(parentComponent, InstancePortReference.class);
		for (InstancePortReference instancePortReference : instancePortReferences.stream()
					.filter(it -> it != channel.getProvidedPort() && it.eContainer() instanceof Channel)
					.toList()) {
			// Broadcast ports are also restricted to be used only in a single channel (restriction on syntax only)
			if (StatechartModelDerivedFeatures.equals(instancePortReference, channel.getProvidedPort())) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING,
						"A port of an instance should be included only in a single channel; else signals may overwrite each other",
							new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
			}
		}
		// Checking provided instance ports in composite channels
		// Broadcast ports can be shared with composite channels, as those cannot express broadcast channels
		InstancePortReference providedPort = channel.getProvidedPort();
		if (!StatechartModelDerivedFeatures.isBroadcast(providedPort.getPort()) &&
				StatechartModelDerivedFeatures.getAllUnfoldedCompositeChannelPortsWithInherited(parentComponent).stream()
					.anyMatch(it -> StatechartModelDerivedFeatures.equals(it, providedPort))) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"A port of an instance should be included only in a single (composite) channel; else signals may overwrite each other",
						new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
		}

		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkChannelRequiredPorts(SimpleChannel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		CompositeComponent parentComponent = StatechartModelDerivedFeatures.getContainingCompositeComponent(channel);
		// Ports inside asynchronous components can be connected to multiple ports
		if (parentComponent instanceof AbstractAsynchronousCompositeComponent) {
			return validationResultMessages;
		}
		
		Collection<InstancePortReference> instancePortReferences =
				StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(parentComponent, InstancePortReference.class);
		// Checking required instance ports in different simple channels
		for (InstancePortReference instancePortReference : instancePortReferences.stream()
				.filter(it -> it != channel.getRequiredPort() && it.eContainer() instanceof Channel)
				.toList()) {
			if (StatechartModelDerivedFeatures.equals(instancePortReference, channel.getRequiredPort())) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING,
						"A port of an instance should be included only in a single channel; else signals may overwrite each other",
							new ReferenceInfo(CompositeModelPackage.Literals.SIMPLE_CHANNEL__REQUIRED_PORT)));
			}
		}
		// Checking required instance ports in composite channels
		if (StatechartModelDerivedFeatures.getAllUnfoldedCompositeChannelPortsWithInherited(parentComponent).stream()
				.anyMatch(it -> StatechartModelDerivedFeatures.equals(it, channel.getRequiredPort()))) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"A port of an instance should be included only in a single (composite) channel; else signals may overwrite each other",
						new ReferenceInfo(CompositeModelPackage.Literals.SIMPLE_CHANNEL__REQUIRED_PORT)));
		}

		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkChannelRequiredPorts(BroadcastChannel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		CompositeComponent parentComponent = ecoreUtil.getContainerOfType(channel, CompositeComponent.class);
		// Ports inside asynchronous components can be connected to multiple ports
		if (parentComponent instanceof AbstractAsynchronousCompositeComponent) {
			return validationResultMessages;
		}
		
		Collection<InstancePortReference> instancePortReferences =
				StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(parentComponent, InstancePortReference.class);
		// Checking required instance ports in different broadcast channels
		for (InstancePortReference instancePortReference : instancePortReferences.stream()
				.filter(it -> it.eContainer() != channel && it.eContainer() instanceof Channel)
				.toList()) {
			for (InstancePortReference requiredPort : channel.getRequiredPorts()) {
				if (StatechartModelDerivedFeatures.equals(instancePortReference, requiredPort)) {
					int index = channel.getRequiredPorts().indexOf(requiredPort);
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING,
							"A port of an instance should be included only in a single channel; else signals may overwrite each other",
								new ReferenceInfo(CompositeModelPackage.Literals.BROADCAST_CHANNEL__REQUIRED_PORTS, index)));
				}
			}
		}
		// Checking required instance ports in the same broadcast channel
		for (InstancePortReference requiredPort : channel.getRequiredPorts()) {
			for (InstancePortReference requiredPort2 : channel.getRequiredPorts().stream()
					.filter(it -> it != requiredPort && it.eContainer() instanceof Channel).toList()) {
				if (StatechartModelDerivedFeatures.equals(requiredPort2, requiredPort)) {
					int index = channel.getRequiredPorts().indexOf(requiredPort2);
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING,
							"A port of an instance should be included only in a single channel; else signals may overwrite each other",
								new ReferenceInfo(CompositeModelPackage.Literals.BROADCAST_CHANNEL__REQUIRED_PORTS, index)));
				}
			}
		}
		// Checking required instance ports in composite channels
		List<InstancePortReference> compositeChannelPorts = StatechartModelDerivedFeatures.getAllUnfoldedCompositeChannelPortsWithInherited(parentComponent);
		for (InstancePortReference requiredPort : channel.getRequiredPorts()) {
			if (compositeChannelPorts.stream()
					.anyMatch(it -> StatechartModelDerivedFeatures.equals(it, requiredPort))) {
				int index = channel.getRequiredPorts().indexOf(requiredPort);
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING,
						"A port of an instance should be included only in a single (composite) channel; else signals may overwrite each other",
							new ReferenceInfo(CompositeModelPackage.Literals.BROADCAST_CHANNEL__REQUIRED_PORTS, index)));
			}
		}

		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkCompositeChannelPorts(CompositeChannel compositeChannel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		Component parentComponent = ecoreUtil.getContainerOfType(compositeChannel, Component.class);
		// Ports inside asynchronous components can be connected to multiple ports
		if (parentComponent instanceof AbstractAsynchronousCompositeComponent) {
			return validationResultMessages;
		}
		// The same rules as for simple channels, applied to the contained simple ports
		EObject root = EcoreUtil.getRootContainer(compositeChannel);
		List<Channel> unfoldedChannels = StatechartModelDerivedFeatures.getUnfoldedChannels(compositeChannel);
		List<List<InstancePortReference>> channelPorts = new ArrayList<List<InstancePortReference>>();
		// Inherited channels are considered, too (but not those of other components, e.g., sibling subtypes
		// of the same supertype, which can refer to the same inherited instances)
		EObject channelContainer = (parentComponent != null) ? parentComponent : root;
		Set<Channel> channels = new LinkedHashSet<Channel>(
				ecoreUtil.getAllContentsOfType(channelContainer, Channel.class));
		Set<CompositeChannel> compositeChannels = new LinkedHashSet<CompositeChannel>(
				ecoreUtil.getAllContentsOfType(channelContainer, CompositeChannel.class));
		if (parentComponent != null) {
			channels.addAll(
					StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(parentComponent, Channel.class));
			compositeChannels.addAll(
					StatechartModelDerivedFeatures.getAllContentsOfTypeWithInherited(parentComponent, CompositeChannel.class));
		}
		for (Channel channel : channels) {
			channelPorts.add(
					StatechartModelDerivedFeatures.getAllPorts(channel));
		}
		for (CompositeChannel otherCompositeChannel : compositeChannels) {
			if (otherCompositeChannel != compositeChannel) {
				for (Channel channel : StatechartModelDerivedFeatures.getUnfoldedChannels(otherCompositeChannel)) {
					channelPorts.add(
							StatechartModelDerivedFeatures.getAllPorts(channel));
				}
			}
		}
		for (Channel unfoldedChannel : unfoldedChannels) {
			// Other simple channels this composite channel stands for
			List<List<InstancePortReference>> otherChannelPorts = new ArrayList<List<InstancePortReference>>(channelPorts);
			for (Channel otherUnfoldedChannel : unfoldedChannels) {
				if (otherUnfoldedChannel != unfoldedChannel) {
					otherChannelPorts.add(
							StatechartModelDerivedFeatures.getAllPorts(otherUnfoldedChannel));
				}
			}
			// Broadcast ports can be shared with composite channels, as those cannot express broadcast channels
			InstancePortReference providedPort = unfoldedChannel.getProvidedPort();
			if (!StatechartModelDerivedFeatures.isBroadcast(providedPort.getPort()) &&
					isContained(providedPort, otherChannelPorts)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING,
							providedPort.getInstance().getName() + "." + providedPort.getPort().getName() + " should be included only in a single (composite) channel; else signals may overwrite each other",
							new ReferenceInfo(providedPort)));
			}
			for (InstancePortReference requiredPort : StatechartModelDerivedFeatures.getRequiredPorts(unfoldedChannel)) {
				if (isContained(requiredPort, otherChannelPorts)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING,
							requiredPort.getInstance().getName() + "." + requiredPort.getPort().getName() + " should be included only in a single (composite) channel; else signals may overwrite each other",
								new ReferenceInfo(requiredPort)));
				}
			}
		}

		return validationResultMessages;
	}

	private boolean isContained(InstancePortReference port, List<List<InstancePortReference>> ports) {
		return ports.stream().flatMap(it -> it.stream())
				.anyMatch(it -> StatechartModelDerivedFeatures.equals(it, port));
	}
	
	public Collection<ValidationResultMessage> checkChannelInput(Channel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Port providedPort = channel.getProvidedPort().getPort();
		if (!StatechartModelDerivedFeatures.isProvided(providedPort)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"A port providing an interface is needed here",
						new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
		}
		List<InstancePortReference> requiredPort = StatechartModelDerivedFeatures.getRequiredPorts(channel);
		if (StatechartModelDerivedFeatures.isInternal(providedPort) ||
				requiredPort.stream().anyMatch(it -> StatechartModelDerivedFeatures.isInternal(it))) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"A port exposing internal events cannot be connected to other ports",
						new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkSimpleChannelOutput(SimpleChannel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Port requiredPort = channel.getRequiredPort().getPort();
		if (!StatechartModelDerivedFeatures.isRequired(requiredPort)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"A port requiring an interface is needed here",
						new ReferenceInfo(CompositeModelPackage.Literals.SIMPLE_CHANNEL__REQUIRED_PORT)));
		}
		// Checking the interfaces
		Port providedPort = channel.getProvidedPort().getPort();
		Interface providedInterface = providedPort.getInterfaceRealization().getInterface();
		Interface requiredInterface = requiredPort.getInterfaceRealization().getInterface();
		if (providedInterface != requiredInterface) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Ports connected with a channel must have the same interface and " + 
						"this is not realized in this case: the provided interface: " + providedInterface.getName() +
							", the required interface: " + requiredInterface.getName(), 
					new ReferenceInfo(CompositeModelPackage.Literals.SIMPLE_CHANNEL__REQUIRED_PORT)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkBroadcastChannelOutput(BroadcastChannel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		InstancePortReference providedPortReference = channel.getProvidedPort();
		Port providedPort = providedPortReference.getPort();
		if (!StatechartModelDerivedFeatures.isBroadcast(providedPort) &&
				!(channel.eContainer() instanceof AsynchronousComponent)) {
			// Asynchronous components can have two-way broadcast channels 
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"A port providing a broadcast interface is needed here",
						new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
		}
		for (InstancePortReference output : channel.getRequiredPorts()) {
			Port outputPort = output.getPort();
			if (outputPort.getInterfaceRealization().getRealizationMode() != RealizationMode.REQUIRED) {
				int index = channel.getRequiredPorts().indexOf(output);
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"A port requiring an interface is needed here",
							new ReferenceInfo(CompositeModelPackage.Literals.BROADCAST_CHANNEL__REQUIRED_PORTS, index)));
			}
			Interface requiredInterface = outputPort.getInterfaceRealization().getInterface();
			Interface providedInterface = providedPort.getInterfaceRealization().getInterface();
			if (providedInterface != requiredInterface) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"Ports connected with a broadcast channel must have the same interface and " +
							"this is not realized in this case: the provided interface: " + 
								providedInterface.getName() + ", the required interface: " + requiredInterface.getName(), 
									new ReferenceInfo(CompositeModelPackage.Literals.BROADCAST_CHANNEL__REQUIRED_PORTS)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkCompositeChannels(CompositeComponent compositeComponent) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<CompositeChannel> compositeChannels = compositeComponent.getCompositeChannels();
		for (CompositeChannel compositeChannel : compositeChannels) {
			InstanceCompositePortReference providedPort = compositeChannel.getProvidedPort();
			InstanceCompositePortReference requiredPort = compositeChannel.getRequiredPort();
			
			ComponentInstance providedInstance = providedPort.getInstance();
			ComponentInstance requiredInstance = requiredPort.getInstance();
			if (providedInstance == requiredInstance) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"The two instances must not be the same",
							new ReferenceInfo(CompositeModelPackage.Literals.ABSTRACT_INSTANCE_PORT_REFERENCE__INSTANCE, requiredPort)));
			}
			
			CompositePort _providedPort = providedPort.getCompositePort();
			CompositePort _requiredPort = requiredPort.getCompositePort();
			if (!(ecoreUtil.hasCircularReferencesTo(_providedPort) || ecoreUtil.hasCircularReferencesTo(_requiredPort))) {
				List<Port> providedPorts = StatechartModelDerivedFeatures.getAllPorts(_providedPort);
				List<Port> requiredPorts = StatechartModelDerivedFeatures.getAllPorts(_requiredPort);
				if (!StatechartModelDerivedFeatures.areCompatible(providedPorts, requiredPorts)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"The two composite ports must comprise the same simple ports in compatible realization modes",
								new ReferenceInfo(compositeChannel)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkCascadeLoopChannels(Channel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		ComponentInstance instance = channel.getProvidedPort().getInstance();
		Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
		List<InstancePortReference> requiredPorts = StatechartModelDerivedFeatures.getRequiredPorts(channel);
		if (type instanceof AbstractSynchronousCompositeComponent &&
					requiredPorts.stream().anyMatch(it -> it.getInstance() == instance)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"Verification cannot be executed if different ports of a synchronous component are connected", 
						new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkCompositeChannels(Channel channel) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		ComponentInstance instance = channel.getProvidedPort().getInstance();
		Component type = StatechartModelDerivedFeatures.getDerivedType(instance);
		List<InstancePortReference> requiredPorts = StatechartModelDerivedFeatures.getRequiredPorts(channel);
		if (type instanceof AbstractSynchronousCompositeComponent &&
					requiredPorts.stream().anyMatch(it -> it.getInstance() == instance)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"Verification cannot be executed if different ports of a synchronous component are connected", 
						new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT)));
		}
		
		return validationResultMessages;
	}
	
	// Asynchronous adapter
	
	public Collection<ValidationResultMessage> checkWrapperPortName(Port port) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		EObject container = port.eContainer();
		if (container instanceof AsynchronousAdapter adapter) {
			String portName = port.getName();
			SynchronousComponent type = adapter.getWrappedComponent().getType();
			List<Port> ports = StatechartModelDerivedFeatures.getAllPortsWithInherited(type);
			if (ports.stream().anyMatch(it -> it.getName().equals(portName))) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						"This port enshadows a port in the wrapped synchronous component", 
							new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkWrapperClock(Clock clock) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		AsynchronousAdapter adapter = ecoreUtil.getContainerOfType(clock, AsynchronousAdapter.class);
		if (!StatechartModelDerivedFeatures.isStoredInMessageQueue(clock, adapter)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"Ticks of this clock are not forwarded to any messages queue", 
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkAsynchronousAdapterMultipleEventContainment(AsynchronousAdapter wrapper) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Map<Port, Collection<Event>> containedEvents = new HashMap<Port, Collection<Event>>();
		for (MessageQueue queue : wrapper.getMessageQueues()) {
			List<OccurrenceReferenceExpression> eventReferences = StatechartModelDerivedFeatures.getSourceEventReferences(queue);
			for (OccurrenceReferenceExpression eventReference : eventReferences) {
				int index = eventReferences.indexOf(eventReference);
				if (eventReference instanceof PortEventReference portEventReference) {
					Port containedPort = portEventReference.getPort();
					Event containedEvent = portEventReference.getEvent();
					if (containedEvents.containsKey(containedPort)) {
						Collection<Event> alreadyContainedEvents = containedEvents.get(containedPort);
						if (alreadyContainedEvents.contains(containedEvent)) {
							validationResultMessages.add(
								new ValidationResultMessage(ValidationResult.ERROR, 
									"Event " + containedEvent.getName() + " is already forwarded to a message queue", 
										new ReferenceInfo(CompositeModelPackage.Literals.CHANNEL__PROVIDED_PORT, index, queue)));
						}
						else {
							alreadyContainedEvents.add(containedEvent);
						}
					}
					else {
						Collection<Event> events = new HashSet<Event>();
						events.add(containedEvent);
						containedEvents.put(containedPort, events);
					}
				}
				if (eventReference instanceof AnyPortEventReference anyPortEventReference) {
					Port containedPort = anyPortEventReference.getPort();
					Collection<Event> events = StatechartModelDerivedFeatures.getInputEvents(containedPort);
					if (containedEvents.containsKey(containedPort)) {
						Collection<Event> alreadyContainedEvents = containedEvents.get(containedPort);
						alreadyContainedEvents.addAll(events);
						Collection<String> alreadyContainedEventNames = alreadyContainedEvents.stream()
								.map(it -> it.getName())
								.collect(Collectors.toSet());
						validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.ERROR, 
								"Events " + alreadyContainedEventNames + " are already forwarded to a message queue", 
									new ReferenceInfo(CompositeModelPackage.Literals.MESSAGE_QUEUE__EVENT_PASSINGS, index, queue)));
					}
					else {
						containedEvents.put(containedPort, events);
					}
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkInputPossibility(AsynchronousAdapter wrapper) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (wrapper.getControlSpecifications().isEmpty() && wrapper.getClocks().isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING, 
					"This asynchronous adapter can never be executed",
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkWrappedPort(AsynchronousAdapter wrapper) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		for (Port port : StatechartModelDerivedFeatures.getAllPorts(wrapper)) {
			List<Event> inputEvents = StatechartModelDerivedFeatures.getInputEvents(port);
			for (Event event : inputEvents) {
				Entry<Port, Event> portEvent = new SimpleEntry<Port, Event>(port, event);
				int sourceCount = StatechartModelDerivedFeatures.countAssignedMessageQueues(portEvent, wrapper);
				int targetCount = StatechartModelDerivedFeatures.countTargetingMessageQueues(portEvent, wrapper);
				if (sourceCount != 1) {
					ValidationResult result = null;
					if (sourceCount < 1) {
						if (targetCount < 1) {
							result = ValidationResult.WARNING;
						}
						else {
							result = ValidationResult.INFO;
						}
					}
					else {
						result = ValidationResult.ERROR;
					}
					
					validationResultMessages.add(
						new ValidationResultMessage(result,
							"Event '" + event.getName() + "' of port '" + port.getName() +
								"' is not forwarded to a single message queue but to " + sourceCount +
								", and " + targetCount + " events are forwarded to it",
									new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkControlSpecification(ControlSpecification controlSpecification) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		SimpleTrigger trigger = controlSpecification.getTrigger();
		if (trigger instanceof EventTrigger eventTrigger) {
			OccurrenceReferenceExpression eventReference = eventTrigger.getEventReference();
			// Checking out-events
			if (eventReference instanceof PortEventReference portEventReference) {
				Port containedPort = portEventReference.getPort();
				Event containedEvent = portEventReference.getEvent();
				List<Event> outputEvents = StatechartModelDerivedFeatures.getOutputEvents(containedPort);
				if (outputEvents.stream().filter(it -> StatechartModelDerivedFeatures
						.getContainingEventDeclaration(it).getDirection() != EventDirection.INOUT).anyMatch(it -> it == containedEvent)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"Event " + containedEvent.getName() + " is an out event and can not be used in a control specification", 
								new ReferenceInfo(CompositeModelPackage.Literals.CONTROL_SPECIFICATION__TRIGGER)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkMessageQueuePriorities(AsynchronousAdapter wrapper) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<MessageQueue> messageQueues = wrapper.getMessageQueues();
		if (messageQueues.size() < 1) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"An asynchronous adapter must have at least one message queue", 
						new ReferenceInfo(CompositeModelPackage.Literals.ASYNCHRONOUS_ADAPTER__MESSAGE_QUEUES)));
			return validationResultMessages;
		}
		
		Set<Integer> priorityValues = new HashSet<Integer>();
		for (int i = 0; i < messageQueues.size(); ++i) {
			MessageQueue queue = messageQueues.get(i);
			int priorityValue = queue.getPriority().intValue();
			if (priorityValues.contains(priorityValue)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.WARNING, 
						"Another queue with the same priority is already defined", 
							new ReferenceInfo(CompositeModelPackage.Literals.PRIORITIZED_ELEMENT__PRIORITY, queue)));
			}
			else {
				priorityValues.add(priorityValue);
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkMessageQueue(MessageQueue queue) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<OccurrenceReferenceExpression> eventReferences = StatechartModelDerivedFeatures.getSourceEventReferences(queue);
		for (OccurrenceReferenceExpression eventReference : eventReferences) {
			int index = eventReferences.indexOf(eventReference);
			// Checking out-events
			if (eventReference instanceof PortEventReference portEventReference) {
				Port containedPort = portEventReference.getPort();
				Event containedEvent = portEventReference.getEvent();
				List<Event> outputEvents = new ArrayList<Event>(
						StatechartModelDerivedFeatures.getOutputEvents(containedPort));
				outputEvents.removeAll(
						StatechartModelDerivedFeatures.getInputEvents(containedPort));
				if (outputEvents.contains(containedEvent)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"Event '" + containedEvent.getName() + "' is an out event and can not be forwarded to a message queue", 
								new ReferenceInfo(CompositeModelPackage.Literals.MESSAGE_QUEUE__EVENT_PASSINGS, index)));
				}
			}			
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkAnyPortControls(AsynchronousAdapter adapter) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		Map<Port, Collection<Event>> usedEvents = new HashMap<Port, Collection<Event>>();
		List<ControlSpecification> controlSpecifications = adapter.getControlSpecifications();
		for (ControlSpecification controlSpecification : controlSpecifications) {
			Trigger trigger = controlSpecification.getTrigger();
			int index =	controlSpecifications.indexOf(controlSpecification);
			if (trigger instanceof AnyTrigger) {
				if (controlSpecifications.size() > 1) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.WARNING,
							"This control specification with any trigger is not disjunct from " +
								"other control specifications; note that resets have a higher precedence",
							new ReferenceInfo(
								CompositeModelPackage.Literals.ASYNCHRONOUS_ADAPTER__CONTROL_SPECIFICATIONS,
									index, adapter)));
					return validationResultMessages;
				}
			}
			if (trigger instanceof EventTrigger eventTrigger) {
				OccurrenceReferenceExpression eventReference = eventTrigger.getEventReference();
				if (eventReference instanceof AnyPortEventReference anyPortEventReference) {
					Port port = anyPortEventReference.getPort();
					Collection<Event> portEvents = StatechartModelDerivedFeatures.getInputEvents(port);
					if (usedEvents.containsKey(port)) {
						validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.WARNING,
							"This control specification with any port trigger is not disjunct from other " +
								"control specifications with reference to the same port; note that resets have a higher precedence",
								new ReferenceInfo(
									CompositeModelPackage.Literals.ASYNCHRONOUS_ADAPTER__CONTROL_SPECIFICATIONS,
										index, adapter)));
						Collection<Event> containedEvents = usedEvents.get(port);
						containedEvents.addAll(portEvents);
					}
					else {
						usedEvents.put(port, portEvents);
					}
				}
				else if (eventReference instanceof PortEventReference portEventReference) {
					Port port = portEventReference.getPort();
					Event event = portEventReference.getEvent();
					if (usedEvents.containsKey(port)) {
						Collection<Event> containedEvents = usedEvents.get(port);
						if (containedEvents.contains(event)) {
							validationResultMessages.add(
								new ValidationResultMessage(ValidationResult.WARNING,
								"This control specification with port event trigger has " +
									"the same effect as a previous control specification",
									new ReferenceInfo(
										CompositeModelPackage.Literals.ASYNCHRONOUS_ADAPTER__CONTROL_SPECIFICATIONS,
											index, adapter)));
						}
						else {
							containedEvents.add(event);
						}
					}
					else {
						Collection<Event> events = new HashSet<Event>();
						events.add(event);
						usedEvents.put(port, events);
					}
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkMessageQueueAnyEventReferences(AnyPortEventReference anyPortEventReference) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (anyPortEventReference.eContainer() instanceof MessageQueue &&
					StatechartModelDerivedFeatures.isBroadcast(anyPortEventReference.getPort())) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"There are no events coming in through this port", 
						new ReferenceInfo(InterfaceModelPackage.Literals.PORT_REFERENCE_EXPRESSION__PORT)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkEventPassings(EventPassing eventPassing) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		OccurrenceReferenceExpression target = eventPassing.getTarget();
		if (target != null) {
			OccurrenceReferenceExpression source = eventPassing.getSource();
			if (source instanceof AnyPortEventReference sourceReference) {
				Port sourcePort = sourceReference.getPort();
				if (target instanceof AnyPortEventReference targetReference) {
					Port targetPort = targetReference.getPort();
					if (!StatechartModelDerivedFeatures.isEventPassingCompatible(sourcePort, targetPort)) {
						validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.ERROR, 
								"In the case of any port event references, the interfaces of the ports must match", 
									new ReferenceInfo(CompositeModelPackage.Literals.EVENT_PASSING__TARGET)));
					}
				}
				else {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"In the case of any port event references, the target must also be an any port event reference", 
								new ReferenceInfo(CompositeModelPackage.Literals.EVENT_PASSING__TARGET)));
				}
			}
			else if (source instanceof PortEventReference sourceReference) {
				Event sourceEvent = sourceReference.getEvent();
				if (target instanceof PortEventReference targetReference) {
					Event targetEvent = targetReference.getEvent();
					if (StatechartModelDerivedFeatures.isEventPassingCompatible(sourceEvent, targetEvent)) {
						validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.ERROR, 
								"In the case of port event references, the number and types of parameter declarations must be the same", 
									new ReferenceInfo(CompositeModelPackage.Literals.EVENT_PASSING__TARGET)));
					}
				}
				else {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR, 
							"In the case of port event references, the target must also be a port event reference", 
								new ReferenceInfo(CompositeModelPackage.Literals.EVENT_PASSING__TARGET)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkExecutionLists(CascadeCompositeComponent cascade) {
		List<SynchronousComponentInstance> components = cascade.getComponents();
		List<ComponentInstanceReferenceExpression> executionList = cascade.getExecutionList();

		return checkInheritedExecutionList(cascade, components, executionList);
	}

	public Collection<ValidationResultMessage> checkExecutionLists(
			ScheduledAsynchronousCompositeComponent scheduledComponent) {
		List<AsynchronousComponentInstance> components = scheduledComponent.getComponents();
		List<ComponentInstanceReferenceExpression> executionList = scheduledComponent.getExecutionList();

		return checkInheritedExecutionList(scheduledComponent, components, executionList);
	}

	/**
	 * Execution lists are inherited; a subtype adding instances to a supertype with an execution list
	 * must declare a complete execution list (containing the inherited instances, too) replacing the inherited one.
	 */
	private Collection<ValidationResultMessage> checkInheritedExecutionList(SchedulableCompositeComponent component,
			List<? extends ComponentInstance> components, List<? extends ComponentInstanceReferenceExpression> executionList) {
		List<Component> supertypes = StatechartModelDerivedFeatures.getSupertypes(component);
		if (supertypes.isEmpty()) {
			return checkExecutionList(components, executionList);
		}
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (executionList.isEmpty()) {
			// The inherited execution list (if any) is used
			Optional<SchedulableCompositeComponent> supertypeWithExecutionList = supertypes.stream()
					.filter(it -> it instanceof SchedulableCompositeComponent)
					.map(it -> (SchedulableCompositeComponent) it)
					.filter(it -> !it.getExecutionList().isEmpty())
					.findFirst();
			// Instances overriding inherited ones are not added instances
			boolean addsInstances = components.stream().anyMatch(it ->
					StatechartModelDerivedFeatures.getSelfAndOverriddenInstances(it, component).size() == 1);
			if (supertypeWithExecutionList.isPresent() && addsInstances) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"This component adds component instances, so it must declare a complete execution list " +
							"replacing the one inherited from " + supertypeWithExecutionList.get().getName(),
								new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME)));
			}
			return validationResultMessages;
		}
		// The declared execution list must contain the inherited instances, too (except for the overridden ones)
		List<ComponentInstance> allComponents = StatechartModelDerivedFeatures
				.getNotOverriddenInstancesWithInherited(component);
		return checkExecutionList(allComponents, executionList);
	}
	
	private Collection<ValidationResultMessage> checkExecutionList(
			List<? extends ComponentInstance> components, List<? extends ComponentInstanceReferenceExpression> executionList) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (executionList.isEmpty()) {
			// Nothing to validate
			return validationResultMessages;
		}
		Collection<ComponentInstance> containedInstances = new HashSet<ComponentInstance>(components);
		for (ComponentInstanceReferenceExpression instanceReference : executionList) {
			ComponentInstance instance = instanceReference.getComponentInstance();
			if (!components.contains(instance)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						instance.getName() + " is not a contained component",
							new ReferenceInfo(CompositeModelPackage.Literals.SCHEDULABLE_COMPOSITE_COMPONENT__EXECUTION_LIST)));
			}
			if (!StatechartModelDerivedFeatures.isAtomic(instanceReference)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, 
						instance.getName() + " is not an atomic component",
							new ReferenceInfo(CompositeModelPackage.Literals.SCHEDULABLE_COMPOSITE_COMPONENT__EXECUTION_LIST)));
			}
			
			containedInstances.remove(instance);
		}
		if (!containedInstances.isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR, 
					"The following instances are never executed: " + containedInstances.stream()
						.map(it -> it.getName()).toList(),
							new ReferenceInfo(CompositeModelPackage.Literals.SCHEDULABLE_COMPOSITE_COMPONENT__EXECUTION_LIST)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortBindings(
			AbstractAsynchronousCompositeComponent compositeComponent) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (compositeComponent.isAbstract()) {
			// Abstract components need not be schedulable
			return validationResultMessages;
		}
		List<PortBinding> portBindings = StatechartModelDerivedFeatures.getAllUnfoldedPortBindingsWithInherited(compositeComponent);
		if (portBindings.isEmpty()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.WARNING,
					"These components will be scheduled only if they send messages during initialization or have clocks in asynchronous adapters",
						new ReferenceInfo(CompositeModelPackage.Literals.ABSTRACT_ASYNCHRONOUS_COMPOSITE_COMPONENT__COMPONENTS)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkComponentTypes(
			ScheduledAsynchronousCompositeComponent scheduledComponent) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<AsynchronousComponentInstance> components = scheduledComponent.getComponents();
		for (AsynchronousComponentInstance component : components) {
			AsynchronousComponent type = component.getType();
			if (type instanceof AsynchronousCompositeComponent) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Scheduled asynchronous composite components cannot contain asynchronous components",
							new ReferenceInfo(CompositeModelPackage.Literals.ABSTRACT_ASYNCHRONOUS_COMPOSITE_COMPONENT__COMPONENTS,
								ecoreUtil.getIndex(component))));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkComponentInstanceReferences(ComponentInstanceReferenceExpression reference) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		ComponentInstance instance = reference.getComponentInstance();
		ComponentInstanceReferenceExpression child = reference.getChild();
		if (child != null) {
			ComponentInstance childInstance = child.getComponentInstance();
			if (!StatechartModelDerivedFeatures.contains(instance, childInstance)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR, instance.getName() +
						" does not contain component instance " + childInstance.getName(),
							new ReferenceInfo(CompositeModelPackage.Literals.COMPONENT_INSTANCE_REFERENCE_EXPRESSION__COMPONENT_INSTANCE)));
			}
		}
		
		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkStatechartInvariants(StatechartDefinition statechart) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<Expression> invariants = statechart.getInvariants();
		for (Expression invariant : invariants) {
			if (!typeDeterminator.isBoolean(invariant)) {
				int index = invariants.indexOf(invariant);
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"A statechart invariant must be a boolean expression",
							new ReferenceInfo(StatechartModelPackage.Literals.STATECHART_DEFINITION__INVARIANTS, index)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkCompositePorts(CompositePort compositePort) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (ecoreUtil.hasCircularReferencesTo(compositePort)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"There must not be circular dependencies between composite ports",
						new ReferenceInfo(compositePort)));
			return validationResultMessages;
		}

		// Contained composite ports are checked on their own
		List<AbstractPort> containedPorts = compositePort.getPorts();
		for (int i = 0; i < containedPorts.size(); i++) {
			AbstractPort abstractPort = containedPorts.get(i);
			if (abstractPort instanceof Port port && StatechartModelDerivedFeatures.isInternal(port)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Ports exposing internal events cannot be contained by composite ports: " + port.getName(),
							new ReferenceInfo(InterfaceModelPackage.Literals.COMPOSITE_PORT__PORTS, i)));
			}
		}

		List<Port> allPorts = StatechartModelDerivedFeatures.getAllPorts(compositePort);
		for (int i = 0; i < allPorts.size() - 1; i++) {
			Port lhs = allPorts.get(i);
			for (int j = i + 1; j < allPorts.size(); j++) {
				Port rhs = allPorts.get(j);
				if (lhs == rhs && !StatechartModelDerivedFeatures.isBroadcast(lhs)) {
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							"This composite port references this non-broadcast port multiple times: " + lhs.getName(),
								new ReferenceInfo(compositePort)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortInvariants(Port port) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<Expression> invariants = port.getInvariants();
		for (Expression invariant : invariants) {
			if (!typeDeterminator.isBoolean(invariant)) {
				int index = invariants.indexOf(invariant);
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"A port invariant must be a boolean expression",
							new ReferenceInfo(InterfaceModelPackage.Literals.PORT__INVARIANTS, index)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkInterfaceInvariants(Interface gammaInterface) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<Expression> invariants = gammaInterface.getInvariants();
		for (Expression invariant : invariants) {
			if (!typeDeterminator.isBoolean(invariant)) {
				int index = invariants.indexOf(invariant);
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"An interface invariant must be a boolean expression",
							new ReferenceInfo(InterfaceModelPackage.Literals.PORT__INVARIANTS, index)));
			}
		}

		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPortFunctionImplementations(StatechartDefinition statechart) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		if (statechart.isAbstract()) {
			// Abstract components need not implement the functions of their ports
			return validationResultMessages;
		}
		// Inherited function implementations can implement the functions of the own ports, too
		List<Component> supertypes = StatechartModelDerivedFeatures.getSupertypes(statechart);
		List<FunctionDeclaration> functionDefinitions = new ArrayList<FunctionDeclaration>(
				statechart.getFunctionDeclarations());
		for (Component supertype : supertypes) {
			functionDefinitions.addAll(
					supertype.getFunctionDeclarations());
		}
		for (Port port : StatechartModelDerivedFeatures.getAllProvidedPorts(statechart)) {
			for (FunctionDeclaration interfaceFunctionDeclaration : StatechartModelDerivedFeatures.getAllFunctionDeclarations(port)) {
				if (!StatechartModelDerivedFeatures.hasDefinition(interfaceFunctionDeclaration) &&
						!StatechartModelDerivedFeatures.hasMatchingFunctionDeclaration(interfaceFunctionDeclaration, functionDefinitions)) {
					validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.ERROR,
								"The following function declaration has no definition: " + interfaceFunctionDeclaration.getName(),
									new ReferenceInfo(InterfaceModelPackage.Literals.PORT__INTERFACE_REALIZATION, port)));
				}
			}
		}
		// The functions of the inherited provided ports must be implemented, too
		for (Component supertype : supertypes) {
			for (Port port : supertype.getPorts().stream().filter(it -> StatechartModelDerivedFeatures.isProvided(it)).toList()) {
				for (FunctionDeclaration interfaceFunctionDeclaration : StatechartModelDerivedFeatures.getAllFunctionDeclarations(port)) {
					if (!StatechartModelDerivedFeatures.hasDefinition(interfaceFunctionDeclaration) &&
							!StatechartModelDerivedFeatures.hasMatchingFunctionDeclaration(interfaceFunctionDeclaration, functionDefinitions)) {
						validationResultMessages.add(
								new ValidationResultMessage(ValidationResult.ERROR,
									"The following function declaration of inherited port " + port.getName() +
										" has no definition: " + interfaceFunctionDeclaration.getName(),
											new ReferenceInfo(InterfaceModelPackage.Literals.COMPONENT__SUPERTYPE)));
					}
				}
			}
		}

		return validationResultMessages;
	}
	
	@Override
	public Collection<ValidationResultMessage> checkFunctionAccessExpression(FunctionAccessExpression functionAccessExpression) {
		Collection<ValidationResultMessage> validationResultMessages = super.checkFunctionAccessExpression(functionAccessExpression);
		
		ReferenceExpression reference = statechartUtil.getAccessReference(functionAccessExpression);
		if (reference instanceof PortDeclarationReferenceExpression portDeclarationReferenceExpression) {
			Port port = portDeclarationReferenceExpression.getPort();
			if (StatechartModelDerivedFeatures.isProvided(port)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Functions cannot be referenced on provided ports; reference the implementation instead",
							new ReferenceInfo(ExpressionModelPackage.Literals.ACCESS_EXPRESSION__OPERAND)));
			}
		}
		
		return validationResultMessages;
	}
	
}