/********************************************************************************
 * Copyright (c) 2025-2026 Contributors to the Gamma project
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 *
 * SPDX-License-Identifier: EPL-1.0
 ********************************************************************************/
package hu.bme.mit.gamma.statechart.util;

import java.util.List;

import org.eclipse.emf.ecore.EObject;

import hu.bme.mit.gamma.action.model.Action;
import hu.bme.mit.gamma.expression.model.Expression;
import hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures;
import hu.bme.mit.gamma.statechart.interface_.Trigger;
import hu.bme.mit.gamma.statechart.statechart.AbstractTransition;
import hu.bme.mit.gamma.statechart.statechart.Region;
import hu.bme.mit.gamma.statechart.statechart.State;
import hu.bme.mit.gamma.util.JavaUtil;

public class ElementSerializer {
	// Singleton
	public static final ElementSerializer INSTANCE = new ElementSerializer();
	protected ElementSerializer() {}
	//
	protected final TriggerSerializer triggerSerializer = TriggerSerializer.INSTANCE;
	protected final ExpressionSerializer expressionSerializer = ExpressionSerializer.INSTANCE;
	protected final ActionSerializer actionSerializer = ActionSerializer.INSTANCE;
	protected final JavaUtil javaUtil = JavaUtil.INSTANCE;
	//
	
	public String serialize(State state) {
		Region region = StatechartModelDerivedFeatures.getParentRegion(state);
		return "state " + region.getName() + "." + state.getName();
	}
	
	public String serialize(AbstractTransition transition) {
		String sourceString = serializeSourceAndTargetAndTriggerAndGuard(transition);
		
		List<Action> effects = transition.getEffects();
		String effectString = (effects.isEmpty()) ? "" : " / " + effects.stream()
				.map(it -> actionSerializer.serialize(it))
				.reduce((t, u) -> t + " " + u)
				.get();
		
		return (sourceString + effectString)
					.replace(System.lineSeparator(), " ")
					.replaceAll("\\s+", " ");
	}
	
	public String serializeSourceAndTrigger(AbstractTransition transition) {
		// State nodes are identified by their qualified names (states with the same name are allowed in different regions)
		String source = "from " + StatechartModelDerivedFeatures.getQualifiedStateNodeName(
				StatechartModelDerivedFeatures.getSourceNode(transition));
		Trigger trigger = transition.getTrigger();
		String string = source + serialize(trigger);
		
		return string;
	}
	
	public String serializeSourceAndTargetAndTrigger(AbstractTransition transition) {
		// State nodes are identified by their qualified names (states with the same name are allowed in different regions)
		String source = "from " + StatechartModelDerivedFeatures.getQualifiedStateNodeName(
				StatechartModelDerivedFeatures.getSourceNode(transition));
		String target = " to " + StatechartModelDerivedFeatures.getQualifiedStateNodeName(
				StatechartModelDerivedFeatures.getTargetNode(transition));
		Trigger trigger = transition.getTrigger();
		String string = source + target + serialize(trigger);
		
		return string;
	}
	
	public String serializeSourceAndTargetAndTriggerAndGuard(AbstractTransition transition) {
		String string = serializeSourceAndTargetAndTrigger(transition);
		Expression guard = transition.getGuard();
		String guardString = (guard == null) ? "" : " [" + javaUtil.deparenthesize(
				expressionSerializer.serialize(guard)) + "]";
		
		return string + guardString;
	}
	
	protected String serialize(Trigger trigger) {
		if (trigger == null) {
			return "";
		}
		String triggerString = " when " + triggerSerializer.serialize(trigger);
		return triggerString;
	}
	
	public String serialize(EObject stateOrTransition) {
		if (stateOrTransition instanceof State state) {
			return serialize(state);
		}
		if (stateOrTransition instanceof AbstractTransition transition) {
			return serialize(transition);
		}
		throw new IllegalArgumentException("Unknown object: " + stateOrTransition);
	}
	
}