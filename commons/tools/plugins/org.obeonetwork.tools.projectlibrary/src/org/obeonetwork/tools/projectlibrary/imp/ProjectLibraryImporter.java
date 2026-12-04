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
package org.obeonetwork.tools.projectlibrary.imp;

import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.jar.Manifest;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature.Setting;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.transaction.RecordingCommand;
import org.eclipse.emf.transaction.TransactionalEditingDomain;
import org.eclipse.sirius.business.api.componentization.ViewpointRegistry;
import org.eclipse.sirius.business.api.helper.SiriusResourceHelper;
import org.eclipse.sirius.business.api.modelingproject.ModelingProject;
import org.eclipse.sirius.business.api.query.ViewpointQuery;
import org.eclipse.sirius.business.api.session.Session;
import org.eclipse.sirius.business.api.session.SessionManager;
import org.eclipse.sirius.business.api.session.SessionStatus;
import org.eclipse.sirius.business.api.session.ViewpointSelector;
import org.eclipse.sirius.business.api.session.danalysis.DAnalysisSession;
import org.eclipse.sirius.ext.base.Option;
import org.eclipse.sirius.ui.business.api.dialect.DialectEditor;
import org.eclipse.sirius.ui.business.api.session.IEditingSession;
import org.eclipse.sirius.ui.business.api.session.SessionUIManager;
import org.eclipse.sirius.viewpoint.DAnalysis;
import org.eclipse.sirius.viewpoint.DView;
import org.eclipse.sirius.viewpoint.description.Viewpoint;
import org.eclipse.sirius.viewpoint.provider.Messages;
import org.eclipse.ui.actions.WorkspaceModifyOperation;
import org.obeonetwork.dsl.environment.session.BindingCleanupTrigger;
import org.obeonetwork.dsl.manifest.MManifest;
import org.obeonetwork.tools.projectlibrary.extension.ManifestServices;
import org.obeonetwork.tools.projectlibrary.extension.point.AbstractImportHandler;
import org.obeonetwork.tools.projectlibrary.extension.point.ImportHandlerFactory;
import org.obeonetwork.tools.projectlibrary.util.LibraryReference;
import org.obeonetwork.tools.projectlibrary.util.LibraryReferences;
import org.obeonetwork.tools.projectlibrary.util.ProjectLibraryUtils;
import org.obeonetwork.tools.projectlibrary.util.ZipUtils;
import org.obeonetwork.utils.common.SessionUtils;

/**
 * Import a zipped library into a modeling project 
 * 
 * @author Obeo
 *
 */
public class ProjectLibraryImporter {
	
	private static final String TMP_PROJECT_PREFIX = "tmpImportLibrary";

	public static final String IMPORT_FOLDER_NAME = "libraries";
	
	private ManifestServices manifestServices = new ManifestServices();

	private ProjectLibraryUtils projectLibraryUtils = new ProjectLibraryUtils();
	
	private ModelingProject targetProject;
	
	private ImportData importData;

	private AbstractImportHandler importHandler;
	
	private IConfirmationRunnable confirmationRunnable;
	
	/**
	 * Import MAR file into modeling project
	 * @param targetProject
	 * @param marFile
	 * @param confirmationRunnable
	 */
	public void importIntoProject(final ModelingProject targetProject, final File marFile, final IConfirmationRunnable confirmationRunnable, IProgressMonitor monitor) throws LibraryImportException {
		importIntoProject(targetProject, marFile, confirmationRunnable, monitor, false);
	}
	
