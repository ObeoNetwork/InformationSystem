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

import static java.util.stream.Collectors.toList;
import static org.obeonetwork.dsl.soa.gen.swagger.HTTPResponseHeaders.ACCEPT_RANGE;
import static org.obeonetwork.dsl.soa.gen.swagger.HTTPResponseHeaders.CONTENT_RANGE;
import static org.obeonetwork.dsl.soa.gen.swagger.HTTPResponseHeaders.LINK;
import static org.obeonetwork.dsl.soa.gen.swagger.HTTPResponseHeaders.X_PAGE_ELEMENT_COUNT;
import static org.obeonetwork.dsl.soa.gen.swagger.HTTPResponseHeaders.X_TOTAL_ELEMENT;
import static org.obeonetwork.dsl.soa.gen.swagger.HTTPStatusCodes.HTTP_206;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.COMPONENT_SCHEMA_$REF;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_FORMAT_INT64;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_IN_BODY;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_IN_COOKIE;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_IN_HEADER;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_IN_PATH;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_IN_QUERY;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_TYPE_INTEGER;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_TYPE_OBJECT;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_TYPE_STRING;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.createPrimitiveTypeSchema;
import static org.obeonetwork.dsl.soa.gen.swagger.PropertiesExtensionsHelper.addPropertiesExtensionsFromSoaToSwg;
import static org.obeonetwork.dsl.soa.gen.swagger.utils.ConstrainableElementGenUtil.isTextual;
import static org.obeonetwork.utils.common.StringUtils.EMPTY_STRING;
import static org.obeonetwork.utils.common.StringUtils.emptyIfNull;
import static org.obeonetwork.utils.common.StringUtils.isNullOrWhite;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.obeonetwork.dsl.entity.EntityPackage;
import org.obeonetwork.dsl.environment.Attribute;
import org.obeonetwork.dsl.environment.ConstrainableElement;
import org.obeonetwork.dsl.environment.Enumeration;
import org.obeonetwork.dsl.environment.Property;
import org.obeonetwork.dsl.environment.Reference;
import org.obeonetwork.dsl.environment.StructuredType;
import org.obeonetwork.dsl.environment.Type;
import org.obeonetwork.dsl.environment.design.services.TypesServices;
import org.obeonetwork.dsl.soa.ApiKeyLocation;
import org.obeonetwork.dsl.soa.Component;
import org.obeonetwork.dsl.soa.ExpositionKind;
import org.obeonetwork.dsl.soa.Flow;
import org.obeonetwork.dsl.soa.FlowType;
import org.obeonetwork.dsl.soa.Information;
import org.obeonetwork.dsl.soa.ParameterPassingMode;
import org.obeonetwork.dsl.soa.Scope;
import org.obeonetwork.dsl.soa.SecurityApplication;
import org.obeonetwork.dsl.soa.SecuritySchemeType;
import org.obeonetwork.dsl.soa.Service;
import org.obeonetwork.dsl.soa.gen.swagger.utils.ComponentGenUtil;
import org.obeonetwork.dsl.soa.gen.swagger.utils.ExampleGenUtil;
import org.obeonetwork.dsl.soa.gen.swagger.utils.OperationGenUtil;
import org.obeonetwork.dsl.soa.gen.swagger.utils.ParameterGenUtil;
import org.obeonetwork.dsl.soa.gen.swagger.utils.PropertyGenUtil;
import org.obeonetwork.dsl.soa.gen.swagger.utils.ServiceGenUtil;
import org.obeonetwork.utils.common.EObjectUtils;
import org.obeonetwork.utils.common.StringUtils;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;

@SuppressWarnings("unchecked")
public class SoaToSwaggerBuilder {

	public static final String SOA_SIZE_PARAMETER_NAME = "size";
	public static final String SOA_PAGE_PARAMETER_NAME = "page";

	private static final String QUALIFIED_TYPE_NAME_SEPARATOR = "_";

	private OpenAPI swgOpenAPI;

	private Component soaComponent;

	private Collection<Type> soaExposedTypes = null;
	private Map<Type, String> soaExposedTypeKeys = null;

	private boolean computeShortestKey = false;

	private int status;

	public SoaToSwaggerBuilder(Component soaComponent) {
		this.soaComponent = soaComponent;
	}

	public int build() {
		status = IStatus.OK;

		createSwgOpenAPI();

		return status;
	}

	private void logError(String message, EObject incriminatedElement) {
		Activator.logError(message + "\nModel path: " + EObjectUtils.getNameOrElseTypeNamesPath(incriminatedElement));
		status = IStatus.ERROR;
	}

	private void logWarning(String message, EObject incriminatedElement) {
		Activator.logError(message + "\nModel path: " + EObjectUtils.getNameOrElseTypeNamesPath(incriminatedElement));
		if (status != IStatus.ERROR) {
			status = IStatus.WARNING;
		}
	}

	public OpenAPI getOpenAPI() {
		return swgOpenAPI;
	}

	private OpenAPI createSwgOpenAPI() {
		swgOpenAPI = new OpenAPI();
		swgOpenAPI.setComponents(new Components());

		addPropertiesExtensionsFromSoaToSwg(soaComponent, swgOpenAPI);

		if (!validatePreConditions()) {
			return swgOpenAPI;
		}

		buildSwgHeader();
		buildSwgTags();
		buildSwgSecuritySchemes();
		buildSwgSchemas();
		buildSwgGlobalSecurity();
		buildSwgPaths();

		return swgOpenAPI;
	}

	private boolean validatePreConditions() {
		boolean validationOk = true;

		Set<String> operationNames = new HashSet<>();

		for (org.obeonetwork.dsl.soa.Operation soaOperation : soaComponent.getOwnedServices().stream()
				.map(soaService -> soaService.getOwnedInterface()).filter(Objects::nonNull).flatMap(soaInterface -> soaInterface.getOwnedOperations().stream())
				.collect(toList())) {
			if (operationNames.contains(soaOperation.getName())) {
				logError(String.format(
						"Multiple operations with the same name : \"%s\". Can't generate OpenAPI compliant specification file.",
						soaOperation.getName()), EObjectUtils.getContainer(soaOperation, Service.class));
				validationOk = false;
			} else {
				operationNames.add(soaOperation.getName());
			}
		}

		return validationOk;
	}

