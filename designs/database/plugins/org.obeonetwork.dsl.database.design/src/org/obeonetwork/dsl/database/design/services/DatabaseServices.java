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
package org.obeonetwork.dsl.database.design.services;

import static java.util.stream.Collectors.toList;
import static org.obeonetwork.dsl.typeslibrary.util.TypesLibraryUtil.LOGICAL_PATHMAP;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature.Setting;
import org.eclipse.emf.ecore.util.ECrossReferenceAdapter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.sirius.business.api.helper.SiriusUtil;
import org.eclipse.sirius.business.api.session.Session;
import org.eclipse.sirius.diagram.AbstractDNode;
import org.eclipse.sirius.diagram.DDiagram;
import org.eclipse.sirius.diagram.DDiagramElement;
import org.eclipse.sirius.diagram.DSemanticDiagram;
import org.eclipse.sirius.diagram.ui.tools.api.editor.DDiagramEditor;
import org.eclipse.sirius.viewpoint.DAnalysis;
import org.eclipse.sirius.viewpoint.DSemanticDecorator;
import org.eclipse.sirius.viewpoint.description.DAnnotation;
import org.eclipse.sirius.viewpoint.description.DescriptionFactory;
import org.obeonetwork.dsl.database.AbstractTable;
import org.obeonetwork.dsl.database.Column;
import org.obeonetwork.dsl.database.DataBase;
import org.obeonetwork.dsl.database.DatabaseElement;
import org.obeonetwork.dsl.database.DatabaseFactory;
import org.obeonetwork.dsl.database.DatabasePackage;
import org.obeonetwork.dsl.database.ForeignKey;
import org.obeonetwork.dsl.database.ForeignKeyElement;
import org.obeonetwork.dsl.database.Index;
import org.obeonetwork.dsl.database.IndexElement;
import org.obeonetwork.dsl.database.NamedElement;
import org.obeonetwork.dsl.database.Sequence;
import org.obeonetwork.dsl.database.Schema;
import org.obeonetwork.dsl.database.Table;
import org.obeonetwork.dsl.database.TableContainer;
import org.obeonetwork.dsl.database.View;
import org.obeonetwork.dsl.database.ViewColumn;
import org.obeonetwork.dsl.database.ViewElement;
import org.obeonetwork.dsl.database.ViewTable;
import org.obeonetwork.dsl.database.spec.ViewSpec;
import org.obeonetwork.dsl.database.util.DatabaseSwitch;
import org.obeonetwork.dsl.database.view.parser.ParsedColumn;
import org.obeonetwork.dsl.database.view.parser.ParsedTable;
import org.obeonetwork.dsl.database.view.parser.ViewQueryParser;
import org.obeonetwork.dsl.technicalid.util.CopierUtils;
import org.obeonetwork.dsl.typeslibrary.Type;
import org.obeonetwork.dsl.typeslibrary.TypeInstance;
import org.obeonetwork.dsl.typeslibrary.TypesLibrary;
import org.obeonetwork.utils.common.EObjectUtils;
import org.obeonetwork.utils.common.StringUtils;
import org.obeonetwork.utils.common.ui.services.EclipseUtils;
import org.obeonetwork.utils.common.ui.services.SiriusUIUtils;

public class DatabaseServices {
	
	/**
	 * {@link DAnnotation} key used to store the non referenced external tables in the {@link DAnalysis}
	 */
	private static final String NON_REFERENCED_EXTERNAL_TABLES_KEY = "NonReferencedExternalTables";
	
