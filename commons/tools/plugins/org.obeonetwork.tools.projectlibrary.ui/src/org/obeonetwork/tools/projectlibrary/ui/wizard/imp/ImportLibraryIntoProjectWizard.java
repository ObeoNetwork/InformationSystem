/**
 * Copyright (c) 2008, 2026 Obeo.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 * 
 * Contributors:
 *     Obeo - initial API and implementation
 */
package org.obeonetwork.tools.projectlibrary.ui.wizard.imp;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.sirius.business.api.modelingproject.ModelingProject;
import org.eclipse.sirius.ext.base.Option;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IImportWizard;
import org.eclipse.ui.IWorkbench;
import org.obeonetwork.tools.projectlibrary.imp.LibraryImportException;
import org.obeonetwork.tools.projectlibrary.imp.ProjectLibraryImporter;
import org.obeonetwork.tools.projectlibrary.ui.Activator;
import org.obeonetwork.tools.projectlibrary.ui.wizard.WizardUtils;

/**
 * Wizard used to import a project library into a modeling project
 * 
 * @author Obeo
 *
 */
public class ImportLibraryIntoProjectWizard extends Wizard implements IImportWizard {
	
	private static final String PREFERENCE_KEY_SEPARATOR = "#";
	
	private static final String PREF_OPEN_SESSION_EDITOR = "PREF_OPEN_SESSION_EDITOR_ON_SESSION_OPEN";

	private static final String PLUGIN_SIRIUS_UI = "org.eclipse.sirius.ui";

	private static final String PREF_OPEN_ACTIVITY_EXPLORER = "openactivityexplorer";

	private static final String PLUGIN_ACTIVITY_EXPLORER = "org.eclipse.amalgam.explorer.activity.ui";
	
	private static final Map<String, Boolean> EDITOR_PREFERENCES_DURING_IMPORT = new HashMap<>();
	static {
		EDITOR_PREFERENCES_DURING_IMPORT.put(encodePreferenceKey(PLUGIN_SIRIUS_UI, PREF_OPEN_SESSION_EDITOR), Boolean.FALSE);
		EDITOR_PREFERENCES_DURING_IMPORT.put(encodePreferenceKey(PLUGIN_ACTIVITY_EXPLORER, PREF_OPEN_ACTIVITY_EXPLORER), Boolean.FALSE);
	}

	private ImportLibraryIntoProjectWizardModel model = new ImportLibraryIntoProjectWizardModel();
	
	private ImportLibraryIntoProjectFileSelectionPage fileSelectionPage = null;

	public ImportLibraryIntoProjectWizard() {
	}

	@Override
	public void init(IWorkbench workbench, IStructuredSelection selection) {
		setWindowTitle("Import library into modeling project");
		setNeedsProgressMonitor(true);
		fileSelectionPage = new ImportLibraryIntoProjectFileSelectionPage(this);
		
		// Initialize with selected project if it is a modeling project
		Object selectedObject = selection.getFirstElement();
		if (selectedObject instanceof IProject) {
			IProject project = (IProject)selectedObject;
			Option<ModelingProject> selectedModelingProject = ModelingProject.asModelingProject(project);
			if (selectedModelingProject.some()) {
				this.model.setTargetProject(selectedModelingProject.get());
			}
		}
		
		// Initialize list of modeling projects
		model.setAvailableModelingProjects(WizardUtils.getAllModelingProjects());
	}

	@Override
	public boolean canFinish() {
		return super.canFinish() && fileSelectionPage.isPageComplete();
	}

	@Override
	public boolean performFinish() {
		ImportLibraryIntoProjectRunnable importOperation = new ImportLibraryIntoProjectRunnable();
		try {
			getContainer().run(true, true, importOperation);
		} catch (Exception e) {
			Activator.getDefault().getLog().log(new Status(IStatus.ERROR, Activator.PLUGIN_ID, "The following unexpected exception occurred while importing a library", e));
			MessageDialog.openError(getShell(), "Importing library", "An unexpected exception occured while importing a library. See Error log view for more details");
			return false;
		}
		return importOperation.hasCompletedWithoutError();
	}
	
	public class ImportLibraryIntoProjectRunnable implements IRunnableWithProgress {
		private boolean completedWithoutError;

