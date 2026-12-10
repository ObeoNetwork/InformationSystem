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

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;

import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.MultiStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.ui.actions.WorkspaceModifyOperation;
import org.obeonetwork.database.ui.Activator;
import org.obeonetwork.dsl.database.DataBase;
import org.obeonetwork.dsl.database.reverse.DatabaseReverser;
import org.obeonetwork.dsl.database.reverse.DatabaseReverser.DatabaseReverseResult;
import org.obeonetwork.dsl.database.reverse.source.DataSource;
import org.obeonetwork.dsl.database.reverse.utils.ProgressListener;
import org.obeonetwork.dsl.database.reverse.utils.Queries;
import org.obeonetwork.dsl.database.util.DatabaseResourceImpl;

public class ImportRunnable extends WorkspaceModifyOperation {
	private boolean modelSaved = false;
	private final MultiStatus status = new MultiStatus(Activator.PLUGIN_ID, 0, "Database import diagnostics", null);
	private final DataSource dataSource;
	private final String modelFilename;
	private final Queries queries;
	
	public ImportRunnable(DataSource dataSource, String modelFilename, Queries queries) {
		this.dataSource = dataSource;
		this.modelFilename = modelFilename;
		this.queries = queries;
	}
	
	@Override
	protected void execute(final IProgressMonitor monitor) throws CoreException, InvocationTargetException, InterruptedException {
		ProgressListener progressListener = createProgressListener(monitor);

		DatabaseReverseResult reverseResult = DatabaseReverser.reverse(dataSource, queries, progressListener);
		status.merge(reverseResult.status());
		DataBase database = reverseResult.database();

		if (database != null) {
			saveImportedModel(database, monitor);
		} else {
			status.add(new Status(IStatus.ERROR, Activator.PLUGIN_ID, "Error while importing database : No database found."));
		}
		monitor.done();
	}

	/** Adapts reverse progress to the monitor, reserving one step for model saving. */
	private ProgressListener createProgressListener(IProgressMonitor monitor) {
		return new ProgressListener() {
			private int pendingWork = 0;

			@Override
			public void start(int totalSteps) {
				monitor.beginTask("Importing database", totalSteps + 1);
			}
			
			@Override
			public void progressTo(int nextStepWork, String message) {
				if (this.pendingWork != 0) {
					monitor.worked(this.pendingWork);
				}
				monitor.subTask(message);
				this.pendingWork = nextStepWork;
			}
			
			@Override
			public void end(String message) {
				if (this.pendingWork != 0) {
					monitor.worked(this.pendingWork);
				}
			}
		};
	}

	/** Saves even a partial model and records saving failures alongside reverse diagnostics. */
	private void saveImportedModel(DataBase database, IProgressMonitor monitor) {
		monitor.subTask("Saving model file");
		try {
			saveIntoFile(database, modelFilename);
			modelSaved = true;
		} catch (IOException e) {
			status.add(new Status(IStatus.ERROR, Activator.PLUGIN_ID, "Error while saving database into model file", e));
		}
		monitor.worked(1);
	}

	private void saveIntoFile(DataBase database, String filename) throws IOException {
		ResourceSet set = new ResourceSetImpl();
		Resource resource = set.createResource(URI.createPlatformResourceURI(filename, true));
		((DatabaseResourceImpl)resource).setEncoding(ResourcesPlugin.getEncoding());
		resource.getContents().add(database);
		Map<Object, Object> options = new HashMap<Object, Object>();
		options.put(XMLResource.OPTION_ENCODING, "UTF-8");
		resource.save(options);
	}
	
	public IStatus getStatus() {
		return status;
	}

	/** Whether a model file was saved, even when the reverse reported errors. */
	public boolean isModelSaved() {
		return modelSaved;
	}
}