	/**
	 * Return ForeignKeys from tables.
	 * @param tableContainer
	 * @return foreignKeys
	 */
	public static List<ForeignKey> getForeignKeys(TableContainer tableContainer, DSemanticDiagram diagram){
		List<ForeignKey> foreignKeys = new ArrayList<ForeignKey>();
		List<AbstractTable> tables = tableContainer.getTables();
		for (AbstractTable abstractTable : tables) {
			if(abstractTable instanceof Table){
			 foreignKeys.addAll(((Table)abstractTable).getForeignKeys());
			}
		}
		
		// Foreign keys from external tables on diagram
		for (DDiagramElement diagramElement : diagram.getDiagramElements()) {
			EObject semanticElt = diagramElement.getTarget();
			if (semanticElt instanceof Table) {
				foreignKeys.addAll(((Table)semanticElt).getForeignKeys());
			}
		}
		
		return foreignKeys;
	}
	
	
	public static ForeignKey createForeignKey(Table source, Table target) {
		ForeignKey fk = DatabaseFactory.eINSTANCE.createForeignKey();
		source.getForeignKeys().add(fk);
		
		setForeignKeyTarget(fk, target);
		return fk;
	}


	public static ForeignKey setForeignKeyTarget(ForeignKey fk, Table target) {
		fk.setTarget(target);
		Table source = fk.getSourceTable();
		if (target.getPrimaryKey() != null) {
			for (Column pkColumn : target.getPrimaryKey().getColumns()) {
				Column fkColumn = getOrCreateColumn(source, pkColumn);
				if (pkColumn != null && fkColumn != null) {
					ForeignKeyElement fke = DatabaseFactory.eINSTANCE.createForeignKeyElement();
					fke.setPkColumn(pkColumn);
					fke.setFkColumn(fkColumn);
					fk.getElements().add(fke);
				}
			}
		}
		return fk;
	}
	
	/**
	 * Pastes the given {@code copiedTable} into the specified {@code tableContainer}.
	 * <p>
	 * If the copied table
	 * originates from a different database vendor than the target container,
	 * additional cleanup is applied to the {@code copiedTable} (which is modified in place):
	 * <ul>
	 * <li>Column native types are unset</li>
	 * <li>Foreign keys are removed</li>
	 * <li>Columns involved in foreign keys are deleted</li>
	 * <li>Indexes involving columns that participate in foreign keys are deleted</li>
	 * </ul>
	 * </p>
	 *
	 * @param tableContainer the target container in which the table will be pasted
	 * @param copiedTable    the table to paste (may be modified in-place)
	 */
	public static void pasteTableToTableContainer(TableContainer tableContainer, Table copiedTable) {
		databaseGenericPaste(tableContainer, copiedTable);
		if (isTableFromOtherDatabaseType(copiedTable,  tableContainer)) {
			
			// Clean columns types
			for (Column column : (copiedTable).getColumns()) {
				((TypeInstance) column.getType()).setNativeType(null);
			}
			
			// Get the columns involved in foreign keys
			List<Column> fkColumns = copiedTable.getForeignKeys().stream()
			.map(ForeignKey::getElements).flatMap(List::stream)
			.map(ForeignKeyElement::getFkColumn).toList();
			
			// Get the indexes involving columns involved in foreign keys
			List<Index> indexesToDelete = copiedTable.getIndexes().stream()
			.filter(index -> {
				List<Column> indexColumns = new ArrayList<>(index.getElements().stream().map(IndexElement::getColumn).toList());
				indexColumns.retainAll(fkColumns);
				return !indexColumns.isEmpty();
			}).toList();
			
			// Delete the indexes
			copiedTable.getIndexes().removeAll(indexesToDelete);
			
			// Delete the foreign keys
			copiedTable.getForeignKeys().clear();
			
			// Delete the foreign keys columns
			EcoreUtil.deleteAll(fkColumns, true);
			
		}
	}

	/**
	 * Add copiedElement into the first compatible containment feature of container.
	 * 
	 * @param container
	 * @param copiedElement
	 */
	private static void databaseGenericPaste(DatabaseElement container, DatabaseElement copiedElement) {
		EReference containementRef = container.eClass().getEAllStructuralFeatures().stream()
				.filter(EReference.class::isInstance)
				.map(EReference.class::cast)
				.filter(eref -> eref.isContainment() && eref.isMany())
				.filter(eref -> copiedElement.eClass().getEAllSuperTypes().contains(eref.getEReferenceType()) || copiedElement.eClass().equals(eref.getEReferenceType()))
				.findFirst().get();
		@SuppressWarnings("unchecked")
		EList<EObject> containmentList =((EList<EObject>) container.eGet(containementRef));
		containmentList.add(copiedElement);
	}
	