		public void run(IProgressMonitor monitor) {
			SubMonitor subMonitor = SubMonitor.convert(monitor, "Importing MAR file", 3);
			Map<String, Boolean> savedEditorPreferences = disableAutomaticEditorOpening();
			subMonitor.newChild(1);
			
			try {
				ProjectLibraryImporter importer = new ProjectLibraryImporter();
				importer.importIntoProject(model.getTargetProject(), new File(model.getSelectedArchivePath()),
						ImportLibraryIntoProjectWizard.this::confirmLibraryImport, subMonitor.newChild(1));
				completedWithoutError = true;
			} catch (LibraryImportException e) {
				Display.getDefault().syncExec(() -> MessageDialog.openError(getShell(), "Import project as library", e.getMessage())); 
				completedWithoutError = false;
			} finally {
				restoreEditorPreferences(savedEditorPreferences);
				subMonitor.done();
			}
	    }
		
		public boolean hasCompletedWithoutError() {
			return completedWithoutError;
		}
	}
	
	/**
	 * Asks on the UI thread and waits for the user's answer before continuing the import.
	 */
	private boolean confirmLibraryImport(String message) {
		AtomicBoolean confirmed = new AtomicBoolean(true);
		Display.getDefault().syncExec(() -> confirmed.set(MessageDialog.openConfirm(getShell(), "Import project as library", message)));
		return confirmed.get();
	}

	/**
	 * Disable automatic editors opening for Activity Explorer and Sirius AIRD editor
	 */
	private Map<String, Boolean> disableAutomaticEditorOpening() {
		Map<String, Boolean> savedEditorPreferences = new HashMap<>();
		
		for (Entry<String, Boolean> importPreference : EDITOR_PREFERENCES_DURING_IMPORT.entrySet()) {
			String pluginId = extractPluginId(importPreference.getKey());
			String preferenceKey = extractPreferenceKey(importPreference.getKey());
			
			boolean originalValue = readBooleanPreference(pluginId, preferenceKey);
			if (!importPreference.getValue().equals(originalValue)) {
				// Change value for preference
				writeBooleanPreference(pluginId, preferenceKey, importPreference.getValue());
				
				savedEditorPreferences.put(importPreference.getKey(), originalValue);
			}
		}
		
		return savedEditorPreferences;
	}
	
	/** Restores only the preferences changed when automatic editor opening was disabled. */
	private void restoreEditorPreferences(Map<String, Boolean> savedEditorPreferences) {
		for (Entry<String, Boolean> savedPreference : savedEditorPreferences.entrySet()) {
			String pluginId = extractPluginId(savedPreference.getKey());
			String preferenceKey = extractPreferenceKey(savedPreference.getKey());
			writeBooleanPreference(pluginId, preferenceKey, savedPreference.getValue());
		}
	}
	
	private static String encodePreferenceKey(String pluginId, String preferenceKey) {
		return pluginId + PREFERENCE_KEY_SEPARATOR + preferenceKey;
	}
	
	private static String extractPluginId(String encodedPreferenceKey) {
		String[] keyParts = encodedPreferenceKey.split(PREFERENCE_KEY_SEPARATOR);
		if (keyParts.length > 0) {
			return keyParts[0];
		}
		return null;
	}
	
	private static String extractPreferenceKey(String encodedPreferenceKey) {
		String[] keyParts = encodedPreferenceKey.split(PREFERENCE_KEY_SEPARATOR);
		if (keyParts.length > 1) {
			return keyParts[1];
		}
		return null;
	}
	
	private boolean readBooleanPreference(String pluginId, String preferenceKey) {
		return Platform.getPreferencesService().getBoolean(pluginId, preferenceKey, true, null);
	}
	
	private void writeBooleanPreference(String pluginId, String preferenceKey, boolean value) {
		IEclipsePreferences preferences = InstanceScope.INSTANCE.getNode(pluginId);
		preferences.put(preferenceKey, Boolean.toString(value));
	}
	
	@Override
	public void addPages() {
		super.addPages();
		addPage(fileSelectionPage);
	}

	public ImportLibraryIntoProjectWizardModel getModel() {
		return model;
	}
	
}
