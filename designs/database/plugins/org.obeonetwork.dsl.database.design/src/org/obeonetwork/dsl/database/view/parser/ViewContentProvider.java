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

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserManager;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;

public class ViewContentProvider {

	private List<ParsedTable> tables = new ArrayList<>();
	private List<ParsedColumn> columns = new ArrayList<>();

	/**
	 * Replaces the parsed content when the query is a successfully parsed SELECT.
	 * Other statements and parsing failures leave the previous content unchanged.
	 * A new provider therefore exposes empty lists in those cases.
	 *
	 * @param query the SQL query to inspect
	 */
	public void parseViewQuery(String query) {
		CCJSqlParserManager parser = new CCJSqlParserManager();
		try {
			Statement statement = parser.parse(new StringReader(query));
			if (statement instanceof Select selectStatement) {
				ViewContentFinder viewContentFinder = new ViewContentFinder();
				viewContentFinder.parseView(selectStatement);

				tables = viewContentFinder.getTables();
				columns = viewContentFinder.getColumns();
			}
		} catch (JSQLParserException e) {
			// Preserve the current parsed content when the query cannot be parsed.
		}
	}
	
	public List<ParsedTable> getTables() {
		return tables;
	}
	
	public List<ParsedColumn> getColumns() {
		return columns;
	}
	
}