	private void buildSwgTags() {
		soaComponent.getProvidedServices().forEach(soaService -> swgOpenAPI.addTagsItem(createSwgTag(soaService)));
	}

	private Tag createSwgTag(Service soaService) {
		Tag swgTag = new Tag();
		swgTag.setName(soaService.getName());
		if (!StringUtils.isNullOrWhite(soaService.getDescription())) {
			swgTag.setDescription(soaService.getDescription());
		}

		addPropertiesExtensionsFromSoaToSwg(soaService, swgTag);

		return swgTag;
	}
	
	/**
	 * Build the global Security Requirements that apply on all operations.
	 */
	private void buildSwgGlobalSecurity() {
		List<org.obeonetwork.dsl.soa.Operation> soaRestOperations = soaComponent.getProvidedServices().stream()
				.map(soaService -> soaService.getOwnedInterface()).filter(Objects::nonNull)
				.flatMap(soaInterface -> soaInterface.getOwnedOperations().stream()).filter(soaOperation -> soaOperation.getExposition() == ExpositionKind.REST)
				.toList();
		
		// Look for Security Applications configured the same way among all operations
		List<SecurityApplication> soaGlobalSecurityApplications = new ArrayList<>();
		if (!soaRestOperations.isEmpty()) {
			soaGlobalSecurityApplications.addAll(soaRestOperations.get(0).getAllSecurityApplications());
		}
		for(org.obeonetwork.dsl.soa.Operation soaOperation : soaRestOperations) {
			if(soaGlobalSecurityApplications.isEmpty()) break;
			soaGlobalSecurityApplications = soaGlobalSecurityApplications.stream().filter( //
					soaGlobalSecurityApplication -> soaOperation.getAllSecurityApplications().stream() //
						.anyMatch(soaOperationSecurityApplication -> areSoaSecurityApplicationsEquivalent(soaGlobalSecurityApplication, soaOperationSecurityApplication)) //
			).toList();
		}
		
		// Declare the global security requirements in the OpenAPI model
		for(SecurityApplication soaGlobalSecurityApplication : soaGlobalSecurityApplications) {
			SecurityRequirement swgSecurityRequirement = new SecurityRequirement();
			swgSecurityRequirement.addList(soaGlobalSecurityApplication.getSecurityScheme().getName(),
					soaGlobalSecurityApplication.getScopes().stream().map(Scope::getName).toList());
			swgOpenAPI.addSecurityItem(swgSecurityRequirement);
		}
	}

	private boolean areSoaSecurityApplicationsEquivalent(SecurityApplication soaSecurityApplication1,	SecurityApplication soaSecurityApplication2) {
		return soaSecurityApplication1.getSecurityScheme() == soaSecurityApplication2.getSecurityScheme() &&
				new HashSet<>(soaSecurityApplication1.getScopes()).equals(new HashSet<>(soaSecurityApplication2.getScopes()));
	}

	private void buildSwgSecuritySchemes() {
		soaComponent.getSecuritySchemes().forEach(soaSecurityScheme -> { 
			if(StringUtils.isNullOrWhite(soaSecurityScheme.getName())) {
				logError("Cannot export a Security Scheme with no name.", soaSecurityScheme);
			} else {
				swgOpenAPI.getComponents()
				.addSecuritySchemes(soaSecurityScheme.getName(), createSwgSecurityScheme(soaSecurityScheme));
			}
		});
	}

	private SecurityScheme createSwgSecurityScheme(org.obeonetwork.dsl.soa.SecurityScheme soaSecurityScheme) {
		SecurityScheme swgSecurityScheme = new SecurityScheme();

		if (!StringUtils.isNullOrWhite(soaSecurityScheme.getDescription())) {
			swgSecurityScheme.setDescription(soaSecurityScheme.getDescription());
		}

		SecurityScheme.Type swgType = toSwg(soaSecurityScheme.getType());
		swgSecurityScheme.setType(swgType);

		switch (swgType) {
		case APIKEY:
			SecurityScheme.In swgApiKeyLocation = toSwg(soaSecurityScheme.getApiKeyLocation());
			swgSecurityScheme.setIn(swgApiKeyLocation);
			swgSecurityScheme.setName(soaSecurityScheme.getKey());
			break;
		case HTTP:
			if (soaSecurityScheme.getFormat() != null)
				swgSecurityScheme.setBearerFormat(soaSecurityScheme.getFormat());
			swgSecurityScheme.setScheme(soaSecurityScheme.getHttpScheme().getLiteral());
			break;
		case OAUTH2:
			swgSecurityScheme.setFlows(createSwgOAuthFlows(soaSecurityScheme.getFlows()));
			break;
		case OPENIDCONNECT:
			swgSecurityScheme.setOpenIdConnectUrl(soaSecurityScheme.getConnectURL());
			if(soaSecurityScheme.getFlows().stream().anyMatch(soaFlow -> soaFlow.getFlowType() == FlowType.AUTHORIZATIONCODE &&
					soaSecurityScheme.getFlows().size() > 1)) {
				logWarning(String.format(
					"SecurityScheme[name=%s]: Flows not exported because they are not allowed for OPEN_ID_CONNECT type",
					soaSecurityScheme.getName()), soaSecurityScheme);
			}
			break;
		}

		addPropertiesExtensionsFromSoaToSwg(soaSecurityScheme, swgSecurityScheme);

		return swgSecurityScheme;
	}

	private OAuthFlows createSwgOAuthFlows(Collection<Flow> soaFlows) {
		OAuthFlows swgOAuthFlows = new OAuthFlows();

		for (Flow soaFlow : soaFlows) {
			OAuthFlow swgOAuthFlow = createSwgOAuthFlow(soaFlow);
			switch (soaFlow.getFlowType()) {
			case AUTHORIZATIONCODE:
				swgOAuthFlows.setAuthorizationCode(swgOAuthFlow);
				break;
			case CREDENTIALS:
				swgOAuthFlows.setClientCredentials(swgOAuthFlow);
				break;
			case IMPLICIT:
				swgOAuthFlows.implicit(swgOAuthFlow);
				break;
			case PASSWORD:
				swgOAuthFlows.password(swgOAuthFlow);
				break;
			}
			soaFlow.getScopes();
		}

		return swgOAuthFlows;
	}

