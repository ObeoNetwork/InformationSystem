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
import java.util.Iterator;
import java.util.List;

import org.obeonetwork.utils.common.StringUtils;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.AllComparisonExpression;
import net.sf.jsqlparser.expression.AnyComparisonExpression;
import net.sf.jsqlparser.expression.BinaryExpression;
import net.sf.jsqlparser.expression.CaseExpression;
import net.sf.jsqlparser.expression.DateValue;
import net.sf.jsqlparser.expression.DoubleValue;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.InverseExpression;
import net.sf.jsqlparser.expression.JdbcParameter;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.NullValue;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.expression.TimeValue;
import net.sf.jsqlparser.expression.TimestampValue;
import net.sf.jsqlparser.expression.WhenClause;
import net.sf.jsqlparser.expression.operators.arithmetic.Addition;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseAnd;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseOr;
import net.sf.jsqlparser.expression.operators.arithmetic.BitwiseXor;
import net.sf.jsqlparser.expression.operators.arithmetic.Concat;
import net.sf.jsqlparser.expression.operators.arithmetic.Division;
import net.sf.jsqlparser.expression.operators.arithmetic.Multiplication;
import net.sf.jsqlparser.expression.operators.arithmetic.Subtraction;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.relational.Between;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.ExistsExpression;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.expression.operators.relational.GreaterThan;
import net.sf.jsqlparser.expression.operators.relational.GreaterThanEquals;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.IsNullExpression;
import net.sf.jsqlparser.expression.operators.relational.ItemsListVisitor;
import net.sf.jsqlparser.expression.operators.relational.LikeExpression;
import net.sf.jsqlparser.expression.operators.relational.Matches;
import net.sf.jsqlparser.expression.operators.relational.MinorThan;
import net.sf.jsqlparser.expression.operators.relational.MinorThanEquals;
import net.sf.jsqlparser.expression.operators.relational.NotEqualsTo;
import net.sf.jsqlparser.parser.CCJSqlParserManager;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.AllColumns;
import net.sf.jsqlparser.statement.select.AllTableColumns;
import net.sf.jsqlparser.statement.select.FromItemVisitor;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectExpressionItem;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.SelectItemVisitor;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.statement.select.SubJoin;
import net.sf.jsqlparser.statement.select.SubSelect;
import net.sf.jsqlparser.statement.select.Union;


/** Parses a view query and collects its table and selected-column descriptions. */
public class ViewQueryParser implements SelectVisitor, FromItemVisitor, ExpressionVisitor, ItemsListVisitor, SelectItemVisitor {

	private final List<ParsedTable> parsedTables = new ArrayList<>();
	private final List<ParsedColumn> parsedColumns = new ArrayList<>();

	private String currentColumnAlias = "";

	private ViewQueryParser() {
	}

	/**
	 * Parses a query into a fresh result. Non-SELECT statements and SQL parsing
	 * failures produce empty lists. Runtime failures during traversal propagate
	 * to the caller.
	 *
	 * @param sqlQuery the SQL query to inspect
	 * @return the parser holding the extracted table and column descriptions
	 */
	public static ViewQueryParser parse(String sqlQuery) {
		ViewQueryParser queryParser = new ViewQueryParser();
		CCJSqlParserManager jsqlParser = new CCJSqlParserManager();
		try {
			Statement sqlStatement = jsqlParser.parse(new StringReader(sqlQuery));
			if (sqlStatement instanceof Select selectStatement) {
				selectStatement.getSelectBody().accept(queryParser);
			}
		} catch (JSQLParserException parsingException) {
			// No content is extracted when the SQL query cannot be parsed.
		}
		return queryParser;
	}

	public List<ParsedTable> getTables() {
		return parsedTables;
	}

	public List<ParsedColumn> getColumns() {
		return parsedColumns;
	}

	public void visit(PlainSelect plainSelect) {

		// Compute from
		plainSelect.getFromItem().accept(this);
		if (plainSelect.getJoins() != null) {
			for (Iterator<?> joinIterator = plainSelect.getJoins().iterator(); joinIterator.hasNext();) {
				Join join = (Join) joinIterator.next();
				join.getRightItem().accept(this);
			}
		}

		// Compute select items
		@SuppressWarnings("unchecked")
		List<SelectItem> selectItems = plainSelect.getSelectItems();
		for (SelectItem selectItem : selectItems){
			currentColumnAlias = "";
			selectItem.accept(this);
		}
	}

