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
package hu.bme.mit.gamma.genmodel.derivedfeatures;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.EObject;

import hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures;
import hu.bme.mit.gamma.expression.model.ArgumentedElement;
import hu.bme.mit.gamma.expression.model.NamedElement;
import hu.bme.mit.gamma.expression.model.ParameterDeclaration;
import hu.bme.mit.gamma.genmodel.model.AnalysisLanguage;
import hu.bme.mit.gamma.genmodel.model.AnalysisModelTransformation;
import hu.bme.mit.gamma.genmodel.model.AnalysisTask;
import hu.bme.mit.gamma.genmodel.model.CompletenessCoverage;
import hu.bme.mit.gamma.genmodel.model.ComponentReference;
import hu.bme.mit.gamma.genmodel.model.Coverage;
import hu.bme.mit.gamma.genmodel.model.DataflowCoverage;
import hu.bme.mit.gamma.genmodel.model.DeadlockCoverage;
import hu.bme.mit.gamma.genmodel.model.GenModel;
import hu.bme.mit.gamma.genmodel.model.InteractionCoverage;
import hu.bme.mit.gamma.genmodel.model.InteractionDataflowCoverage;
import hu.bme.mit.gamma.genmodel.model.ModelReference;
import hu.bme.mit.gamma.genmodel.model.PhaseStatechartGeneration;
import hu.bme.mit.gamma.genmodel.model.StatechartContractGeneration;
import hu.bme.mit.gamma.genmodel.model.Task;
import hu.bme.mit.gamma.genmodel.model.TestAutomatonType;
import hu.bme.mit.gamma.genmodel.model.TransitionCoverage;
import hu.bme.mit.gamma.genmodel.model.TransitionPairCoverage;
import hu.bme.mit.gamma.genmodel.model.Verification;
import hu.bme.mit.gamma.genmodel.model.XstsReference;
import hu.bme.mit.gamma.scenario.model.ScenarioDeclaration;
import hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures;
import hu.bme.mit.gamma.statechart.interface_.Component;
import hu.bme.mit.gamma.statechart.interface_.Package;
import hu.bme.mit.gamma.statechart.statechart.StatechartDefinition;

public class GenmodelDerivedFeatures extends ExpressionModelDerivedFeatures {

	public static List<ParameterDeclaration> getParameterDeclarations(ArgumentedElement element) {
		if (element instanceof ComponentReference componentReference) {
			Component component = componentReference.getComponent();
			// Inherited parameters precede the own ones
			return StatechartModelDerivedFeatures.getAllParameterDeclarationsWithInherited(component);
		}
		if (element instanceof StatechartContractGeneration statechartContractGeneration) {
			ScenarioDeclaration scenarioDeclaration = statechartContractGeneration.getScenario();
			return scenarioDeclaration.getParameterDeclarations();
		}
		if (element instanceof PhaseStatechartGeneration phaseStatechartGeneration) {
			StatechartDefinition statechart = phaseStatechartGeneration.getStatechart();
			// Inherited parameters precede the own ones (the phase statechart is generated from the unfolded one)
			return StatechartModelDerivedFeatures.getAllParameterDeclarationsWithInherited(statechart);
		}
		throw new IllegalArgumentException("Not supported element: " + element);
	}
	
	public static Set<Task> getAllIncludedTasks(GenModel genmodel) {
		Set<Task> tasks = getAllTasks(genmodel);
		tasks.removeAll(
				genmodel.getTasks());
		return tasks;
	}
	
	public static Set<Task> getAllTasks(GenModel genmodel) {
		Set<Task> tasks = new LinkedHashSet<Task>(genmodel.getTasks());
		for (GenModel includedGenmodel : genmodel.getInclusions()) {
			tasks.addAll(
					getAllTasks(includedGenmodel));
		}
		return tasks;
	}
	
	public static Set<GenModel> getAllIncludedGenmodels(GenModel genmodel) {
		Set<GenModel> includedGenmodels = getSelfAndAllIncludedGenmodels(genmodel);
		includedGenmodels.remove(genmodel);
		return includedGenmodels;
	}
	
	protected static Set<GenModel> getSelfAndAllIncludedGenmodels(GenModel genmodel) {
		return getSelfAndAllIncludedGenmodels(genmodel, new LinkedHashSet<GenModel>());
	}
	
	protected static Set<GenModel> getSelfAndAllIncludedGenmodels(GenModel genmodel, Set<GenModel> genmodels) {
		if (!genmodels.contains(genmodel)) {
			genmodels.add(genmodel);
			List<GenModel> includedGenmodels = genmodel.getInclusions();
			for (GenModel includedGenmodel : includedGenmodels) {
				getSelfAndAllIncludedGenmodels(includedGenmodel, genmodels);
			}
		}
		return genmodels;
	}
	