	private OAuthFlow createSwgOAuthFlow(Flow soaFlow) {
		OAuthFlow swgOAuthFlow = new OAuthFlow();
		swgOAuthFlow.setAuthorizationUrl(soaFlow.getAuthorizationURL());
		swgOAuthFlow.setRefreshUrl(soaFlow.getRefreshURL());
		swgOAuthFlow.setTokenUrl(soaFlow.getTokenURL());

		Scopes swgScopes = new Scopes();

		soaFlow.getScopes().forEach(soaScope -> {
			if(StringUtils.isNullOrWhite(soaScope.getName())) {
				logError("Cannot export a Scope with no name.", soaScope);
			} else {
				swgScopes.addString(soaScope.getName(), soaScope.getSummary());
			}
		});

		swgOAuthFlow.setScopes(swgScopes);
		return swgOAuthFlow;
	}

	private SecurityScheme.Type toSwg(SecuritySchemeType soaSecuritySchemeType) {
		SecurityScheme.Type swgSecuritySchemeType = null;

		switch (soaSecuritySchemeType) {
		case API_KEY:
			swgSecuritySchemeType = SecurityScheme.Type.APIKEY;
			break;
		case HTTP:
			swgSecuritySchemeType = SecurityScheme.Type.HTTP;
			break;
		case OAUTH2:
			swgSecuritySchemeType = SecurityScheme.Type.OAUTH2;
			break;
		case OPEN_ID_CONNECT:
			swgSecuritySchemeType = SecurityScheme.Type.OPENIDCONNECT;
			break;
		}

		return swgSecuritySchemeType;
	}

	private SecurityScheme.In toSwg(ApiKeyLocation soaApiKeyLocation) {
		SecurityScheme.In swgSecuritySchemeIn = null;

		switch (soaApiKeyLocation) {
		case COOKIE:
			swgSecuritySchemeIn = SecurityScheme.In.COOKIE;
			break;
		case HEADER:
			swgSecuritySchemeIn = SecurityScheme.In.HEADER;
			break;
		case QUERY:
			swgSecuritySchemeIn = SecurityScheme.In.QUERY;
			break;
		}
		return swgSecuritySchemeIn;
	}

	//// Header ////

	private void buildSwgHeader() {
		swgOpenAPI.setInfo(createSwgInfo());
		final List<Server> swgServers = createSwgServers();
		if(!swgServers.isEmpty()) {
			swgOpenAPI.setServers(swgServers);
		}
	}

	/**
	 * Creates a new {@link Info} object that matches the data from SOA
	 * {@link Information}
	 * 
	 * @return a new {@link Info}
	 */
	private Info createSwgInfo() {
		Info swgInfo = new Info();
		swgInfo.setTitle(ComponentGenUtil.getName(soaComponent));

		if (!StringUtils.isNullOrWhite(soaComponent.getDescription())) {
			swgInfo.setDescription(soaComponent.getDescription());
		}

		if (soaComponent.getInformation() != null) {
			Information soaInformation = soaComponent.getInformation();

			if (soaInformation.getTermsOfService() != null) {
				swgInfo.setTermsOfService(soaInformation.getTermsOfService());
			}

			String apiVersionToBeExported = ComponentGenUtil.getApiVersionOrDefault(soaComponent);
			if (!isNullOrWhite(apiVersionToBeExported)) {
				swgInfo.setVersion(apiVersionToBeExported);
			}

			addPropertiesExtensionsFromSoaToSwg(soaComponent.getInformation(), swgInfo);
		}

		// info.setVersion(soaComponent.getApiVersion());
		swgInfo.setLicense(createSwgLicense());
		swgInfo.setContact(createSwgContact());

		return swgInfo;
	}

	/**
	 * Creates a {@link License} matching the
	 * {@link org.obeonetwork.dsl.soa.License} of a Soa {@link Information}
	 * 
	 * @return a new {@link License}
	 */
	private License createSwgLicense() {
		License swgLicense = new License();

		if (soaComponent.getLicense() != null) {
			org.obeonetwork.dsl.soa.License soaLicense = soaComponent.getLicense();

			swgLicense.setName(emptyIfNull(soaLicense.getName()));
			swgLicense.setUrl(emptyIfNull(soaLicense.getURL()));
			if(!StringUtils.isNullOrWhite(soaLicense.getIdentifier())) {
				swgLicense.setIdentifier(soaLicense.getIdentifier());
			}

			addPropertiesExtensionsFromSoaToSwg(soaComponent.getLicense(), swgLicense);
		}

		return swgLicense;
	}

	/**
	 * Creates a new {@link Contact} that matches the
	 * {@link org.obeonetwork.dsl.soa.Contact} of Soa {@link Information}.
	 * 
	 * @return a new {@link Contact}
	 */
	private Contact createSwgContact() {
		Contact swgContact = new Contact();
		if (soaComponent.getContact() != null) {
			org.obeonetwork.dsl.soa.Contact soaContact = soaComponent.getContact();

			if (soaContact.getEmail() != null)
				swgContact.setEmail(soaContact.getEmail());

			if (soaContact.getName() != null)
				swgContact.setName(soaContact.getName());

			if (soaContact.getURL() != null)
				swgContact.setUrl(soaContact.getURL());

			addPropertiesExtensionsFromSoaToSwg(soaComponent.getContact(), swgContact);
		}

		return swgContact;
	}

	private List<Server> createSwgServers() {
		if (falseForFutureEvolution()) {
			// Handle multiple servers
		}

		List<Server> swgServers = new ArrayList<>();
		soaComponent.getServers().stream().forEach(soaServer -> {
			Server swgServer = new Server();
			swgServer.setUrl(soaServer.getURL().trim());
			if(!StringUtils.isNullOrWhite(soaServer.getDescription())) {
				swgServer.setDescription(soaServer.getDescription());
			}

			swgServers.add(swgServer);

			addPropertiesExtensionsFromSoaToSwg(soaServer, swgServer);
		});

		return swgServers;
	}

	//// Schemas ////

