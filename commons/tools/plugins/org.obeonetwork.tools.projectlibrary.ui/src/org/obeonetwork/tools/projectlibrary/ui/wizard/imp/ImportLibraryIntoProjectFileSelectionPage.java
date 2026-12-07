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

import static org.obeonetwork.tools.projectlibrary.ui.wizard.imp.ImportLibraryIntoProjectWizardModel.isVersionCompatible;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.Manifest;

import org.eclipse.core.databinding.DataBindingContext;
import org.eclipse.core.databinding.UpdateValueStrategy;
import org.eclipse.core.databinding.beans.typed.PojoProperties;
import org.eclipse.core.databinding.observable.list.IObservableList;
import org.eclipse.core.databinding.observable.map.IObservableMap;
import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.jface.databinding.swt.typed.WidgetProperties;
import org.eclipse.jface.databinding.viewers.ObservableListContentProvider;
import org.eclipse.jface.databinding.viewers.ObservableMapLabelProvider;
import org.eclipse.jface.databinding.viewers.typed.ViewerProperties;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.ComboViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.sirius.business.api.modelingproject.ModelingProject;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.Text;
import org.eclipse.wb.swt.ResourceManager;
import org.eclipse.wb.swt.SWTResourceManager;
import org.obeonetwork.dsl.manifest.MManifest;
import org.obeonetwork.dsl.manifest.util.ManifestUtils;
import org.obeonetwork.tools.projectlibrary.extension.ManifestServices;
import org.obeonetwork.tools.projectlibrary.ui.wizard.imp.ImportLibraryIntoProjectWizardModel.LibraryVersionRow;

public class ImportLibraryIntoProjectFileSelectionPage extends WizardPage {
	
	private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
	
	private ImportLibraryIntoProjectWizard wizard;
	
	private ManifestServices manifestServices = new ManifestServices();
	
	private Text marFileText;
	private Text projectIdText;
	private Text versionText;
	private Text commentText;
	private Table table;
	private ComboViewer projectViewer;
	private Text creationDateText;
	private TableViewer dependenciesViewer;

	/**
	 * Create the wizard.
	 */
	public ImportLibraryIntoProjectFileSelectionPage(ImportLibraryIntoProjectWizard wizard) {
		super("ImportLibraryIntoProjectFileSelectionPage");
		setTitle("Import a library into a modeling");
		setDescription("Select MAR file to import and modeling project");
		this.wizard = wizard;
	}

	/**
	 * Create contents of the wizard.
	 * @param parent
	 */
	public void createControl(Composite parent) {
		Composite container = new Composite(parent, SWT.NULL);

		setControl(container);
		container.setLayout(new GridLayout(3, false));
		
		createProjectSelection(container);
		createArchiveSelection(container);
		createManifestDetails(container);
		createDependenciesTable(container);

		setPageComplete(validateImportSelection());

		initDataBindings();
	}