	/**
	 * Import MAR file into modeling project
	 * @param targetProject
	 * @param marFile
	 * @param confirmationRunnable
	 * @param forceImportManifest Option to set the manifest of the {@link marFile} in the Session of {@link targetProject}.
	 */
	public void importIntoProject(final ModelingProject targetProject, final File marFile, final IConfirmationRunnable confirmationRunnable, IProgressMonitor monitor, boolean forceImportManifest) throws LibraryImportException {
		this.targetProject = targetProject;
		this.confirmationRunnable = confirmationRunnable;
		
		SubMonitor subMonitor = SubMonitor.convert(monitor, 14);
		
		// Make sure target Session is loaded
		if(targetProject.getSession() == null) {
			final Option<URI> optionalUri = targetProject.getMainRepresentationsFileURI(subMonitor.newChild(1));
			Session session = SessionManager.INSTANCE.getSession(optionalUri.get(), subMonitor.newChild(1));
			session.open(subMonitor.newChild(1));
		}
		
		Manifest importedManifest = null;
		try {
			importedManifest = manifestServices.getManifestFromArchive(marFile);
		} catch (IOException e1) {
			throw new LibraryImportException("Unable to retrieve manifest from archive file.\n\n Error : " + e1.getMessage());
		}
		subMonitor.newChild(1);
		
		MManifest importedManifestModel = manifestServices.getModelFromMarManifest(importedManifest);
		if (importedManifestModel == null) {
			throw new LibraryImportException("Unable to build manifest from archive file.");
		}
		subMonitor.newChild(1);
		
		String libraryProjectName = manifestServices.getLibraryProjectName(importedManifestModel);
		if (libraryProjectName == null) {
			throw new LibraryImportException("Unable to retrieve library project name from archive file.");
		}
		
		checkForSelfImport(targetProject.getSession(), importedManifestModel);

		// Call pre-import code
		boolean continueImport = true;
		try {
			continueImport = getImportHandler().doPreImport(targetProject, importedManifestModel);
		} catch (LibraryImportException e) {
			throw e;
		}
		subMonitor.newChild(1);
		
		// Import if required
		if (!continueImport) {
			subMonitor.done();
			return;
		}
		
		// First, let's create a temporary modeling project
		IProject sourceProject = createTempProjectFromMAR(marFile, subMonitor.newChild(1));

		// Create ImportData used to do the import
		importData = new ImportData(libraryProjectName, sourceProject, targetProject.getProject());
		importData.setImportHandler(getImportHandler());
		
		if(forceImportManifest) {
			// Save imported manifest into AIRD for future references
			importedManifestModel.setImportDate(new Date());
			manifestServices.addImportedManifestToSession(importData.getTargetSession(), importedManifestModel);
		}

		// Bindings may temporarily lose their targets while the library is replaced.
		boolean bindingCleanupWasEnabled = BindingCleanupTrigger.setEnabled(importData.getTargetSession(), false);
		try {
			// Check if references could be restored when we import a project for the second time
			LibraryReferences libraryReferences = new LibraryReferences();
			MManifest previousVersion = getPreviousImportedVersion(importedManifestModel, importData.getTargetSession());
			if (previousVersion != null) {
				Collection<Resource> resourcesToDelete = new ArrayList<>();
				if(forceImportManifest) {
					resourcesToDelete = projectLibraryUtils.getResourcesFromWsManifest(importData.getTargetSession(), previousVersion);
				}
				else {
					resourcesToDelete = projectLibraryUtils.getResourcesFromManifest(importData.getTargetProject(), previousVersion);
				}
				Collection<Setting> externalReferences = projectLibraryUtils.getExternalReferences(importData.getTargetSession(), resourcesToDelete);
				if (!externalReferences.isEmpty()) {
					libraryReferences = projectLibraryUtils.classifyLibraryReferences(externalReferences, resourcesToDelete, importData.getSourceSession());

					if (hasNonRestorableSemanticReferences(libraryReferences)) {
						// Some references will not be restored, we have to warn the user
						continueImport = askForConfirmation("Some references will not be restored. Would you like to continue ?");
					}
				}
				if (continueImport) {
					// Delete previous version
					projectLibraryUtils.removeImportedProjectAndResources(importData.getTargetProject(), resourcesToDelete, previousVersion, !forceImportManifest);
				}
			}
			subMonitor.newChild(1);

			if (continueImport) {
				// Save target project and close editors if needed
				try {
					saveAndCloseEditorsOnTargetProject(targetProject.getSession(), subMonitor.newChild(1));
				} catch (CoreException e1) {
					// Do nothing
				}

				// Copy all resources by changing their URI
				final WorkspaceModifyOperation op = new WorkspaceModifyOperation() {

					@Override
					protected void execute(IProgressMonitor monitor) throws CoreException, InvocationTargetException, InterruptedException {
						executeInRecordingCommand(importData.getTargetSession(), () -> copyAllObjects());
					}
				};
				try {
					op.run(new NullProgressMonitor());
				} catch (InvocationTargetException | InterruptedException e) {
					throw new LibraryImportException("Error while importing objects.\n\nError : " + e.getMessage());
				}
				subMonitor.newChild(1);

				// Restore external references
				if (!libraryReferences.getRestorableReferences().isEmpty()) {
					projectLibraryUtils.restoreReferences(libraryReferences.getRestorableReferences(), importData.getTargetSession());
				}
				Collection<LibraryReference> nonRestorableReferences = libraryReferences.getNonRestorableReferences();
				if (!nonRestorableReferences.isEmpty()) {
					executeInRecordingCommand(importData.getTargetSession(),
							() -> projectLibraryUtils.removeNonRestorableBindings(nonRestorableReferences));
				}
				subMonitor.newChild(1);

				// Save imported manifest into AIRD for future references
				if(!forceImportManifest) {
					importedManifestModel.setImportDate(new Date());
					manifestServices.addImportedManifestToSession(importData.getTargetSession(), importedManifestModel);
				}
				importData.getTargetSession().save(subMonitor.newChild(1));
			}

		} finally {
			BindingCleanupTrigger.setEnabled(importData.getTargetSession(), bindingCleanupWasEnabled);
		}

		// Finally, remove temp project
		try {
			importData.getSourceSession().close(new NullProgressMonitor());
			sourceProject.delete(true, subMonitor.newChild(1));
		} catch (CoreException e) {
			// Do nothing
		}
		
		// Call post-import code
		getImportHandler().doPostImport(importData);
		subMonitor.done();
	}
	