	private void buildSwgSchemas() {
		soaExposedTypes = ComponentGenUtil.getExposedTypes(soaComponent);

		// Compute the exposed Soa Types keys
		soaExposedTypeKeys = new HashMap<>();

		if (soaExposedTypes.size() == 1) {
			Type soaType = soaExposedTypes.iterator().next();
			soaExposedTypeKeys.put(soaType, soaType.getName());
		} else {
			if (computeShortestKey) {
				Map<String, Type> soaTypesByKey = new HashMap<>();
				for (Type soaType : soaExposedTypes) {
					String key = computeSoaTypeKey(soaType, EMPTY_STRING);

					// While computed key is already in use
					while (soaTypesByKey.get(key) != null) {
						// Compute a longer key for both objects matching the key
						Type soaOtherType = soaTypesByKey.remove(key);
						String otherKey = computeSoaTypeKey(soaOtherType, key);
						soaTypesByKey.put(otherKey, soaOtherType);

						key = computeSoaTypeKey(soaType, key);
					}
					soaTypesByKey.put(key, soaType);
				}

				soaTypesByKey.entrySet().forEach(soaTypeEntry -> soaExposedTypeKeys.put(soaTypeEntry.getValue(), soaTypeEntry.getKey()));
			} else {
				List<String> keys = new ArrayList<>();
				for (Type soaType : soaExposedTypes) {
					keys.add(computeSoaTypeLongKey(soaType));
				}

				// Computes the minimal index allowing to cut the beginning of the keys without
				// loosing differentiation
				int disambiguationIndex = 0;
				if (!keys.isEmpty() && !keys.get(0).isEmpty()) {
					boolean isCharAtIndexCommon = true;
					while (isCharAtIndexCommon && disambiguationIndex < keys.get(0).length()) {
						char charAtIndex = keys.get(0).charAt(disambiguationIndex);
						int keyIndex = 1;
						while (isCharAtIndexCommon && keyIndex < keys.size()) {
							isCharAtIndexCommon = isCharAtIndexCommon
									&& disambiguationIndex < keys.get(keyIndex).length()
									&& keys.get(keyIndex).charAt(disambiguationIndex) == charAtIndex;
							keyIndex++;
						}
						if (isCharAtIndexCommon) {
							disambiguationIndex++;
						}
					}
				}

				for (Type soaType : soaExposedTypes) {
					String soaTypeLongKey = computeSoaTypeLongKey(soaType);

					// Ensure to keep the full name of the soaType as the minimal string for the key
					int index = Math.min(disambiguationIndex, soaTypeLongKey.length() - asQNSegment(soaType).length());

					soaExposedTypeKeys.put(soaType, soaTypeLongKey.substring(index));
				}
			}
		}

		// Build the schemas
		soaExposedTypes.stream().sorted(Comparator.comparing(soaType -> getSoaTypeKey(soaType))) // sort types so the generation is
																						// always in the same order
				.forEach(soaExposedType -> buildSwgSchema(soaExposedType));

	}

	private String computeSoaTypeLongKey(Type soaType) {
		StringBuffer computedKey = new StringBuffer(soaType.getName());
		Object qnElement = getQNParent(soaType);
		while (qnElement != null) {
			computedKey.insert(0, QUALIFIED_TYPE_NAME_SEPARATOR);
			computedKey.insert(0, asQNSegment(qnElement));
			qnElement = getQNParent(qnElement);
		}

		return computedKey.toString();
	}

	private String computeSoaTypeKey(Type soaType, String key) {
		StringBuffer computedKey = new StringBuffer(asQNSegment(soaType));
		Object parent = getQNParent(soaType);
		while (computedKey.length() <= key.length() && parent != null) {
			computedKey.insert(0, QUALIFIED_TYPE_NAME_SEPARATOR);
			computedKey.insert(0, asQNSegment(parent));
			parent = getQNParent(parent);
		}

		return computedKey.toString();
	}

	private String asQNSegment(Object qnElement) {
		String qnSegment = null;
		if (qnElement instanceof EObject) {
			EObject eObject = (EObject) qnElement;
			EStructuralFeature nameFeature = eObject.eClass().getEStructuralFeature("name");
			if (nameFeature != null) {
				qnSegment = (String) eObject.eGet(nameFeature);
			}
			if (isNullOrWhite(qnSegment)) {
				if (eObject.eClass() == EntityPackage.eINSTANCE.getRoot()) {
					qnSegment = "Entities";
				} else {
					qnSegment = eObject.eClass().getName();
				}
			}
		} else if (qnElement instanceof Resource) {
			Resource resource = (Resource) qnElement;
			qnSegment = resource.getURI().lastSegment();
		}

		return qnSegment.replaceAll("\\.", QUALIFIED_TYPE_NAME_SEPARATOR);
	}

	private Object getQNParent(Object qnElement) {
		Object parent = null;

		if (qnElement instanceof Resource) {
			return null;
		}

		if (qnElement instanceof EObject) {
			EObject eObject = (EObject) qnElement;

			parent = eObject.eContainer();
			if (parent == null) {
				parent = eObject.eResource();
			}
		}

		// Skip the model root and move to the containing resource
		if (parent instanceof EObject && isModelRoot((EObject) parent)) {
			parent = getQNParent(parent);
		}

		return parent;
	}

	private boolean isModelRoot(EObject eObject) {
		return (!(eObject instanceof Resource))
				&& (eObject.eContainer() == null || eObject.eContainer() instanceof Resource);
	}

	private void buildSwgSchema(Type soaType) {
		String soaTypeKey = getSoaTypeKey(soaType);
		swgOpenAPI.getComponents().addSchemas(soaTypeKey, createSwgSchema(soaType));
	}

	private <T> Schema<T> createSwgSchema(String type, String format) {
		Schema<T> swgSchema = new Schema<>();
		swgSchema.setTypes(Set.of(type));
		swgSchema.setFormat(format);
		return swgSchema;
	}

	private Schema<Object> createSwgSchema(Type soaType) {
		Schema<Object> swgSchema = null;
		if (soaType instanceof Enumeration) {
			swgSchema = createSwgEnumerationSchema((Enumeration) soaType);
		} else if (soaType instanceof StructuredType) {
			swgSchema = createSwgStructuredTypeSchema((StructuredType) soaType);
		}

		if (!StringUtils.isNullOrWhite(soaType.getDescription())) {
			swgSchema.setDescription(soaType.getDescription());
		}

		addPropertiesExtensionsFromSoaToSwg(soaType, swgSchema);

		return swgSchema;
	}

