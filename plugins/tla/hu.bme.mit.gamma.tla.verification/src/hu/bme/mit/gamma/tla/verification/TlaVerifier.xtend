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
package hu.bme.mit.gamma.tla.verification

import hu.bme.mit.gamma.statechart.interface_.Package
import hu.bme.mit.gamma.util.ScannerLogger
import hu.bme.mit.gamma.verification.result.ThreeStateBoolean
import hu.bme.mit.gamma.verification.util.AbstractVerifier
import java.io.File
import java.util.List
import java.util.Scanner
import java.util.regex.Pattern

import static hu.bme.mit.gamma.xsts.tla.transformation.util.Namings.*

class TlaVerifier extends AbstractVerifier {
	//
	public static final String ENVIRONMENT_VARIABLE_FOR_TLA_TOOLS_JAR = "TLA2TOOLS_JAR"
	public static final String DEFAULT_ARGUMENTS = "-workers auto"
	public static final String TLC_TEMPORARY_FOLDER = ".tlc"

	protected static final String MODEL_CHECKING_MODULE_PREFIX = "MC_"
	// TLC output
	protected static final String SUCCESS = "Model checking completed. No error has been found."
	protected static final String INVARIANT_VIOLATION = "is violated"
	protected static final String TEMPORAL_VIOLATION = "Temporal properties were violated"
	protected static final String ASSERTION_VIOLATION = "The first argument of Assert evaluated to FALSE"
	protected static final List<String> TRACE_STARTS = #["The behavior up to this point is:",
		"The following behavior constitutes a counter-example:", "is violated by the initial state"]
	protected static final List<String> ERRORS = #["***Parse Error***", "Semantic errors", "Lexical error",
		"Could not parse", "Unknown operator", "TLC threw an unexpected exception"]
	//

	new() {
		super()
	}

	new(Long timeout) {
		super(timeout)
	}

	//

	override Result verifyQuery(Object traceability, String parameters, File modelFile, File queryFile) {
		val queries = fileUtil.loadString(queryFile)
		var Result result = null

		for (singleQuery : queries.splitLines.filter[!it.trim.empty]) {
			val newResult = traceability.verifyQuery(parameters, modelFile, singleQuery)

			val oldTrace = result?.trace
			val newTrace = newResult?.trace
			if (oldTrace === null) {
				result = newResult
			}
			else if (newTrace !== null) {
				oldTrace.extend(newTrace)
				result = new Result(ThreeStateBoolean.UNDEF, oldTrace)
			}
		}

		return result
	}

	override Result verifyQuery(Object traceability, String parameters, File modelFile, String query) {
		val extension queryAdapter = new TlaQueryAdapter
		val adaptedQuery = query.adaptQuery
		val isInvariant = queryAdapter.invariant

		// The model, a wrapper module (with the property) and a configuration file for TLC
		val model = fileUtil.loadString(modelFile)
		val moduleName = model.moduleName
		val modelCheckingModuleName = MODEL_CHECKING_MODULE_PREFIX + moduleName

		val tlcFolder = new File(modelFile.parentFile, TLC_TEMPORARY_FOLDER + File.separator +
				modelFile.extensionlessName + "-" + Thread.currentThread.name)
		tlcFolder.mkdirs
		tlcFolder.forceDeleteOnExit

		val moduleFile = new File(tlcFolder, moduleName + ".tla") // TLC expects the module name as file name
		moduleFile.saveString(model)

		val modelCheckingModuleFile = new File(tlcFolder, modelCheckingModuleName + ".tla")
		modelCheckingModuleFile.saveString('''
			---------------------------- MODULE «modelCheckingModuleName» ----------------------------
			EXTENDS «moduleName»

			«PROPERTY» ==
				«adaptedQuery»

			=============================================================================
		''')

		val configurationFile = new File(tlcFolder, modelCheckingModuleName + ".cfg")
		configurationFile.saveString('''
			SPECIFICATION «SPEC»
			«IF isInvariant»
				INVARIANT «PROPERTY»
				«IF model.isViewApplicable(adaptedQuery)»
					VIEW «VIEW»
				«ENDIF»
			«ELSE»
				PROPERTY «PROPERTY»
			«ENDIF»
		''')

		// java -cp tla2tools.jar tlc2.TLC -deadlock -config MC.cfg MC.tla
		val jar = validateTlaToolsJar
		val command = newArrayList("java", "-XX:+UseParallelGC", "-cp", jar, "tlc2.TLC")
		val splitParameters = (parameters ?: "").trim.split("\\s+").filter[!it.empty]
		command += splitParameters
		command += #["-deadlock", // Deadlocks (no enabled XSTS transitions) are not considered errors
			"-metadir", new File(tlcFolder, "states").absolutePath,
			"-config", configurationFile.name, modelCheckingModuleFile.name]
		logger.info("Running TLC: " + command.join(" "))

		var Scanner resultReader = null
		var ScannerLogger errorReader = null
		try {
			process = Runtime.getRuntime().exec(command, null, tlcFolder)

			resultReader = new Scanner(process.inputReader)
			errorReader = new ScannerLogger(new Scanner(process.errorReader), true)
			errorReader.start

			super.result = ThreeStateBoolean.UNDEF
			val errorLines = newArrayList
			val traceLines = newArrayList
			var isTraceStarted = false
			while (resultReader.hasNextLine) {
				val line = resultReader.nextLine
				if (isTraceStarted) {
					traceLines += line
				}
				else if (!line.nullOrEmpty) {
					logger.info("TLC: " + line)
				}
				if (line.contains(SUCCESS)) {
					super.result = ThreeStateBoolean.TRUE
				}
				else if (line.startsWith("Error:")) {
					if (line.contains(INVARIANT_VIOLATION) || line.contains(TEMPORAL_VIOLATION)) {
						super.result = ThreeStateBoolean.FALSE
					}
					else if (line.contains(ASSERTION_VIOLATION)) {
						logger.severe("An XSTS assertion has been violated: " + line)
					}
					if (TRACE_STARTS.exists[line.contains(it)]) {
						isTraceStarted = true
					}
				}
				if (ERRORS.exists[line.contains(it)]) {
					errorLines += line
				}
			}

			if (super.result == ThreeStateBoolean.UNDEF) {
				if (isCancelled || Thread.currentThread.interrupted) {
					return new Result(ThreeStateBoolean.UNDEF, null)
				}
				if (!errorLines.empty) {
					throw new IllegalArgumentException("TLC could not check the model: " + errorLines.join(System.lineSeparator))
				}
				logger.severe("TLC could not verify the model with the property: " + query)
			}
			super.result = super.result.adaptResult

			if (traceLines.empty) {
				// No counterexample/witness
				return new Result(result, null)
			}

			val gammaPackage = traceability as Package
			val backAnnotator = new TraceBackAnnotator(gammaPackage,
					new Scanner(traceLines.join(System.lineSeparator)))
			val trace = backAnnotator.synchronizeAndExecute

			return new Result(result, trace)
		} finally {
			resultReader?.close
			errorReader?.cancel
			cancel
		}
	}

	//

	protected def getModuleName(String model) {
		val matcher = Pattern.compile("MODULE\\s+([A-Za-z0-9_]+)").matcher(model)
		if (!matcher.find) {
			throw new IllegalArgumentException("The model does not contain a TLA+ module")
		}
		return matcher.group(1)
	}

	// The view (state fingerprint) omits the variables that are overwritten in every step before being read;
	// it is sound for invariants that do not refer to these variables
	protected def isViewApplicable(String model, String property) {
		val variables = model.getTupleOperatorElements(VARS)
		val viewVariables = model.getTupleOperatorElements(VIEW)
		if (variables === null || viewVariables === null) {
			return false
		}
		val omittedVariables = variables.filter[!viewVariables.contains(it)].toSet
		val propertyIdentifiers = property.split("[^A-Za-z0-9_]+").toSet
		return omittedVariables.forall[!propertyIdentifiers.contains(it)]
	}

	protected def getTupleOperatorElements(String model, String operator) {
		val matcher = Pattern.compile("(?m)^" + Pattern.quote(operator) + " == <<(.*)>>\\s*$").matcher(model)
		if (!matcher.find) {
			return null
		}
		return matcher.group(1).split(",").map[it.trim].filter[!it.empty].toList
	}

	protected def validateTlaToolsJar() {
		val jar = System.getenv(ENVIRONMENT_VARIABLE_FOR_TLA_TOOLS_JAR)
		if (jar.nullOrEmpty || !new File(jar).file) {
			throw new IllegalStateException("The environment variable " + ENVIRONMENT_VARIABLE_FOR_TLA_TOOLS_JAR +
				" does not refer to a valid jar file: " + jar)
		}
		return jar
	}

	override getTemporaryQueryFilename(File modelFile) {
		return "." + modelFile.extensionlessName + ".t"
	}

	//

	override isBackendAvailable() {
		val jar = System.getenv(ENVIRONMENT_VARIABLE_FOR_TLA_TOOLS_JAR)
		if (jar.nullOrEmpty || !new File(jar).file) {
			return false
		}
		return super.isBackendAvailable // Checks if 'java' can be started
	}

	override getHelpCommand() {
		val jar = System.getenv(ENVIRONMENT_VARIABLE_FOR_TLA_TOOLS_JAR)
		return #["java", "-cp", jar, "tlc2.TLC", "-help"]
	}

	override getUnavailableBackendMessage() {
		return "The TLA+ tools ('tla2tools.jar') cannot be found. " +
				"The TLA+ tools can be downloaded from 'https://github.com/tlaplus/tlaplus/releases'. " +
				"Make sure to have Java on your path and create an environment variable under the name '" +
					ENVIRONMENT_VARIABLE_FOR_TLA_TOOLS_JAR + "' that points to the downloaded jar file " +
						"(for detailed instructions, see 'https://github.com/ftsrg/gamma/blob/master/plugins/tla/README.md')."
	}

	override protected getAnalysisLanguage() {
		return "TLA"
	}

	//

	/**
	 * Maps the serialized properties ("A <LTL formula>", "E <LTL formula>" or "<LTL formula>") to TLA+ formulas.
	 * Formulas of the form [](p) (and E <>(p)) are checked as invariants, which is more efficient in TLC.
	 */
	static class TlaQueryAdapter {
		final Pattern QUANTIFIER = Pattern.compile("^(A|E)\\s+(?=(\\[\\]|<>|~|\\())")
		final String ALWAYS = "[]"
		final String EVENTUALLY = "<>"

		boolean invert
		boolean invariant

		def adaptQuery(String query) {
			val trimmedQuery = query.trim
			val matcher = QUANTIFIER.matcher(trimmedQuery)
			if (matcher.find) {
				val quantifier = matcher.group(1)
				val formula = trimmedQuery.substring(matcher.end).trim
				if (quantifier == "E") {
					invert = true // E f <=> ~A~f
					val operand = formula.getOperandIfStartsWith(EVENTUALLY)
					if (operand !== null && operand.stateFormula) {
						invariant = true
						return '''~(«operand»)'''
					}
					invariant = false
					return '''~(«formula»)'''
				}
				// A
				return formula.adaptUniversalQuery
			}
			return trimmedQuery.adaptUniversalQuery
		}

		protected def adaptUniversalQuery(String formula) {
			invert = false
			val operand = formula.getOperandIfStartsWith(ALWAYS)
			if (operand !== null && operand.stateFormula) {
				invariant = true
				return operand
			}
			invariant = false
			return formula
		}

		// Returns 'p' if the formula is 'op(p)'
		protected def getOperandIfStartsWith(String formula, String operator) {
			if (!formula.startsWith(operator + "(") || !formula.endsWith(")")) {
				return null
			}
			val openingIndex = operator.length
			var depth = 0
			for (var i = openingIndex; i < formula.length; i++) {
				val character = formula.charAt(i)
				if (character == '('.charAt(0)) {
					depth++
				}
				else if (character == ')'.charAt(0)) {
					depth--
					if (depth == 0) {
						return (i == formula.length - 1) ? formula.substring(openingIndex + 1, i) : null
					}
				}
			}
			return null
		}

		protected def isStateFormula(String formula) {
			return !formula.contains(ALWAYS) && !formula.contains(EVENTUALLY)
		}

		def adaptResult(ThreeStateBoolean result) {
			if (result === null) {
				// If the process is cancelled, the result will be null
				return ThreeStateBoolean.UNDEF
			}
			if (invert) {
				return result.opposite
			}
			return result
		}

		def isInvariant() {
			return invariant
		}

	}

}