	private void createProjectSelection(Composite container) {
		Label lblModelingProject = new Label(container, SWT.NONE);
		lblModelingProject.setText("Modeling project");
		
		projectViewer = new ComboViewer(container, SWT.NONE);
		projectViewer.setUseHashlookup(true);
		Combo combo = projectViewer.getCombo();
		combo.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				
				refreshDependencyTable();
			}
		});
		combo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
	}

	private void createArchiveSelection(Composite container) {
		Label marFileHeading = new Label(container, SWT.NONE);
		marFileHeading.setFont(SWTResourceManager.getFont("Segoe UI", 9, SWT.BOLD));
		marFileHeading.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false, 3, 1));
		marFileHeading.setText("MAR File");
		
		Label lblFileToImport = new Label(container, SWT.NONE);
		lblFileToImport.setText("Import file");
		
		marFileText = new Text(container, SWT.BORDER);
		marFileText.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false, 1, 1));
		
		Button btnBrowse = new Button(container, SWT.NONE);
		btnBrowse.addSelectionListener(new SelectionAdapter() {
			@Override
			public void widgetSelected(SelectionEvent e) {
				selectMarFile();
			}
		});
		btnBrowse.setText("Browse...");
	}

	private void createManifestDetails(Composite container) {
		Label lblProjectId = new Label(container, SWT.NONE);
		lblProjectId.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false, 1, 1));
		lblProjectId.setText("Project ID");
		
		projectIdText = new Text(container, SWT.BORDER | SWT.READ_ONLY);
		projectIdText.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false, 2, 1));
		
		Label lblVersion = new Label(container, SWT.NONE);
		lblVersion.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false, 1, 1));
		lblVersion.setText("Version");
		
		versionText = new Text(container, SWT.BORDER | SWT.READ_ONLY);
		versionText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
		
		Label lblCreationDate = new Label(container, SWT.NONE);
		lblCreationDate.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false, 1, 1));
		lblCreationDate.setText("Creation date");
		
		creationDateText = new Text(container, SWT.BORDER | SWT.READ_ONLY);
		creationDateText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false, 2, 1));
		
		Label lblComment = new Label(container, SWT.NONE);
		lblComment.setLayoutData(new GridData(SWT.RIGHT, SWT.TOP, false, false, 1, 1));
		lblComment.setText("Comment");
		
		commentText = new Text(container, SWT.BORDER | SWT.READ_ONLY | SWT.MULTI);
		GridData commentLayout = new GridData(SWT.FILL, SWT.FILL, true, true, 2, 1);
		commentLayout.heightHint = 100;
		commentText.setLayoutData(commentLayout);
	}

	private void createDependenciesTable(Composite container) {
		Label lblDependencies = new Label(container, SWT.NONE);
		lblDependencies.setLayoutData(new GridData(SWT.LEFT, SWT.TOP, false, false, 1, 1));
		lblDependencies.setText("Dependencies");
		
		Composite composite = new Composite(container, SWT.NONE);
		GridData dependenciesLayout = new GridData(SWT.FILL, SWT.FILL, true, true, 2, 1);
		dependenciesLayout.heightHint = 160;
		composite.setLayoutData(dependenciesLayout);
		TableColumnLayout columnLayout = new TableColumnLayout();
		composite.setLayout(columnLayout);
		
		dependenciesViewer = new TableViewer(composite, SWT.BORDER | SWT.FULL_SELECTION);
		table = dependenciesViewer.getTable();
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		
		TableViewerColumn tableViewerColumnId = new TableViewerColumn(dependenciesViewer, SWT.NONE);
		TableColumn tblclmnProjectId = tableViewerColumnId.getColumn();
		columnLayout.setColumnData(tblclmnProjectId, new ColumnWeightData(2, ColumnWeightData.MINIMUM_WIDTH, true));
		tblclmnProjectId.setText("Project ID");
		tableViewerColumnId.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				if (element instanceof LibraryVersionRow libraryVersionRow) {
					return libraryVersionRow.getLibraryId();
				}
				return super.getText(element);
			}
			
			@Override
			public Image getImage(Object element) {
				if (element instanceof LibraryVersionRow libraryVersionRow) {
					String iconPath = isVersionCompatible(libraryVersionRow.getCandidateVersion(), libraryVersionRow.getInstalledVersion(), libraryVersionRow.isMainLibrary())
							? "icons/valid.gif" : "icons/invalid.gif";
					return ResourceManager.getPluginImage("org.obeonetwork.tools.projectlibrary.ui", iconPath);
				}
				return super.getImage(element);
			}
		});
		
		TableViewerColumn tableViewerColumnVersion = new TableViewerColumn(dependenciesViewer, SWT.NONE);
		TableColumn tblclmnVersion = tableViewerColumnVersion.getColumn();
		columnLayout.setColumnData(tblclmnVersion, new ColumnWeightData(1, ColumnWeightData.MINIMUM_WIDTH, true));
		tblclmnVersion.setText("Version");
		tableViewerColumnVersion.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				if (element instanceof LibraryVersionRow libraryVersionRow) {
					return libraryVersionRow.getCandidateVersion();
				}
				return super.getText(element);
			}
		});
		
		TableViewerColumn tableViewerColumnExistingVersion = new TableViewerColumn(dependenciesViewer, SWT.NONE);
		TableColumn tblclmnExistingVersion = tableViewerColumnExistingVersion.getColumn();
		columnLayout.setColumnData(tblclmnExistingVersion, new ColumnWeightData(1, ColumnWeightData.MINIMUM_WIDTH, true));
		tblclmnExistingVersion.setText("Existing version");
		tableViewerColumnExistingVersion.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				if (element instanceof LibraryVersionRow libraryVersionRow) {
					return libraryVersionRow.getInstalledVersion();
				}
				return super.getText(element);
			}
		});
		
		dependenciesViewer.setContentProvider(new ArrayContentProvider());
	}

	private void selectMarFile() {
		FileDialog dialog = new FileDialog(getShell());
		dialog.setFileName(marFileText.getText());
		dialog.setOverwrite(true);
		dialog.setFilterExtensions(new String[]{"*" + ManifestUtils.MODELING_ARCHIVE_FILE_EXTENSION, "*.*"});
		dialog.setFilterNames(new String[]{"MAR files (*" + ManifestUtils.MODELING_ARCHIVE_FILE_EXTENSION + ")", "All files (*.*)"});
		String selectedArchivePath = dialog.open();
		if (selectedArchivePath != null) {
			try {
				Manifest archiveManifest = manifestServices.getManifestFromArchive(new File(selectedArchivePath));
				updateLibraryDetails(archiveManifest);
			} catch (FileNotFoundException e1) {
				MessageDialog.openError(getShell(), "Import project as library", "File could not be found.\n\nError : " + e1.getMessage());
			} catch (IOException e1) {
				MessageDialog.openError(getShell(), "Import project as library", "File content could not be retrieved.\n\nError : " + e1.getMessage());
			}

			marFileText.setText(selectedArchivePath);
			setPageComplete(validateImportSelection());
		}
	}

	private void updateLibraryDetails(Manifest archiveManifest) {
		setErrorMessage(null);
		if (archiveManifest != null) {
			MManifest libraryManifest = manifestServices.getModelFromMarManifest(archiveManifest);
			projectIdText.setText(libraryManifest.getProjectId());
			versionText.setText(libraryManifest.getVersion());
			commentText.setText(libraryManifest.getComment());
			if (libraryManifest.getExportDate() != null) {
				creationDateText.setText(DATE_FORMAT.format(libraryManifest.getExportDate()));
			}
			wizard.getModel().setSelectedLibraryManifest(libraryManifest);
			wizard.getModel().getSelectedLibraryDependencies().clear();
			wizard.getModel().getSelectedLibraryDependencies().addAll(libraryManifest.getDependencies());
			wizard.getModel().setValidMarFile(true);
		} else {
			projectIdText.setText("");
			versionText.setText("");
			commentText.setText("");
			creationDateText.setText("");
			wizard.getModel().setSelectedLibraryManifest(null);
			wizard.getModel().getSelectedLibraryDependencies().clear();
			wizard.getModel().getLibraryVersionRows().clear();
			wizard.getModel().setValidMarFile(false);
			setErrorMessage("The selected archive does not contain a manifest.");
		}
		refreshDependencyTable();
	}
	
	private void refreshDependencyTable() {
		List<LibraryVersionRow> rows = new ArrayList<>();
		
		MManifest selectedLibraryManifest = getSelectedLibraryManifest();
		
		for (MManifest libraryManifest : getLibraryManifestsToCheck()) {
			LibraryVersionRow row = new LibraryVersionRow();
			row.setLibraryId(libraryManifest.getProjectId());
			row.setCandidateVersion(libraryManifest.getVersion());
			String installedVersion = getInstalledLibraryVersion(libraryManifest.getProjectId());
			if (installedVersion != null) {
				row.setInstalledVersion(installedVersion);
			}
			row.setMainLibrary(libraryManifest == selectedLibraryManifest);
			rows.add(row);
		}
		wizard.getModel().setLibraryVersionRows(rows);
		dependenciesViewer.setInput(wizard.getModel().getLibraryVersionRows());
	}
	
	private String getInstalledLibraryVersion(String libraryId) {
		ModelingProject targetProject = wizard.getModel().getTargetProject();
		if (targetProject != null) {
			for (MManifest importedLibrary : manifestServices.getImportedManifests(targetProject.getSession())) {
				if (libraryId.equals(importedLibrary.getProjectId())) {
					return importedLibrary.getVersion();
				}
			}
		}
		return null;
	}
	
	private boolean validateImportSelection() {
		ModelingProject targetProject = wizard.getModel().getTargetProject();
		String filePath  = wizard.getModel().getSelectedArchivePath();
		return targetProject != null
				&& filePath != null
				&& !filePath.trim().isEmpty()
				&& wizard.getModel().isValidMarFile()
				&& validateLibraryVersions();
	}
	
	
	
	private boolean validateLibraryVersions() {
		setErrorMessage(null);
		
		MManifest selectedLibraryManifest = getSelectedLibraryManifest();
		
		// Check the selected library and its dependencies against the target project.
		for (MManifest libraryManifest : getLibraryManifestsToCheck()) {
			if (!isVersionCompatible(libraryManifest.getVersion(), getInstalledLibraryVersion(libraryManifest.getProjectId()),
					libraryManifest == selectedLibraryManifest)) {
				setErrorMessage("The file can not be imported because some versions are incompatible");
				return false;
			}
		}
		
		return true;
	}

	private MManifest getSelectedLibraryManifest() {
		return wizard.getModel().getSelectedLibraryManifest();
	}
	
	private List<MManifest> getLibraryManifestsToCheck() {
		List<MManifest> libraryManifests = new ArrayList<>();
		MManifest selectedLibraryManifest = getSelectedLibraryManifest();
		if (selectedLibraryManifest == null) {
			return libraryManifests;
		}
		libraryManifests.add(selectedLibraryManifest);
		for (MManifest libraryManifest : wizard.getModel().getSelectedLibraryDependencies()) {
			// Dependencies with the selected library ID are already represented by its manifest.
			if (!libraryManifest.getProjectId().equals(selectedLibraryManifest.getProjectId())) {
				libraryManifests.add(libraryManifest);
			}
		}
		
		return libraryManifests;
	}

	public ImportLibraryIntoProjectWizard getWizard() {
		return wizard;
	}
	
	@SuppressWarnings({ "rawtypes", "unchecked" })
	protected DataBindingContext initDataBindings() {
		DataBindingContext bindingContext = new DataBindingContext();
		ObservableListContentProvider listContentProvider = new ObservableListContentProvider();
		IObservableMap projectNames = PojoProperties.value(ModelingProject.class, "project.name", String.class).observeDetail(listContentProvider.getKnownElements());
		projectViewer.setLabelProvider(new ObservableMapLabelProvider(projectNames));
		projectViewer.setContentProvider(listContentProvider);
		IObservableList modelingProjects = PojoProperties.list("availableModelingProjects").observe(wizard.getModel());
		projectViewer.setInput(modelingProjects);

		IObservableValue marFileSelection = WidgetProperties.text(SWT.Modify).observe(marFileText);
		IObservableValue selectedFilePath = PojoProperties.value("selectedArchivePath").observe(wizard.getModel());
		bindingContext.bindValue(marFileSelection, selectedFilePath, null, null);

		IObservableValue displayedProjectId = WidgetProperties.text(SWT.Modify).observe(projectIdText);
		IObservableValue selectedLibraryId = PojoProperties.value("selectedLibraryManifest.projectId").observe(wizard.getModel());
		bindingContext.bindValue(displayedProjectId, selectedLibraryId, new UpdateValueStrategy(UpdateValueStrategy.POLICY_NEVER), null);

		IObservableValue displayedVersion = WidgetProperties.text(SWT.Modify).observe(versionText);
		IObservableValue selectedLibraryVersion = PojoProperties.value("selectedLibraryManifest.version").observe(wizard.getModel());
		bindingContext.bindValue(displayedVersion, selectedLibraryVersion, new UpdateValueStrategy(UpdateValueStrategy.POLICY_NEVER), null);

		IObservableValue displayedComment = WidgetProperties.text(SWT.Modify).observe(commentText);
		IObservableValue selectedLibraryComment = PojoProperties.value("selectedLibraryManifest.comment").observe(wizard.getModel());
		bindingContext.bindValue(displayedComment, selectedLibraryComment, new UpdateValueStrategy(UpdateValueStrategy.POLICY_NEVER), null);

		IObservableValue displayedCreationDate = WidgetProperties.text(SWT.Modify).observe(creationDateText);
		IObservableValue selectedLibraryExportDate = PojoProperties.value("selectedLibraryManifest.exportDate").observe(wizard.getModel());
		bindingContext.bindValue(displayedCreationDate, selectedLibraryExportDate, new UpdateValueStrategy(UpdateValueStrategy.POLICY_NEVER), null);

		IObservableValue selectedProject = ViewerProperties.singleSelection().observe(projectViewer);
		IObservableValue targetProject = PojoProperties.value("targetProject").observe(wizard.getModel());
		bindingContext.bindValue(selectedProject, targetProject, null, null);

		return bindingContext;
	}
}
