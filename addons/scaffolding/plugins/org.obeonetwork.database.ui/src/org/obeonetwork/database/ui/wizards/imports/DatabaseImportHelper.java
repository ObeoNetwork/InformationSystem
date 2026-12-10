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
package org.obeonetwork.database.ui.wizards.imports;

import java.util.Collection;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.jface.dialogs.ErrorDialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.ui.PlatformUI;
import org.obeonetwork.database.ui.Activator;
import org.obeonetwork.dsl.database.DataBase;
import org.obeonetwork.dsl.database.reverse.source.DataSource;
import org.obeonetwork.dsl.database.reverse.utils.MultiDataBaseQueries;

public class DatabaseImportHelper {

	/**
	 * Imports and saves a model, then displays its diagnostics.
	 *
	 * @return whether the model was saved, even if the import reported errors
	 */
	public static boolean importDatabaseIntoModel(DatabaseInfos databaseInfos, String modelFilename, Collection<IFile> referencedFiles) {
		DataSource dataSource = databaseInfos.getDataSource();
		
		// Resolve external dependencies, such as tables in another schema.
		MultiDataBaseQueries queries = new MultiDataBaseQueries();
		for (IFile referencedFile : referencedFiles) {
			registerReferencedDatabase(queries, referencedFile);
		}
		
		ImportRunnable importOperation = new ImportRunnable(dataSource, modelFilename, queries);
		
		try {
			PlatformUI.getWorkbench().getProgressService().run(true, false, importOperation);
		} catch (Exception e) {
			Activator.getDefault().getLog().log(new Status(IStatus.ERROR, Activator.PLUGIN_ID, "Error while importing database", e));
			MessageDialog.openError(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell(),
									"Error occured while importing database",
									"An error occured while importing the database. See Error Log view for more details.");
			return false;
		}
		
		showImportResult(importOperation.getStatus(), importOperation.isModelSaved(), modelFilename);
		return importOperation.isModelSaved();
	}

	/** Reports diagnostics without treating a saved partial model as a complete import. */
	private static void showImportResult(IStatus status, boolean modelSaved, String modelFilename) {
		if (!status.isOK()) {
			Activator.getDefault().getLog().log(status);
			String message = modelSaved
					? "The database was imported with errors or warnings. The model may be incomplete.\n"
							+ "The model file '" + modelFilename + "' has been saved. See the details below."
					: "The database could not be imported and saved. See the details below.";
			ErrorDialog.openError(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell(),
					"Database import", message, status);
		} else if (modelSaved) {
			MessageDialog.openInformation(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell(),
					"Database imported", "The database has been imported.\nThe model file '" + modelFilename + "' has been created.");
		}
	}

	private static void registerReferencedDatabase(MultiDataBaseQueries queries, IFile referencedFile) {
		URI uri = URI.createPlatformResourceURI(referencedFile.getFullPath().toString(), true);
		ResourceSet set = new ResourceSetImpl();
		Resource resource = set.getResource(uri, true);
		for (EObject root : resource.getContents()) {
			if (root instanceof DataBase database) {
				queries.registerDatabase(database);
			}
		}
	}
}
