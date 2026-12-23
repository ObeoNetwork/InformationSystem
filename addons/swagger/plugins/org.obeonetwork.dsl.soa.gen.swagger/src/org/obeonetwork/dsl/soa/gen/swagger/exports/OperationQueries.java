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
package org.obeonetwork.dsl.soa.gen.swagger.exports;

import static java.util.stream.Collectors.toList;

import java.util.ArrayList;
import java.util.List;

import org.obeonetwork.dsl.soa.Component;
import org.obeonetwork.dsl.soa.Operation;
import org.obeonetwork.dsl.soa.Parameter;
import org.obeonetwork.dsl.soa.Service;

public class OperationQueries {
	
	public static Service getService(Operation operation) {
		return (Service) operation.eContainer().eContainer();
	}

	public static Component getComponent(Operation operation) {
		return (Component) getService(operation).eContainer();
	}
	
	/**
	 * Returns a new list of REST input parameters followed by output and fault parameters.
	 */
	public static List<Parameter> getParametersForExport(Operation operation) {
		List<Parameter> ownedParameters = new ArrayList<>();
		ownedParameters.addAll(getRestInputParameters(operation));
		ownedParameters.addAll(getOutputParameters(operation));
		ownedParameters.addAll(getFaultParameters(operation));
		
		return ownedParameters;
	}
	
	public static List<Parameter> getRestInputParameters(Operation operation) {
		return operation.getInput().stream().filter(p -> p.getRestData() != null).collect(toList());
	}
	
	public static List<Parameter> getOutputParameters(Operation operation) {
		return operation.getOutput();
	}
	
	public static List<Parameter> getFaultParameters(Operation operation) {
		return operation.getFault();
	}
	
}