	public void visit(Union union) {
		for (Iterator<?> selectIterator = union.getPlainSelects().iterator(); selectIterator.hasNext();) {
			PlainSelect plainSelect = (PlainSelect) selectIterator.next();
			visit(plainSelect);
		}
	}

	// FromItemVisitor methods
	public void visit(Table table) {
		parsedTables.add(new ParsedTable(table.getSchemaName(), table.getName(), table.getAlias()));
	}

	public void visit(SubSelect subSelect) {
		subSelect.getSelectBody().accept(this);
	}

	public void visit(SubJoin subjoin) {
		subjoin.getLeft().accept(this);
		subjoin.getJoin().getRightItem().accept(this);
	}

	// Expression visitor methods
	public void visit(NullValue nullValue) {
		// nothing to do
	}

	public void visit(Function function) {
		String argumentText = "";
		boolean firstArgument = true;
		for (Object argument : function.getParameters().getExpressions()) {
			if (firstArgument) {
				argumentText += argument.toString();
				firstArgument = false;
			} else {
				argumentText += ", " + argument.toString();
			}
		}
		ParsedColumn parsedColumn = new ParsedColumn(function.getName() + "(" + argumentText + ")", "", currentColumnAlias);
		parsedColumns.add(parsedColumn);
	}

	public void visit(InverseExpression inverseExpression) {
		inverseExpression.getExpression().accept(this);
	}

	public void visit(JdbcParameter jdbcParameter) {
		// nothing to do
	}

	public void visit(DoubleValue doubleValue) {
		// nothing to do
	}

	public void visit(LongValue longValue) {
		// nothing to do
	}

	public void visit(DateValue dateValue) {
		// nothing to do
	}

	public void visit(TimeValue timeValue) {
		// nothing to do

	}

	public void visit(TimestampValue timestampValue) {
		// nothing to do
	}

	public void visit(Parenthesis parenthesis) {
		parenthesis.getExpression().accept(this);
	}

	public void visit(StringValue stringValue) {
		// nothing to do
	}

	public void visit(Addition addition) {
		visitBinaryExpression(addition);
	}

	public void visit(Division division) {
		visitBinaryExpression(division);
	}

	public void visit(Multiplication multiplication) {
		visitBinaryExpression(multiplication);
	}

	public void visit(Subtraction subtraction) {
		visitBinaryExpression(subtraction);
	}

	public void visit(AndExpression andExpression) {
		visitBinaryExpression(andExpression);
	}

	public void visit(OrExpression orExpression) {
		visitBinaryExpression(orExpression);
	}

	public void visit(Between between) {
		between.getLeftExpression().accept(this);
		between.getBetweenExpressionStart().accept(this);
		between.getBetweenExpressionEnd().accept(this);
	}

	public void visit(EqualsTo equalsTo) {
		visitBinaryExpression(equalsTo);
	}

	public void visit(GreaterThan greaterThan) {
		visitBinaryExpression(greaterThan);
	}

	public void visit(GreaterThanEquals greaterThanEquals) {
		visitBinaryExpression(greaterThanEquals);
	}

	public void visit(InExpression inExpression) {
		inExpression.getLeftExpression().accept(this);
		inExpression.getItemsList().accept(this);
	}

	public void visit(IsNullExpression isNullExpression) {
		// nothing to do
	}

	public void visit(LikeExpression likeExpression) {
		visitBinaryExpression(likeExpression);
	}

	public void visit(MinorThan minorThan) {
		visitBinaryExpression(minorThan);
	}

	public void visit(MinorThanEquals minorThanEquals) {
		visitBinaryExpression(minorThanEquals);
	}

	public void visit(NotEqualsTo notEqualsTo) {
		visitBinaryExpression(notEqualsTo);
	}

