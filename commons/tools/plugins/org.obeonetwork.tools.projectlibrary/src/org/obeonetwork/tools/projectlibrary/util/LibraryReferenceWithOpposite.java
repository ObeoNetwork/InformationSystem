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
package org.obeonetwork.tools.projectlibrary.util;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.obeonetwork.dsl.environment.Reference;

/**
 * A library type reference whose opposite must also be restored after an update.
 */
public class LibraryReferenceWithOpposite extends LibraryReference {

	protected final Reference oppositeReference;

	public LibraryReferenceWithOpposite(EObject sourceObject,
			EStructuralFeature referencingFeature, String targetKey, Integer position, boolean restorable,
			final Reference oppositeReference) {
		super(sourceObject, referencingFeature, targetKey, position, restorable);
		this.oppositeReference = oppositeReference;
	}
	
	public Reference getOppositeReference() {
		return oppositeReference;
	}

}
