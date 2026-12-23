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

/**
 * Utilities services concerning Requirements
 * 
 * @author Obeo
 * 
 */
public class RequirementsUtils {

	/**
	 * Return the linked Task if exist using the "asTask" service
	 * 
	 * @param context
	 *            the context on which is applied the service
	 * @return the related task, null otherwise
	 */
	public Task relatedTask(Requirement context) {
		for (EObject object : context.getReferencedObject()) {
			Task asTask = asTask(object);
			if (asTask != null) {
				return asTask;
			}
		}
		return null;
	}

	/**
	 * Try to interpret an object as a Task
	 * - return this if the object is a Task
	 * - Up the containing hierarchy to find a Task
	 * - null otherwise
	 * 
	 * @param context the context on which is applied the service
	 * @return a task if task is find null otherwise
	 */
	public Task asTask(EObject context) {
		if (context instanceof Task) {
			return (Task) context;
		}
		EObject container = context.eContainer();
		if (container != null) {
			return asTask(container);
		}
		return null;
	}

	/**
	 * Returns all use cases related to the objects referenced by the requirement.
	 * Duplicate use cases are removed while preserving their encounter order.
	 *
	 * @param context the requirement whose links are followed
	 * @return the related use cases, or an empty collection when none is found
	 */
	public Collection<UseCase> relatedUseCases(Requirement context) {
		Set<UseCase> useCases = new LinkedHashSet<>();
		for (EObject object : context.getReferencedObject()) {
			useCases.addAll(asUseCases(object));
		}
		return useCases;
	}

	/**
	 * Finds use cases directly associated with the object or its containing task.
	 * For a domain class or namespace, also includes use cases referencing any
	 * containing namespace. Domain links are resolved within the Sirius session.
	 *
	 * @param context the object referenced by a requirement
	 * @return the distinct related use cases, or an empty collection when none is found
	 */
	public Collection<UseCase> asUseCases(EObject context) {
		Set<UseCase> useCases = new LinkedHashSet<>();
		if (context instanceof UseCase useCase) {
			useCases.add(useCase);
		} else if (context instanceof TasksGroup tasksGroup) {
			if (tasksGroup.getUseCase() != null) {
				useCases.add(tasksGroup.getUseCase());
			}
		} else if (context instanceof DomainClass || context instanceof Namespace) {
			Session.of(context).ifPresent(session -> {
				ECrossReferenceAdapter semanticCrossReferencer = session.getSemanticCrossReferencer();
				if (context instanceof DomainClass) {
					addReferencingUseCases(context, GraalPackage.Literals.USE_CASE__DOMAIN_CLASSES,
							semanticCrossReferencer, useCases);
				}
				for (EObject container = context; container != null; container = container.eContainer()) {
					if (container instanceof Namespace) {
						addReferencingUseCases(container, GraalPackage.Literals.DOMAIN_MODEL_REGISTRY__NAMESPACES,
								semanticCrossReferencer, useCases);
					}
				}
			});
		} else {
			Task task = asTask(context);
			if (task != null && task.getUseCase() != null) {
				useCases.add(task.getUseCase());
			}
		}
		return useCases;
	}

	private void addReferencingUseCases(EObject target, EReference reference,
			ECrossReferenceAdapter semanticCrossReferencer, Set<UseCase> useCases) {
		for (Setting setting : semanticCrossReferencer.getInverseReferences(target, reference, true)) {
			if (setting.getEObject() instanceof UseCase useCase) {
				useCases.add(useCase);
			}
		}
	}
}