	private Schema<Object> createSwgEnumerationSchema(Enumeration soaEnumeration) {
		Schema<Object> swgSchema = createSwgSchema(OPEN_API_TYPE_STRING, null);
		soaEnumeration.getLiterals().forEach(soaLiteral -> swgSchema.addEnumItemObject(soaLiteral.getName()));
		return swgSchema;
	}

	private Schema<Object> createSwgStructuredTypeSchema(StructuredType soaStructuredType) {
		Schema<Object> swgSchema = createSwgSchema(OPEN_API_TYPE_OBJECT, null);

		for (Attribute soaAttribute : soaStructuredType.getOwnedAttributes()) {
			buildSwgProperty(swgSchema, soaAttribute);
		}

		for (Reference soaReference : soaStructuredType.getOwnedReferences()) {
			buildSwgProperty(swgSchema, soaReference);
		}

		if (soaStructuredType.getSupertype() != null) {
			swgSchema = createSwgComposedSchema(swgSchema, soaStructuredType.getSupertype());
		}

		for (Attribute soaAttribute : TypesServices.getAssociatedTypesAttributes(soaStructuredType)) {
			buildSwgProperty(swgSchema, soaAttribute);
		}

		return swgSchema;
	}

	private Schema<Object> createSwgComposedSchema(Schema<Object> swgSchema, StructuredType soaSuperType) {
		ComposedSchema swgComposedSchema = null;

		if (swgSchema instanceof ComposedSchema) {
			swgComposedSchema = (ComposedSchema) swgSchema;
		} else {
			swgComposedSchema = new ComposedSchema();
			swgComposedSchema.addAllOfItem(swgSchema);
		}

		swgComposedSchema.addAllOfItem(createSwgTypeUseSchema(soaSuperType));
		return swgComposedSchema;
	}

	private void buildSwgProperty(Schema<Object> swgSchema, Property soaProperty) {
		swgSchema.addProperties(soaProperty.getName(), createSwgPropertySchema(soaProperty));
		if (PropertyGenUtil.isRequired(soaProperty)) {
			swgSchema.addRequiredItem(soaProperty.getName());
		}
	}

	private Schema<Object> createSwgPropertySchema(Property soaProperty) {
		Schema<Object> swgSchema = createSwgTypeUseSchema(PropertyGenUtil.getType(soaProperty));

		// Set read only
		if (soaProperty.isIsIdentifier()) {
			swgSchema.readOnly(true);
		}

		// Set default value
		if (falseForFutureEvolution()) {
//        	schema.setDefault(defaultValue);
		}

		if (PropertyGenUtil.isMany(soaProperty)) {
			swgSchema = createSwgArraySchema(swgSchema, soaProperty);
		} else if (shouldCreateSwgAllOfSchema(swgSchema, soaProperty)) {
			swgSchema = createSwgAllOfSchema(swgSchema);
		}
		addPropertiesExtensionsFromSoaToSwg(soaProperty, swgSchema);

		if (soaProperty instanceof ConstrainableElement) {
			// Value Constraints
			addValueConstraintsFromSoaToSwg((ConstrainableElement) soaProperty, swgSchema);
		}

		if (!StringUtils.isNullOrWhite(soaProperty.getDescription())) {
			swgSchema.setDescription(soaProperty.getDescription());
		}

		return swgSchema;
	}

	private void addValueConstraintsFromSoaToSwg(final ConstrainableElement soaConstrainableElement, final Schema<Object> swgSchema) {

		if(!isNullOrWhite(soaConstrainableElement.getMinimum())) {
			if (isTextual(soaConstrainableElement)) {
				try {
					Integer minimum = Integer.valueOf(soaConstrainableElement.getMinimum());
					swgSchema.setMinLength(minimum);
				} catch (NumberFormatException e) {
					logError(String.format("Minimum length constraint of textual value cannot be parsed to integer: %s",
							soaConstrainableElement.getMinimum()), soaConstrainableElement);
				}
			} else {
				try {
					BigDecimal minimum = new BigDecimal(soaConstrainableElement.getMinimum());
					swgSchema.setMinimum(minimum);
				} catch (Exception e) {
					logError(String.format("Minimum value cannot be parsed to decimal number: %s",
							soaConstrainableElement.getMinimum()), soaConstrainableElement);
				}
			}
		}
		
		if(!isNullOrWhite(soaConstrainableElement.getMaximum())) {
			if (isTextual(soaConstrainableElement)) {
				try {
					Integer maximum = Integer.valueOf(soaConstrainableElement.getMaximum());
					swgSchema.setMaxLength(maximum);
				} catch (NumberFormatException e) {
					logError(String.format("Maximum length constraint of textual value cannot be parsed to integer: %s",
							soaConstrainableElement.getMaximum()), soaConstrainableElement);
				}
			} else {
				try {
					BigDecimal maximum = new BigDecimal(soaConstrainableElement.getMaximum());
					swgSchema.setMaximum(maximum);
				} catch (Exception e) {
					logError(String.format("Maximum value cannot be parsed to decimal number: %s",
							soaConstrainableElement.getMaximum()), soaConstrainableElement);
				}
			}
		}
		
		if(!isNullOrWhite(soaConstrainableElement.getPattern())) {
			swgSchema.setPattern(soaConstrainableElement.getPattern());
		}
		
	}

	private boolean shouldCreateSwgAllOfSchema(Schema<Object> swgSchema, Property soaProperty) {
		return swgSchema.get$ref() != null
				&& !PropertiesExtensionsHelper.getPropertiesExtensionForSwaggerContext(soaProperty, swgSchema).isEmpty();
	}

	private ComposedSchema createSwgAllOfSchema(Schema<Object> swgSchema) {
		ComposedSchema swgComposedSchema = new ComposedSchema();
		swgComposedSchema.addAllOfItem(swgSchema);
		return swgComposedSchema;
	}

