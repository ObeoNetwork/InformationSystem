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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sirius.business.api.modelingproject.ModelingProject;
import org.obeonetwork.dsl.manifest.MManifest;
import org.obeonetwork.dsl.manifest.util.ManifestUtils;

/**
 * Model class used to handle data for import library into modeling project wizard
 * 
 * @author Obeo
 *
 */
public class ImportLibraryIntoProjectWizardModel {
	
	private List<ModelingProject> availableModelingProjects = new ArrayList<>();
	private String selectedArchivePath;
	private ModelingProject targetProject;
	private MManifest selectedLibraryManifest;
	private List<MManifest> selectedLibraryDependencies = new ArrayList<>();
	private List<MManifest> existingDependencies = new ArrayList<>();
	private List<LibraryVersionRow> libraryVersionRows = new ArrayList<>();
	private boolean validMarFile;
	
	public List<ModelingProject> getAvailableModelingProjects() {
		return availableModelingProjects;
	}

	public void setAvailableModelingProjects(List<ModelingProject> availableModelingProjects) {
		this.availableModelingProjects = availableModelingProjects;
	}

	public String getSelectedArchivePath() {
		return selectedArchivePath;
	}
	
	public void setSelectedArchivePath(String selectedArchivePath) {
		this.selectedArchivePath = selectedArchivePath;
	}
	
	public ModelingProject getTargetProject() {
		return targetProject;
	}
	
	public void setTargetProject(ModelingProject targetProject) {
		this.targetProject = targetProject;
	}
	
	public MManifest getSelectedLibraryManifest() {
		return selectedLibraryManifest;
	}

	public void setSelectedLibraryManifest(MManifest selectedLibraryManifest) {
		this.selectedLibraryManifest = selectedLibraryManifest;
	}

	public List<MManifest> getSelectedLibraryDependencies() {
		return selectedLibraryDependencies;
	}
	
	public void setSelectedLibraryDependencies(List<MManifest> selectedLibraryDependencies) {
		this.selectedLibraryDependencies = selectedLibraryDependencies;
	}
	
	public List<MManifest> getExistingDependencies() {
		return existingDependencies;
	}

	public void setExistingDependencies(List<MManifest> existingDependencies) {
		this.existingDependencies = existingDependencies;
	}
	
	public List<LibraryVersionRow> getLibraryVersionRows() {
		return libraryVersionRows;
	}

	public void setLibraryVersionRows(List<LibraryVersionRow> libraryVersionRows) {
		this.libraryVersionRows = libraryVersionRows;
	}

	public boolean isValidMarFile() {
		return validMarFile;
	}

	public void setValidMarFile(boolean validMarFile) {
		this.validMarFile = validMarFile;
	}

	
	/**
	 * The main library must upgrade the installed version. Dependencies may keep
	 * the installed version. Version parsing, including missing versions, follows
	 * ManifestUtils for both page validation and table icons.
	 */
	public static boolean isVersionCompatible(String candidateVersion, String installedVersion, boolean mainLibrary) {
		return mainLibrary
				? ManifestUtils.isGreater(candidateVersion, installedVersion)
				: ManifestUtils.isGreaterOrEqual(candidateVersion, installedVersion);
	}

	public static class LibraryVersionRow {
		private String libraryId;
		private String candidateVersion;
		private String installedVersion;
		private boolean mainLibrary;

		public String getLibraryId() {
			return libraryId;
		}
		
		public void setLibraryId(String libraryId) {
			this.libraryId = libraryId;
		}
		
		public String getCandidateVersion() {
			return candidateVersion;
		}
		
		public void setCandidateVersion(String candidateVersion) {
			this.candidateVersion = candidateVersion;
		}
		
		public String getInstalledVersion() {
			return installedVersion;
		}

		public void setInstalledVersion(String installedVersion) {
			this.installedVersion = installedVersion;
		}

		public boolean isMainLibrary() {
			return mainLibrary;
		}

		public void setMainLibrary(boolean mainLibrary) {
			this.mainLibrary = mainLibrary;
		}
	}
}
