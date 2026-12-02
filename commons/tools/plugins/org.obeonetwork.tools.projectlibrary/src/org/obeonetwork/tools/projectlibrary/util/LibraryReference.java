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

/**
 * A reference to a library element, whether or not its target can be restored.
 * The target key identifies the corresponding element in the replacement library.
 * 
 * @author Obeo
 *
 */
public class LibraryReference {

	private EObject sourceObject;

	private EStructuralFeature referencingFeature;

	private String targetKey;

	private Integer position;

	private boolean restorable;

	public LibraryReference(EObject sourceObject, EStructuralFeature referencingFeature, String targetKey,
			Integer position, boolean restorable) {
		super();
		this.sourceObject = sourceObject;
		this.referencingFeature = referencingFeature;
		this.targetKey = targetKey;
		this.position = position;
		this.restorable = restorable;
	}

	public EObject getSourceObject() {
		return sourceObject;
	}

	public void setSourceObject(EObject sourceObject) {
		this.sourceObject = sourceObject;
	}

	public EStructuralFeature getReferencingFeature() {
		return referencingFeature;
	}

	public void setReferencingFeature(EStructuralFeature referencingFeature) {
		this.referencingFeature = referencingFeature;
	}

	public String getTargetKey() {
		return targetKey;
	}

	public void setTargetKey(String targetKey) {
		this.targetKey = targetKey;
	}

	public Integer getPosition() {
		return position;
	}

	public void setPosition(Integer position) {
		this.position = position;
	}

	public boolean isRestorable() {
		return restorable;
	}

	public void setRestorable(boolean restorable) {
		this.restorable = restorable;
	}
}
