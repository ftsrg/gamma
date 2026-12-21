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
package hu.bme.mit.gamma.transformation.util.annotations

import hu.bme.mit.gamma.expression.model.Element
import hu.bme.mit.gamma.expression.model.NamedElement
import hu.bme.mit.gamma.expression.model.ReferenceExpression
import hu.bme.mit.gamma.expression.model.ValueDeclaration
import hu.bme.mit.gamma.expression.model.VariableDeclaration
import hu.bme.mit.gamma.statechart.composite.ComponentInstancePortReferenceExpression
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceReferenceExpression
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceStateReferenceExpression
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceTransitionIdReferenceExpression
import hu.bme.mit.gamma.statechart.composite.ComponentInstanceVariableReferenceExpression
import hu.bme.mit.gamma.statechart.interface_.Event
import hu.bme.mit.gamma.statechart.interface_.EventParameterReferenceExpression
import hu.bme.mit.gamma.statechart.statechart.AbstractTransition
import hu.bme.mit.gamma.statechart.statechart.RaiseEventAction
import hu.bme.mit.gamma.statechart.statechart.StatechartDefinition
import hu.bme.mit.gamma.util.GammaEcoreUtil
import hu.bme.mit.gamma.util.JavaUtil
import java.util.Collection
import java.util.Map
import java.util.Set
import org.eclipse.emf.ecore.EObject
import org.eclipse.xtend.lib.annotations.Data

import static extension hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures.*
import static extension hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures.*

class AnnotationStructures { }
	
///
// Auxiliary classes for transitions, interactions and dataflow during annotation
///

class TransitionAnnotations {
	
	final Map<AbstractTransition, VariableDeclaration> transitionPairVariables
	
	new(Map<AbstractTransition, VariableDeclaration> transitionPairVariables) {
		this.transitionPairVariables = transitionPairVariables
	}
	
	def getTransitions() {
		return transitionPairVariables.keySet
	}
	
	def getVariables() {
		return transitionPairVariables.values
	}
	
	def isAnnotated(AbstractTransition transition) {
		return transitionPairVariables.containsKey(transition)
	}
	
	def getVariable(AbstractTransition transition) {
		return transitionPairVariables.get(transition)
	}
	
	def isEmpty() {
		return transitionPairVariables.empty
	}
	
}

@Data
class VariablePair {
	VariableDeclaration first
	VariableDeclaration second
	
	def hasFirst() {
		return first !== null
	}
	
	def hasSecond() {
		return second !== null
	}
	
}

@Data
class TransitionAnnotation {
	AbstractTransition transition
	VariableDeclaration transitionVariable
	Long transitionId
}

@Data
class TransitionPairAnnotation {
	TransitionAnnotation incomingAnnotation
	TransitionAnnotation outgoingAnnotation
}

@Data
class Interaction {
	RaiseEventAction sender
	AbstractTransition receiver
	VariablePair variablePair
	Long senderId
	Long receiverId
}

class InteractionAnnotations {
	
	final Collection<Interaction> interactions
	Set<Interaction> interactionSet
	
	new(Collection<Interaction> interactions) {
		this.interactions = interactions
	}
	
	def getInteractions() {
		return this.interactions
	}
	
	def getUniqueInteractions() {
		// If the interactions are not "every-interaction", duplications can occur
		if (interactionSet === null) {
			interactionSet = newHashSet
			interactionSet += interactions
			
			// After this unique filter, some sender-receiver comments might not contain every element
			// Can be fixed by storing a list for the receivers, not a single element
			val interactionList = interactionSet.toList
			for (var i = 0; i < interactionList.size - 1; i++) {
				val lhs = interactionList.get(i)
				for (var j = i + 1; j < interactionList.size; j++) {
					val rhs = interactionList.get(j)
					if (lhs.variablePair.equals(rhs.variablePair)) {
						val first = lhs.variablePair.first // == rhs.variablePair.first 
						val second = lhs.variablePair.second // == rhs.variablePair.second 
						if ((first === null || lhs.senderId.equals(rhs.senderId)) && 
								(second === null || lhs.receiverId.equals(rhs.receiverId))) {
							interactionSet -= rhs
						}
					}
				}
			}
		}
		return interactionSet
	}
	
	def isEmpty() {
		return this.interactions.empty
	}
	
}

@Data
class DefVariableId {
	ValueDeclaration defVariable // Integer variable or parameter to store ids for the definitions
	Long defId // The id of the definition to store in defVariable
}