	public void visit(Column tableColumn) {
		// Ensure alias is not null
		if (currentColumnAlias == null) {
			currentColumnAlias = "";
		}
		String tableQualifier = resolveColumnTableQualifier(tableColumn.getTable());

		ParsedColumn parsedColumn = new ParsedColumn(
				tableColumn.getColumnName(),
				tableQualifier,
				currentColumnAlias);
		parsedColumns.add(parsedColumn);
	}

	public void visit(AllTableColumns allTableColumns) {
		String tableQualifier = resolveColumnTableQualifier(allTableColumns.getTable());
		ParsedColumn parsedColumn = new ParsedColumn("*", tableQualifier, currentColumnAlias);
		parsedColumns.add(parsedColumn);
	}

	/**
	 * Resolves the qualifier of a selected column against the tables collected from
	 * FROM and JOIN. In {@code SELECT p.id FROM S1.T p}, {@code table.getName()}
	 * is {@code p}, which matches a collected table's alias, rather than an alias
	 * obtained from {@code table.getAlias()}.
	 * <p>
	 * Returns a matching alias unchanged so separate occurrences of the same table
	 * in a self-join remain distinguishable. Otherwise, returns the qualified name
	 * of the matched table. A short name can match a table declared with a schema,
	 * while a qualified name only matches that schema and table. Comparisons are
	 * case-sensitive and ambiguous short names retain the first match.
	 * <p>
	 * Registers the table when no declaration matches, so validation can report it.
	 *
	 * @param table the SQL table qualifier attached to the selected column
	 * @return the matching alias or qualified table name, or null if no qualifier
	 *         name is provided
	 */
	private String resolveColumnTableQualifier(Table table) {
		if (table == null || table.getName() == null) {
			return null;
		}
		ParsedTable qualifier = new ParsedTable(table.getSchemaName(), table.getName(), table.getAlias());
		boolean hasSchema = !StringUtils.isNullOrWhite(qualifier.getSchemaName());
		for (ParsedTable parsedTable : parsedTables) {
			if (!hasSchema && qualifier.getName().equals(parsedTable.getAlias())) {
				return qualifier.getName();
			}
			if (parsedTable.getQualifiedName().equals(qualifier.getQualifiedName())
					|| (!hasSchema && parsedTable.getName().equals(qualifier.getName()))) {
				return parsedTable.getQualifiedName();
			}
		}
		parsedTables.add(qualifier);
		return qualifier.getQualifiedName();
	}

	public void visit(CaseExpression caseExpression) {
		// nothing to do
	}

	public void visit(WhenClause whenClause) {
		// nothing to do
	}

	public void visit(ExistsExpression existsExpression) {
		existsExpression.getRightExpression().accept(this);
	}

	public void visit(AllComparisonExpression allComparisonExpression) {
		allComparisonExpression.GetSubSelect().getSelectBody().accept(this);
	}

	public void visit(AnyComparisonExpression anyComparisonExpression) {
		anyComparisonExpression.GetSubSelect().getSelectBody().accept(this);
	}

	public void visit(Concat concat) {
		// nothing to do
	}

	public void visit(Matches matches) {
		// nothing to do
	}

	public void visit(BitwiseAnd bitwiseAnd) {
		// nothing to do
	}

	public void visit(BitwiseOr bitwiseOr) {
		// nothing to do
	}

	public void visit(BitwiseXor bitwiseXor) {
		// nothing to do
	}

	public void visitBinaryExpression(BinaryExpression binaryExpression) {
		binaryExpression.getLeftExpression().accept(this);
		binaryExpression.getRightExpression().accept(this);
	}

	// ItemListVisitor methods
	public void visit(ExpressionList expressionList) {
		for (Iterator<?> expressionIterator = expressionList.getExpressions().iterator(); expressionIterator.hasNext();) {
			Expression expression = (Expression) expressionIterator.next();
			expression.accept(this);
		}
	}

	// SelectItemVisitor methods
	public void visit(AllColumns allColumns) {
		ParsedColumn parsedColumn = new ParsedColumn("*","", currentColumnAlias);
		parsedColumns.add(parsedColumn);
	}

	public void visit(SelectExpressionItem selectExpressionItem) {
		currentColumnAlias = selectExpressionItem.getAlias();
		selectExpressionItem.getExpression().accept(this);
	}
}