	private Schema<Object> createSwgArraySchema(Schema<Object> swgSchema, Property soaProperty) {
		ArraySchema swgArraySchema = new ArraySchema();
		int lowerBound = PropertyGenUtil.getLowerBound(soaProperty);
		if (lowerBound > 0) {
			swgArraySchema.minItems(lowerBound);
		}
		swgArraySchema.setItems(swgSchema);
		return swgArraySchema;
	}

	private Schema<Object> createSwgTypeUseSchema(Type soaType) {
		Schema<Object> swgSchema = null;
		if (soaType == null) {
			swgSchema = new Schema<>();
		} else if (soaType instanceof StructuredType || soaType instanceof Enumeration) {
			swgSchema = new Schema<>();
			swgSchema.set$ref(getSwgType$ref(soaType));
		} else {
			swgSchema = createPrimitiveTypeSchema(soaType.getName());
		}

		if (swgSchema == null) {
			logError(String.format("Unsupported type : %s.", soaType.getName()), soaType);
			swgSchema = new Schema<>();
		}
		return swgSchema;
	}

	private String getSwgType$ref(Type soaType) {
		StringBuilder reference = new StringBuilder(COMPONENT_SCHEMA_$REF);
		reference.append(getSoaTypeKey(soaType));
		return reference.toString();
	}

	private String getSoaTypeKey(Type soaType) {
		return soaExposedTypeKeys.get(soaType);
	}

	//// Paths ////

	private void buildSwgPaths() {
		Paths swgPaths = new Paths();
		addPropertiesExtensionsFromSoaToSwg(soaComponent, swgPaths);
		swgOpenAPI.setPaths(swgPaths);

		soaComponent.getProvidedServices().stream().map(soaService -> soaService.getOwnedInterface())
				.filter(soaInterface -> soaInterface != null).flatMap(soaInterface -> soaInterface.getOwnedOperations().stream())
				.filter(soaOperation -> soaOperation.getExposition() == ExpositionKind.REST)
				.forEach(soaOperation -> buildSwgPathItem(soaOperation));
	}

	private void buildSwgPathItem(org.obeonetwork.dsl.soa.Operation soaOperation) {

		String operationUri = getSoaOperationUri(soaOperation);

		PathItem swgPathItem = getOrCreateSwgPathItem(operationUri);
		addPropertiesExtensionsFromSoaToSwg(soaOperation, swgPathItem);

		Operation swgOperation = createSwgOperation(soaOperation);
		switch (soaOperation.getVerb()) {
		case GET:
			swgPathItem.setGet(swgOperation);
			break;
		case PUT:
			swgPathItem.setPut(swgOperation);
			break;
		case POST:
			swgPathItem.setPost(swgOperation);
			break;
		case DELETE:
			swgPathItem.setDelete(swgOperation);
			break;
		default:
			break;
		}

		// Add servers
		soaOperation.getServers().stream().forEach(soaServer -> {
			Server swgServer = new Server();
			swgServer.setUrl(soaServer.getURL());
			if(!StringUtils.isNullOrWhite(soaServer.getDescription())) {
				swgServer.setDescription(soaServer.getDescription());
			}
			addPropertiesExtensionsFromSoaToSwg(soaServer, swgServer);
			swgPathItem.addServersItem(swgServer);
		});
	}

	private String getSoaOperationUri(org.obeonetwork.dsl.soa.Operation soaOperation) {
		StringBuilder soaOperationUri = new StringBuilder();
		soaOperationUri.append(emptyIfNull(soaOperation.getURI()));

		Service soaService = OperationGenUtil.getService(soaOperation);
		soaOperationUri.insert(0, emptyIfNull(soaService.getURI()));

		Component soaComponent = ServiceGenUtil.getComponent(soaService);
		soaOperationUri.insert(0, emptyIfNull(soaComponent.getURI()));

		return soaOperationUri.toString();
	}

	private PathItem getOrCreateSwgPathItem(String uri) {
		PathItem swgPathItem = swgOpenAPI.getPaths().get(uri);
		if (swgPathItem == null) {
			swgPathItem = new PathItem();
			swgOpenAPI.getPaths().addPathItem(uri, swgPathItem);
		}
		return swgPathItem;
	}

	private Operation createSwgOperation(org.obeonetwork.dsl.soa.Operation soaOperation) {
		Operation swgOperation = new Operation();
		swgOperation.operationId(soaOperation.getName());

		swgOperation.addTagsItem(OperationGenUtil.getService(soaOperation).getName());
//		swgOperation.summary(soaOperation.getDescription());
		if (!StringUtils.isNullOrWhite(soaOperation.getDescription())) {
			swgOperation.description(soaOperation.getDescription());
		}
//		swgOperation.deprecated(soaOperation.isDeprecated());

		if (soaOperation.isPaged() && getSoaPagedOutputParameters(soaOperation).isEmpty()) {
			logWarning(String.format("Paged operation %s defines no paginable output parameter.", 
					soaOperation.getName()), soaOperation);
		}

		buildSwgParameters(swgOperation, soaOperation);
		buildSwgApiResponses(swgOperation, soaOperation);

		for (org.obeonetwork.dsl.soa.SecurityApplication soaSecurityApplication : soaOperation.getAllSecurityApplications()) {
			if(!matchesAnySwgGlobalSecurityRequirement(soaSecurityApplication)) {
				SecurityRequirement swgSecurityRequirement = new SecurityRequirement();
				swgSecurityRequirement.addList(soaSecurityApplication.getSecurityScheme().getName(),
						soaSecurityApplication.getScopes().stream().map(Scope::getName).toList());
				swgOperation.addSecurityItem(swgSecurityRequirement);
			}
		}

		addPropertiesExtensionsFromSoaToSwg(soaOperation, swgOperation);

		return swgOperation;
	}

	private boolean matchesAnySwgGlobalSecurityRequirement(SecurityApplication soaSecurityApplication) {
		if(swgOpenAPI.getSecurity() == null) {
			return false;
		}
		String securitySchemeName = soaSecurityApplication.getSecurityScheme().getName();
		return swgOpenAPI.getSecurity().stream().anyMatch(swgSecurityRequirement -> swgSecurityRequirement.containsKey(securitySchemeName) &&
				new HashSet<>(swgSecurityRequirement.get(securitySchemeName)).equals(new HashSet<>(soaSecurityApplication.getScopes().stream().map(soaScope -> soaScope.getName()).toList())));
	}

