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

import org.obeonetwork.dsl.soa.Component;
import org.obeonetwork.dsl.soa.Service;

public class ServiceQueries {

	public static Component getComponent(Service service) {
		return (Component) service.eContainer();
	}

}