	/**
	 * Copy column from table to table and clean type of column if it come from
	 * different diagram type
	 * 
	 * @param table
	 * @param copiedColumn
	 */
	public static void pasteColumnToTable(Table table, Column copiedColumn) {
		databaseGenericPaste(table, copiedColumn);
		if (isColumnFromOtherDatabaseType(copiedColumn, table)) {
				((TypeInstance) copiedColumn.getType()).setNativeType(null);
		}
	}
	
	private static Column getOrCreateColumn(Table table, Column referenceColumn) {
		
		// Check if a column with the same name already exists
		if (referenceColumn.getName() != null) {
			for (Column column : table.getColumns()) {
				if (referenceColumn.getName().equalsIgnoreCase(column.getName())) {
					return column;
				}
			}
		}
		
			// No column found, we have to create a new one
		Column newColumn = DatabaseFactory.eINSTANCE.createColumn();
		table.getColumns().add(newColumn);
		newColumn.setName(referenceColumn.getName());
		newColumn.setType(CopierUtils.copy(referenceColumn.getType()));
		return newColumn;
	}
	
	/**
	 * Retrieve all non referenced external tables excluding those already displayed on the diagram
	 * @param context the Table Container
	 * @param diagram DSemanticDiagram diagram used to check for already displayed tables
	 * @return List of tables
	 */
	public static List<Table> allSelectableExternalTables (TableContainer context, DSemanticDiagram diagram){
		// Retrieve all non Referenced External Tables
				List<Table> allNonReferencedExternalTables = allNonReferencedExternalTables(context);
				List<Table> tablesInDiagram = new ArrayList<Table>();
				// Retrieve all AbstracteDNode contained in diagram.
				List<EObject> allDNodes = EcoreServices.eAllContents(diagram, AbstractDNode.class);
				for (EObject node : allDNodes){
					// Retrieve all tables contained in AbstractDNode
					if (((AbstractDNode)node).getTarget() instanceof Table){				
						tablesInDiagram.add((Table)((AbstractDNode)node).getTarget());
					}
				}
				// Remove all tables contained in AbstractDNode present in allNonReferencedExternalTables
				allNonReferencedExternalTables.removeAll(tablesInDiagram);
				return allNonReferencedExternalTables;
	}
	
	/**
	 * Retrieve all non referenced external tables excluding those already displayed on the diagram and those who don't match the corresponding database type
	 * @param context the Table Container
	 * @param diagram DSemanticDiagram diagram used to check for already displayed tables and database type
	 * @return List of tables
	 */
	public static List<Table> allMatchingExternalTables(TableContainer context, DSemanticDiagram diagram) {
		// Retrieve all non Referenced External Tables
		final List<Table> allSelectableExternalTables = allSelectableExternalTables(context, diagram);
		// Get the used lib type from the container database
		final Set<URI> usedLibSetInDatabase = EObjectUtils.getContainerOrSelf(diagram.getTarget(), DataBase.class)
				.getUsedLibraries().stream().map(lib -> lib.eResource().getURI()).collect(Collectors.toSet());

		// Filter based on database type
		final List<Table> allMatchingExternalTables = allSelectableExternalTables.stream()
				.filter(table -> EObjectUtils.getContainerOrSelf(table, DataBase.class).getUsedLibraries().stream()
						.map(lib -> lib.eResource().getURI())
							.anyMatch(libKind -> usedLibSetInDatabase.contains(libKind)))
				.toList();

		return allMatchingExternalTables;
	}

	/**
	 * Retrieve all Non referenced External Tables.
	 * @param context the Table Container 
	 * @return list of Tables
	 */
	public static List<Table> allNonReferencedExternalTables(TableContainer context) {
		// Retrieve all external Tables
		List<Table> allExternalTables = allExternalTables(context);
		// Remove all referenced Tables present in all Externals Tables
		allExternalTables.removeAll(allReferencedTables(context));
		return allExternalTables;
	}
	
