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
package org.obeonetwork.dsl.soa.gen.swagger;

import static org.obeonetwork.dsl.soa.gen.swagger.Activator.logError;
import static org.obeonetwork.dsl.soa.gen.swagger.Activator.logWarning;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.UUID;

import org.eclipse.core.runtime.IStatus;
import org.obeonetwork.dsl.environment.Environment;
import org.obeonetwork.dsl.environment.Namespace;
import org.obeonetwork.dsl.soa.Component;
import org.obeonetwork.dsl.soa.System;
import org.obeonetwork.dsl.soa.gen.swagger.utils.NamespaceGenUtil;
import org.obeonetwork.dsl.soa.gen.swagger.utils.SwaggerFileConverter;
import org.obeonetwork.dsl.soa.gen.swagger.utils.SystemGenUtil;
import org.obeonetwork.dsl.soa.gen.swagger.utils.UnsupportedSwaggerFileException;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.io.Files;

import io.swagger.v3.core.util.Json31;
import io.swagger.v3.core.util.Yaml31;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityScheme.Type;

public class SwaggerImporter {

	private final System soaSystem;
	private final Environment soaEnvironment;

	public SwaggerImporter(System soaSystem, Environment soaEnvironment) {
		this.soaSystem = soaSystem;
		this.soaEnvironment = soaEnvironment;
	}

	/**
	 * Imports inputFilePath as part of an SOA model.
	 * <p>
	 * If the file isn't in an OpenAPI 3.1.0 version, it's converted first.
	 * </p>
	 * 
	 * @param inputFilePath       a supported Swagger/OpenAPI file, see
	 *                            {@link SwaggerFileQuery#getSupportedVersions()}
	 *                            for supported versions.
	 * @param paginationExtension
	 * @return
	 */
	public int importFromFile(String inputFilePath, String paginationExtension) {
		// Validate the source version and prepare a temporary OpenAPI 3.1 file.
		File swgInputFile = new File(inputFilePath);
		SwaggerFileQuery swgFileQuery;
		String swgVersion;
		try {
			swgFileQuery = new SwaggerFileQuery(swgInputFile);
			swgVersion = swgFileQuery.getVersion();
		} catch (JsonProcessingException e) {
			logError(String.format("Invalid file content : %s.", inputFilePath), e);
			return IStatus.ERROR;
		} catch (IOException e) {
			logError("I/O exception.", e);
			return IStatus.ERROR;
		}

		if (!SwaggerFileQuery.isVersionSupported(swgVersion)) {
			logError(String.format("Unsupported format : %s. Supported versions are %s.", swgVersion,
					SwaggerFileQuery.getSupportedVersions()));
			return IStatus.ERROR;
		}

		File swgImportFile = prepareSwgImportFile(swgInputFile, swgVersion);
		if (swgImportFile == null) {
			return IStatus.ERROR;
		}

		// Read the OpenAPI model and restore flows from the source file.
		OpenAPI swgOpenAPI = readSwgOpenAPI(swgImportFile, inputFilePath, swgFileQuery);
		if (swgOpenAPI == null) {
			return IStatus.ERROR;
		}

		// Build the SOA model and attach it only after checking for name collisions.
		return buildAndAttachSoaComponent(swgOpenAPI, paginationExtension);
	}

	/**
	 * Returns a temporary OpenAPI 3.1 file, or logs the failure and returns null.
	 * Conversion warnings are logged and do not determine the final import status.
	 */
	private File prepareSwgImportFile(File swgInputFile, String swgVersion) {
		File swgImportFile;
		try {
			swgImportFile = File.createTempFile(UUID.randomUUID().toString(),
					"." + Files.getFileExtension(swgInputFile.getPath()));
			swgImportFile.deleteOnExit();
			if (!SwaggerFileQuery.isOpenAPI3_1_0Version(swgVersion)) {
				OutputStream outputStream = new FileOutputStream(swgImportFile);
				List<String> parsingWarnings = SwaggerFileConverter.convert(swgInputFile, outputStream);
				if (parsingWarnings != null && !parsingWarnings.isEmpty()) {
					logWarning(String.format("Conversion of file[%s] to OpenAPI 3.1.0: parsing messages:\n%s",
							swgInputFile.getAbsolutePath(), parsingWarnings.toString()));
				}
			} else {
				Files.copy(swgInputFile, swgImportFile);
			}
		} catch (IOException | SecurityException | IllegalArgumentException | UnsupportedSwaggerFileException e) {
			logError(String.format("Cannot convert to OpenAPI 3.1.0 version the file : %s.\"", swgInputFile.getPath()), e);
			return null;
		}

		if (!swgImportFile.exists()) {
			logError("Cannot create a temporary file");
			return null;
		}
		return swgImportFile;
	}