	public static Set<GenModel> getAllParallelExecutions(GenModel genmodel) {
		Set<GenModel> parallelExecutions = new LinkedHashSet<GenModel>();
		
		Set<GenModel> allGenmodels = getSelfAndAllIncludedGenmodels(genmodel);
		for (GenModel includedGenmodel : allGenmodels) {
			Set<GenModel> allParallelExecutions = getSelfAndAllParallelExecutions(includedGenmodel);
			allParallelExecutions.remove(includedGenmodel);
			parallelExecutions.addAll(allParallelExecutions);
		}
		
		return parallelExecutions;
	}
	
	protected static Set<GenModel> getSelfAndAllParallelExecutions(GenModel genmodel) {
		return getSelfAndAllParallelExecutions(genmodel, new LinkedHashSet<GenModel>());
	}
	
	protected static Set<GenModel> getSelfAndAllParallelExecutions(GenModel genmodel, Set<GenModel> genmodels) {
		if (!genmodels.contains(genmodel)) {
			genmodels.add(genmodel);
			List<GenModel> parallelExecutions = genmodel.getParallelExecutions();
			for (GenModel parallelExecution : parallelExecutions) {
				getSelfAndAllParallelExecutions(parallelExecution, genmodels);
			}
		}
		return genmodels;
	}
	
	public static NamedElement getModel(AnalysisModelTransformation analysisModelTransformation) {
		ModelReference modelReference = analysisModelTransformation.getModel();
		return getModel(modelReference);
	}
	
	public static NamedElement getModel(ModelReference modelReference) {
		if (modelReference instanceof ComponentReference componentReference) {
			return componentReference.getComponent();
		}
		if (modelReference instanceof XstsReference xStsReference) {
			return xStsReference.getXSts();
		}
		throw new IllegalArgumentException("Not supported model reference: " + modelReference);
	}
	
	public static Component getComponent(AnalysisModelTransformation analysisModelTransformation) {
		EObject model = getModel(analysisModelTransformation);
		return (Component) model;
	}
	
	public static Package getPackage(AnalysisModelTransformation analysisModelTransformation) {
		Component component = getComponent(analysisModelTransformation);
		return StatechartModelDerivedFeatures.getContainingPackage(component);
	}

	public static boolean isVerifyAnalysisTask(AnalysisModelTransformation analysisModelTransformation) {
		return analysisModelTransformation.getTask() == AnalysisTask.TRANSFORMATION_AND_VERIFICATION;
	}
	
	public static boolean isOptimizableVerificationTask(Verification verification) {
		return verification.isOptimizeModel();
	}
	
	public static int getFormulaCount(Verification verification) {
		return verification.getPropertyPackages().stream().map(it -> it.getFormulas().size())
				.reduce(0, (a, b) -> a + b);
	}
	
	public static boolean isNegativeContractGeneration(StatechartContractGeneration statechartGeneration) {
		return statechartGeneration.getTestType() == TestAutomatonType.NEGATIVE;
	}
	
	public static AnalysisLanguage getAnalysisLanguage(String name) {
		switch (name.toUpperCase()) {
			case "DUPPAAL":
			case "UPPAAL": {
				return AnalysisLanguage.UPPAAL;
			}
			case "XUPPAAL":
			case "XSTS_UPPAAL":
			case "XTA": {
				return AnalysisLanguage.XSTS_UPPAAL;
			}
			case "THETA":
			case "XSTS": {
				return AnalysisLanguage.THETA;
			}
			case "SPIN":
			case "PROMELA": {
				return AnalysisLanguage.PROMELA;
			}
			case "SMV":
			case "NUXMV": {
				return AnalysisLanguage.NUXMV;
			}
			case "OCRA":
			case "OSS":
			case "OTHELLO": {
				return AnalysisLanguage.OCRA;
			}
			case "IMANDRA":
			case "IML": {
				return AnalysisLanguage.IML;
			}
			case "TLA":
			case "TLA+":
			case "TLC": {
				return AnalysisLanguage.TLA;
			}
			case "APALACHE": {
				return AnalysisLanguage.APALACHE;
			}
			default:
				throw new IllegalArgumentException("Not known language: " + name);
		}
	}
	
	public static AnalysisLanguage getXstsBasedAnalysisLanguage(String name) {
		AnalysisLanguage analysisLanguage = getAnalysisLanguage(name);
		if (analysisLanguage == AnalysisLanguage.UPPAAL) {
			return AnalysisLanguage.XSTS_UPPAAL;
		}
		return analysisLanguage;
	}
	
	public static boolean benefitsFromModelOptimization(Coverage coverage) {
		return coverage instanceof DataflowCoverage ||
				coverage instanceof TransitionCoverage ||
				coverage instanceof TransitionPairCoverage ||
				coverage instanceof InteractionCoverage ||
				coverage instanceof InteractionDataflowCoverage ||
				coverage instanceof DeadlockCoverage ||
				coverage instanceof CompletenessCoverage;
	}
	
}