	/**
	 * Retrieve all referenced External Tables.
	 * @param context the Table Container 
	 * @return list of Tables
	 */
	public static List<Table> allReferencedExternalTables(TableContainer context) {
		// Retrieve all external Tables
		List<Table> allReferencedTables = allReferencedTables(context);
		// Remove all referenced Tables present in all Externals Tables
		allReferencedTables.removeAll(context.getTables());
		return allReferencedTables;
	}

	/**
	 * Retrieve all External Tables.
	 * @param context the Table Container 
	 * @return list of Tables
	 */
	public static List<Table> allExternalTables(TableContainer context) {
		// Retrieve all Tables
		List<Table> allTables = allTables(context);
		// Remove all tables from DataBase present in all tables
		allTables.removeAll(context.getTables());
		return allTables;
	}

	/**
	 * Retrieve all referenced Tables.
	 * @param context the Table Container 
	 * @return list of Tables
	 */
	public static List<Table> allReferencedTables(TableContainer context) {
		// Retrieve all tables
		List<AbstractTable> abstractTables = context.getTables();
		List<Table> tables = new ArrayList<Table>();
		List<Table> tablesFKtarget = new ArrayList<Table>();
		// Retrieve all tables instance of Table
		for (AbstractTable abstractTable : abstractTables) {
			if (abstractTable instanceof Table) {
				tables.add((Table) abstractTable);
			}
		}
		// Retrieve all foreigns keys for the tables
		for (Table table : tables) {
			for (ForeignKey fk : table.getForeignKeys()) {
				if (!tablesFKtarget.contains(fk.getTarget())) {
					// retrieve all table from target of foreigns keys
					tablesFKtarget.add(fk.getTarget());
				}
			}
		}
		
		Set<Table> allReferencedTables = new HashSet<Table>();		
		// Remove duplicates
		allReferencedTables.addAll(tablesFKtarget);
		return new ArrayList<Table>(allReferencedTables);

	}

	/**
	 * Retrieve all Tables.
	 * @param context the Table Container 
	 * @return list of Tables
	 */
	public static List<Table> allTables(TableContainer context) {
		EcoreServices ecoreServices = new EcoreServices();
		// Retrieve all roots from context
		Collection<EObject> allRoots = ecoreServices.allRoots(context);
		List<Table> tables = new ArrayList<Table>();
		// Retrieve all Tables contained in all roots
		for (EObject object : allRoots) {
			List<Table> allContainedTables = new ArrayList<Table>();
			for (EObject obj : EcoreServices.eAllContents(object, Table.class)) {
				allContainedTables.add((Table) obj);
			}
			tables.addAll(allContainedTables);
		}
		return tables;
	}

	/**
	 * Retrieve a container if Sequences are available.
	 * @param context the Table Container 
	 * @return list of Table Container 
	 */
	public static List<Sequence> allSequencesList(TableContainer tableContainer){
		List<Sequence> list = new ArrayList<Sequence>(tableContainer.getSequences());
		Collections.sort(list, new Comparator<Sequence>() {
			@Override
			public int compare(Sequence s1, Sequence s2) {
				if (s2 == null) {
					return -1;
				} else if (s1 == null) {
					return 1;
				} else {
					return String.CASE_INSENSITIVE_ORDER.compare(s1.getName(), s2.getName());
				}
			}
		});
		return list;
	}

	/**
	 * Return a table container if it contains sequences
	 * @param tableContainer
	 * @return
	 */
	public static TableContainer tableContainerWithSequences(TableContainer tableContainer){
		if (!tableContainer.getSequences().isEmpty()) {
			return tableContainer;
		} else {
			return null;
		}
	}

	
	/**
	 * Is valid selected diagram element for sequence creation.
	 * 
	 * @param object semantic element
	 * @param elementView element mapping
	 * @return true if element is a TableContainer and correspond to the diagram semantic element
	 */
	public static boolean sequenceCreationPreCondition(EObject element, DDiagramElement elementView){
		DDiagram diagram = elementView.getParentDiagram();
		// Check if element select for creation is the diagram semantic element
		// to avoid to create  Sequence in schema in datatbase diagram
		if (element instanceof TableContainer && ((DSemanticDecorator)diagram).getTarget().equals(element)){
			return true;
		}
		return false;
	}

