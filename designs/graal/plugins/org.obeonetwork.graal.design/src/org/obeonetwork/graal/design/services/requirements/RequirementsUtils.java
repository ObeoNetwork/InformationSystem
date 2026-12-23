/*******************************************************************************
 * Copyright (c) 2008, 2026 Obeo.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * Contributors:
 *     Obeo - initial API and implementation
 *******************************************************************************/
package org.obeonetwork.graal.design.services.requirements;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature.Setting;
import org.eclipse.emf.ecore.util.ECrossReferenceAdapter;
import org.eclipse.sirius.business.api.session.Session;
import org.obeonetwork.dsl.environment.Namespace;
import org.obeonetwork.dsl.requirement.Requirement;
import org.obeonetwork.graal.DomainClass;
import org.obeonetwork.graal.GraalPackage;
import org.obeonetwork.graal.Task;
import org.obeonetwork.graal.TasksGroup;
import org.obeonetwork.graal.UseCase;
import org.obeonetwork.utils.common.EObjectUtils;

/**
 * Services used by the Graal requirements traceability matrices.
 * 
 * @author Obeo
 * 
 */
public class RequirementsUtils {

	/**
	 * Returns the first task found among the objects referenced by the requirement.
	 * A referenced object contained in a task is interpreted as that task.
	 *
	 * @param requirement the requirement whose references are examined in order
	 * @return the first related task, or null when none is found
	 */
	public Task relatedTask(Requirement requirement) {
		for (EObject referencedObject : requirement.getReferencedObject()) {
			Task task = asTask(referencedObject);
			if (task != null) {
				return task;
			}
		}
		return null;
	}

	/**
	 * Returns the object itself if it is a task, otherwise its nearest containing task.
	 *
	 * @param referencedObject the non-null object to interpret as a task
	 * @return the nearest task, including the object itself, or null when none is found
	 */
	public Task asTask(EObject referencedObject) {
		return EObjectUtils.getContainerOrSelf(referencedObject, Task.class);
	}

	/**
	 * Returns all use cases related to the objects referenced by the requirement.
	 * Duplicate use cases are removed while preserving their encounter order.
	 *
	 * @param requirement the requirement whose links are followed
	 * @return the related use cases, or an empty collection when none is found
	 */
	public Collection<UseCase> getUseCasesForRequirement(Requirement requirement) {
		Set<UseCase> useCases = new LinkedHashSet<>();
		for (EObject referencedObject : requirement.getReferencedObject()) {
			useCases.addAll(getUseCasesForObject(referencedObject));
		}
		return useCases;
	}

	/**
	 * Returns the referenced use case itself, the use case associated with a task
	 * or group, or the use cases related to a domain class or namespace.
	 * An object contained in a task is interpreted as that task.
	 *
	 * @param referencedObject the non-null object referenced by a requirement
	 * @return the distinct related use cases, or an empty collection when none is found
	 */
	public Collection<UseCase> getUseCasesForObject(EObject referencedObject) {
		Set<UseCase> useCases = new LinkedHashSet<>();
		if (referencedObject instanceof UseCase useCase) {
			useCases.add(useCase);
		} else if (referencedObject instanceof TasksGroup tasksGroup) {
			UseCase useCase = tasksGroup.getUseCase();
			if (useCase != null) {
				useCases.add(useCase);
			}
		} else if (referencedObject instanceof DomainClass || referencedObject instanceof Namespace) {
			addUseCasesForDomainElement(referencedObject, useCases);
		} else {
			Task task = asTask(referencedObject);
			if (task != null) {
				UseCase useCase = task.getUseCase();
				if (useCase != null) {
					useCases.add(useCase);
				}
			}
		}
		return useCases;
	}

	/**
	 * Adds use cases referencing a domain class directly, then those referencing
	 * the element itself (if it is a namespace) or any containing namespace.
	 * Leaves the destination unchanged when no Sirius session is available.
	 */
	private void addUseCasesForDomainElement(EObject domainElement, Set<UseCase> useCases) {
		Session session = Session.of(domainElement).orElse(null);
		if (session == null) {
			return;
		}
		ECrossReferenceAdapter semanticCrossReferencer = session.getSemanticCrossReferencer();
		if (domainElement instanceof DomainClass domainClass) {
			addReferencingUseCases(domainClass, GraalPackage.Literals.USE_CASE__DOMAIN_CLASSES,
					semanticCrossReferencer, useCases);
		}
		for (EObject currentElement = domainElement; currentElement != null; currentElement = currentElement.eContainer()) {
			if (currentElement instanceof Namespace namespace) {
				addReferencingUseCases(namespace, GraalPackage.Literals.DOMAIN_MODEL_REGISTRY__NAMESPACES,
						semanticCrossReferencer, useCases);
			}
		}
	}

	/**
	 * Adds the use cases owning incoming references of the given type to the target.
	 * Existing entries are retained, and duplicate use cases are ignored.
	 */
	private void addReferencingUseCases(EObject target, EReference referenceToTarget,
			ECrossReferenceAdapter semanticCrossReferencer, Set<UseCase> useCases) {
		for (Setting setting : semanticCrossReferencer.getInverseReferences(target, referenceToTarget, true)) {
			if (setting.getEObject() instanceof UseCase useCase) {
				useCases.add(useCase);
			}
		}
	}
}
