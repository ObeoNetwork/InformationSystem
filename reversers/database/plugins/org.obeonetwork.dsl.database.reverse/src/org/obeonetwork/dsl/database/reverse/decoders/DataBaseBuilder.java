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
package org.obeonetwork.dsl.database.reverse.decoders;

import java.sql.Connection;

import org.eclipse.core.runtime.IStatus;

import org.obeonetwork.dsl.database.DataBase;


public interface DataBaseBuilder {
	
	void buildTables();
	
	void buildForeignKeys();
	
	void post();
	
	DataBase getDataBase();

	/** Returns the diagnostics collected while building this database. */
	IStatus getStatus();
	
	Connection getConnection();
	
}