	/**
	 * Rejects a library whose ID matches the target project's last export.
	 * The last export defines the current library ID, as in the export wizard,
	 * independently of library versions and Eclipse project names.
	 */
	private void checkForSelfImport(Session targetSession, MManifest importedManifest) throws LibraryImportException {
		List<MManifest> exportedManifests = manifestServices.getExportedManifests(targetSession);
		if (exportedManifests.isEmpty()) {
			return;
		}
		MManifest lastExport = exportedManifests.get(exportedManifests.size() - 1);
		String importedLibraryId = importedManifest.getProjectId();
		if (importedLibraryId != null && importedLibraryId.equals(lastExport.getProjectId())) {
			throw new LibraryImportException("Cannot import library '" + importedLibraryId
					+ "' into this project because it has been exported as a library with the same ID.");
		}
	}

	private boolean hasNonRestorableSemanticReferences(LibraryReferences libraryReferences) {
		for (LibraryReference reference : libraryReferences.getNonRestorableReferences()) {
			Resource resource = reference.getSourceObject().eResource();
			if (resource != null && resource.getURI() != null && !resource.getURI().toString().endsWith(".aird")) {
				return true;
			}
		}
		return false;
	}
	
	private boolean askForConfirmation(String message) {
		if (confirmationRunnable != null) {
			return confirmationRunnable.askForConfirmation(message);
		}
		return true;
	}
	
	private AbstractImportHandler getImportHandler() {
		if (importHandler == null) {
			importHandler = ImportHandlerFactory.getInstance().getImportHandler(targetProject.getSession());
		}
		return importHandler;
	}
		
	private void copyAllObjects() {
		Collection<Resource> targetSemanticResources = new ArrayList<>();
		Collection<Resource> targetGraphicalResources = new ArrayList<>();
		
		// Copy semantic resources
		for (Resource semanticResource : importData.getSourceSemanticResources()) {
			Resource copiedResource = getImportHandler().copyResource(importData, semanticResource);
			if (copiedResource != null) {
				targetSemanticResources.add(copiedResource);
			}
		}
		
		// Copy graphical resources
		for (Resource graphicalResource : importData.getSourceGraphicalResources()) {
			Resource copiedResource = getImportHandler().copyResource(importData, graphicalResource);
			if (copiedResource != null) {
				targetGraphicalResources.add(copiedResource);
			}
		}
		
		// Add semantic resources to session
		for (Resource targetResource : targetSemanticResources) {
			importData.getTargetSession().addSemanticResource(targetResource.getURI(), new NullProgressMonitor());			
		}
		
		// Add the main AIRD as a referenced analysis
		addReferencedAnalysis();
		// and save session
		importData.getTargetSession().save(new NullProgressMonitor());
	}
	
	private void addReferencedAnalysis() {
		// Get main analysis
		Session sourceSession = importData.getSourceSession();
		Session targetSession = importData.getTargetSession();
		DAnalysis sourceMainAnalysis = new SessionUtils().getMainAnalysis(sourceSession);
		
		// Add the copied analysis as a referenced analysis
		if (sourceMainAnalysis != null) {
			EObject targetMainAnalysis = importData.getCopyEObject(sourceMainAnalysis);
			if (targetMainAnalysis instanceof DAnalysis && targetSession instanceof DAnalysisSession) {
				((DAnalysisSession)targetSession).addReferencedAnalysis((DAnalysis)targetMainAnalysis);
			}
		}
		
		// Add required viewpoints
		for (DView view : sourceMainAnalysis.getOwnedViews()) {
			Viewpoint viewpoint = view.getViewpoint();
			Option<URI> viewpointURI = new ViewpointQuery(viewpoint).getViewpointURI();
			if (viewpointURI.some()) {
				Viewpoint sessionVP = ViewpointRegistry.getInstance().getViewpoint(viewpointURI.get());
				if (sessionVP != null){
					if (!SiriusResourceHelper.isViewExistForSirius(targetSession, sessionVP)) {
						// We have to add the viewpoint
						new ViewpointSelector(targetSession).selectViewpoint(sessionVP, false, new NullProgressMonitor());
					}
				}
			}
		}
		
	}
	
