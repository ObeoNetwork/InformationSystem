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
package org.obeonetwork.dsl.environment.util;

import java.util.Collection;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.obeonetwork.dsl.environment.BindingElement;
import org.obeonetwork.dsl.environment.BindingInfo;
import org.obeonetwork.dsl.environment.BindingReference;

/**
 * Removes binding structures without changing the bound model elements.
 * Callers using a transactional editing domain must invoke these operations
 * within a write command.
 */
public final class BindingCleanupService {

	private BindingCleanupService() {
	}

	/**
	 * Removes attached binding infos first, then the remaining attached binding
	 * references. References already removed with their binding info are skipped.
	 * Pass snapshots of the objects to remove, since deletion changes containment
	 * lists.
	 *
	 * @param bindingInfos the binding infos to remove
	 * @param bindingReferences the binding references to remove
	 */
	public static void removeBindings(Collection<BindingInfo> bindingInfos, Collection<BindingReference> bindingReferences) {
		for (BindingInfo bindingInfo : bindingInfos) {
			if (bindingInfo.eResource() != null) {
				removeBindingInfo(bindingInfo);
			}
		}
		for (BindingReference bindingReference : bindingReferences) {
			if (bindingReference.eResource() != null) {
				removeBindingReference(bindingReference);
			}
		}
	}

	/**
	 * Removes a binding reference, then removes each binding element only if it
	 * is no longer used by another binding reference.
	 *
	 * The containing binding info is preserved, even if its last binding reference
	 * is removed: its left/right binding remains meaningful on its own.
	 *
	 * @param bindingReference the binding reference to remove
	 */
	public static void removeBindingReference(BindingReference bindingReference) {
		removeBindingReference(bindingReference, object -> EcoreUtil.delete(object, true));
	}

	/**
	 * Removes the binding reference using deleteObject, then removes each binding
	 * element only if no binding reference uses it anymore.
	 *
	 * The supplied deletion operation must remove the object and clear incoming
	 * references to it, as EcoreUtil.delete does. This allows getReferencedBy()
	 * to reflect the remaining usages after deletion.
	 *
	 * Call within a write command when using a transactional editing domain.
	 *
	 * @param bindingReference the binding reference to remove
	 * @param deleteObject operation that deletes an object and clears references to it
	 */
	public static void removeBindingReference(BindingReference bindingReference, Consumer<EObject> deleteObject) {
		BindingElement left = bindingReference.getLeft();
		BindingElement right = bindingReference.getRight();
		deleteObject.accept(bindingReference);
		if (left != null && left.getReferencedBy().isEmpty()) {
			deleteObject.accept(left);
		}
		if (right != null && right != left && right.getReferencedBy().isEmpty()) {
			deleteObject.accept(right);
		}
	}

	/**
	 * Removes a binding info and its contained binding references and binding
	 * elements. References to the removed binding info are cleared too.
	 * Removes the whole association, whether explicitly unbound by the user or
	 * invalidated by deletion of its left or right bound element. An empty binding
	 * reference list alone is not a reason to remove the association.
	 *
	 * @param bindingInfo the binding info to remove
	 */
	public static void removeBindingInfo(BindingInfo bindingInfo) {
		EcoreUtil.delete(bindingInfo, true);
	}
}