	/**
	 * Is valid selected diagram for sequence creation.
	 * 
	 * @param object semantic element
	 * @param elementView element mapping diagram
	 * @return true if diagram semantic element is a TableContainer
	 */
	public static boolean sequenceCreationPreCondition(EObject element, DDiagram elementView){
		if (element instanceof TableContainer){
			return true;
		}
		return false;
	}

	/**
	 * Get all views.
	 * @param tableContainer
	 * @return list of views or empty list.
	 */
	public static List<View> getViews(TableContainer tableContainer){
		List<AbstractTable> tables = tableContainer.getTables();
		List<View> result = new ArrayList<View>();
		
		for(AbstractTable table : tables){
			if (table instanceof View){
				initializeViewContent((View)table);
				result.add((View)table);
			}
		}
		return result;
	}

	/**
	 * Initialize the content of a view.
	 * 
	 * Tables and Columns are transient and not saved. 
	 * They need to be be computed at the opening of the diagram.
	 * @param view to initialize.
	 */
	private static void initializeViewContent(View view) {
		/* The tables and the columns references are transient. 
		 * Initializing the transient reference is a workaround 
		 * to avoid some diagram refresh problems.
		 * The initializing need to be done only one time.
		 */
		ViewSpec viewSpec = (ViewSpec) view;
		if (!viewSpec.initialized) {
			updateViewContent(view);
			
			// The initialization was done update boolean.
			viewSpec.initialized = true;
		}
	}
	
	/**
	 * Rebuilds the transient tables and columns from the SQL query, then refreshes
	 * validation in open diagrams displaying the view. Tables are attached before
	 * columns so source-table inference can use the view's containment context.
	 *
	 * @return the supplied view
	 */
	public static View updateViewContent(View view) {
		rebuildViewContent(view);
		validateOpenDiagramsShowingView(view);
		return view;
	}

	/**
	 * Rebuilds the transient tables and columns from the SQL query without
	 * refreshing diagram validation. The caller owns the write command when the
	 * view belongs to a transactional editing domain.
	 *
	 * @return the supplied view
	 */
	public static View rebuildViewContent(View view) {
		// Clear view content
		if (view.getColumns() != null) {
			view.getColumns().clear();
		}
		if (view.getTables() != null) {
			view.getTables().clear();
		}

		// Parse new query
		String sqlQuery = Optional.ofNullable(view.getQuery()).orElse("");
		ViewQueryParser queryParser = ViewQueryParser.parse(sqlQuery);

		rebuildViewTables(view, queryParser.getTables());
		rebuildViewColumns(view, queryParser.getColumns());

		return view;
	}

	private static void rebuildViewTables(View view, List<ParsedTable> parsedTables) {
		if (parsedTables != null) {
			for (ParsedTable parsedTable : parsedTables) {
				ViewTable viewTable = DatabaseFactory.eINSTANCE.createViewTable();
				viewTable.setName(parsedTable.getQualifiedName());
				viewTable.setAlias(parsedTable.getAlias());
				view.getTables().add(viewTable);
			}
		}
	}

	private static void rebuildViewColumns(View view, List<ParsedColumn> parsedColumns) {
		if (parsedColumns != null) {
			for (ParsedColumn parsedColumn : parsedColumns) {
				ViewColumn viewColumn = DatabaseFactory.eINSTANCE.createViewColumn();
				viewColumn.setName(parsedColumn.getName());
				viewColumn.setAlias(parsedColumn.getAlias());
				view.getColumns().add(viewColumn);

				associateViewColumnWithTable(view, viewColumn, parsedColumn);
			}
		}
	}