	private IProject createTempProjectFromMAR(File marFile, IProgressMonitor monitor) {
		SubMonitor subMonitor = SubMonitor.convert(monitor, 1);
		
		final String projectName = getTempProjectName();
		
		final WorkspaceModifyOperation op = new WorkspaceModifyOperation() {
			
			@Override
			protected void execute(IProgressMonitor monitor) throws CoreException, InvocationTargetException, InterruptedException {
				SubMonitor subMonitor = SubMonitor.convert(monitor, 4);
				try {
                    monitor.beginTask(MessageFormat.format(Messages.ModelingProjectManagerImpl_createModelingProjectTask, projectName), 3);
                    final IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
                    if (!project.exists()) {
                        
                    	// Create project
                    	final IProjectDescription desc = project.getWorkspace().newProjectDescription(projectName);
                        desc.setLocation(null);

                        monitor.subTask("Create temp modeling project to import library");
                        project.create(desc, subMonitor.newChild(1));
                        
                        // Copy zip files into project
                        final File targetProjectFolder = project.getLocation().toFile();
						ZipUtils.unzipIntoFolder(marFile, targetProjectFolder, new FilenameFilter() {
							@Override
							public boolean accept(File dir, String name) {
								// We filter the .project file at the zip root
								return !(".project".equals(name) && targetProjectFolder.equals(dir));
							}
						});
						subMonitor.newChild(1);
              
						
						// Open project
						monitor.subTask(Messages.ModelingProjectManagerImpl_openProjectTask);
						project.getProject().open(subMonitor.newChild(1));
                    }
                } catch (IOException e) {
					// Do nothing
				} finally {
                    monitor.done();
                }
			}
		};
		try {
			op.run(subMonitor.newChild(1));
		} catch (InvocationTargetException | InterruptedException e) {
			// Do nothing
		}
		
        IProject iProject = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
        return iProject;
	}
	
	private void saveAndCloseEditorsOnTargetProject(Session session, IProgressMonitor parentMonitor) throws CoreException {
		SubMonitor monitor = SubMonitor.convert(parentMonitor, 3);
		if (shouldSaveAndCloseEditorsOnProject(session)) {
			// Save session if needed
			if (session.getStatus().equals(SessionStatus.DIRTY)) {
				session.save(monitor.newChild(1));
			}
			
			// Close diagrams
			IEditingSession uiSession = SessionUIManager.INSTANCE.getUISession(session);
			if (uiSession != null) {
				Collection<DialectEditor> editors = uiSession.getEditors();
				if  (!editors.isEmpty()) {
					uiSession.closeEditors(true, editors);
				}
			}
		}
	}
	
	public boolean shouldSaveAndCloseEditorsOnProject(Session targetSession) {
		if (targetSession == null) {
			return false;
		}
		if (SessionStatus.DIRTY.equals(targetSession.getStatus())) {
			return true;
		}
		IEditingSession uiSession = SessionUIManager.INSTANCE.getUISession(targetSession);
		if (uiSession != null) {
			return !uiSession.getEditors().isEmpty();
		}
		return false;
	}

	private String getTempProjectName() {
		SimpleDateFormat sdf = new SimpleDateFormat("_yyyyMMdd_HHmmss");
		String name = null;
		// Loop until we find a name that does not correspond to an already existing project
		while (name == null) {
			String projectName = TMP_PROJECT_PREFIX + sdf.format(new Date());
			// Check if a project with this name already exists
			IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
			if (project == null || !project.exists()) {
				name = projectName;
			}
		}
		return name;
	}
	
	private void executeInRecordingCommand(final Session session, final Runnable runnable) {
		final TransactionalEditingDomain ted = session.getTransactionalEditingDomain();
		ted.getCommandStack().execute(new RecordingCommand(ted) {
			
			@Override
			protected void doExecute() {
				runnable.run();
			}
		});
	}

	private MManifest getPreviousImportedVersion(MManifest manifest, Session session) {
		List<MManifest> importedManifests = manifestServices.getImportedManifests(session);
		for (MManifest importedManifest : importedManifests) {
			if (importedManifest.getProjectId().equals(manifest.getProjectId())) {
				return importedManifest;
			}
		}
		return null;
	}
}
