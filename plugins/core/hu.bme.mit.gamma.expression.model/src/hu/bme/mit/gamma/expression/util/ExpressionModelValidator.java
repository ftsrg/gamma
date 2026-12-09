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
package hu.bme.mit.gamma.expression.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import hu.bme.mit.gamma.expression.derivedfeatures.ExpressionModelDerivedFeatures;
import hu.bme.mit.gamma.expression.model.AbstractDirectReferenceExpression;
import hu.bme.mit.gamma.expression.model.ArgumentedElement;
import hu.bme.mit.gamma.expression.model.ArithmeticExpression;
import hu.bme.mit.gamma.expression.model.ArrayAccessExpression;
import hu.bme.mit.gamma.expression.model.ArrayLiteralExpression;
import hu.bme.mit.gamma.expression.model.ArrayTypeDefinition;
import hu.bme.mit.gamma.expression.model.BinaryExpression;
import hu.bme.mit.gamma.expression.model.BooleanExpression;
import hu.bme.mit.gamma.expression.model.ComparisonExpression;
import hu.bme.mit.gamma.expression.model.Declaration;
import hu.bme.mit.gamma.expression.model.DirectReferenceExpression;
import hu.bme.mit.gamma.expression.model.DivExpression;
import hu.bme.mit.gamma.expression.model.DivideExpression;
import hu.bme.mit.gamma.expression.model.ElseExpression;
import hu.bme.mit.gamma.expression.model.EqualityExpression;
import hu.bme.mit.gamma.expression.model.EquivalenceExpression;
import hu.bme.mit.gamma.expression.model.Expression;
import hu.bme.mit.gamma.expression.model.ExpressionModelPackage;
import hu.bme.mit.gamma.expression.model.FieldAssignment;
import hu.bme.mit.gamma.expression.model.FieldDeclaration;
import hu.bme.mit.gamma.expression.model.FieldReferenceExpression;
import hu.bme.mit.gamma.expression.model.FunctionAccessExpression;
import hu.bme.mit.gamma.expression.model.FunctionDeclaration;
import hu.bme.mit.gamma.expression.model.GreaterEqualExpression;
import hu.bme.mit.gamma.expression.model.GreaterExpression;
import hu.bme.mit.gamma.expression.model.IfThenElseExpression;
import hu.bme.mit.gamma.expression.model.InequalityExpression;
import hu.bme.mit.gamma.expression.model.InitializableElement;
import hu.bme.mit.gamma.expression.model.IntegerRangeLiteralExpression;
import hu.bme.mit.gamma.expression.model.LambdaDeclaration;
import hu.bme.mit.gamma.expression.model.LessEqualExpression;
import hu.bme.mit.gamma.expression.model.LessExpression;
import hu.bme.mit.gamma.expression.model.ModExpression;
import hu.bme.mit.gamma.expression.model.MultiaryExpression;
import hu.bme.mit.gamma.expression.model.NamedElement;
import hu.bme.mit.gamma.expression.model.ParameterDeclaration;
import hu.bme.mit.gamma.expression.model.ParametricElement;
import hu.bme.mit.gamma.expression.model.PredicateExpression;
import hu.bme.mit.gamma.expression.model.RationalLiteralExpression;
import hu.bme.mit.gamma.expression.model.RecordAccessExpression;
import hu.bme.mit.gamma.expression.model.RecordLiteralExpression;
import hu.bme.mit.gamma.expression.model.RecordTypeDefinition;
import hu.bme.mit.gamma.expression.model.ReferenceExpression;
import hu.bme.mit.gamma.expression.model.SelectExpression;
import hu.bme.mit.gamma.expression.model.Type;
import hu.bme.mit.gamma.expression.model.TypeDeclaration;
import hu.bme.mit.gamma.expression.model.TypeDefinition;
import hu.bme.mit.gamma.expression.model.TypeReference;
import hu.bme.mit.gamma.expression.model.UnaryExpression;
import hu.bme.mit.gamma.expression.model.VariableDeclaration;
import hu.bme.mit.gamma.util.GammaEcoreUtil;
import hu.bme.mit.gamma.util.JavaUtil;

public class ExpressionModelValidator {
	// Singleton
	public static final ExpressionModelValidator INSTANCE = new ExpressionModelValidator();
	protected ExpressionModelValidator() {}
	//
	
	protected ExpressionUtil expressionUtil = ExpressionUtil.INSTANCE; // Redefinable
	protected ExpressionTypeDeterminator2 typeDeterminator = ExpressionTypeDeterminator2.INSTANCE;  // Redefinable
	protected final ExpressionEvaluator expressionEvaluator = ExpressionEvaluator.INSTANCE;
	protected final GammaEcoreUtil ecoreUtil = GammaEcoreUtil.INSTANCE;
	protected final JavaUtil javaUtil = JavaUtil.INSTANCE;
	//
	
