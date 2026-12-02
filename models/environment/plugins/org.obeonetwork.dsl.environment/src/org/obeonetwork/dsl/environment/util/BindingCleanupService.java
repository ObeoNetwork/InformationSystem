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
	 * Removes a binding reference and its two binding elements. Although the
	 * metamodel uses non-containment references, these elements are treated as
	 * exclusively owned by the binding reference.
	 *
	 * The containing binding info is preserved, even if its last binding reference
	 * is removed: its left/right binding remains meaningful on its own.
	 *
	 * @param bindingReference the binding reference to remove
	 */
	public static void removeBindingReference(BindingReference bindingReference) {
		BindingElement left = bindingReference.getLeft();
		BindingElement right = bindingReference.getRight();
		EcoreUtil.delete(bindingReference, true);
		if (left != null) {
			EcoreUtil.delete(left, true);
		}
		if (right != null) {
			EcoreUtil.delete(right, true);
		}
	}

	/**
	 * Removes a binding info and its contained binding references and binding
	 * elements. References to the removed binding info are cleared too.
	 * This operation is intended for a removed left or right bound element,
	 * not for a binding info whose binding reference list has merely become empty.
	 *
	 * @param bindingInfo the binding info to remove
	 */
	public static void removeBindingInfo(BindingInfo bindingInfo) {
		EcoreUtil.delete(bindingInfo, true);
	}
}
