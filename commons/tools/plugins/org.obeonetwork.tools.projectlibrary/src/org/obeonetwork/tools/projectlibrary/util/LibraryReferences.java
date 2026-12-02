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

import java.util.ArrayList;
import java.util.Collection;

/**
 * References to a library, classified by whether their targets can be restored
 * in the replacement library.
 * @author Obeo
 *
 */
public class LibraryReferences {

	private Collection<LibraryReference> restorableReferences = new ArrayList<>();

	private Collection<LibraryReference> nonRestorableReferences = new ArrayList<>();

	public Collection<LibraryReference> addReference(LibraryReference reference) {
		Collection<LibraryReference> references = reference.isRestorable()
				? restorableReferences : nonRestorableReferences;
		references.add(reference);
		return references;
	}

	public Collection<LibraryReference> getRestorableReferences() {
		return restorableReferences;
	}

	public void setRestorableReferences(Collection<LibraryReference> restorableReferences) {
		this.restorableReferences = restorableReferences;
	}

	public Collection<LibraryReference> getNonRestorableReferences() {
		return nonRestorableReferences;
	}

	public void setNonRestorableReferences(Collection<LibraryReference> nonRestorableReferences) {
		this.nonRestorableReferences = nonRestorableReferences;
	}
}