	/**
	 * Uses an explicit table name or alias when present. Otherwise, infers the
	 * source table from the first matching column in the view's table order.
	 */
	private static void associateViewColumnWithTable(View view, ViewColumn viewColumn, ParsedColumn parsedColumn) {
		if (!StringUtils.isNullOrWhite(parsedColumn.getTableQualifier())) {
			Optional<ViewTable> matchingViewTable = view.getTables().stream()
					.filter(candidateViewTable -> parsedColumn.getTableQualifier().equalsIgnoreCase(candidateViewTable.getName()) ||
							parsedColumn.getTableQualifier().equalsIgnoreCase(candidateViewTable.getAlias()))
					.findFirst();
			if (matchingViewTable.isPresent()) {
				viewColumn.setFrom(matchingViewTable.get());
			}
		} else {
			ViewTable sourceViewTable = inferSourceViewTable(viewColumn);
			if (sourceViewTable != null) {
				viewColumn.setFrom(sourceViewTable);
			}
		}
	}

	/**
	 * Resolves the column against the candidate tables and returns the first view
	 * table resolving to its owner. Comparing model objects keeps homonymous
	 * tables from different schemas distinct. Ambiguous columns retain the first match.
	 */
	private static ViewTable inferSourceViewTable(ViewColumn viewColumn) {

		View view = EObjectUtils.getContainer(viewColumn, View.class);

		// Restrict the search to the known source, or keep the view's table order.
		List<ViewTable> candidateViewTables = new ArrayList<>();

		if (viewColumn.getFrom() != null) {
			candidateViewTables.add(viewColumn.getFrom());
		} else {
			candidateViewTables.addAll(view.getTables());
		}

		Column resolvedColumn = candidateViewTables.stream()
				.map(DatabaseServices::resolveViewTable)
				.filter(Objects::nonNull)
				.flatMap(resolvedTable -> resolvedTable.getColumns().stream())
				.filter(candidateColumn -> viewColumn.getName().equalsIgnoreCase(candidateColumn.getName()))
				.findFirst().orElse(null);

		// Map the resolved column owner back to the transient table of the view.
		if (resolvedColumn != null) {
			Table owningTable = resolvedColumn.getOwner();
			return view.getTables().stream()
					.filter(candidateViewTable -> resolveViewTable(candidateViewTable) == owningTable).findFirst().orElse(null);
		}

		return null;
	}

	/** Refreshes validation markers in each open diagram displaying the view. */
	private static void validateOpenDiagramsShowingView(View view) {
		List<DDiagramEditor> openEditorsShowingView = EclipseUtils.getOpenDDiagramEditors().stream()
				.filter(editor -> editor.getRepresentation().getOwnedRepresentationElements()
						.stream().flatMap(diagramElement -> diagramElement.getSemanticElements().stream())
						.anyMatch(semanticElement -> semanticElement == view))
				.collect(toList());

		for (DDiagramEditor editor : openEditorsShowingView) {
			SiriusUIUtils.validateDDiagramEditor(editor);
		}
	}

	public static boolean isMldElement(AbstractTable element) {
		DataBase dataBase = EObjectUtils.getContainerOrSelf(element, DataBase.class);
		boolean isMldElement = dataBase.getUsedLibraries().stream()
				.map(lib -> lib.eResource().getURI())
				.anyMatch(uri -> LOGICAL_PATHMAP.equals(uri.toString()));
		return isMldElement;
	}	
	
	public static List<ViewElement> getViewElementsOrderedForDatabaseDiagram(View view) {
		List<ViewElement> viewElements = new ArrayList<>();
		
		view.getColumns().stream()
			.filter(c -> c.getFrom() == null)
			.forEach(c -> viewElements.add(c));
		
		for(ViewTable viewTable : view.getTables()) {
			viewElements.add(viewTable);
			view.getColumns().stream()
				.filter(c -> c.getFrom() == viewTable)
				.forEach(c -> viewElements.add(c));
		}
		
		return viewElements;
	}
	
