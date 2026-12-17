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
package org.obeonetwork.dsl.database.view.parser;

/** A selected column or expression, its table qualifier and its SQL alias. */
public class ParsedColumn {

	private final String name;
	private final String tableQualifier;
	private final String alias;

	ParsedColumn(String name, String tableQualifier, String alias) {
		this.name = name;
		this.tableQualifier = tableQualifier;
		this.alias = alias;
	}

	ParsedColumn(String name, String tableQualifier) {
		this(name, tableQualifier, "");
	}

	ParsedColumn(String name) {
		this(name, "", "");
	}

	public String getName() {
		return name;
	}

	/**
	 * Returns the table name or alias qualifying the column. May be null or empty
	 * when the query does not qualify the column.
	 */
	public String getTableQualifier() {
		return tableQualifier;
	}

	public String getAlias() {
		return alias;
	}
}
