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

/** A table name and its optional SQL alias extracted from a view query. */
public class ParsedTable {

	private final String name;
	private final String alias;

	ParsedTable(String name, String alias) {
		this.name = name;
		this.alias = alias;
	}

	ParsedTable(String name) {
		this(name, "");
	}

	public String getName() {
		return name;
	}

	public String getAlias() {
		return alias;
	}

}