	private void buildSwgApiResponses(Operation swgOperation, org.obeonetwork.dsl.soa.Operation soaOperation) {
		swgOperation.setResponses(createSwgApiResponses(soaOperation));
	}

	private ApiResponses createSwgApiResponses(org.obeonetwork.dsl.soa.Operation soaOperation) {
		ApiResponses swgApiResponses = new ApiResponses();

		OperationGenUtil.getOutput(soaOperation)
				.forEach(soaOutputParameter -> buildSwgApiResponse(swgApiResponses, soaOutputParameter));

		OperationGenUtil.getFault(soaOperation)
				.forEach(soaFaultParameter -> buildSwgApiResponse(swgApiResponses, soaFaultParameter));

		addPropertiesExtensionsFromSoaToSwg(soaOperation, swgApiResponses);

		return swgApiResponses;
	}

	private void buildSwgApiResponse(ApiResponses swgApiResponses, org.obeonetwork.dsl.soa.Parameter soaOutputParameter) {
		String statusCode = soaOutputParameter.getStatusCode();
		if (isNullOrWhite(statusCode)) {
			logError(String.format("Output parameter %s of operation %s doesn't define a status code.",
					soaOutputParameter.getName(), ParameterGenUtil.getOperation(soaOutputParameter).getName()), soaOutputParameter);
		} else {
			ApiResponse swgApiResponse = createSwgApiResponse(soaOutputParameter);
			addPropertiesExtensionsFromSoaToSwg(soaOutputParameter, swgApiResponse);
			swgApiResponses.addApiResponse(statusCode, swgApiResponse);
		}
	}

	private ApiResponse createSwgApiResponse(org.obeonetwork.dsl.soa.Parameter soaOutputParameter) {
		ApiResponse swgApiResponse = new ApiResponse();
		String description = getSwgParameterDescription(soaOutputParameter);
		if(!StringUtils.isNullOrWhite(description)) {
			swgApiResponse.setDescription(description);
		}
		org.obeonetwork.dsl.soa.Operation soaOperation = ParameterGenUtil.getOperation(soaOutputParameter);

		if (soaOperation.isPaged() && getSoaPagedOutputParameters(soaOperation).contains(soaOutputParameter)) {
			swgApiResponse.addHeaderObject(X_TOTAL_ELEMENT,
					createSwgResponseHeader(OPEN_API_TYPE_INTEGER, OPEN_API_FORMAT_INT64));
			swgApiResponse.addHeaderObject(X_PAGE_ELEMENT_COUNT,
					createSwgResponseHeader(OPEN_API_TYPE_INTEGER, OPEN_API_FORMAT_INT64));
			swgApiResponse.addHeaderObject(ACCEPT_RANGE, createSwgResponseHeader(OPEN_API_TYPE_STRING, null));
			swgApiResponse.addHeaderObject(CONTENT_RANGE, createSwgResponseHeader(OPEN_API_TYPE_STRING, null));
			swgApiResponse.addHeaderObject(LINK, createSwgResponseHeader(OPEN_API_TYPE_STRING, null));
		}

		if (soaOutputParameter.getType() != null) {
			swgApiResponse.setContent(createSwgContent(soaOutputParameter));
		}

		return swgApiResponse;
	}

	private List<org.obeonetwork.dsl.soa.Parameter> getSoaPagedOutputParameters(
			org.obeonetwork.dsl.soa.Operation soaOperation) {
		List<org.obeonetwork.dsl.soa.Parameter> soaPagedOutputParameters = new ArrayList<>();

		soaPagedOutputParameters.addAll(soaOperation.getOutput().stream()
				.filter(soaParameter -> HTTP_206.equals(soaParameter.getStatusCode())).collect(toList()));

//		if (pagedOutputParameters.isEmpty()) {
//			pagedOutputParameters.addAll(soaOperation.getOutput().stream()
//					.filter(prm -> HTTP_200.equals(prm.getStatusCode())).collect(toList()));
//		}

		return soaPagedOutputParameters;
	}

	private Header createSwgResponseHeader(String type, String format) {
		Header swgHeader = new Header();
		swgHeader.schema(createSwgSchema(type, format));
		return swgHeader;
	}

	private String getSwgParameterDescription(org.obeonetwork.dsl.soa.Parameter soaParameter) {
		StringBuffer description = new StringBuffer();
		if ((ParameterGenUtil.isOutput(soaParameter) || ParameterGenUtil.isFault(soaParameter))
				&& !isNullOrWhite(soaParameter.getStatusMessage())
				&& !soaParameter.getStatusMessage().equals(soaParameter.getDescription())) {
			description.append(soaParameter.getStatusMessage());
		}
		if (!isNullOrWhite(soaParameter.getDescription())) {
			if (description.length() > 0) {
				description.append(System.lineSeparator());
				description.append(System.lineSeparator());
			}
			description.append(soaParameter.getDescription());
		}

		return description.toString();
	}

	private Operation buildSwgParameters(Operation swgOperation, org.obeonetwork.dsl.soa.Operation soaOperation) {
		OperationGenUtil.getInput(soaOperation).stream()
				.filter(soaParameter -> soaParameter.getRestData().getPassingMode() != ParameterPassingMode.BODY)
				.forEach(soaParameter -> buildSwgParameter(swgOperation, soaParameter));

		OperationGenUtil.getInput(soaOperation).stream().filter(soaParameter -> soaParameter.getRestData() != null)
				.filter(soaParameter -> soaParameter.getRestData().getPassingMode() == ParameterPassingMode.BODY)
				.forEach(soaParameter -> buildSwgRequestBody(swgOperation, soaParameter));

		if (/* soaOperation.isSortable() */ falseForFutureEvolution()) {
			buildSwgSortParameter(swgOperation);
		}

		return swgOperation;
	}

	private void buildSwgParameter(Operation swgOperation, org.obeonetwork.dsl.soa.Parameter soaParameter) {
		swgOperation.addParametersItem(createSwgParameter(soaParameter));
	}