@Data
class DefUseVariablePair {
	ValueDeclaration defVariable // Integer variable or parameter to store ids for the definitions
	VariableDeclaration useVariable // Integer variable to store ids of last definition when uses happen
}

@Data
class DefReferenceId {
	Element defReference // DirectReferenceExpression or RaiseEventAction
	Long defId // The id of the definition to store in defVariable
}

@Data
class UseVariable {
	ReferenceExpression useReference // DirectReferenceExpression or EventParameterReferenceExpression
	VariableDeclaration useVariable // Integer variable to store ids of last definition when uses happen
}

class AnnotationNamings {
	
	public static val PREFIX = "__id_"
	public static val POSTFIX = "_"
	
	public static extension GammaEcoreUtil ecoreUtil = GammaEcoreUtil.INSTANCE
	public static extension JavaUtil javaUtil = JavaUtil.INSTANCE
	
	Map<EObject, Integer> id = newHashMap
	Map<EObject, Integer> defId = newHashMap
	Map<EObject, Integer> useId = newHashMap
	Map<EObject, Integer> interactionDefId = newHashMap
	Map<EObject, Integer> interactionUseId = newHashMap
	
	def String getTrapStateName() '''_TrapState_'''
	def String getTrapChoiceStateName(Object object) '''_TrapChoice_«object.hashCode.toString.replaceAll("-", "_")»'''
	
	def String getVariableName(AbstractTransition transition)
		'''«IF transition.id !== null»«transition.id»«ELSE»«PREFIX»«transition.sourceNode.name»_«transition.indexOrZero»_«transition.targetNode.name»«POSTFIX»«ENDIF»'''
	def String getFirstVariableName(StatechartDefinition statechart)
		'''«PREFIX»first_«statechart.name»«id.increment(statechart)»«POSTFIX»'''
	def String getSecondVariableName(StatechartDefinition statechart)
		'''«PREFIX»second_«statechart.name»«id.increment(statechart)»«POSTFIX»'''
	def String getParameterName(Event event)
		'''«PREFIX»«event.getContainerOfType(NamedElement)?.name»«event.name»«POSTFIX»'''
	def String getDefVariableName(VariableDeclaration variable)
		'''«PREFIX»def_«variable.name»_«defId.increment(variable)»«POSTFIX»'''
	def String getUseVariableName(VariableDeclaration variable)
		'''«PREFIX»use_«variable.name»_«useId.increment(variable)»«POSTFIX»'''
	def String getInteractionDefVariableName(Event event)
		'''«PREFIX»def_«event.name»_«interactionDefId.increment(event)»«POSTFIX»'''
	def String getInteractionUseVariableName(EventParameterReferenceExpression reference)
		'''«PREFIX»use_«reference.port.name»_«reference.event.name»_«reference.parameterDeclaration.name»_«interactionUseId.increment(reference.parameterDeclaration)»«POSTFIX»'''
}

///
// Auxiliary data objects for specifying annotatable elements
///

enum InteractionCoverageCriterion {
	EVERY_INTERACTION, STATES_AND_EVENTS, EVENTS
}

enum DataflowCoverageCriterion {
	ALL_DEF, ALL_P_USE, ALL_C_USE, ALL_USE
}

@Data
class ComponentInstanceReferences {
	Collection<ComponentInstanceReferenceExpression> include
	Collection<ComponentInstanceReferenceExpression> exclude
}

@Data
class ComponentPortReferences {
	Collection<ComponentInstancePortReferenceExpression> include
	Collection<ComponentInstancePortReferenceExpression> exclude
}

@Data
class ComponentStateReferences {
	Collection<ComponentInstanceStateReferenceExpression> include
	Collection<ComponentInstanceStateReferenceExpression> exclude
}

@Data
class ComponentVariableReferences {
	Collection<ComponentInstanceVariableReferenceExpression> include
	Collection<ComponentInstanceVariableReferenceExpression> exclude
}

@Data
class ComponentTransitionReferences {
	Collection<ComponentInstanceTransitionIdReferenceExpression> include
	Collection<ComponentInstanceTransitionIdReferenceExpression> exclude
}

@Data
class ComponentInstancePortReferences {
	ComponentInstanceReferences instances
	ComponentPortReferences ports
}

@Data
class ComponentInstancePortStateTransitionReferences extends ComponentInstancePortReferences {
	ComponentStateReferences states
	ComponentTransitionReferences transitions
}

@Data
class ComponentInstanceVariableReferences {
	ComponentInstanceReferences instances
	ComponentVariableReferences variables
}