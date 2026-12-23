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

import org.obeonetwork.dsl.environment.MultiplicityKind;
import org.obeonetwork.dsl.soa.Operation;
import org.obeonetwork.dsl.soa.Parameter;
import org.obeonetwork.dsl.soa.SoaPackage;
import org.obeonetwork.utils.common.StringUtils;

public class ParameterQueries {

	public static boolean isRequired(Parameter parameter) {
		return parameter.getMultiplicity() == MultiplicityKind.ONE_LITERAL || parameter.getMultiplicity() == MultiplicityKind.ONE_STAR_LITERAL;
	}

	public static boolean isMany(Parameter parameter) {
		return parameter.getMultiplicity() == MultiplicityKind.ONE_STAR_LITERAL || parameter.getMultiplicity() == MultiplicityKind.ZERO_STAR_LITERAL;
	}

	public static Integer getLowerBound(Parameter parameter) {
		if(parameter.getMultiplicity() == MultiplicityKind.ONE_LITERAL || parameter.getMultiplicity() == MultiplicityKind.ONE_STAR_LITERAL) {
			return 1;
		}
		return 0;
	}

	public static Operation getOperation(Parameter parameter) {
		return (Operation) parameter.eContainer();
	}

	public static boolean isOutput(Parameter soaParameter) {
		return soaParameter.eContainingFeature() == SoaPackage.eINSTANCE.getOperation_Output();
	}

	public static boolean isFault(Parameter soaParameter) {
		return soaParameter.eContainingFeature() == SoaPackage.eINSTANCE.getOperation_Fault();
	}

	/**
	 * Returns the nonblank REST identifier, or the SOA parameter name otherwise.
	 */
	public static String getExportedName(Parameter soaParameter) {
		
		if(soaParameter.getRestData() != null && !StringUtils.isNullOrWhite(soaParameter.getRestData().getRestId())) {
			return soaParameter.getRestData().getRestId();
		}
		
		return soaParameter.getName();
	}
	
}