	public Collection<ValidationResultMessage> checkTypeAndTypeConformance(
			Type lhs, Type rhs, ReferenceInfo referenceInfo) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (!typeDeterminator.conformsOrEquals(lhs, rhs)) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
				"The types of the left hand side and the right hand side are not the same: " +
					typeDeterminator.print(lhs) + " and " + typeDeterminator.print(rhs), referenceInfo));
			return validationResultMessages;
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkDeclarationAndExpressionConformance(
			Declaration declaration, Expression rhs, ReferenceInfo referenceInfo) {
		Type type = declaration.getType();

		return checkTypeAndExpressionConformance(type, rhs, referenceInfo);
	}
	
	public Collection<ValidationResultMessage> checkTypeAndExpressionConformance(
			Type lhsExpressionType, Expression rhs, ReferenceInfo referenceInfo) {
		Type rhsExpressionType = typeDeterminator.getType(rhs);

		return checkTypeAndTypeConformance(lhsExpressionType, rhsExpressionType, referenceInfo);
	}
	
	public Collection<ValidationResultMessage> checkExpressionConformance(
			Expression lhs, Expression rhs, ReferenceInfo referenceInfo) {
		Type lhsExpressionType = typeDeterminator.getType(lhs);
		Type rhsExpressionType = typeDeterminator.getType(rhs);

		return checkTypeAndTypeConformance(lhsExpressionType, rhsExpressionType, referenceInfo);
	}
	
	//
	
	public Collection<ValidationResultMessage> checkNameUniqueness(EObject root) {
		return checkNameUniqueness(ecoreUtil.getContentsOfType(root, NamedElement.class));
	}
	
	public Collection<ValidationResultMessage> checkNameUniqueness(Iterable<? extends NamedElement> elements) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Set<String> names = new HashSet<String>();
		for (NamedElement element : elements) {
			String name = element.getName();
			if (names.contains(name)) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"Identifiers in a scope must be unique",
						new ReferenceInfo(ExpressionModelPackage.Literals.NAMED_ELEMENT__NAME, element)));
			}
			else {
				names.add(name);
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkTypeDeclaration(TypeDeclaration typeDeclaration) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Type type = typeDeclaration.getType();
		if (type instanceof TypeReference typeReference) {
			TypeDeclaration referencedTypeDeclaration = typeReference.getReference();
			if (typeDeclaration == referencedTypeDeclaration) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR, 
					"A type declaration cannot reference itself as a type definition",
						new ReferenceInfo(ExpressionModelPackage.Literals.DECLARATION__TYPE)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkDefaultArguments(ParametricElement parametricElement) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		boolean reachedDefault = false;
		List<ParameterDeclaration> parameterDeclarations = parametricElement.getParameterDeclarations();
		for (ParameterDeclaration parameterDeclaration : parameterDeclarations) {
			Expression expression = parameterDeclaration.getExpression();
			if (expression != null) {
				reachedDefault = true;
			}
			else if (reachedDefault && expression == null) {
				int i = ExpressionModelDerivedFeatures.getIndex(parameterDeclaration);
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"A parameter declaration with default argument cannot be followed by one without a default argument", 
						new ReferenceInfo(ExpressionModelPackage.Literals.PARAMETRIC_ELEMENT__PARAMETER_DECLARATIONS, i)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkArgumentTypes(
			ArgumentedElement argumentedElement, ParametricElement parametricElement) {
		List<ParameterDeclaration> parameterDeclarations = parametricElement.getParameterDeclarations();
		return checkArgumentTypes(argumentedElement, parameterDeclarations);
	}
	
	public Collection<ValidationResultMessage> checkArgumentTypes(ArgumentedElement element,
			List<ParameterDeclaration> parameterDeclarations) {
		List<Expression> arguments = element.getArguments();
		return checkArgumentTypes(arguments, parameterDeclarations);
	}
	
	protected Collection<ValidationResultMessage> checkArgumentTypes(List<Expression> extensibleArguments,
			List<ParameterDeclaration> parameterDeclarations) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		List<Expression> arguments = ExpressionModelDerivedFeatures.getAllArgumentsWithNullFiltered(parameterDeclarations, extensibleArguments);
		if (arguments.size() != parameterDeclarations.size()) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
				"The number of arguments must match the number of parameters", 
					new ReferenceInfo(ExpressionModelPackage.Literals.ARGUMENTED_ELEMENT__ARGUMENTS)));
			return validationResultMessages;
		}
		if (!arguments.isEmpty() && !parameterDeclarations.isEmpty()) {
			for (int i = 0; i < arguments.size() && i < parameterDeclarations.size(); ++i) {
				ParameterDeclaration parameter = parameterDeclarations.get(i);
				Type parameterType = parameter.getType();
				Expression argument = arguments.get(i);
				validationResultMessages.addAll(
					checkTypeAndExpressionConformance(parameterType, argument,
						new ReferenceInfo(ExpressionModelPackage.Literals.ARGUMENTED_ELEMENT__ARGUMENTS, i)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkIfThenElseExpression(IfThenElseExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (!typeDeterminator.isBoolean(expression.getCondition())) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
				"The condition of the if-then-else expression must be of type boolean, currently it is: " + 
					typeDeterminator.print(expression.getCondition()), 
						new ReferenceInfo(ExpressionModelPackage.Literals.IF_THEN_ELSE_EXPRESSION__CONDITION)));
		}
		if (!typeDeterminator.equalsType(expression.getThen(), expression.getElse())) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
				"The return type of the else-branch does not match the type of the then-branch, " +
					"then: " + typeDeterminator.print(expression.getThen()) + " - else: " + typeDeterminator.print(expression.getElse()), 
						new ReferenceInfo(ExpressionModelPackage.Literals.IF_THEN_ELSE_EXPRESSION__ELSE)));
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkArrayLiteralExpression(ArrayLiteralExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Type referenceType = null;
		for (Expression e : expression.getOperands()) {
			Type examinedType = typeDeterminator.getType(e);
			if (!typeDeterminator.equals(referenceType, examinedType)) {
				if (referenceType == null) {
					referenceType = examinedType;
				}
				else {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The operands of the ArrayLiteralExpression are not of the same type",
							new ReferenceInfo(ExpressionModelPackage.Literals.MULTIARY_EXPRESSION__OPERANDS)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkRecordAccessExpression(RecordAccessExpression recordAccess) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Expression operand = recordAccess.getOperand();
		Type type = typeDeterminator.getType(operand);
		// The typeDeterminator.getTypeDefinition call would clone the record type and the new record type would
		// have semantically equal, but actually different objects: fieldDeclarations.contains would not work
		if (type != null) {
			TypeDefinition typeDefinition = ExpressionModelDerivedFeatures.getTypeDefinition(type);
			if (!(typeDefinition instanceof RecordTypeDefinition)) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The referred declaration is not accessible as a record", 
						new ReferenceInfo(ExpressionModelPackage.Literals.ACCESS_EXPRESSION__OPERAND)));
				return validationResultMessages;
			}
			// Check if the referred field exists
			RecordTypeDefinition recordType = (RecordTypeDefinition) typeDefinition;
			List<FieldDeclaration> fieldDeclarations = recordType.getFieldDeclarations();
			Declaration referredField = recordAccess.getFieldReference().getFieldDeclaration();
			if (!fieldDeclarations.contains(referredField)){
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The record type does not contain any fields with the given name", 
						new ReferenceInfo(ExpressionModelPackage.Literals.RECORD_ACCESS_EXPRESSION__FIELD_REFERENCE)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkFieldAssignment(FieldAssignment fieldAssignment) {
		FieldReferenceExpression reference = fieldAssignment.getReference();
		FieldDeclaration fieldDeclaration = reference.getFieldDeclaration();
		
		Expression value = fieldAssignment.getValue();
		
		return checkDeclarationAndExpressionConformance(fieldDeclaration, value, new ReferenceInfo(fieldAssignment));
	}
	
	public Collection<ValidationResultMessage> checkLambdaDeclaration(LambdaDeclaration lambdaDeclaration) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Expression expression = lambdaDeclaration.getExpression();
		for (FunctionAccessExpression functionCall :
					ecoreUtil.getSelfAndAllContentsOfType(expression, FunctionAccessExpression.class)) {
			Declaration declaration = expressionUtil.getAccessedDeclaration(functionCall);
			if (!(declaration instanceof LambdaDeclaration)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"Calling non-lambda functions from lambda declarations is forbidden", 
							new ReferenceInfo(ExpressionModelPackage.Literals.ACCESS_EXPRESSION__OPERAND, functionCall)));
			}
		}
		
		return validationResultMessages;
	}

	
	public Collection<ValidationResultMessage> checkFunctionAccessExpression(FunctionAccessExpression functionAccessExpression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		ReferenceExpression operand = null;
		try {
			operand = expressionUtil.getAccessReference(functionAccessExpression);
		} catch (IllegalArgumentException e) {}
		
		if (!(operand instanceof DirectReferenceExpression || operand instanceof AbstractDirectReferenceExpression)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"The referenced object is not a valid function declaration", 
						new ReferenceInfo(ExpressionModelPackage.Literals.ACCESS_EXPRESSION__OPERAND)));
			return validationResultMessages;
		}
		
		Declaration declaration = expressionUtil.getAccessedDeclaration(functionAccessExpression);
		if (!(declaration instanceof FunctionDeclaration)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"The referenced object is not a valid function declaration", 
						new ReferenceInfo(ExpressionModelPackage.Literals.ACCESS_EXPRESSION__OPERAND)));
			return validationResultMessages;
		}
		
		FunctionDeclaration functionDeclaration = (FunctionDeclaration) declaration;
		List<ParameterDeclaration> parameters = functionDeclaration.getParameterDeclarations();
		// Must not throw exceptions for invalid argument lists: an exception would prevent
		// the subsequent checks of this element from running, depending on the (unspecified) order of checks
		List<Expression> arguments = ExpressionModelDerivedFeatures.getAllArgumentsWithNullFiltered(functionDeclaration, functionAccessExpression);
		if (arguments.size() != parameters.size()) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"The number of arguments does not match the number of declared parameters for the function", 
						new ReferenceInfo(ExpressionModelPackage.Literals.ARGUMENTED_ELEMENT__ARGUMENTS)));
			return validationResultMessages;
		}
		// Check if the types of the arguments are the types of the parameters
		int i = 0;
		for (Expression argument : arguments) {
			Type argumentType = typeDeterminator.getType(argument);
			ParameterDeclaration parameter = parameters.get(i);
			if (!typeDeterminator.equals(parameter.getType(), argumentType)) {
				validationResultMessages.add(
					new ValidationResultMessage(ValidationResult.ERROR,
						"The types of the arguments and the types of the declared function parameters do not match", 
							new ReferenceInfo(ExpressionModelPackage.Literals.ARGUMENTED_ELEMENT__ARGUMENTS)));
				
				return validationResultMessages;
			}
			++i;
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkDirectReferenceExpression(
				DirectReferenceExpression directReferenceExpression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();

		Declaration declaration = directReferenceExpression.getDeclaration();
		if (declaration instanceof FunctionDeclaration) {
			if (!ecoreUtil.hasContainerOfType(directReferenceExpression, FunctionAccessExpression.class)) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"No arguments are given in this function reference", 
						new ReferenceInfo(ExpressionModelPackage.Literals.ABSTRACT_DIRECT_REFERENCE_EXPRESSION__DECLARATION)));
				
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkArrayAccessExpression(ArrayAccessExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		Expression operand = expression.getOperand();
		TypeDefinition typeDefinition = typeDeterminator.getTypeDefinition(operand);
		if (!(typeDefinition instanceof ArrayTypeDefinition)) {
			validationResultMessages.add(
				new ValidationResultMessage(ValidationResult.ERROR,
					"The accessed operand is not of type array", 
						new ReferenceInfo(ExpressionModelPackage.Literals.ARRAY_ACCESS_EXPRESSION__INDEX)));
			return validationResultMessages;
		}
		ArrayTypeDefinition type = (ArrayTypeDefinition) typeDefinition;
		// check if the argument expression can be evaluated as integer
		if (!typeDeterminator.isInteger(expression.getIndex())) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
				"The index of the accessed element must be of type integer", 
					new ReferenceInfo(ExpressionModelPackage.Literals.ARRAY_ACCESS_EXPRESSION__INDEX)));
			
		}
		// if index evaluated as integer
		else {
			try {
				// check index and size
				int index = expressionEvaluator.evaluateInteger(expression.getIndex());
				int size = expressionEvaluator.evaluateInteger(type.getSize()); 
				if (index >= size || index < 0) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"Index out of bounds with index " + index + " to size " + size, 
							new ReferenceInfo(ExpressionModelPackage.Literals.ARRAY_ACCESS_EXPRESSION__INDEX)));
				}
			} catch (Exception exception) {
				// There is a type error on a lower level, no need to display the error message on this level too
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkSelectExpression(SelectExpression expression){
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
//		// Check if the referred object
//		TypeDefinition type = ExpressionModelDerivedFeatures.getTypeDefinition(expression.getType());
//		if (type instanceof EnumerableTypeDefinition) {
//			return validationResultMessages; // All good
//		}
//		validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
//			"The specified type is not selectable, this type is: " + typeDeterminator.print(type), 
//				new ReferenceInfo(ExpressionModelPackage.Literals.SELECT_EXPRESSION__TYPE)));
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkElseExpression(ElseExpression expression) {
		EObject container = expression.eContainer();
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (container instanceof Expression) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"Else expressions must not be contained by composite expressions", 
					new ReferenceInfo(expression.eContainingFeature(), expression.eContainer())));
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkBooleanExpression(BooleanExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		if (expression instanceof UnaryExpression unaryExpression) {
			// not
			if (!typeDeterminator.isBoolean(unaryExpression.getOperand())) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The operand of this unary boolean operation is evaluated as a non-boolean value", 
						new ReferenceInfo(ExpressionModelPackage.Literals.UNARY_EXPRESSION__OPERAND)));
			}
		}
		else if (expression instanceof BinaryExpression binaryExpression) {
			// equal and imply
			if (!typeDeterminator.isBoolean(binaryExpression.getLeftOperand())) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The left operand of this binary boolean operation is evaluated as a non-boolean value", 
						new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__LEFT_OPERAND)));
			}
			if (!typeDeterminator.isBoolean(binaryExpression.getRightOperand())) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The right operand of this binary boolean operation is evaluated as a non-boolean value", 
						new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
			}
		}
		else if (expression instanceof MultiaryExpression multiaryExpression) {
			// and or or or xor
			for (int i = 0; i < multiaryExpression.getOperands().size(); ++i) {
				Expression operand = multiaryExpression.getOperands().get(i);
				if (!typeDeterminator.isBoolean(operand)) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
							"This operand of this multiary boolean operation is evaluated as a non-boolean value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.MULTIARY_EXPRESSION__OPERANDS, i)));
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkPredicateExpression(PredicateExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (expression instanceof UnaryExpression) {
			// in expression, semantics not known
		}
		else if (expression instanceof BinaryExpression) {
			// Equivalence
			if (expression instanceof EquivalenceExpression equivalenceExpression) {
				Expression lhs = equivalenceExpression.getLeftOperand();
				Expression rhs = equivalenceExpression.getRightOperand();
				try {
					Type leftHandSideExpressionType = typeDeterminator.getType(lhs);
					Type rightHandSideExpressionType = typeDeterminator.getType(rhs);
					if (!typeDeterminator.equalsType(lhs, rhs)) {
						validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
							"The left and right hand sides are not compatible: " + typeDeterminator.print(leftHandSideExpressionType) +
								" and " + typeDeterminator.print(rightHandSideExpressionType), 
								new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
					}
				} catch (IllegalArgumentException e) { // For typeDeterminator.getType()
					validationResultMessages.add(
						new ValidationResultMessage(ValidationResult.ERROR,
							e.getMessage(), new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
				}
			}
			// Comparison
			if (expression instanceof ComparisonExpression binaryExpression) {
				if (!typeDeterminator.isNumber(binaryExpression.getLeftOperand())) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The left operand of this binary predicate expression is evaluated as a non-comparable value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__LEFT_OPERAND)));
				}
				if (!typeDeterminator.isNumber(binaryExpression.getRightOperand())) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The right operand of this binary predicate expression is evaluated as a non-comparable value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
				}
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkArithmeticExpression(ArithmeticExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		if (expression instanceof UnaryExpression unaryExpression) {
			// + or -
			if (!typeDeterminator.isNumber(unaryExpression.getOperand())) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The operand of this unary arithemtic operation is evaluated as a non-number value", 
						new ReferenceInfo(ExpressionModelPackage.Literals.UNARY_EXPRESSION__OPERAND)));
			}
		}
		else if (expression instanceof BinaryExpression binaryExpression) {
			// - or / or mod or div
			if (expression instanceof ModExpression || expression instanceof DivExpression) {
				// Only integers can be operands
				if (!typeDeterminator.isInteger(binaryExpression.getLeftOperand())) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The left operand of this binary arithemtic operation is evaluated as a non-integer value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__LEFT_OPERAND)));
				}
				if (!typeDeterminator.isInteger(binaryExpression.getRightOperand())) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The right operand of this binary arithemtic operation is evaluated as a non-integer value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
				}
			}
			else {
				if (!typeDeterminator.isNumber(binaryExpression.getLeftOperand())) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The left operand of this binary arithemtic operation is evaluated as a non-number value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__LEFT_OPERAND)));
				}
				if (!typeDeterminator.isNumber(binaryExpression.getRightOperand())) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The right operand of this binary arithemtic operation is evaluated as a non-number value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
				}
			}
		}
		else if (expression instanceof MultiaryExpression multiaryExpression) {
			// + or *
			for (int i = 0; i < multiaryExpression.getOperands().size(); ++i) {
				Expression operand = multiaryExpression.getOperands().get(i);
				if (!typeDeterminator.isNumber(operand)) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"This operand of this multiary arithemtic operation is evaluated as a non-number value", 
							new ReferenceInfo(ExpressionModelPackage.Literals.MULTIARY_EXPRESSION__OPERANDS, i)));
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkInitializableElement(InitializableElement elem) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		try {
			Expression initialExpression = elem.getExpression();
			if (initialExpression == null) {
				return validationResultMessages;
			}
			// The declaration has an initial value
			EObject container = elem.eContainer();
			if (elem instanceof Declaration declaration) {
				for (VariableDeclaration variableDeclaration : expressionUtil.getReferredVariables(initialExpression)) {
					if (container == variableDeclaration.eContainer() &&
							container.eContainmentFeature() == variableDeclaration.eContainmentFeature()) {
						int elemIndex = ecoreUtil.getIndex(elem);
						int variableIndex = ecoreUtil.getIndex(variableDeclaration);
						if (variableIndex >= elemIndex) {
							validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
								"The declarations referenced in the initial value must be declared before the variable declaration", 
									new ReferenceInfo(ExpressionModelPackage.Literals.INITIALIZABLE_ELEMENT__EXPRESSION)));
							
							return validationResultMessages;
						}
					}
				}
				// Initial value is correct
				Type variableDeclarationType = declaration.getType();
				Type initialExpressionType = typeDeterminator.getType(initialExpression);
				if (!typeDeterminator.equals(variableDeclarationType, initialExpressionType)) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The types of the declaration and the right hand side expression are not the same: " +
							typeDeterminator.print(variableDeclarationType) + " and " + typeDeterminator.print(initialExpressionType), 
							new ReferenceInfo(ExpressionModelPackage.Literals.INITIALIZABLE_ELEMENT__EXPRESSION)));
				}
				// Additional checks for arrays – is this really needed?
				ArrayTypeDefinition arrayType = null;
				if (ExpressionModelDerivedFeatures.getTypeDefinition(declaration) instanceof ArrayTypeDefinition) {
					arrayType = (ArrayTypeDefinition) declaration.getType();
				}
				if (arrayType != null) {
					if (initialExpression instanceof ArrayLiteralExpression rhs) {
						Type elementType = arrayType.getElementType();
						for (Expression element : rhs.getOperands()) {
							if (!typeDeterminator.equals(elementType, typeDeterminator.getType(element))) {
								validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
									"The elements on the right hand side must be of the declared type of the array", 
										new ReferenceInfo(ExpressionModelPackage.Literals.INITIALIZABLE_ELEMENT__EXPRESSION)));
							}
						}
						// Array size must equal with number of array literal's elements
						if (rhs.getOperands().size() != expressionEvaluator.evaluateInteger(arrayType.getSize())) {
							validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
								"The number of the elements on the right hand side must be equal to the size of the array",
									new ReferenceInfo(ExpressionModelPackage.Literals.INITIALIZABLE_ELEMENT__EXPRESSION)));
						}						
					}
					// The initial expression can be another expression, too, not only ArrayLiteralExpression!
