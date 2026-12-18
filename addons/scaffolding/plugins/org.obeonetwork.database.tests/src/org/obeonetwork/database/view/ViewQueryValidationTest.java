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
package org.obeonetwork.database.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.obeonetwork.dsl.database.Column;
import org.obeonetwork.dsl.database.DataBase;
import org.obeonetwork.dsl.database.DatabaseFactory;
import org.obeonetwork.dsl.database.Schema;
import org.obeonetwork.dsl.database.Table;
import org.obeonetwork.dsl.database.View;
import org.obeonetwork.dsl.database.design.services.DatabaseServices;

public class ViewQueryValidationTest {

    private Schema schema1;
    private Schema schema2;
    private View view;

    @Before
    public void createDatabase() {
        DataBase database = DatabaseFactory.eINSTANCE.createDataBase();
        schema1 = createSchema(database, "S1");
        schema2 = createSchema(database, "S2");
        createTable(schema1, "T", "id", "code_s1");
        view = DatabaseFactory.eINSTANCE.createView();
        view.setName("V");
        schema2.getTables().add(view);
    }

    @Test
    public void resolvesQualifiedTablesButKeepsUnqualifiedNamesLocal() {
        setQuery("SELECT * FROM S1.T");
        assertTrue(DatabaseServices.queryValidationMessage(view), DatabaseServices.isQueryValid(view));

        setQuery("SELECT * FROM T");
        assertFalse(DatabaseServices.isQueryValid(view));
        assertTrue(DatabaseServices.queryValidationMessage(view).contains("Table T doesn't exist."));

        schema1.getTables().add(view);
        setQuery("SELECT * FROM T");
        assertTrue(DatabaseServices.queryValidationMessage(view), DatabaseServices.isQueryValid(view));
    }

    @Test
    public void resolvesColumnsOfHomonymousTablesWithAliasesAndQualifiedNames() {
        createTable(schema2, "T", "id", "code_s2");
        setQuery("SELECT a.code_s1, b.code_s2 FROM S1.T a JOIN S2.T b ON a.id = b.id");
        assertTrue(DatabaseServices.queryValidationMessage(view), DatabaseServices.isQueryValid(view));

        setQuery("SELECT a.code_s2 FROM S1.T a JOIN S2.T b ON a.id = b.id");
        assertFalse(DatabaseServices.isQueryValid(view));
        assertTrue(DatabaseServices.queryValidationMessage(view).contains("Column code_s2 of table S1.T doesn't exist."));

        setQuery("SELECT S1.T.code_s1, S2.T.code_s2 FROM S1.T JOIN S2.T ON S1.T.id = S2.T.id");
        assertTrue(DatabaseServices.queryValidationMessage(view), DatabaseServices.isQueryValid(view));

        // The unqualified column only exists in S2.T. Its owner must not be
        // confused with the first table in the query, S1.T.
        setQuery("SELECT code_s2 FROM S1.T JOIN S2.T ON S1.T.id = S2.T.id");
        assertTrue(DatabaseServices.queryValidationMessage(view), DatabaseServices.isQueryValid(view));
        assertSame(view.getTables().get(1), view.getColumns().get(0).getFrom());
    }

    @Test
    public void keepsSelfJoinOccurrencesDistinct() {
        setQuery("SELECT a.id, b.code_s1 FROM S1.T a JOIN S1.T b ON a.id = b.id");
        assertTrue(DatabaseServices.queryValidationMessage(view), DatabaseServices.isQueryValid(view));
        assertSame(view.getTables().get(0), view.getColumns().get(0).getFrom());
        assertSame(view.getTables().get(1), view.getColumns().get(1).getFrom());
    }

    @Test
    public void resolvesMixedQualifiersInAQueryWithSeveralJoins() {
        createTable(schema2, "T", "id", "code_s2");
        createTable(schema1, "Adresse", "id", "ville", "code_postal");
        setQuery("""
                SELECT employe.code_s1 AS employee_code,
                       responsable.code_s1 AS manager_code,
                       distant.code_s2 AS external_code,
                       S1.Adresse.ville AS city,
                       code_postal AS postal_code
                FROM S1.T employe
                LEFT JOIN S1.T responsable ON employe.id = responsable.id
                JOIN S2.T distant ON employe.id = distant.id
                LEFT JOIN S1.Adresse ON employe.id = S1.Adresse.id
                WHERE distant.code_s2 IS NOT NULL
                  AND (S1.Adresse.code_postal = '75001' OR responsable.id IS NULL)
                ORDER BY employe.code_s1, distant.code_s2
                """);

        assertTrue(DatabaseServices.queryValidationMessage(view), DatabaseServices.isQueryValid(view));
        assertEquals(4, view.getTables().size());
        assertEquals(List.of("employee_code", "manager_code", "external_code", "city", "postal_code"),
                view.getColumns().stream().map(column -> column.getAlias()).toList());
        assertEquals(List.of(view.getTables().get(0), view.getTables().get(1), view.getTables().get(2),
                view.getTables().get(3), view.getTables().get(3)),
                view.getColumns().stream().map(column -> column.getFrom()).toList());
    }

    @Test
    public void reportsUnknownSchemasAndTables() {
        setQuery("SELECT * FROM INCONNU.T");
        assertFalse(DatabaseServices.isQueryValid(view));
        assertTrue(DatabaseServices.queryValidationMessage(view).contains("Table INCONNU.T doesn't exist."));

        setQuery("SELECT * FROM S1.TABLE_INCONNUE");
        assertFalse(DatabaseServices.isQueryValid(view));
        assertTrue(DatabaseServices.queryValidationMessage(view).contains("Table S1.TABLE_INCONNUE doesn't exist."));
    }

    private void setQuery(String sqlQuery) {
        view.setQuery(sqlQuery);
        DatabaseServices.rebuildViewContent(view);
    }

    private Schema createSchema(DataBase database, String name) {
        Schema schema = DatabaseFactory.eINSTANCE.createSchema();
        schema.setName(name);
        database.getSchemas().add(schema);
        return schema;
    }

    private void createTable(Schema schema, String name, String... columnNames) {
        Table table = DatabaseFactory.eINSTANCE.createTable();
        table.setName(name);
        schema.getTables().add(table);
        for (String columnName : columnNames) {
            Column column = DatabaseFactory.eINSTANCE.createColumn();
            column.setName(columnName);
            table.getColumns().add(column);
        }
    }
}