	private Parameter createSwgParameter(org.obeonetwork.dsl.soa.Parameter soaParameter) {
		Parameter swgParameter = createSwgParameter(ParameterGenUtil.getName(soaParameter),
				ParameterGenUtil.isRequired(soaParameter), getSwgParameterLocation(soaParameter));
		swgParameter.setSchema(createSwgParameterSchema(soaParameter));

		String description = getSwgParameterDescription(soaParameter);
		if(!StringUtils.isNullOrWhite(description)) {
			swgParameter.setDescription(description);
		}

		addPropertiesExtensionsFromSoaToSwg(soaParameter, swgParameter);

		return swgParameter;
	}

	private Schema<Object> createSwgParameterSchema(org.obeonetwork.dsl.soa.Parameter soaParameter) {

		Schema<Object> swgSchema = createSwgTypeUseSchema(soaParameter.getType());

		if (ParameterGenUtil.isMany(soaParameter)) {
			swgSchema = createSwgArraySchema(swgSchema, soaParameter);
		}

		addPropertiesExtensionsFromSoaToSwg(soaParameter, swgSchema);

		// Value Constraints
		addValueConstraintsFromSoaToSwg(soaParameter, swgSchema);

		return swgSchema;
	}

	private Schema<Object> createSwgArraySchema(Schema<Object> swgSchema, org.obeonetwork.dsl.soa.Parameter soaParameter) {
		ArraySchema swgArraySchema = new ArraySchema();
		Integer lowerBound = ParameterGenUtil.getLowerBound(soaParameter);
		if (lowerBound > 0) {
			swgArraySchema.minItems(lowerBound);
		}
		swgArraySchema.setItems(swgSchema);
		return swgArraySchema;
	}

	private void buildSwgRequestBody(Operation swgOperation, org.obeonetwork.dsl.soa.Parameter soaParameter) {
		if (swgOperation.getRequestBody() != null) {
			logError(String.format("Operation %s defines more than one request body.",
					ParameterGenUtil.getOperation(soaParameter).getName()), ParameterGenUtil.getOperation(soaParameter));
		} else {
			swgOperation.requestBody(createSwgRequestBody(soaParameter));
		}
	}

	private RequestBody createSwgRequestBody(org.obeonetwork.dsl.soa.Parameter soaParameter) {
		RequestBody swgRequestBody = new RequestBody();
		swgRequestBody.setRequired(ParameterGenUtil.isRequired(soaParameter));
		if (!StringUtils.isNullOrWhite(soaParameter.getDescription())) {
			swgRequestBody.setDescription(soaParameter.getDescription());
		}
		swgRequestBody.setContent(createSwgContent(soaParameter));

		addPropertiesExtensionsFromSoaToSwg(soaParameter, swgRequestBody);

		return swgRequestBody;
	}

	private Content createSwgContent(org.obeonetwork.dsl.soa.Parameter soaParameter) {
		Content swgContent = new Content();

		if (soaParameter.getMediaType().isEmpty()) {
			swgContent.addMediaType("application/json", createSwgMediaType(soaParameter));
		} else {
			soaParameter.getMediaType().forEach(soaMediaType -> {
				if (StringUtils.isNullOrWhite(soaMediaType.getIdentifier())) {
					swgContent.addMediaType("application/json", createSwgMediaType(soaParameter));
				} else {
					swgContent.addMediaType(soaMediaType.getIdentifier(), createSwgMediaType(soaParameter, soaMediaType));
				}
			});
		}

		return swgContent;
	}

	private MediaType createSwgMediaType(org.obeonetwork.dsl.soa.Parameter soaParameter) {
		MediaType swgMediaType = new MediaType();
		swgMediaType.schema(createSwgParameterSchema(soaParameter));

		addPropertiesExtensionsFromSoaToSwg(soaParameter, swgMediaType);

		return swgMediaType;
	}

	private MediaType createSwgMediaType(org.obeonetwork.dsl.soa.Parameter soaParameter,
			org.obeonetwork.dsl.soa.MediaType soaMediaType) {
		MediaType swgMediaType = createSwgMediaType(soaParameter);

		addPropertiesExtensionsFromSoaToSwg(soaMediaType, swgMediaType);
		if (soaMediaType.getExamples().size() > 0)
			swgMediaType.setExamples(createSwgExamples(soaMediaType.getExamples()));

		return swgMediaType;
	}

	private Map<String, Example> createSwgExamples(EList<org.obeonetwork.dsl.soa.Example> soaExamples) {
		Map<String, Example> swgExamples = new HashMap<>();
		soaExamples.forEach(soaExample -> {
			swgExamples.put(soaExample.getName(), createSwgExample(soaExample));
		});
		return swgExamples;
	}

	private Example createSwgExample(org.obeonetwork.dsl.soa.Example soaExample) {
		Example swgExample = new Example();
		if(!StringUtils.isNullOrWhite(soaExample.getDescription())) {
			swgExample.setDescription(soaExample.getDescription());
		}
		swgExample.setSummary(soaExample.getSummary());
		swgExample.setValue(ExampleGenUtil.getExampleObjectFromValue(soaExample.getValue()));

		addPropertiesExtensionsFromSoaToSwg(soaExample, swgExample);

		return swgExample;
	}

	private void buildSwgSortParameter(Operation swgOperation) {
		Parameter swgParam = createSwgParameter("sort", false, OPEN_API_IN_QUERY);
		swgParam.schema(createSwgSchema(OPEN_API_TYPE_STRING, null));
		swgOperation.addParametersItem(swgParam);
	}

	private Parameter createSwgParameter(String name, Boolean required, String in) {
		Parameter swgParameter = new Parameter();
		swgParameter = swgParameter.name(name);
		swgParameter = swgParameter.required(required);
		swgParameter = swgParameter.in(in);
		return swgParameter;
	}

	private String getSwgParameterLocation(org.obeonetwork.dsl.soa.Parameter soaParameter) {
		String in = null;

		switch (soaParameter.getRestData().getPassingMode()) {
		case BODY:
			in = OPEN_API_IN_BODY;
			break;
		case COOKIE:
			in = OPEN_API_IN_COOKIE;
			break;
		case HEADER:
			in = OPEN_API_IN_HEADER;
			break;
		case PATH:
			in = OPEN_API_IN_PATH;
			break;
		case QUERY:
			in = OPEN_API_IN_QUERY;
			break;
		default:
			break;
		}

		return in;
	}

	private boolean falseForFutureEvolution() {
		return false;
	}

}
