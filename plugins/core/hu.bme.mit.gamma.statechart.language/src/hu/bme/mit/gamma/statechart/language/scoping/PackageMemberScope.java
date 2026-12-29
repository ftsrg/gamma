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
package hu.bme.mit.gamma.statechart.language.scoping;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.EObjectDescription;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.scoping.IScope;

import hu.bme.mit.gamma.expression.model.ExpressionModelPackage;
import hu.bme.mit.gamma.expression.model.NamedElement;
import hu.bme.mit.gamma.statechart.derivedfeatures.StatechartModelDerivedFeatures;
import hu.bme.mit.gamma.statechart.interface_.InterfaceModelPackage;
import hu.bme.mit.gamma.statechart.interface_.Package;

/**
 * Extends a scope of package members (components, interfaces, type declarations, constants and functions) with
 * their qualified names, i.e., ~qualifier::member (see GammaQualifiedNameConverter), considering the given (own and
 * imported) packages. The qualifier of a package is the alias of its import if it is aliased (import "lib.gcd" as
 * lib), otherwise, the name of the package. Simple names are resolved by the extended scope.
 */
public class PackageMemberScope implements IScope {

	protected static final List<EClass> MEMBER_TYPES = List.of(
			InterfaceModelPackage.Literals.COMPONENT, InterfaceModelPackage.Literals.INTERFACE,
			ExpressionModelPackage.Literals.TYPE_DECLARATION, ExpressionModelPackage.Literals.CONSTANT_DECLARATION,
			ExpressionModelPackage.Literals.FUNCTION_DECLARATION);

	protected final IScope delegate;
	protected final List<? extends Package> packages; // The own package (importer) first, then the imported ones
	protected final EClass type;

	public PackageMemberScope(IScope delegate, List<? extends Package> packages, EClass type) {
		this.delegate = delegate;
		this.packages = packages;
		this.type = type;
	}

	/**
	 * Returns whether the given reference can refer to package members.
	 */
	public static boolean isPackageMemberReference(EReference reference) {
		EClass referenceType = reference.getEReferenceType();
		return MEMBER_TYPES.stream().anyMatch(it -> referenceType.isSuperTypeOf(it) || it.isSuperTypeOf(referenceType));
	}

	// Qualified names

	/**
	 * Returns the members of the given package that can be referenced by qualified names.
	 */
	public static List<NamedElement> getMembers(Package _package) {
		List<NamedElement> members = new ArrayList<NamedElement>();
		members.addAll(_package.getComponents());
		members.addAll(_package.getInterfaces());
		members.addAll(_package.getTypeDeclarations());
		members.addAll(_package.getConstantDeclarations());
		members.addAll(_package.getFunctionDeclarations());
		return members;
	}

	protected List<IEObjectDescription> getQualifiedElements(QualifiedName name) {
		List<IEObjectDescription> elements = new ArrayList<IEObjectDescription>();
		if (name.getSegmentCount() != 2) {
			return elements;
		}
		for (Package _package : packages) {
			if (Objects.equals(name.getFirstSegment(), getQualifier(_package))) {
				for (NamedElement member : getMembers(_package)) {
					if (type.isInstance(member) && Objects.equals(name.getLastSegment(), member.getName())) {
						elements.add(EObjectDescription.create(name, member));
					}
				}
			}
		}
		return elements;
	}

	/**
	 * Returns the qualifier of the members of the given package: the alias of its import in the own package if it is
	 * aliased, otherwise, the name of the package.
	 */
	protected String getQualifier(Package _package) {
		return StatechartModelDerivedFeatures.getImportQualifier(packages.get(0), _package);
	}

	protected IEObjectDescription getQualifiedElement(EObject object) {
		if (!(object instanceof NamedElement member) || !type.isInstance(member) ||
				!(member.eContainer() instanceof Package _package) || !packages.contains(_package)) {
			return null;
		}
		QualifiedName name = QualifiedName.create(getQualifier(_package), member.getName());
		List<IEObjectDescription> elements = getQualifiedElements(name);
		// Ambiguous qualified names (same-named, not aliased packages) are not offered
		return (elements.size() == 1 && isSame(elements.get(0), object)) ? elements.get(0) : null;
	}

	/**
	 * Returns whether the given object is a member of an imported package and another (own or imported) package
	 * has a member with the same simple name, i.e., whether the simple name depends on the order of the imports.
	 * (Members of the own package shadow the same-named members of the imported packages.)
	 */
	protected boolean isAmbiguousImportedMember(QualifiedName name, EObject object) {
		if (name.getSegmentCount() != 1 || !(object instanceof NamedElement) ||
				!(object.eContainer() instanceof Package containingPackage) || packages.isEmpty() ||
				packages.get(0) == containingPackage || !packages.contains(containingPackage)) {
			return false;
		}
		for (Package _package : packages) {
			for (NamedElement member : getMembers(_package)) {
				if (member != object && type.isInstance(member) &&
						Objects.equals(name.getFirstSegment(), member.getName())) {
					return true;
				}
			}
		}
		return false;
	}

	protected boolean isSame(IEObjectDescription description, EObject object) {
		EObject element = description.getEObjectOrProxy();
		if (element == object) {
			return true;
		}
		URI elementUri = description.getEObjectURI();
		return elementUri != null && elementUri.equals(EcoreUtil.getURI(object));
	}

	// IScope

	@Override
	public IEObjectDescription getSingleElement(QualifiedName name) {
		if (name.getSegmentCount() > 1) {
			List<IEObjectDescription> elements = getQualifiedElements(name);
			return elements.isEmpty() ? null : elements.get(0);
		}
		return delegate.getSingleElement(name);
	}

	@Override
	public Iterable<IEObjectDescription> getElements(QualifiedName name) {
		if (name.getSegmentCount() > 1) {
			return getQualifiedElements(name);
		}
		return delegate.getElements(name);
	}

	@Override
	public IEObjectDescription getSingleElement(EObject object) {
		for (IEObjectDescription element : getElements(object)) {
			return element;
		}
		return null;
	}

	@Override
	public Iterable<IEObjectDescription> getElements(EObject object) {
		List<IEObjectDescription> elements = new ArrayList<IEObjectDescription>();
		for (IEObjectDescription element : delegate.getElements(object)) {
			// Simple names resolving to another element (e.g., a same-named member of another package) or being
			// ambiguous are not offered (e.g., to the serializer), so the qualified name is used
			IEObjectDescription resolvedElement = delegate.getSingleElement(element.getName());
			if (resolvedElement != null && isSame(resolvedElement, object) &&
					!isAmbiguousImportedMember(element.getName(), object)) {
				elements.add(element);
			}
		}
		IEObjectDescription qualifiedElement = getQualifiedElement(object);
		if (qualifiedElement != null) {
			elements.add(qualifiedElement);
		}
		return elements;
	}

	@Override
	public Iterable<IEObjectDescription> getAllElements() {
		List<IEObjectDescription> elements = new ArrayList<IEObjectDescription>();
		delegate.getAllElements().forEach(elements::add);
		for (Package _package : packages) {
			for (NamedElement member : getMembers(_package)) {
				IEObjectDescription qualifiedElement = getQualifiedElement(member);
				if (qualifiedElement != null) {
					elements.add(qualifiedElement);
				}
			}
		}
		return elements;
	}

}