	/**
	 * Resolves an unqualified name in the view's table container, or a qualified
	 * SCHEMA.TABLE name among the schemas of the same database. Unknown schemas
	 * and tables return null, leaving validation responsible for the warning.
	 */
	private static Table resolveViewTable(ViewTable viewTable) {
		TableContainer tableContainer = EObjectUtils.getContainer(viewTable, TableContainer.class);
		String tableName = viewTable.getName();
		if (!tableName.contains(".")) {
			return tableContainer.getTables().stream()
					.filter(Table.class::isInstance).map(Table.class::cast)
					.filter(table -> tableName.equalsIgnoreCase(table.getName()))
					.findFirst().orElse(null);
		}

		DataBase database = EObjectUtils.getContainerOrSelf(tableContainer, DataBase.class);
		if (database == null) {
			return null;
		}
		for (Schema schema : database.getSchemas()) {
			Optional<Table> matchingTable = schema.getTables().stream()
					.filter(Table.class::isInstance).map(Table.class::cast)
					.filter(table -> tableName.equalsIgnoreCase(schema.getName() + "." + table.getName()))
					.findFirst();
			if (matchingTable.isPresent()) {
				return matchingTable.get();
			}
		}
		return null;
	}

	private static Column resolveViewColumn(ViewColumn viewColumn) {
		if(viewColumn.getFrom() == null) {
			return null;
 		}
 		
		Table table = resolveViewTable(viewColumn.getFrom());
		if(table == null) {
			return null;
		}
 		
		return table.getColumns().stream()
				.filter(c -> viewColumn.getName().equalsIgnoreCase(c.getName()))
				.findFirst().orElse(null);
	}

	public static boolean isQueryValid(View view) {
		
		if(view.getTables().stream().anyMatch(t -> resolveViewTable(t) == null)) {
			return false;
		}
		
		if(view.getColumns().stream().anyMatch(c -> !c.getName().equals("*") && c.getFrom() == null)) {
			return false;
		}
		
		if(view.getColumns().stream().anyMatch(c -> !c.getName().equals("*") && resolveViewColumn(c) == null)) {
			return false;
		}
		
		return true;
	}
	
	/**
	 * @param table
	 * @param container
	 * @return <code>true</code> if table comes from a different database type than the given container,
	 *  <code>false </code> by default if table's column doesn't contain enough information.
	 */
	private static boolean isTableFromOtherDatabaseType(Table table, NamedElement container) {
		if(!table.getColumns().isEmpty()) {
			Column column = table.getColumns().get(0);
			return isColumnFromOtherDatabaseType(column, container);
		}
		return false;
	}

	/**
	 * @param container
	 * @param column
	 * @return <code>true</code> if column comes from a different database type than the given container,
	 *  <code>false</code> by default if column doesn't contain enough information.
	 */
	private static boolean isColumnFromOtherDatabaseType(Column column, NamedElement container) {
		Type columnType = column.getType();
		if (columnType instanceof TypeInstance typeInstance) {
			DataBase dataBase = EObjectUtils.getContainerOrSelf(container, DataBase.class);
			return !dataBase.getUsedLibraries().contains(EObjectUtils.getContainerOrSelf(typeInstance.getNativeType(), TypesLibrary.class));
		}
		return false;
	}

	public static String queryValidationMessage(View view) {
		StringBuilder message = new StringBuilder();
		
		List<ViewTable> tablesNotFound = view.getTables().stream()
				.filter(t -> resolveViewTable(t) == null)
				.collect(toList());
		tablesNotFound.forEach(t -> message.append(String.format("Table %s doesn't exist.\n", t.getName())));

		List<ViewColumn> columnsFromNoTable = view.getColumns().stream()
				.filter(c -> !c.getName().equals("*") && c.getFrom() == null)
				.collect(toList());
		columnsFromNoTable.forEach(c -> message.append(String.format("Column %s is from no existing table.\n", c.getName())));

		view.getColumns().stream()
		.filter(c -> !c.getName().equals("*")
				&& !columnsFromNoTable.contains(c)
				&& !tablesNotFound.contains(c.getFrom())
				&& resolveViewColumn(c) == null)
		.forEach(c -> message.append(String.format("Column %s of table %s doesn't exist.\n", c.getName(), c.getFrom().getName())));

		if(message.length() > 0) {
			message.deleteCharAt(message.length() - 1);
		}
		
		return message.toString();
	}