	private OpenAPI readSwgOpenAPI(File swgImportFile, String inputFilePath, SwaggerFileQuery swgFileQuery) {
		ObjectMapper swgMapper = null;
		if (inputFilePath.endsWith(".yaml") || inputFilePath.endsWith(".yml")) {
			swgMapper = Yaml31.mapper();
		} else if (inputFilePath.endsWith(".json")) {
			swgMapper = Json31.mapper();
		}

		try {
			OpenAPI swgOpenAPI = swgMapper.readValue(swgImportFile, OpenAPI.class);
			// SAFRAN-961 - io.swagger.v3 doesn't support OpenId Connect security schemes
			addFlowsToSwgOpenIdConnectSchemes(swgOpenAPI, swgFileQuery);
			return swgOpenAPI;
		} catch (JsonParseException e) {
			logError("Json parsing exception.", e);
		} catch (JsonMappingException e) {
			logError("Json mapping exception.", e);
		} catch (IOException e) {
			logError("I/O exception.", e);
		}
		return null;
	}

	/**
	 * Attaches the generated component and namespace only after both name checks pass.
	 * Preserves the builder's status unless a name collision prevents attachment.
	 */
	private int buildAndAttachSoaComponent(OpenAPI swgOpenAPI, String paginationExtension) {
		SwaggerToSoaBuilder soaComponentBuilder = new SwaggerToSoaBuilder(swgOpenAPI, soaEnvironment,
				paginationExtension);
		int status = soaComponentBuilder.build();
		if (status == IStatus.ERROR) {
			return status;
		}

		Component soaComponent = soaComponentBuilder.getComponent();
		Namespace soaComponentNamespace = soaComponentBuilder.getNamespace();

		if (soaComponent != null
				&& SystemGenUtil.getComponentByName(soaSystem, soaComponent.getName()) != null) {
			logError(String.format("Component with name %s already exists.", soaComponent.getName()));
			status = IStatus.ERROR;
		}

		if (soaComponentNamespace != null
				&& NamespaceGenUtil.getNamespaceByName(soaSystem, soaComponentNamespace.getName()) != null) {
			logError(String.format("Namespace with name %s already exists.", soaComponentNamespace.getName()));
			status = IStatus.ERROR;
		}

		if (status == IStatus.ERROR) {
			return status;
		}
		if (soaComponent != null) {
			soaSystem.getOwnedComponents().add(soaComponent);
		}
		if (soaComponentNamespace != null) {
			soaSystem.getOwnedNamespaces().add(soaComponentNamespace);
		}
		return status;
	}

	/**
	 * Checks the {@link SecurityScheme} of the {@link Components}. If a scheme has
	 * the OpenIDConnect {@link Type}, it gathers the {@link OAuthFlow} it may
	 * contain.
	 * 
	 * This is a workaround the fact that io.swagger.v3 doesn't read OpenId Connect
	 * security schemes.
	 * 
	 * @param swgOpenAPI the parsed {@link OpenAPI} model
	 * @param swgFileQuery the original file, where the flow definitions are still present
	 */
	private void addFlowsToSwgOpenIdConnectSchemes(OpenAPI swgOpenAPI, SwaggerFileQuery swgFileQuery) {
		if (swgOpenAPI.getComponents() != null && swgOpenAPI.getComponents().getSecuritySchemes() != null) {
			swgOpenAPI.getComponents().getSecuritySchemes().entrySet().stream().filter(entry -> entry.getValue() != null
					&& SecurityScheme.Type.OPENIDCONNECT.equals(entry.getValue().getType())).forEach(entry -> {
						try {
							entry.getValue().setFlows(swgFileQuery.getOAuthFlows(entry.getKey()));
						} catch (IOException e) {
							e.printStackTrace();
						}
					});
		}
	}
}
