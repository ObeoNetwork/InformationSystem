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

import org.obeonetwork.utils.common.StringUtils;

/** A table name, optional schema and SQL alias extracted from a view query. */
public class ParsedTable {

	private final String schemaName;
	private final String name;
	private final String alias;

	ParsedTable(String schemaName, String name, String alias) {
		this.schemaName = schemaName;
		this.name = name;
		this.alias = alias;
	}

	ParsedTable(String name, String alias) {
		this(null, name, alias);
	}

	ParsedTable(String name) {
		this(name, "");
	}

	public String getSchemaName() {
		return schemaName;
	}

	public String getQualifiedName() {
		return StringUtils.isNullOrWhite(schemaName) ? name : schemaName + "." + name;
	}

	public String getName() {
		return name;
	}

	public String getAlias() {
		return alias;
	}

}