	public static void deleteDatabaseElement(EObject databaseElement) {
		new DatabaseSwitch<Boolean>() {

			@Override
			public Boolean caseTable(Table table) {
				Session session = Session.of(table).get();
				ECrossReferenceAdapter crossReferencer = session.getSemanticCrossReferencer();
				Collection<Setting> inverseReferences = crossReferencer.getInverseReferences(table, true);
				for (Setting setting : inverseReferences) {
					if (DatabasePackage.Literals.FOREIGN_KEY__TARGET == setting.getEStructuralFeature()) {
						SiriusUtil.delete(setting.getEObject());
					}
				}
				SiriusUtil.delete(table);
				return true;
			}

			@Override
			public Boolean caseColumn(Column column) {
				Session session = Session.of(column).get();
				ECrossReferenceAdapter crossReferencer = session.getSemanticCrossReferencer();
				Collection<Setting> inverseReferences = crossReferencer.getInverseReferences(column, true);
				for (Setting setting : inverseReferences) {
					if (DatabasePackage.Literals.INDEX_ELEMENT__COLUMN == setting.getEStructuralFeature() || 
							DatabasePackage.Literals.FOREIGN_KEY_ELEMENT__FK_COLUMN == setting.getEStructuralFeature() ||
							DatabasePackage.Literals.FOREIGN_KEY_ELEMENT__PK_COLUMN == setting.getEStructuralFeature()) {
						SiriusUtil.delete(setting.getEObject());
					}
				}
				SiriusUtil.delete(column);
				return true;
			}

			@Override
			public Boolean defaultCase(EObject object) {
				SiriusUtil.delete(object);
				return true;
			}
			
		}.doSwitch(databaseElement);
	}
	
	public static Table addNonReferencedTableToDiagram(DSemanticDiagram diagram, Table table) {
		
		DAnnotation annotation = diagram.getDAnnotation(NON_REFERENCED_EXTERNAL_TABLES_KEY);
		if(annotation == null) {
			annotation = DescriptionFactory.eINSTANCE.createDAnnotation();
			annotation.setSource(NON_REFERENCED_EXTERNAL_TABLES_KEY);
			diagram.getEAnnotations().add(annotation);
		}
		
		if(!annotation.getReferences().contains(table)) {
			annotation.getReferences().add(table);
		}
		
		return table;
	}
	
	public static Table removeNonReferencedTableFromDiagram(DSemanticDiagram diagram, Table table) {
		
		DAnnotation annotation = diagram.getDAnnotation(NON_REFERENCED_EXTERNAL_TABLES_KEY);
		if(annotation != null) {
			annotation.getReferences().remove(table);
		}
		
		return table;
	}
	
	public static List<Table> getNonReferencedTablesFromDiagram(DSemanticDiagram diagram) {
		
		DAnnotation annotation = diagram.getDAnnotation(NON_REFERENCED_EXTERNAL_TABLES_KEY);
		if(annotation != null) {
			return annotation.getReferences().stream().filter(Table.class::isInstance).map(Table.class::cast).toList();
		}
		
		return Collections.emptyList();
	}
	
	public static DSemanticDiagram removeAllReferencedTablesFromDiagram(DSemanticDiagram diagram) {

		TableContainer tableContainer = (TableContainer) diagram.getTarget();
		List<Table> referencedTables = allReferencedExternalTables(tableContainer);
		DAnnotation annotation = diagram.getDAnnotation(NON_REFERENCED_EXTERNAL_TABLES_KEY);
		if(annotation != null) {
			annotation.getReferences().removeAll(referencedTables);
		}
		
		return diagram;
	}
	
}
