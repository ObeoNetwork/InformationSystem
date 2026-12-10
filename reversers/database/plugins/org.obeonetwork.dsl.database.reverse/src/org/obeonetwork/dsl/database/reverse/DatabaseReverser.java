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
package org.obeonetwork.dsl.database.reverse;

import java.sql.SQLException;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.MultiStatus;
import org.eclipse.core.runtime.Status;
import org.obeonetwork.dsl.database.DataBase;
import org.obeonetwork.dsl.database.reverse.decoders.DataBaseBuilder;
import org.obeonetwork.dsl.database.reverse.factories.DataBaseBuilderFactory;
import org.obeonetwork.dsl.database.reverse.source.DataSource;
import org.obeonetwork.dsl.database.reverse.utils.JdbcUtils;
import org.obeonetwork.dsl.database.reverse.utils.ProgressListener;
import org.obeonetwork.dsl.database.reverse.utils.Queries;

public class DatabaseReverser {
	
	/**
	 * Builds a database model from JDBC metadata and collects reverse diagnostics.
	 * Errors do not discard a model that has already been created. The returned
	 * model may therefore be incomplete, or null if its creation failed.
	 * Callers must inspect the status before reporting success. This method does
	 * not save the model or log the collected diagnostics.
	 *
	 * @param source the database connection and schema to reverse
	 * @param queries the resolver for tables and other referenced database elements
	 * @param progressListener receives progress updates, or null when none are needed
	 * @return the possibly partial model and its diagnostics, with a non-null status
	 */
	public static DatabaseReverseResult reverse(DataSource source, Queries queries, ProgressListener progressListener) {
		DatabaseReverseResult result = doReverse(source, queries, progressListener);
		if (progressListener != null) {
			progressListener.end(result.status().isOK() ? "Database built successfully." : "Database reverse finished with errors or warnings.");
		}
		return result;
	}

	private static DatabaseReverseResult doReverse(DataSource source, Queries queries, ProgressListener progressListener) {
		DataBaseBuilderFactory factory = new DataBaseBuilderFactory(source);
		DataBaseBuilder builder = null;
		MultiStatus status = new MultiStatus(DatabaseReverserPlugin.PLUGIN_ID, 0, "Database reverse diagnostics", null);
		try {
			builder = factory.createDataBaseBuilder(queries, progressListener);
			builder.buildTables();
			builder.buildForeignKeys();
			builder.post();
		} catch (SQLException | RuntimeException ex) {
			status.add(new Status(IStatus.ERROR, DatabaseReverserPlugin.PLUGIN_ID, "Error while importing database", ex));
		} finally {
			if (builder != null) {
				status.merge(builder.getStatus());
				JdbcUtils.closeConnection(builder.getConnection());
			}
		}
		return new DatabaseReverseResult(builder == null ? null : builder.getDataBase(), status);
	}

	/**
	 * @param database the constructed model, possibly incomplete, or null if unavailable
	 * @param status the non-null status containing the collected reverse diagnostics
	 */
	public record DatabaseReverseResult(DataBase database, IStatus status) {
	}
}