//					else {
//						validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
//							"The right hand side must be of type array literal", 
//								new ReferenceInfo(ExpressionModelPackage.Literals.INITIALIZABLE_ELEMENT__EXPRESSION)));
//					}
				}
			}
		} catch (Exception exception) {
			// There is a type error on a lower level, no need to display the error message on this level too
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkArrayTypeDefinition(ArrayTypeDefinition arrayType) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		try {
			Expression size = arrayType.getSize();
			// The size of the array must be given as an integer
			if (!typeDeterminator.isInteger(size)) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The size of the array must be given as an integer",
						new ReferenceInfo(ExpressionModelPackage.Literals.ARRAY_TYPE_DEFINITION__SIZE)));
			}
			// Array initial size must be greater than 0
			if (expressionEvaluator.evaluateInteger(size) <= 0) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"The size of the array must be greater than 0",
						new ReferenceInfo(ExpressionModelPackage.Literals.ARRAY_TYPE_DEFINITION__SIZE)));
			}
		} catch (Exception exception) {
			// There is a type error on a lower level, no need to display the error message on this level too
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkSelfComparison(PredicateExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();		
		// BinaryExpression
		if (expression instanceof BinaryExpression binaryExpression) {
			// The left and the right hand sides same
			if (ecoreUtil.helperEquals(binaryExpression.getLeftOperand(), binaryExpression.getRightOperand())) {
				// EquivalenceExpression
				if (expression instanceof EquivalenceExpression equivalenceExpression) {
					// EqualityExpression
					if (equivalenceExpression instanceof EqualityExpression) {
						validationResultMessages.add(new ValidationResultMessage(ValidationResult.INFO,
							"This expression is always true, because the left and right hand sides are same",
								new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
					}
					// InequalityExpression
					if (equivalenceExpression instanceof InequalityExpression) {
						validationResultMessages.add(new ValidationResultMessage(ValidationResult.INFO,
							"This expression is always false, because the left and right hand sides are same",
								new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
					}
				}
				// ComparisionExpression
				else if (expression instanceof ComparisonExpression comparisionExpression) {
					if (comparisionExpression instanceof LessEqualExpression || comparisionExpression instanceof GreaterEqualExpression) {
						validationResultMessages.add(new ValidationResultMessage(ValidationResult.INFO,
							"This expression is always true, because the left and right hand sides are same",
								new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
					}
					if (comparisionExpression instanceof LessExpression || comparisionExpression instanceof GreaterExpression) {
						validationResultMessages.add(new ValidationResultMessage(ValidationResult.INFO,
							"This expression is always false, because the left and right hand sides are same",
								new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
					}
				}
			}
		}
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkDivZero(ArithmeticExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		try {
			// BinaryExpression
			if (expression instanceof BinaryExpression binaryExpression) {
				// DivideExpression, DivExpression, ModExpression
				if (expression instanceof DivideExpression || expression instanceof DivExpression ||
						expression instanceof ModExpression) {
					// Right hand side is zero
					Expression rightOperand = binaryExpression.getRightOperand();
					if (expressionEvaluator.evaluateInteger(rightOperand) == 0) {
						validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.ERROR,
								"Division by zero is not allowed",
									new ReferenceInfo(ExpressionModelPackage.Literals.BINARY_EXPRESSION__RIGHT_OPERAND)));
					}
				}
			}
		} catch (Exception exception) {
			// There is a type error on a lower level, no need to display the error message on this level too
		}
		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkRecordSelfReference(TypeDeclaration typeDeclaration) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		// Visited TypeDeclaration
		List<TypeDeclaration> visitedNodes = new ArrayList<TypeDeclaration>();
		visitedNodes.add(typeDeclaration);
		// Search for self-reference
		validationResultMessages.addAll(
				checkRecordSelfReferenceHelp(typeDeclaration, visitedNodes));

		return validationResultMessages;
	}
	
	private Collection<ValidationResultMessage> checkRecordSelfReferenceHelp(TypeDeclaration typeDeclaration, List<TypeDeclaration> visitedNodes) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		// RecordTypeDefinition
		Type type = visitedNodes.get(0).getType();
		if (type instanceof RecordTypeDefinition recordTypeDefinition) {
			// Check all FieldDeclarations
			for (FieldDeclaration fieldDeclaration : recordTypeDefinition.getFieldDeclarations()) {
				// TypeReference
				Type fieldType = fieldDeclaration.getType();
				if (fieldType instanceof TypeReference fieldTypeReference) {
					TypeDeclaration fieldReferencedTypeDeclaration = fieldTypeReference.getReference();
					// Equal to checked record
					if (fieldReferencedTypeDeclaration == typeDeclaration) {
						validationResultMessages.add(
							new ValidationResultMessage(ValidationResult.ERROR,
								"Record cannot store itself either directly or indirectly, " +
								visitedNodes.get(0).getName().toUpperCase() + " stores " +
								typeDeclaration.getName().toUpperCase(),
								new ReferenceInfo(ExpressionModelPackage.Literals.DECLARATION__TYPE)));
					}
					// Check - if it is not equal to the checked record and if it is not a visited record
					else if (!visitedNodes.contains(fieldReferencedTypeDeclaration)) {
						visitedNodes.add(0, fieldReferencedTypeDeclaration);
						validationResultMessages.addAll(
								checkRecordSelfReferenceHelp(typeDeclaration, visitedNodes));
					}
				}
			}
		}
		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkRationalLiteralExpression(RationalLiteralExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		try {
			// Check denominator
			if (expression.getDenominator().intValue() == 0) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
						"The denominator cannot be zero",
						new ReferenceInfo(ExpressionModelPackage.Literals.RATIONAL_LITERAL_EXPRESSION__DENOMINATOR)));
			}
		} catch (Exception exception) {
			// There is a type error on a lower level, no need to display the error message on this level too
		}
		return validationResultMessages;
	}

	public Collection<ValidationResultMessage> checkRecordLiteralExpression(RecordLiteralExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		
		TypeDeclaration typeDeclaration = expression.getTypeDeclaration();
		Type type = typeDeclaration.getType();
		RecordTypeDefinition recordTypeDefinition = (RecordTypeDefinition) type;
		
		for (FieldDeclaration rTypeField : recordTypeDefinition.getFieldDeclarations()) {
			int counter = 0;
			for (FieldAssignment fieldAssignment : expression.getFieldAssignments()) {
				FieldReferenceExpression fieldReferenceExpression = fieldAssignment.getReference();
				FieldDeclaration fieldDeclaration = fieldReferenceExpression.getFieldDeclaration();
				// Same fields
				if (fieldDeclaration == rTypeField) {
					counter++;
				}
			}
			// This field has no value
			if (counter == 0) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"All fields in the definition must have a value",
						new ReferenceInfo(ExpressionModelPackage.Literals.RECORD_LITERAL_EXPRESSION__FIELD_ASSIGNMENTS)));
			}
			// This field has more than once value
			if (counter >= 2) {
				validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
					"You cannot add value to a field more than once",
						new ReferenceInfo(ExpressionModelPackage.Literals.RECORD_LITERAL_EXPRESSION__FIELD_ASSIGNMENTS)));
			}
		}
		
		return validationResultMessages;
	}
	
	public Collection<ValidationResultMessage> checkIntegerRangeLiteralExpression(IntegerRangeLiteralExpression expression) {
		Collection<ValidationResultMessage> validationResultMessages = new ArrayList<ValidationResultMessage>();
		// Check left operand
		Expression leftExp = expression.getLeftOperand();
		Expression rightExp = expression.getRightOperand();
		if (!typeDeterminator.isInteger(leftExp)) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
				"The operands of the integer range must be integers, but now the left operand is not an integer, " +
					"the type of the left operand is: " + typeDeterminator.print(leftExp),
					new ReferenceInfo(ExpressionModelPackage.Literals.INTEGER_RANGE_LITERAL_EXPRESSION__LEFT_INCLUSIVE)));
		}
		// Check right operand		
		if (!typeDeterminator.isInteger(rightExp)) {
			validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
				"The operands of the integer range must be integers, but now the right operand is not an integer, " +
					"the type of the right operand is: " + typeDeterminator.print(rightExp),
					new ReferenceInfo(ExpressionModelPackage.Literals.INTEGER_RANGE_LITERAL_EXPRESSION__RIGHT_INCLUSIVE)));
		}
		// Check right operand is less than left operand
		if (typeDeterminator.isInteger(rightExp) && typeDeterminator.isInteger(leftExp)) {
			try {
				if (expressionEvaluator.evaluateInteger(leftExp) > expressionEvaluator.evaluateInteger(rightExp)) {
					validationResultMessages.add(new ValidationResultMessage(ValidationResult.ERROR,
							"The left operand must be less equal than the right operand",
							new ReferenceInfo(ExpressionModelPackage.Literals.INTEGER_RANGE_LITERAL_EXPRESSION__LEFT_INCLUSIVE)));
				}
			} catch (Exception exception) {
				// There is a type error on a lower level, no need to display the error message on this level too
			}
		}
		return validationResultMessages;
	}
	
	// Internal classes for validation result
	
	public enum ValidationResult {
		// Enum literals that determine the type of the message: error, info, warning.
		ERROR, INFO, WARNING
	}
	
	static public class ValidationResultMessage {
		
		private ValidationResult result;
		private String resultText;
		private ReferenceInfo referenceInfo;
		
		public ValidationResultMessage(ValidationResult result, String resultText,
				ReferenceInfo referenceInfo) {
			if (result == null || resultText == null || referenceInfo == null) {
				throw new IllegalArgumentException("A parameter is null: " +
						result + " " + resultText + " " + referenceInfo);
			}
			this.result = result;
			this.resultText = resultText;
			this.referenceInfo = referenceInfo;
		}
		
		public ValidationResult getResult() {
			return result;
		}
		
		public String getResultText() {
			return resultText;
		}
		
		public ReferenceInfo getReferenceInfo() {
			return referenceInfo;
		}
		
	}
	
	static public class ReferenceInfo {
		//
		private EStructuralFeature reference;
		private EObject source;
		private Integer index;
		//
		protected final GammaEcoreUtil ecoreUtil = GammaEcoreUtil.INSTANCE;
		//
		
		public ReferenceInfo(EStructuralFeature reference) {
			this(reference, null, null);
		}
		
		public ReferenceInfo(EStructuralFeature reference, Integer index) {
			this(reference, index, null);
		}
		
		public ReferenceInfo(EStructuralFeature reference, EObject source) {
			this(reference, null, source);
		}
		
		public ReferenceInfo(EStructuralFeature reference, Integer index, EObject source) {
			this.reference = reference;
			this.index = index;
			this.source = source;
		}
		
		public ReferenceInfo(EObject object) {
			this.source = object.eContainer();
			this.reference = object.eContainingFeature();
			if (reference.isMany()) {
				this.index = ecoreUtil.getIndex(object);
			}
		}
		
		public boolean hasSource() {
			return source != null;
		}
		
		public boolean hasInteger() {
			return index != null;
		}
		
		public EObject getSource() {
			return source;
		}
		
		public Integer getIndex() {
			return index;
		}
		
		public EStructuralFeature getReference() {
			return reference;
		}
	}
	
}
