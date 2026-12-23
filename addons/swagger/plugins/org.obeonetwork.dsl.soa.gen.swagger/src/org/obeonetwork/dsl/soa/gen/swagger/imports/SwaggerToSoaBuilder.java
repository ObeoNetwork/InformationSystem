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
package org.obeonetwork.dsl.soa.gen.swagger.imports;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.COMPONENT_SCHEMA_$REF;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_TYPE_BOOLEAN;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_TYPE_INTEGER;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_TYPE_NUMBER;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.OPEN_API_TYPE_STRING;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.SOA_PRIMITIVE_TYPE_NAME_STRING;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.getPrimitiveTypeName;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.isArraySchema;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.isEnum;
import static org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper.isObject;
import static org.obeonetwork.dsl.soa.gen.swagger.utils.ConstrainableElementQueries.isTextual;
import static org.obeonetwork.utils.common.EObjectUtils.getAncestors;
import static org.obeonetwork.utils.common.StringUtils.emptyIfNull;
import static org.obeonetwork.utils.common.StringUtils.upperFirst;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.obeonetwork.dsl.environment.Attribute;
import org.obeonetwork.dsl.environment.ConstrainableElement;
import org.obeonetwork.dsl.environment.DTO;
import org.obeonetwork.dsl.environment.DataType;
import org.obeonetwork.dsl.environment.Enumeration;
import org.obeonetwork.dsl.environment.Environment;
import org.obeonetwork.dsl.environment.EnvironmentFactory;
import org.obeonetwork.dsl.environment.EnvironmentPackage;
import org.obeonetwork.dsl.environment.Literal;
import org.obeonetwork.dsl.environment.MultiplicityKind;
import org.obeonetwork.dsl.environment.Namespace;
import org.obeonetwork.dsl.environment.ObeoDSMObject;
import org.obeonetwork.dsl.environment.Property;
import org.obeonetwork.dsl.environment.Reference;
import org.obeonetwork.dsl.environment.StructuredType;
import org.obeonetwork.dsl.environment.Type;
import org.obeonetwork.dsl.environment.TypesDefinition;
import org.obeonetwork.dsl.soa.ApiKeyLocation;
import org.obeonetwork.dsl.soa.Component;
import org.obeonetwork.dsl.soa.Example;
import org.obeonetwork.dsl.soa.ExpositionKind;
import org.obeonetwork.dsl.soa.Flow;
import org.obeonetwork.dsl.soa.FlowType;
import org.obeonetwork.dsl.soa.HttpScheme;
import org.obeonetwork.dsl.soa.Information;
import org.obeonetwork.dsl.soa.Interface;
import org.obeonetwork.dsl.soa.InterfaceKind;
import org.obeonetwork.dsl.soa.ParameterPassingMode;
import org.obeonetwork.dsl.soa.ParameterRestData;
import org.obeonetwork.dsl.soa.PropertiesExtension;
import org.obeonetwork.dsl.soa.Scope;
import org.obeonetwork.dsl.soa.SecurityApplication;
import org.obeonetwork.dsl.soa.SecuritySchemeType;
import org.obeonetwork.dsl.soa.Service;
import org.obeonetwork.dsl.soa.SoaFactory;
import org.obeonetwork.dsl.soa.Verb;
import org.obeonetwork.dsl.soa.gen.swagger.Activator;
import org.obeonetwork.dsl.soa.gen.swagger.OpenApiParserHelper;
import org.obeonetwork.dsl.soa.gen.swagger.PropertiesExtensionsHelper;
import org.obeonetwork.dsl.soa.gen.swagger.utils.SwaggerExampleValueConverter;
import org.obeonetwork.dsl.soa.services.HttpStatusService;
import org.obeonetwork.dsl.technicalid.TechnicalIDPackage;
import org.obeonetwork.utils.common.StringUtils;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.CookieParameter;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.PathParameter;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class SwaggerToSoaBuilder {

	private static final String DEFAULT_FOR_UNNAMED = "unnamed";
	private static final String BODY_PARAMETER_NAME = "body";
	private static final String DEFAULT_SERVICE_NAME = "Default";
	private static final int NAME_INLINE_TYPE_BY_PROPERTY_NAMES_LIMIT = 4;
	private static final String TOO_WILDLY_USED_TO_BE_NAMED_BY_PROPERTY_NAMES_INLINE_TYPE_NAME = "InlineType";
	private static final String NAME_INDEX_SEPARATOR = "_";
	private static final String QUALIFIED_PATH_SEPARATOR = "/";
	private static final Set<String> PAGINATION_SIZE_PARAMETER_NAMES = new HashSet<>(Arrays.asList("size", "taille"));
	private static final Set<String> PAGINATION_PAGE_PARAMETER_NAMES = new HashSet<>(Arrays.asList("page"));
	private static final Predicate<String> PATH_PARAM_PATTERN_PREDICATE = Pattern.compile("\\{[^}]+\\}").asPredicate();
	private static final String REF_COMPONENTS_PARAMETERS = "#/components/parameters/";

	private int status;
	private OpenAPI swgOpenAPI;
	private Environment soaEnvironment;
	private Component soaComponent;
	private Namespace soaRootNamespace;

	private Set<String> reservedOperationNames = null;
	private Map<String, Integer> operationNamesDisambiguationIndex = null;

	/**
	 * Typed elements (Attribute, Reference or Parameter) using inline types (DTO or
	 * Enumeration) as their type.
	 */
	private Map<Type, List<ObeoDSMObject>> soaInlineTypes;
	private String paginationExtension;

	public SwaggerToSoaBuilder(OpenAPI swgOpenAPI, Environment soaEnvironment, String paginationExtension) {
		this.swgOpenAPI = swgOpenAPI;
		this.soaEnvironment = soaEnvironment;
		this.paginationExtension = paginationExtension;
	}

	public int build() {
		status = IStatus.OK;

		operationNamesDisambiguationIndex = new HashMap<>();

		reservedOperationNames = new HashSet<>();
		
		swgOpenAPI.getPaths().entrySet().stream()//
		.map(Map.Entry::getValue)//
		.flatMap(swgPathItem -> swgPathItem.readOperations().stream())//
		.filter(swgOperation -> swgOperation.getOperationId() != null)//
		.forEach(swgOperation -> {
			String operationId = swgOperation.getOperationId();
			if (reservedOperationNames.contains(operationId)) {
				logWarning(String.format("Operation Id \"%s\" used on more than one operation.", operationId), List.of("paths", "**"));
			} else {
				reservedOperationNames.add(operationId);
			}
		});
		
		createSoaComponent();

		return status;
	}

	public Namespace getNamespace() {
		return soaRootNamespace;
	}

	public Component getComponent() {
		return soaComponent;
	}

	private String formatMessage(String message, List<String> debugPath) {
		if(debugPath == null) {
			return message;
		}
		return message + "\n  OpenAPI Location: " + 
			debugPath.stream().collect(joining(":"));
	}

	private void logError(String message, List<String> debugPath) {
		Activator.logError(formatMessage(message, debugPath));
		status = IStatus.ERROR;
	}

	private void logWarning(String message, List<String> debugPath) {
		Activator.logWarning(formatMessage(message, debugPath));
		if (status != IStatus.ERROR) {
			status = IStatus.WARNING;
		}
	}

	private Component createSoaComponent() {

		String soaComponentName = getSoaComponentName();
		if (soaComponentName == null) {
			logError("Component name could not be computed.", List.of("info", "title"));
			return null;
		}

		soaComponent = SoaFactory.eINSTANCE.createComponent();
		soaComponent.setName(soaComponentName);
		copySwgExtensionsToSoa(swgOpenAPI, soaComponent);

		Info swgInfo = swgOpenAPI.getInfo();

		soaComponent.setName(swgInfo.getTitle());
		if(!StringUtils.isNullOrWhite(swgInfo.getDescription())) {
			soaComponent.setDescription(swgInfo.getDescription());
		}
		soaComponent.setApiVersion(swgInfo.getVersion());

		/** SAFRAN-936 **/
		setSoaInformation(soaComponent, swgInfo);
		setSoaContactInformation(soaComponent, swgInfo.getContact());
		setSoaLicenseInformation(soaComponent, swgInfo.getLicense());

		copySwgExtensionsToSoa(swgInfo, soaComponent.getInformation());
		copySwgExtensionsToSoa(swgInfo.getContact(), soaComponent.getContact());
		copySwgExtensionsToSoa(swgInfo.getLicense(), soaComponent.getLicense());
		/****************/

		List<Server> swgServers = swgOpenAPI.getServers();
		if (swgServers != null && !swgServers.isEmpty()) {
			for (Server swgServer : swgServers) {
				soaComponent.getServers().add(createSoaServer(swgServer));
			}
		}

		soaInlineTypes = new HashMap<>();

		buildSoaSecuritySchemes();
		
		buildSoaExposedTypes();

		buildSoaServices();

		buildSoaOperations();

		processSoaInlineTypes();

		return soaComponent;
	}

	private org.obeonetwork.dsl.soa.Server createSoaServer(Server swgServer) {
		org.obeonetwork.dsl.soa.Server soaServer = SoaFactory.eINSTANCE.createServer();
		soaServer.setURL(swgServer.getUrl());
		if(!StringUtils.isNullOrWhite(swgServer.getDescription())) {
			soaServer.setDescription(swgServer.getDescription());
		}
		copySwgExtensionsToSoa(swgServer, soaServer);
		return soaServer;
	}

	private void buildSoaSecuritySchemes() {
		if (swgOpenAPI.getComponents() != null && swgOpenAPI.getComponents().getSecuritySchemes() != null) {
			List<String> debugPath = List.of("components", "securitySchemes");

			Map<String, SecurityScheme> swgSecuritySchemes = swgOpenAPI.getComponents().getSecuritySchemes();

			for (String key : swgSecuritySchemes.keySet()) {
				SecurityScheme swgSecurityScheme = swgSecuritySchemes.get(key);
				soaComponent.getSecuritySchemes().add(createSoaSecurityScheme(key, swgSecurityScheme, newDebugPath(debugPath, key)));
			}
		}
	}

	private org.obeonetwork.dsl.soa.SecurityScheme createSoaSecurityScheme(String key, SecurityScheme swgSecurityScheme, List<String> debugPath) {
		org.obeonetwork.dsl.soa.SecurityScheme soaSecurityScheme = SoaFactory.eINSTANCE.createSecurityScheme();

		soaSecurityScheme.setName(key);

		if (swgSecurityScheme.getType() != null) {
			soaSecurityScheme.setType(toSoa(swgSecurityScheme.getType(), debugPath));
		}

		if(!StringUtils.isNullOrWhite(swgSecurityScheme.getDescription())) {
			soaSecurityScheme.setDescription(swgSecurityScheme.getDescription());
		}

		switch (soaSecurityScheme.getType()) {
		case API_KEY:

			if (swgSecurityScheme.getIn() != null) {
				soaSecurityScheme.setApiKeyLocation(toSoa(swgSecurityScheme.getIn()));
			}
			soaSecurityScheme.setKey(swgSecurityScheme.getName());

			break;
		case HTTP:
			if (StringUtils.isNullOrWhite(swgSecurityScheme.getBearerFormat())) {
				soaSecurityScheme.setHttpScheme(HttpScheme.BASIC);
			} else {
				soaSecurityScheme.setHttpScheme(HttpScheme.BEARER);
				soaSecurityScheme.setFormat(swgSecurityScheme.getBearerFormat());
			}
			break;
		case OAUTH2:
			if (swgSecurityScheme.getFlows() != null) {
				soaSecurityScheme.getFlows().addAll(createSoaFlows(swgSecurityScheme.getFlows()));
			}
			break;
		case OPEN_ID_CONNECT:
			if (swgSecurityScheme.getOpenIdConnectUrl() != null) {
				soaSecurityScheme.setConnectURL(swgSecurityScheme.getOpenIdConnectUrl());
			}

			if (swgSecurityScheme.getFlows() != null) {
				logWarning(String.format("Security scheme '%s': Flows not imported because they are not allowed for OPEN_ID_CONNECT type",
								swgSecurityScheme.getName()),
							debugPath);
			}
			
			Flow soaFlow = SoaFactory.eINSTANCE.createFlow();
			soaFlow.setFlowType(FlowType.AUTHORIZATIONCODE);
			soaSecurityScheme.getFlows().add(soaFlow);
			
			swgOpenAPI.getPaths().entrySet().stream().map(Map.Entry::getValue)//
			.flatMap(swgPathItem -> swgPathItem.readOperations().stream())//
			.flatMap(swgOperation -> swgOperation.getSecurity().stream())//
			.flatMap(swgSecurityRequirement -> swgSecurityRequirement.entrySet().stream())//
			.filter(secu -> secu.getKey().equals(key))//
			.flatMap(secu -> secu.getValue().stream())//
			.forEach(scopeName -> {
				Scope soaScope = SoaFactory.eINSTANCE.createScope();
				soaScope.setName(scopeName);
				soaFlow.getScopes().add(soaScope);
			});
			
			break;
		default:
			break;
		}

		copySwgExtensionsToSoa(swgSecurityScheme, soaSecurityScheme);

		return soaSecurityScheme;
	}

	private Collection<? extends Flow> createSoaFlows(OAuthFlows swgFlows) {
		ArrayList<Flow> soaFlows = new ArrayList<>();
		if (swgFlows.getAuthorizationCode() != null) {
			Flow soaFlow = createSoaFlow(swgFlows.getAuthorizationCode());
			soaFlow.setFlowType(FlowType.AUTHORIZATIONCODE);
			soaFlows.add(soaFlow);
		}
		if (swgFlows.getClientCredentials() != null) {
			Flow soaFlow = createSoaFlow(swgFlows.getClientCredentials());
			soaFlow.setFlowType(FlowType.CREDENTIALS);
			soaFlows.add(soaFlow);
		}
		if (swgFlows.getImplicit() != null) {
			Flow soaFlow = createSoaFlow(swgFlows.getImplicit());
			soaFlow.setFlowType(FlowType.IMPLICIT);
			soaFlows.add(soaFlow);
		}
		if (swgFlows.getPassword() != null) {
			Flow soaFlow = createSoaFlow(swgFlows.getPassword());
			soaFlow.setFlowType(FlowType.PASSWORD);
			soaFlows.add(soaFlow);
		}
		return soaFlows;
	}

	private Flow createSoaFlow(OAuthFlow swgOAuthFlow) {
		Flow soaFlow = SoaFactory.eINSTANCE.createFlow();
		soaFlow.setAuthorizationURL(swgOAuthFlow.getAuthorizationUrl());
		soaFlow.setTokenURL(swgOAuthFlow.getTokenUrl());
		soaFlow.setRefreshURL(swgOAuthFlow.getRefreshUrl());
		if (swgOAuthFlow.getScopes() != null) {
			swgOAuthFlow.getScopes().forEach((name, description) -> {
				Scope soaScope = SoaFactory.eINSTANCE.createScope();
				soaScope.setName(name);
				soaScope.setSummary(description);
				soaFlow.getScopes().add(soaScope);
			});
		}

		return soaFlow;
	}

	private SecuritySchemeType toSoa(SecurityScheme.Type swgSecuritySchemeType, List<String> debugPath) {
		SecuritySchemeType soaSecuritySchemeType = null;

		switch (swgSecuritySchemeType) {
		case APIKEY:
			soaSecuritySchemeType = SecuritySchemeType.API_KEY;
			break;
		case HTTP:
			soaSecuritySchemeType = SecuritySchemeType.HTTP;
			break;
		case OAUTH2:
			soaSecuritySchemeType = SecuritySchemeType.OAUTH2;
			break;
		case OPENIDCONNECT:
			soaSecuritySchemeType = SecuritySchemeType.OPEN_ID_CONNECT;
			break;
		case MUTUALTLS:
			logWarning("SecuritySchemeType not supported : MUTUALTLS", debugPath);
			break;
		default:
			break;
		}

		return soaSecuritySchemeType;
	}

	private ApiKeyLocation toSoa(SecurityScheme.In swgIn) {
		ApiKeyLocation soaApiKeyLocation = null;

		switch (swgIn) {
		case COOKIE:
			soaApiKeyLocation = ApiKeyLocation.COOKIE;
			break;
		case HEADER:
			soaApiKeyLocation = ApiKeyLocation.HEADER;
			break;
		case QUERY:
			soaApiKeyLocation = ApiKeyLocation.QUERY;
			break;
		}

		return soaApiKeyLocation;
	}

	private void processSoaInlineTypes() {
		// Start by processing the types originating from schemas.
		// To be processed, a type has to be used by a type already in the model.
		// Therefore, the process is repeated over all the schema inline types
		// until all the types are processed.
		List<Type> soaUnprocessedSchemaInlineTypes = getUnprocessedSoaSchemaInlineTypes();

		while (!soaUnprocessedSchemaInlineTypes.isEmpty()) {
			for (Type soaInlineType : soaUnprocessedSchemaInlineTypes) {
				processSoaSchemaInlineType(soaInlineType);
			}
			soaUnprocessedSchemaInlineTypes = getUnprocessedSoaSchemaInlineTypes();
		}

		// Now process the types inline to service parameters.
		List<Type> soaUnprocessedParameterInlineTypes = getUnprocessedSoaParameterInlineTypes();
		for (Type soaInlineType : soaUnprocessedParameterInlineTypes) {
			processSoaParameterInlineType(soaInlineType);
		}

		// The unprocessed types remaining at this stage are the types inline to
		// parameter inline types at any level of depth.
		List<Type> soaUnprocessedInlineTypes = getUnprocessedSoaInlineTypes();
		while (!soaUnprocessedInlineTypes.isEmpty()) {
			for (Type soaInlineType : soaUnprocessedInlineTypes) {
				processSoaParameterSubInlineType(soaInlineType);
			}
			soaUnprocessedInlineTypes = getUnprocessedSoaInlineTypes();
		}
	}

	private void processSoaParameterSubInlineType(Type soaInlineType) {
		List<Property> soaUsingProperties = soaInlineTypes.get(soaInlineType).stream()//
				.filter(Property.class::isInstance).map(Property.class::cast)//
				.filter(soaProperty -> soaProperty.eContainer().eContainer() != null)//
				.collect(toList());

		if (!soaUsingProperties.isEmpty()) {

			TypesDefinition soaCommonTypesContainer = getCommonAncestor(soaUsingProperties, TypesDefinition.class);
			if (soaCommonTypesContainer == null) {
				Namespace soaTypesNamespace = getOrCreateSoaTypesNamespace();
				logWarning(String.format("Could not find common types container for %s. Using %s instead.",
						soaUsingProperties.stream().map(soaProperty -> ((Type) soaProperty.eContainer()).getName()).collect(joining(", ")),
						soaTypesNamespace.getName()), null);
				soaCommonTypesContainer = soaTypesNamespace;
			}

			String inlineTypeName = null;
			if (soaUsingProperties.size() == 1) {
				Property soaUsingProperty = soaUsingProperties.get(0);
				StructuredType soaUsingType = (StructuredType) soaUsingProperty.eContainer();
				inlineTypeName = soaUsingType.getName() + upperFirst(soaUsingProperty.getName());
			} else if (soaUsingProperties.size() <= NAME_INLINE_TYPE_BY_PROPERTY_NAMES_LIMIT) {
				inlineTypeName = soaUsingProperties.stream()//
						.map(soaProperty -> upperFirst(soaProperty.getName()))//
						.distinct().sorted()//
						.collect(joining());
			} else {
				inlineTypeName = TOO_WILDLY_USED_TO_BE_NAMED_BY_PROPERTY_NAMES_INLINE_TYPE_NAME
						+ soaUsingProperties.size();
			}

			inlineTypeName = toUniqueName(soaCommonTypesContainer, inlineTypeName);

			soaInlineType.setName(inlineTypeName);
			soaCommonTypesContainer.getTypes().add(soaInlineType);
		}
	}

	private void processSoaParameterInlineType(Type soaInlineType) {
		List<org.obeonetwork.dsl.soa.Parameter> soaUsingParameters = soaInlineTypes.get(soaInlineType).stream()
				.filter(org.obeonetwork.dsl.soa.Parameter.class::isInstance)
				.map(org.obeonetwork.dsl.soa.Parameter.class::cast).collect(toList());

		Namespace soaDestinationNamespace = getOrCreateSoaServicesNamespace();

		Service soaService = getCommonAncestor(soaUsingParameters, Service.class);
		if (soaService != null) {
			soaDestinationNamespace = getOrCreateSoaNamespace(soaDestinationNamespace, soaService.getName());
		}

		String inlineTypeName = soaUsingParameters.stream()//
				.map(soaParameter -> upperFirst(soaParameter.getName())).distinct()//
				.collect(joining());

		org.obeonetwork.dsl.soa.Operation soaOperation = getCommonAncestor(soaUsingParameters,
				org.obeonetwork.dsl.soa.Operation.class);
		if (soaOperation != null) {
			inlineTypeName = upperFirst(soaOperation.getName()) + inlineTypeName;
		}

		inlineTypeName = toUniqueName(soaDestinationNamespace, inlineTypeName);
		soaInlineType.setName(inlineTypeName);

		soaDestinationNamespace.getTypes().add(soaInlineType);

	}

	private <T extends EObject> T getCommonAncestor(List<? extends EObject> eObjects, Class<T> type) {
		Collection<List<EObject>> eObjectsAncestors = eObjects.stream().map(o -> getAncestors(o)).collect(toList());

		List<EObject> commonAncestors = getCommonPath(eObjectsAncestors);

		Collections.reverse(commonAncestors);

		return (T) commonAncestors.stream().filter(e -> type.isInstance(e)).findFirst().orElse(null);
	}

	private <T> List<T> getCommonPath(Collection<List<T>> pathCollection) {
		List<Iterator<T>> pathIterators = pathCollection.stream().map(l -> l.iterator()).collect(toList());

		List<T> commonPath = new ArrayList<>();
		T nextCommonElement = nextCommonElement(pathIterators);
		while (nextCommonElement != null) {
			commonPath.add(nextCommonElement);
			nextCommonElement = nextCommonElement(pathIterators);
		}

		return commonPath;
	}

	private <T> T nextCommonElement(List<Iterator<T>> elements) {
		T nextCommonElement = null;
		if (elements.stream().map(i -> i.hasNext()).reduce((t1, t2) -> t1 && t2).orElse(false)) {
			Set<T> nextDistinctElements = elements.stream().map(i -> i.next()).collect(toSet());
			if (nextDistinctElements.size() == 1) {
				nextCommonElement = nextDistinctElements.iterator().next();
			}
		}
		return nextCommonElement;
	}

	private void processSoaSchemaInlineType(Type soaInlineType) {
		List<Property> soaUsingProperties = soaInlineTypes.get(soaInlineType).stream()//
				.filter(Property.class::isInstance).map(Property.class::cast)//
				.filter(soaProperty -> soaProperty.eContainer().eContainer() != null)//
				.collect(toList());
		if (!soaUsingProperties.isEmpty()) {
			TypesDefinition soaTypesContainer = getCommonAncestor(soaUsingProperties, TypesDefinition.class);

			String inlineTypeName = null;
			if (soaUsingProperties.size() == 1) {
				Property soaUsingProperty = soaUsingProperties.get(0);
				StructuredType soaUsingType = (StructuredType) soaUsingProperty.eContainer();
				inlineTypeName = soaUsingType.getName() + upperFirst(soaUsingProperty.getName());
			} else {
				Set<String> distinctUsingPropertyNames = soaUsingProperties.stream()//
						.map(soaProperty -> upperFirst(soaProperty.getName()))//
						.collect(toSet());
				if (distinctUsingPropertyNames.size() <= NAME_INLINE_TYPE_BY_PROPERTY_NAMES_LIMIT) {
					inlineTypeName = soaUsingProperties.stream()//
							.map(soaProperty -> upperFirst(soaProperty.getName()))//
							.distinct().sorted()//
							.collect(joining());
				} else {
					inlineTypeName = TOO_WILDLY_USED_TO_BE_NAMED_BY_PROPERTY_NAMES_INLINE_TYPE_NAME
							+ distinctUsingPropertyNames.size();
				}
			}

			inlineTypeName = toUniqueName(soaTypesContainer, inlineTypeName);

			soaInlineType.setName(inlineTypeName);
			soaTypesContainer.getTypes().add(soaInlineType);
		}
	}

	private String toUniqueName(TypesDefinition soaTypesContainer, String inlineTypeName) {
		Set<String> usedNames = soaTypesContainer.getTypes().stream()//
				.map(soaType -> soaType.getName())//
				.collect(toSet());

		if (!usedNames.contains(inlineTypeName)) {
			return inlineTypeName;
		}

		int suffix = 1;
		while (usedNames.contains(inlineTypeName + NAME_INDEX_SEPARATOR + suffix)) {
			suffix++;
		}
		return inlineTypeName + NAME_INDEX_SEPARATOR + suffix;
	}

	private List<Type> getUnprocessedSoaSchemaInlineTypes() {
		return soaInlineTypes.keySet().stream()//
				.filter(soaType -> soaType.eContainer() == null)//
				.filter(soaType -> isSoaSchemaInlineType(soaType))//
				.collect(toList());
	}

	/**
	 * This test supposes that no parameter inline type is already in the model.
	 * Therefore, a type is supposed to be originating from a schema if it is used
	 * by a property owned by a type already in the model, or if one of these types
	 * is (recursively).
	 */
	private boolean isSoaSchemaInlineType(Type soaInlineType) {
		if (soaInlineTypes.get(soaInlineType) == null) {
			return false;
		}

		List<Property> soaUsingProperties = soaInlineTypes.get(soaInlineType).stream()//
				.filter(Property.class::isInstance).map(Property.class::cast)//
				.collect(toList());

		if (soaUsingProperties.isEmpty()) {
			return false;
		}

		List<Type> soaUsingTypes = soaUsingProperties.stream()//
				.map(soaProperty -> (Type) soaProperty.eContainer())//
				.collect(toList());

		if (soaUsingTypes.stream().anyMatch(soaType -> soaType.eContainer() != null)) {
			return true;
		}

		return soaUsingTypes.stream().anyMatch(soaType -> isSoaSchemaInlineType(soaType));
	}

	private List<Type> getUnprocessedSoaParameterInlineTypes() {
		return soaInlineTypes.keySet().stream()//
				.filter(soaType -> soaType.eContainer() == null)//
				.filter(soaType -> soaInlineTypes.get(soaType).stream().anyMatch(org.obeonetwork.dsl.soa.Parameter.class::isInstance))//
				.collect(toList());
	}

	private List<Type> getUnprocessedSoaInlineTypes() {
		return soaInlineTypes.keySet().stream()//
				.filter(soaType -> soaType.eContainer() == null)//
				.collect(toList());
	}

	private <T extends Type> T registerSoaInlineType(ObeoDSMObject soaTypeUsage, T soaType) {
		// context is of type Attribute, Reference or Parameter
		// soaType is of type DTO or Enumeration

		T soaRegisteredType = (T) soaInlineTypes.keySet().stream()//
				.filter(soaPreviouslyRegisteredType -> soaEquals(soaType, soaPreviouslyRegisteredType))//
				.findFirst().orElse(soaType);

		List<ObeoDSMObject> soaTypeUsages = soaInlineTypes.get(soaRegisteredType);
		if (soaTypeUsages == null) {
			soaTypeUsages = new ArrayList<>();
			soaInlineTypes.put(soaRegisteredType, soaTypeUsages);
		}
		soaTypeUsages.add(soaTypeUsage);

		return soaRegisteredType;
	}

	private static final List<EStructuralFeature> IGNORED_FEATURES = new ArrayList<>();
	static {
		IGNORED_FEATURES.add(TechnicalIDPackage.eINSTANCE.getIdentifiable_Technicalid());
		IGNORED_FEATURES.add(EnvironmentPackage.eINSTANCE.getObeoDSMObject_CreatedOn());
		IGNORED_FEATURES.add(EnvironmentPackage.eINSTANCE.getObeoDSMObject_ModifiedOn());
		IGNORED_FEATURES.add(EnvironmentPackage.eINSTANCE.getObeoDSMObject_Version());
	}

	private boolean soaEquals(EObject a, EObject b) {
		if (a == b) {
			return true;
		}

		if (a.eClass() != b.eClass()) {
			return false;
		}

		EClass eClass = a.eClass();

		boolean attributesEquals = eClass.getEAllAttributes().stream()//
				.filter(attribute -> !IGNORED_FEATURES.contains(attribute))//
				.filter(attribute -> !attribute.isDerived())//
				.map(attr -> Objects.equals(a.eGet(attr), b.eGet(attr))).reduce((t1, t2) -> t1 && t2)//
				.orElse(true);

		boolean containmentReferencesMono = eClass.getEAllContainments().stream()//
				.filter(containment -> !containment.isMany())//
				.map(containment -> soaEquals((EObject) a.eGet(containment), (EObject) b.eGet(containment)))//
				.reduce((t1, t2) -> t1 && t2)//
				.orElse(true);

		boolean containmentReferencesMulti = eClass.getEAllContainments().stream()//
				.filter(containment -> containment.isMany())//
				.map(containment -> soaContentMultiEquals((List<?>) a.eGet(containment), (List<?>) b.eGet(containment)))//
				.reduce((t1, t2) -> t1 && t2)//
				.orElse(true);

		boolean referencesMono = eClass.getEAllReferences().stream()//
				.filter(reference -> !reference.isContainment())//
				.filter(reference -> reference.getEOpposite() == null || !reference.getEOpposite().isContainment())//
				.filter(reference -> !reference.isDerived()).filter(reference -> !reference.isMany())//
				.map(reference -> a.eGet(reference) == b.eGet(reference)).reduce((t1, t2) -> t1 && t2)//
				.orElse(true);

		boolean referencesMulti = eClass.getEAllReferences().stream()//
				.filter(reference -> !reference.isContainment())//
				.filter(reference -> reference.getEOpposite() == null || !reference.getEOpposite().isContainment())//
				.filter(reference -> !reference.isDerived()).filter(reference -> reference.isMany())//
				.map(reference -> soaReferenceMultiEquals((List<?>) a.eGet(reference), (List<?>) b.eGet(reference)))//
				.reduce((t1, t2) -> t1 && t2)//
				.orElse(true);

		return attributesEquals && containmentReferencesMono && containmentReferencesMulti && referencesMono && referencesMulti;
	}

	private boolean soaContentMultiEquals(List<?> la, List<?> lb) {
		if (la == null && lb == null) {
			return true;
		}

		if (la == null || lb == null) {
			return false;
		}

		if (la.size() != lb.size()) {
			return false;
		}

		Iterator<?> ia = la.iterator();
		Iterator<?> ib = lb.iterator();
		boolean equals = true;
		while (equals && ia.hasNext()) {
			Object a = ia.next();
			Object b = ib.next();
			if (a instanceof EObject && b instanceof EObject) {
				equals = equals && soaEquals((EObject) a, (EObject) b);
			} else {
				equals = equals && a.equals(b);
			}
		}

		return equals;
	}

	private boolean soaReferenceMultiEquals(List<?> la, List<?> lb) {
		if (la == null && lb == null) {
			return true;
		}

		if (la == null || lb == null) {
			return false;
		}

		if (la.size() != lb.size()) {
			return false;
		}

		Iterator<?> ia = la.iterator();
		Iterator<?> ib = lb.iterator();
		boolean equals = true;
		while (equals && ia.hasNext()) {
			Object a = ia.next();
			Object b = ib.next();
			equals = equals && (a == b);
		}

		return equals;
	}

	private String getSoaComponentName() {
		if (swgOpenAPI.getInfo() != null) {
			return swgOpenAPI.getInfo().getTitle();
		}
		return null;
	}

	private void buildSoaOperations() {
		for (String path : swgOpenAPI.getPaths().keySet()) {
			List<String> debugPath = newDebugPath(List.of("paths"), path);
			swgOpenAPI.getPaths().get(path).readOperationsMap().entrySet().stream()
					.forEach(swgOperationEntry -> createSoaOperation(
							path, 
							swgOperationEntry.getKey(),
							swgOperationEntry.getValue(),
							newDebugPath(debugPath, swgOperationEntry.getKey().toString().toLowerCase())));
		}
	}

	/**
	 * Create soa operation from swagger service
	 * 
	 * @param path
	 * @param swgVerb
	 * @param swgOperation
	 * @param debugPath
	 * @return the created operation
	 */
	private org.obeonetwork.dsl.soa.Operation createSoaOperation(String path, HttpMethod swgVerb, Operation swgOperation, List<String> debugPath) {
		Service soaService = getSoaServiceFromPath(path);
		Interface soaInterface = getOrCreateSoaInterface(soaService);

		org.obeonetwork.dsl.soa.Operation soaOperation = SoaFactory.eINSTANCE.createOperation();
		soaInterface.getOwnedOperations().add(soaOperation);

		copySwgExtensionsToSoa(swgOperation, soaOperation);

		soaOperation.setPublic(true);
		soaOperation.setExposition(ExpositionKind.REST);

		String soaOperationUri = path.substring((soaComponent.getURI() + soaService.getURI()).length());
		soaOperation.setURI(soaOperationUri);

		String soaOperationName = null;
		if (swgOperation.getOperationId() != null && !swgOperation.getOperationId().isEmpty()) {
			soaOperationName = swgOperation.getOperationId();
		} else {
			soaOperationName = computeSoaOperationName(swgVerb, soaOperationUri);
		}

		if (soaOperationName == null || soaOperationName.isEmpty()) {
			soaOperationName = DEFAULT_FOR_UNNAMED;
		}
		soaOperation.setName(soaOperationName);

		if(!StringUtils.isNullOrWhite(swgOperation.getDescription())) {
			soaOperation.setDescription(swgOperation.getDescription());
		}

		Verb soaVerb = Verb.get(swgVerb.toString());
		if (soaVerb != null) {
			soaOperation.setVerb(soaVerb);
		} else {
			logError(String.format("Unsupported verb %s for path %s.", swgVerb.toString(), path), debugPath);
		}

		if (swgOperation.getParameters() != null) {
			for (Parameter swgParameter : swgOperation.getParameters()) {
				List<String> parametersDebugPath = newDebugPath(debugPath, "parameters");
				if (swgParameter != null) {
					createSoaInputParameter(soaOperation, swgParameter, newDebugPath(parametersDebugPath, swgParameter.getName()));
				}
			}
		}

		RequestBody swgRequestBody = swgOperation.getRequestBody();
		if (swgRequestBody != null) {
			List<String> requestBodyDebugPath = newDebugPath(debugPath, "requestBody");
			swgRequestBody = resolveSwgRequestBody(swgRequestBody, requestBodyDebugPath);
			if (swgRequestBody != null) {
				createSoaBodyParameter(soaOperation, swgRequestBody, requestBodyDebugPath);
			}
		}

		createSoaPaginationProperties(swgOperation, soaOperation);

		ApiResponses swgResponses = swgOperation.getResponses();
		copySwgExtensionsToSoa(swgResponses, soaOperation);

		if (swgResponses != null) {
			List<String> responsesDebugPath = newDebugPath(debugPath, "responses");
			for (String responseKey : swgResponses.keySet()) {
				List<String> responseDebugPath = newDebugPath(responsesDebugPath, responseKey);
				ApiResponse swgResponse = resolveSwgResponse(swgResponses.get(responseKey), responseDebugPath);
				if (swgResponse != null) {
					createSoaResponseParameter(soaOperation, responseKey, swgResponse, responseDebugPath);
				}
			}
		}

		final List<SecurityRequirement> swgOperationSecurity = swgOperation.getSecurity();
		final List<SecurityRequirement> swgGlobalSecurity = swgOpenAPI.getSecurity();
		Set<SecurityRequirement> swgAllSecurities = new HashSet<>();
		if (swgOperationSecurity != null) {
			swgAllSecurities.addAll(swgOperationSecurity);
		}
		if (swgGlobalSecurity != null) {
			swgAllSecurities.addAll(swgGlobalSecurity);
		}
		for (SecurityRequirement swgSecurityRequirement : swgAllSecurities) {

			if (!swgSecurityRequirement.keySet().isEmpty()) {
				String ssKey = swgSecurityRequirement.keySet().iterator().next();

				for (org.obeonetwork.dsl.soa.SecurityScheme soaSecurityScheme : soaComponent.getSecuritySchemes().stream()//
						.filter(soaSecurityScheme -> ssKey.equals(soaSecurityScheme.getName()))//
						.toList()) {
					SecurityApplication soaSecurityApplication = SoaFactory.eINSTANCE.createSecurityApplication();
					soaSecurityApplication.setSecurityScheme(soaSecurityScheme);
					soaOperation.getSecurityApplications().add(soaSecurityApplication);

					List<String> scopeNames = swgSecurityRequirement.get(ssKey);
					if (scopeNames != null) {
						for (String scopeName : scopeNames) {
							List<Scope> soaScopes = soaSecurityScheme.getFlows().stream()//
									.flatMap(soaFlow -> soaFlow.getScopes().stream()).filter(soaScope -> soaScope.getName().equals(scopeName))//
									.collect(toList());
							soaSecurityApplication.getScopes().addAll(soaScopes);
						}
					}
				}
			}
		}

		PathItem swgPathItem = getSwgPathItemFromPath(path);
		copySwgExtensionsToSoa(swgPathItem, soaOperation);

		// Servers
		if (swgPathItem.getServers() != null) {
			for (Server swgServer : swgPathItem.getServers()) {
				soaOperation.getServers().add(createSoaServer(swgServer));
			}
		}

		copySwgExtensionsToSoa(getSwgPathItemFromPath(path), soaOperation);

		return soaOperation;
	}

	private void createSoaPaginationProperties(Operation swgOperation, org.obeonetwork.dsl.soa.Operation soaOperation) {
		boolean hasPaginationParameter = (swgOperation.getParameters() != null)
				&& swgOperation.getParameters().stream().filter(Objects::nonNull)
						.anyMatch(swgParameter -> PAGINATION_SIZE_PARAMETER_NAMES.contains(swgParameter.getName())
								|| PAGINATION_PAGE_PARAMETER_NAMES.contains(swgParameter.getName()));

		boolean hasPaginationPropertyExtension = (swgOperation.getExtensions() != null)
				&& swgOperation.getExtensions().keySet().contains(paginationExtension);

		if (hasPaginationPropertyExtension || hasPaginationParameter) {
			soaOperation.setPaged(true);

			if (hasPaginationPropertyExtension) {
				setSoaPaginationPropertyExtension(soaOperation);
			}

			if (hasPaginationParameter) {
				setSoaPaginationParameters(soaOperation);
			}
		} else {
			soaOperation.setPaged(false);
		}

	}

	/**
	 * Set the size and page {@link org.obeonetwork.dsl.soa.Parameter} references
	 * for a Soa {@link org.obeonetwork.dsl.soa.Operation}.
	 * 
	 * @param soaOperation an {@link org.obeonetwork.dsl.soa.Operation}
	 */
	private void setSoaPaginationParameters(org.obeonetwork.dsl.soa.Operation soaOperation) {
		// if the input swg operation has a pagination extension,
		// since it has already been mapped to the current soa operation,
		// we can associate it with the pagination extension property of the operation.

		Optional<org.obeonetwork.dsl.soa.Parameter> soaInputPageParameter = soaOperation.getInput().stream()
				.filter(soaParameter -> PAGINATION_PAGE_PARAMETER_NAMES.contains(soaParameter.getName())).findFirst();
		if (soaInputPageParameter.isPresent())
			soaOperation.setPage(soaInputPageParameter.get());

		Optional<org.obeonetwork.dsl.soa.Parameter> soaInputSizeParameter = soaOperation.getInput().stream()
				.filter(soaParameter -> PAGINATION_SIZE_PARAMETER_NAMES.contains(soaParameter.getName())).findFirst();
		if (soaInputSizeParameter.isPresent())
			soaOperation.setSize(soaInputSizeParameter.get());
	}

	/**
	 * Set the {@link PropertiesExtension} reference for the
	 * {@link org.obeonetwork.dsl.soa.Operation}.
	 * 
	 * @param soaOperation an {@link org.obeonetwork.dsl.soa.Operation}
	 */
	private void setSoaPaginationPropertyExtension(org.obeonetwork.dsl.soa.Operation soaOperation) {
		if (soaOperation.getMetadatas() != null) {
			soaOperation.setPaginationExtension(soaOperation.getMetadatas().getMetadatas().stream()//
					.filter(PropertiesExtension.class::isInstance).map(PropertiesExtension.class::cast)//
					.filter(soaProperty -> ((PropertiesExtension) soaProperty).getTitle().equals(paginationExtension))//
					.findFirst().orElse(null));
		}
	}

	private String computeSoaOperationName(HttpMethod swgVerb, String uri) {
		List<String> segments = Arrays.asList(uri.split(QUALIFIED_PATH_SEPARATOR));

		StringBuffer name = new StringBuffer();
		name.append(swgVerb.toString().toLowerCase());

		name.append(segments.stream()//
				.filter(PATH_PARAM_PATTERN_PREDICATE.negate())//
				.map(segment -> upperFirst(segment))//
				.collect(joining()));

		String suffix = segments.stream()//
				.filter(PATH_PARAM_PATTERN_PREDICATE)//
				.map(segment -> upperFirst(segment.substring(1, segment.length() - 1)))//
				.collect(joining("And"));

		if (!suffix.isEmpty()) {
			name.append("From");
			name.append(suffix);
		}

		String rawComputedSoaOperationName = name.toString();

		String soaOperationName = rawComputedSoaOperationName;

		if (operationNamesDisambiguationIndex.get(rawComputedSoaOperationName) == null) {
			operationNamesDisambiguationIndex.put(rawComputedSoaOperationName, 0);
		} else {
			soaOperationName = computeNextSoaOperationName(rawComputedSoaOperationName);
		}

		while (reservedOperationNames.contains(soaOperationName)) {
			soaOperationName = computeNextSoaOperationName(rawComputedSoaOperationName);
		}

		return soaOperationName;
	}

	private String computeNextSoaOperationName(String rawComputedSoaOperationName) {
		int disambiguationIndex = operationNamesDisambiguationIndex.get(rawComputedSoaOperationName) + 1;
		operationNamesDisambiguationIndex.put(rawComputedSoaOperationName, disambiguationIndex);

		return rawComputedSoaOperationName + disambiguationIndex;
	}

	private Interface getOrCreateSoaInterface(Service soaService) {
		Interface soaInterface = soaService.getOwnedInterface();
		if (soaInterface == null) {
			soaInterface = SoaFactory.eINSTANCE.createInterface();
			soaService.setOwnedInterface(soaInterface);
			soaInterface.setName(soaService.getName());
		}
		return soaInterface;
	}

	private org.obeonetwork.dsl.soa.Parameter createSoaInputParameter(org.obeonetwork.dsl.soa.Operation soaOperation, Parameter swgParameter, List<String> debugPath) {
		
		if(swgParameter.get$ref() != null && swgParameter.get$ref().startsWith(REF_COMPONENTS_PARAMETERS)) {
			swgParameter = swgOpenAPI.getComponents().getParameters().get(swgParameter.get$ref().substring(REF_COMPONENTS_PARAMETERS.length()));
		}
		
		org.obeonetwork.dsl.soa.Parameter soaParameter = SoaFactory.eINSTANCE.createParameter();
		soaOperation.getInput().add(soaParameter);

		ParameterRestData soaRestData = SoaFactory.eINSTANCE.createParameterRestData();
		soaRestData.setRestId(swgParameter.getName());

		soaParameter.setRestData(soaRestData);

		soaParameter.setName(swgParameter.getName());

		if(!StringUtils.isNullOrWhite(swgParameter.getDescription())) {
			soaParameter.setDescription(swgParameter.getDescription());
		}

		soaParameter.setMultiplicity(computeSoaMultiplicity(
				swgParameter.getRequired() != null && swgParameter.getRequired(), swgParameter.getSchema()));

		if (swgParameter instanceof CookieParameter) {
			soaParameter.getRestData().setPassingMode(ParameterPassingMode.COOKIE);
		} else if (swgParameter instanceof HeaderParameter) {
			soaParameter.getRestData().setPassingMode(ParameterPassingMode.HEADER);
		} else if (swgParameter instanceof PathParameter) {
			soaParameter.getRestData().setPassingMode(ParameterPassingMode.PATH);
		} else if (swgParameter instanceof QueryParameter) {
			soaParameter.getRestData().setPassingMode(ParameterPassingMode.QUERY);
		} else {
			logWarning("Parameter with no passing mode (Cookie, Header, Path, Query).", debugPath);
		}

		Schema swgSchema = unwrapSwgArrayOrComposedSchema(swgParameter.getSchema());
		if (swgSchema != null) {
			Type soaParameterType = getOrCreateSoaParameterType(swgSchema, soaParameter, debugPath);
			soaParameter.setType(soaParameterType);
			setSoaValueConstraints(soaParameter, swgSchema);
		} else {
			logWarning("Parameter with no type (or invalid type).", debugPath);
		}

		copySwgExtensionsToSoa(swgParameter, soaParameter);

		return soaParameter;
	}

	private Schema unwrapSwgArrayOrComposedSchema(Schema swgSchema) {
		if (isArraySchema(swgSchema)) {
			/**
			 * Workaround for bug documented in OpenApiParserHelper#isArraySchema.
			 */
			if (swgSchema instanceof ArraySchema) {
				return ((ArraySchema) swgSchema).getItems();
			} else {
				return ((JsonSchema) swgSchema).getItems();
			}
		} else if (swgSchema instanceof ComposedSchema) {
			List<Schema> swgAllOfSchemas = ((ComposedSchema) swgSchema).getAllOf();
			if (swgAllOfSchemas.size() == 1) {
				return swgAllOfSchemas.get(0);
			}
		} else if (swgSchema != null && null == swgSchema.getTypes() && swgSchema instanceof JsonSchema
				&& swgSchema.getAllOf() != null && swgSchema.getAllOf().size() == 1) {
			// Case when a schema type is null and allOf reference is defined:
			// The OpenAPI 3.1.0 parser deserializes it as a JsonSchema.
			// Processing of the case like a ComposedSchema.
			return (Schema) swgSchema.getAllOf().get(0);
		}
		return swgSchema;
	}

	/**
	 * Follows local component references until a definition is reached.
	 * Returns null and records an import error for unresolved or cyclic references.
	 */
	private RequestBody resolveSwgRequestBody(RequestBody swgRequestBody, List<String> debugPath) {
		Set<String> visitedReferences = new HashSet<>();
		while (swgRequestBody != null && swgRequestBody.get$ref() != null) {
			String reference = swgRequestBody.get$ref();
			if (!visitedReferences.add(reference)) {
				logError("Cyclic requestBodies reference: " + reference, debugPath);
				return null;
			}
			String componentKey = getSwgComponentReferenceKey(reference, "requestBodies", debugPath);
			if (componentKey == null) {
				return null;
			}
			Map<String, RequestBody> swgDefinitions = swgOpenAPI.getComponents() == null
					? null : swgOpenAPI.getComponents().getRequestBodies();
			swgRequestBody = swgDefinitions == null ? null : swgDefinitions.get(componentKey);
			if (swgRequestBody == null) {
				logError("Unresolved requestBodies reference: " + reference, debugPath);
				return null;
			}
		}
		return swgRequestBody;
	}

	/**
	 * Follows local component references until a definition is reached.
	 * Returns null and records an import error for unresolved or cyclic references.
	 */
	private ApiResponse resolveSwgResponse(ApiResponse swgResponse, List<String> debugPath) {
		Set<String> visitedReferences = new HashSet<>();
		while (swgResponse != null && swgResponse.get$ref() != null) {
			String reference = swgResponse.get$ref();
			if (!visitedReferences.add(reference)) {
				logError("Cyclic responses reference: " + reference, debugPath);
				return null;
			}
			String componentKey = getSwgComponentReferenceKey(reference, "responses", debugPath);
			if (componentKey == null) {
				return null;
			}
			Map<String, ApiResponse> swgDefinitions = swgOpenAPI.getComponents() == null
					? null : swgOpenAPI.getComponents().getResponses();
			swgResponse = swgDefinitions == null ? null : swgDefinitions.get(componentKey);
			if (swgResponse == null) {
				logError("Unresolved responses reference: " + reference, debugPath);
				return null;
			}
		}
		return swgResponse;
	}

	/**
	 * Decodes the key of a local component reference, including URI fragment and
	 * JSON Pointer escaping. Other reference locations are reported as import errors.
	 */
	private String getSwgComponentReferenceKey(String reference, String section, List<String> debugPath) {
		String prefix = "#/components/" + section + "/";
		if (reference.startsWith(prefix)) {
			try {
				String fragment = URI.create(reference).getFragment();
				String encodedKey = fragment.substring(prefix.length() - 1);
				if (!encodedKey.contains("/")) {
					return encodedKey.replace("~1", "/").replace("~0", "~");
				}
			} catch (IllegalArgumentException e) {
				// Report malformed references with the same location as other unsupported references.
			}
		}
		logError("Unsupported " + section + " reference: " + reference, debugPath);
		return null;
	}

	private org.obeonetwork.dsl.soa.Parameter createSoaBodyParameter(org.obeonetwork.dsl.soa.Operation soaOperation, RequestBody swgRequestBody, List<String> debugPath) {
		org.obeonetwork.dsl.soa.Parameter soaParameter = SoaFactory.eINSTANCE.createParameter();
		copySwgExtensionsToSoa(swgRequestBody, soaParameter);

		soaOperation.getInput().add(soaParameter);

		soaParameter.setRestData(SoaFactory.eINSTANCE.createParameterRestData());
		soaParameter.getRestData().setPassingMode(ParameterPassingMode.BODY);

		soaParameter.setName(BODY_PARAMETER_NAME);

		if(!StringUtils.isNullOrWhite(swgRequestBody.getDescription())) {
			soaParameter.setDescription(swgRequestBody.getDescription());
		}

		boolean required = Boolean.TRUE.equals(swgRequestBody.getRequired());
		populateSoaParameterContent(soaParameter, swgRequestBody.getContent(), required, debugPath);

		return soaParameter;
	}

	/**
	 * Uses the first media type with a schema to determine the SOA parameter type,
	 * multiplicity and constraints. The parameter has a single type, even if the
	 * Swagger content defines several media types.
	 */
	private void populateSoaParameterContent(org.obeonetwork.dsl.soa.Parameter soaParameter, Content swgContent,
			boolean required, List<String> debugPath) {
		if (swgContent == null || swgContent.isEmpty()) {
			return;
		}

		Map.Entry<String, MediaType> swgSelectedMediaTypeEntry = swgContent.entrySet().stream()
				.filter(swgMediaTypeEntry -> swgMediaTypeEntry.getValue().getSchema() != null)
				.findFirst().orElse(null);
		if (swgSelectedMediaTypeEntry != null) {
			Schema<?> swgSchema = swgSelectedMediaTypeEntry.getValue().getSchema();
			warnAboutDifferentSwgSchemas(swgContent, swgSelectedMediaTypeEntry, debugPath);
			soaParameter.setMultiplicity(computeSoaMultiplicity(required, swgSchema));
			Schema<?> swgUnwrappedSchema = unwrapSwgArrayOrComposedSchema(swgSchema);
			soaParameter.setType(getOrCreateSoaParameterType(swgUnwrappedSchema, soaParameter, debugPath));
			setSoaValueConstraints(soaParameter, swgSchema);
		}

		swgContent.forEach((identifier, swgMediaType) -> {
			org.obeonetwork.dsl.soa.MediaType soaMediaType = SoaFactory.eINSTANCE.createMediaType();
			soaMediaType.setIdentifier(identifier);
			soaMediaType.getExamples().addAll(createSoaExamples(swgMediaType));
			copySwgExtensionsToSoa(swgMediaType, soaMediaType);
			soaParameter.getMediaType().add(soaMediaType);
		});
	}

	/**
	 * Compares the loaded schemas using Swagger's equality implementation.
	 * References are compared as declared, without resolving schema equivalence.
	 * Media types without a schema do not participate in this comparison.
	 */
	private void warnAboutDifferentSwgSchemas(Content swgContent,
			Map.Entry<String, MediaType> swgSelectedMediaTypeEntry, List<String> debugPath) {
		Schema<?> swgSelectedSchema = swgSelectedMediaTypeEntry.getValue().getSchema();
		List<String> differentMediaTypeIdentifiers = swgContent.entrySet().stream()
				.filter(swgMediaTypeEntry -> swgMediaTypeEntry.getValue().getSchema() != null)
				.filter(swgMediaTypeEntry -> !swgSelectedSchema.equals(swgMediaTypeEntry.getValue().getSchema()))
				.map(Map.Entry::getKey)
				.collect(toList());
		if (!differentMediaTypeIdentifiers.isEmpty()) {
			logWarning(String.format(
					"ISD supports one schema per parameter. Using the schema of media type '%s' for all media types. "
							+ "Different schemas were found for: %s.",
					swgSelectedMediaTypeEntry.getKey(), String.join(", ", differentMediaTypeIdentifiers)),
					newDebugPath(debugPath, "content"));
		}
	}

	/**
	 * Uses the keys of the Swagger examples map as the names of the SOA examples.
	 * When there are no named examples, a standalone example is imported under the
	 * name "example", including an explicitly null value.
	 */
	private Collection<? extends Example> createSoaExamples(MediaType swgMediaType) {
		List<Example> soaExamples = new ArrayList<>();

		if (swgMediaType.getExamples() != null) {
			List<Example> soaNamedExamples = swgMediaType.getExamples().entrySet().stream()//
					.map(swgExampleEntry -> {
						String exampleName = swgExampleEntry.getKey();
						io.swagger.v3.oas.models.examples.Example swgExample = swgExampleEntry.getValue();
						return createSoaExample(exampleName, swgExample);
					}).collect(Collectors.toList());
			soaExamples.addAll(soaNamedExamples);
		}

		if (soaExamples.isEmpty() && swgMediaType.getExampleSetFlag()) {
			io.swagger.v3.oas.models.examples.Example swgExample =
					new io.swagger.v3.oas.models.examples.Example().value(swgMediaType.getExample());
			soaExamples.add(createSoaExample("example", swgExample));
		}

		return soaExamples;
	}

	private Example createSoaExample(String exampleName, io.swagger.v3.oas.models.examples.Example swgExample) {
		Example soaExample = SoaFactory.eINSTANCE.createExample();
		soaExample.setName(exampleName);
		soaExample.setSummary(swgExample.getSummary());
		if(!StringUtils.isNullOrWhite(swgExample.getDescription())) {
			soaExample.setDescription(swgExample.getDescription());
		}
		soaExample.setValue(SwaggerExampleValueConverter.getExampleValueFromObject(swgExample.getValue()));

		copySwgExtensionsToSoa(swgExample, soaExample);

		return soaExample;
	}

	/**
	 * Registers inline types for naming after all their uses have been collected.
	 * Also copies extensions from the Swagger schema to the SOA parameter.
	 */
	private Type getOrCreateSoaParameterType(Schema swgSchema, org.obeonetwork.dsl.soa.Parameter soaParameter, List<String> debugPath) {
		Type soaParameterType = null;

		if (swgSchema.get$ref() != null) {
			soaParameterType = getSoaExposedTypeFrom$ref(swgSchema.get$ref(), debugPath);
		} else if (isSwgPrimitiveType(swgSchema, debugPath)) {
			soaParameterType = getSoaPrimitiveType(swgSchema, debugPath);
		} else {
			if (isEnum(swgSchema)) {
				Enumeration soaEnumeration = EnvironmentFactory.eINSTANCE.createEnumeration();

				updateSoaEnumeration(soaEnumeration, swgSchema, debugPath);
				soaParameterType = registerSoaInlineType(soaParameter, soaEnumeration);
			} else if (isObject(swgSchema)) {
				DTO soaDto = EnvironmentFactory.eINSTANCE.createDTO();

				updateSoaDto(soaDto, swgSchema, debugPath);
				soaParameterType = registerSoaInlineType(soaParameter, soaDto);
			}
		}

		copySwgExtensionsToSoa(swgSchema, soaParameter);

		return soaParameterType;
	}

	private org.obeonetwork.dsl.soa.Parameter createSoaResponseParameter(org.obeonetwork.dsl.soa.Operation soaOperation, String responseKey, ApiResponse swgResponse, List<String> debugPath) {
		org.obeonetwork.dsl.soa.Parameter soaParameter = SoaFactory.eINSTANCE.createParameter();
		copySwgExtensionsToSoa(swgResponse, soaParameter);
		String parameterName = null;
		if (responseKey.matches("[123]..") || responseKey.equals("default")) {
			soaOperation.getOutput().add(soaParameter);
			parameterName = "output" + responseKey;
		} else if (responseKey.matches("[45]..")) {
			soaOperation.getFault().add(soaParameter);
			parameterName = "fault" + responseKey;
		} else {
			logError(String.format("Unsupported status code : %s for operation %s with path %s.", responseKey,
					soaOperation.getName(), soaComponent.getURI() + soaOperation.getURI()), debugPath);
			return null;
		}
		soaParameter.setName(parameterName);

		soaParameter.setStatusCode(responseKey);
		if(!StringUtils.isNullOrWhite(swgResponse.getDescription())) {
			soaParameter.setDescription(swgResponse.getDescription());
		}
		soaParameter.setStatusMessage(emptyIfNull(HttpStatusService.getHttpMessage(responseKey)));

		populateSoaParameterContent(soaParameter, swgResponse.getContent(), false, debugPath);

		return soaParameter;
	}

	private Service getSoaServiceFromPath(String path) {
		String soaServiceName = getSoaServiceNameFromPath(path);

		return soaComponent.getProvidedServices().stream()//
				.filter(soaService -> Objects.equals(soaServiceName, soaService.getName()))//
				.findFirst().orElse(null);
	}

	private void buildSoaServices() {
		String soaComponentUri = getCommonPathBeforePathParam(swgOpenAPI.getPaths().keySet());
		soaComponent.setURI(soaComponentUri);

		Map<String, List<String>> soaServicesPaths = new HashMap<>();
		for (String path : swgOpenAPI.getPaths().keySet()) {
			String soaServiceName = getSoaServiceNameFromPath(path);
			List<String> servicePaths = soaServicesPaths.get(soaServiceName);
			if (servicePaths == null) {
				servicePaths = new ArrayList<>();
				soaServicesPaths.put(soaServiceName, servicePaths);
			}
			servicePaths.add(path);
		}

		copySwgExtensionsToSoa(swgOpenAPI.getPaths(), soaComponent);

//		for(String soaServiceName : soaServicesPaths.keySet()) {
//			List<String> servicePaths = soaServicesPaths.get(soaServiceName);
//			System.out.println(soaServiceName);
//			for(String servicePath : servicePaths) {
//				System.out.println("  " + servicePath);
//			}
//		}

		for (String soaServiceName : soaServicesPaths.keySet()) {
			String soaServiceUri = getCommonPathBeforePathParam(soaServicesPaths.get(soaServiceName).stream()
					.map(path -> path.substring(soaComponentUri.length())).collect(toList()));

			Service soaService = SoaFactory.eINSTANCE.createService();
			soaService.setName(soaServiceName);
			soaService.setURI(soaServiceUri);
			soaService.setKind(InterfaceKind.PROVIDED_LITERAL);

			List<String> soaServiceTags = soaServicesPaths.get(soaServiceName).stream()//
					.flatMap(path -> swgOpenAPI.getPaths().get(path).readOperations().stream())//
					.filter(swgOperation -> swgOperation.getTags() != null).flatMap(swgOperation -> swgOperation.getTags().stream())//
					.distinct().sorted().collect(toList());

			StringBuffer soaServiceDescription = new StringBuffer();
			for (int tagIndex = 0; tagIndex < soaServiceTags.size(); tagIndex++) {
				String tagName = soaServiceTags.get(tagIndex);
				if (soaServiceTags.size() > 1) {
					soaServiceDescription.append(tagName).append(":").append(System.lineSeparator());
				}

				Tag swgTagElement = null;
				if (swgOpenAPI.getTags() != null) {
					swgTagElement = swgOpenAPI.getTags().stream()//
							.filter(swgTag -> tagName.equals(swgTag.getName())).findFirst()//
							.orElse(null);
				}
				if (swgTagElement != null) {
					soaServiceDescription.append(swgTagElement.getDescription());
					copySwgExtensionsToSoa(swgTagElement, soaService);
				}

				if (tagIndex < soaServiceTags.size() - 1) {
					soaServiceDescription.append(System.lineSeparator());
				}
			}
			if(!StringUtils.isNullOrWhite(soaServiceDescription.toString())) {
				soaService.setDescription(soaServiceDescription.toString());
			}

			soaComponent.getOwnedServices().add(soaService);
		}
	}

	private String getCommonPathBeforePathParam(Collection<String> paths) {
		List<String> commonPath = getCommonPath(
				paths.stream().map(path -> Arrays.asList(path.split(QUALIFIED_PATH_SEPARATOR))).collect(toList()));

		List<String> commonPathBeforePathParam = new ArrayList<>();
		Iterator<String> commonPathSegmentsIterator = commonPath.iterator();
		boolean stop = false;
		while (commonPathSegmentsIterator.hasNext() && !stop) {
			String segment = commonPathSegmentsIterator.next();
			stop = PATH_PARAM_PATTERN_PREDICATE.test(segment);
			if (!stop) {
				commonPathBeforePathParam.add(segment);
			}
		}

		return commonPathBeforePathParam.stream().collect(joining(QUALIFIED_PATH_SEPARATOR));
	}

	private PathItem getSwgPathItemFromPath(String path) {
		return swgOpenAPI.getPaths().get(path);
	}

	private String getSoaServiceNameFromPath(String path) {
		String soaServiceName = swgOpenAPI.getPaths().get(path).readOperations().stream()//
				.filter(swgOperation -> swgOperation.getTags() != null).flatMap(swgOperation -> swgOperation.getTags().stream())//
				.distinct()//
				.map(tag -> upperFirst(tag))//
				.sorted().collect(joining());

		if (soaServiceName.isEmpty()) {
			soaServiceName = upperFirst(DEFAULT_SERVICE_NAME);
		}

		return soaServiceName;
	}

	private void buildSoaExposedTypes() {
		List<String> debugPath = List.of("components", "schemas");
		if (swgOpenAPI.getComponents() != null && swgOpenAPI.getComponents().getSchemas() != null) {
			swgOpenAPI.getComponents().getSchemas().entrySet().stream()//
				.filter(swgSchemaEntry -> !isSwgPrimitiveType(swgSchemaEntry.getValue(), newDebugPath(debugPath, swgSchemaEntry.getKey())))//
				.forEach(swgSchemaEntry -> declareSoaExposedType(swgSchemaEntry.getKey(), swgSchemaEntry.getValue(), newDebugPath(debugPath, swgSchemaEntry.getKey())));

			swgOpenAPI.getComponents().getSchemas().entrySet().stream()//
				.filter(swgSchemaEntry -> !isSwgPrimitiveType(swgSchemaEntry.getValue(), newDebugPath(debugPath, swgSchemaEntry.getKey())))//
				.forEach(swgSchemaEntry -> updateSoaExposedType(getSoaExposedTypeFromKey(swgSchemaEntry.getKey()), swgSchemaEntry.getValue(), newDebugPath(debugPath, swgSchemaEntry.getKey())));
		}
	}

	/**
	 * Declares the named SOA type in its namespace before its properties are filled,
	 * so references from other schemas can resolve it during the second pass.
	 */
	private Type declareSoaExposedType(String key, Schema swgSchema, List<String> debugPath) {
		Type soaExposedType = getSoaExposedTypeFromKey(key);
		if (soaExposedType != null) {
			logError(String.format("Could not create exposed type %s : type already exists.", key), debugPath);
			return null;
		}
		int soaTypeId = computeSoaType(swgSchema, debugPath);
		switch (soaTypeId) {
		case EnvironmentPackage.DTO:
			soaExposedType = declareSoaDto(key);
			break;
		case EnvironmentPackage.ENUMERATION:
			soaExposedType = declareSoaEnumeration(key);
			break;
		}

		copySwgExtensionsToSoa(swgSchema, soaExposedType);
		return soaExposedType;
	}

	private DTO declareSoaDto(String key) {
		Namespace soaNamespace = getOrCreateSoaNamespaceFromComponentKey(key);
		String dtoName = computeSoaExposedTypeNameFromKey(key);
		return declareSoaDto(soaNamespace, dtoName);
	}

	private String computeSoaExposedTypeNameFromKey(String key) {
		String[] segments = key.split(QUALIFIED_PATH_SEPARATOR);
		return segments[segments.length - 1];
	}

	private Enumeration declareSoaEnumeration(String key) {
		Namespace soaNamespace = getOrCreateSoaNamespaceFromComponentKey(key);
		String enumerationName = computeSoaExposedTypeNameFromKey(key);
		return declareSoaEnumeration(soaNamespace, enumerationName);
	}

	private Namespace getOrCreateSoaNamespace(Namespace soaNamespace, String name) {

		Namespace soaOwnedNamespace = NamespaceQueries.getNamespaceByName(soaNamespace, name);

		if (soaOwnedNamespace == null) {
			soaOwnedNamespace = EnvironmentFactory.eINSTANCE.createNamespace();
			soaNamespace.getOwnedNamespaces().add(soaOwnedNamespace);
			soaOwnedNamespace.setName(name);
		}

		return soaOwnedNamespace;
	}

	private Namespace getOrCreateSoaRootNamespace() {
		if (soaRootNamespace == null) {
			soaRootNamespace = EnvironmentFactory.eINSTANCE.createNamespace();
			soaRootNamespace.setName(soaComponent.getName());
		}
		return soaRootNamespace;
	}

	private Namespace getOrCreateSoaServicesNamespace() {
		return getOrCreateSoaRootNamespace();
	}

	private Namespace getOrCreateSoaTypesNamespace() {
		return getOrCreateSoaRootNamespace();
	}

	private Namespace getOrCreateSoaNamespaceFromComponentKey(String key) {
		Namespace soaNamespace = getOrCreateSoaTypesNamespace();
		List<String> segments = new ArrayList<>(Arrays.asList(key.split(QUALIFIED_PATH_SEPARATOR)));
		segments.remove(segments.size() - 1);
		for (String segment : segments) {
			soaNamespace = getOrCreateSoaNamespace(soaNamespace, segment);
		}
		return soaNamespace;
	}

	private int computeSoaType(Schema swgSchema, List<String> debugPath) {
		int typeId = -1;

		if (swgSchema instanceof ComposedSchema) {
			ComposedSchema swgComposedSchema = (ComposedSchema) swgSchema;
			if (!swgComposedSchema.getAllOf().isEmpty()) {
				Schema swgSubSchema = swgComposedSchema.getAllOf().get(0);
				typeId = computeSoaType(swgSubSchema, newDebugPath(debugPath, "allOf"));
			}
		} else if (swgSchema.get$ref() != null) {
			Schema swgReferencedSchema = getReferencedSwgSchema(swgSchema.get$ref(), newDebugPath(debugPath, swgSchema.get$ref()));
			if (swgReferencedSchema != null) {
				typeId = computeSoaType(swgReferencedSchema, newDebugPath(debugPath, swgSchema.get$ref()));
			}
		} else if (isEnum(swgSchema)) {
			typeId = EnvironmentPackage.ENUMERATION;
		} else if (isObject(swgSchema)) {
			typeId = EnvironmentPackage.DTO;
		}

		if (typeId == -1) {
			logError("Schema type not supported : types=" + swgSchema.getTypes() + " format=" + swgSchema.getFormat(), debugPath);
		}

		return typeId;
	}

	private boolean isSwgPrimitiveType(Schema swgSchema, List<String> debugPath) {
		if(swgSchema == null) {
			return false;
		}
		
		if (swgSchema.get$ref() != null) {
			return isSwgPrimitiveType(getReferencedSwgSchema(swgSchema.get$ref(), newDebugPath(debugPath, swgSchema.get$ref())), newDebugPath(debugPath, swgSchema.get$ref()));
		}

		String type = OpenApiParserHelper.getSingleSchemaType(swgSchema);
		List _enum = swgSchema.getEnum();
		return OPEN_API_TYPE_INTEGER.equals(type) || OPEN_API_TYPE_NUMBER.equals(type)
				|| (OPEN_API_TYPE_STRING.equals(type) && (_enum == null || _enum.isEmpty()))
				|| OPEN_API_TYPE_BOOLEAN.equals(type);
	}

	private Schema getReferencedSwgSchema(String $ref, List<String> debugPath) {
		Schema swgSchema = null;

		if (!$ref.startsWith(COMPONENT_SCHEMA_$REF)) {
			logError("Unmanaged reference : " + $ref, debugPath);
		} else {
			String key = $ref.substring(COMPONENT_SCHEMA_$REF.length());
			swgSchema = swgOpenAPI.getComponents().getSchemas().get(key);
			if (swgSchema == null) {
				logError(String.format("Reference \"%s\" cannot be resolved.", $ref), debugPath);
			}
		}

		return swgSchema;
	}

	private void updateSoaExposedType(Type soaExposedType, Schema swgSchema, List<String> debugPath) {
		if(soaExposedType != null) {
			switch (soaExposedType.eClass().getClassifierID()) {
			case EnvironmentPackage.DTO:
				updateSoaDto((DTO) soaExposedType, swgSchema, debugPath);
				break;
			case EnvironmentPackage.ENUMERATION:
				updateSoaEnumeration((Enumeration) soaExposedType, swgSchema, debugPath);
				break;
			}

			if(!StringUtils.isNullOrWhite(swgSchema.getDescription())) {
				soaExposedType.setDescription(swgSchema.getDescription());
			}
		}
	}

	private Enumeration updateSoaEnumeration(Enumeration soaEnumeration, Schema swgSchema, List<String> debugPath) {
		Set<String> literalNames = new HashSet<>();
		collectSwgLiterals(literalNames, swgSchema, debugPath);
		updateSoaEnumeration(soaEnumeration, literalNames);

		if (!StringUtils.isNullOrWhite(swgSchema.getDescription())) {
			soaEnumeration.setDescription(swgSchema.getDescription());
		}

		return soaEnumeration;

	}

	private void collectSwgLiterals(Set<String> literalNames, Schema swgSchema, List<String> debugPath) {

		if (swgSchema instanceof ComposedSchema) {
			ComposedSchema swgComposedSchema = (ComposedSchema) swgSchema;
			for (Schema swgSubSchema : swgComposedSchema.getAllOf()) {
				collectSwgLiterals(literalNames, swgSubSchema, newDebugPath(debugPath, "allOf"));
			}
		} else if (swgSchema.get$ref() != null) {
			Schema swgReferencedSchema = getReferencedSwgSchema(swgSchema.get$ref(), newDebugPath(debugPath, swgSchema.get$ref()));
			if (swgReferencedSchema != null) {
				collectSwgLiterals(literalNames, swgReferencedSchema, newDebugPath(debugPath, swgSchema.get$ref()));
			}
		} else if (swgSchema.getEnum() != null) {
			swgSchema.getEnum().forEach(e -> literalNames.add(e.toString()));
		}

	}

	private Enumeration updateSoaEnumeration(Enumeration soaEnumeration, Set<String> literalNames) {
		for (String literalName : literalNames) {
			Literal soaLiteral = EnvironmentFactory.eINSTANCE.createLiteral();
			soaEnumeration.getLiterals().add(soaLiteral);
			soaLiteral.setName(literalName);
		}
		return soaEnumeration;
	}

	private DTO updateSoaDto(DTO soaDto, Schema swgSchema, List<String> debugPath) {
		if (isSwgGeneralizationSchema(swgSchema)) {
			Schema swgParentSchema = getSwgParentSchema(swgSchema);
			DTO soaSuperType = (DTO) getSoaExposedTypeFrom$ref(swgParentSchema.get$ref(), newDebugPath(debugPath, "allOf"));
			Schema swgBaseSchema = getSwgBaseSchema(swgSchema);
			soaDto.setSupertype(soaSuperType);
			buildSoaProperties(soaDto, swgSchema, getSwgProperties(swgBaseSchema), debugPath);
		} else if (swgSchema instanceof ComposedSchema) {
			buildSoaProperties(soaDto, swgSchema, getAllSwgProperties(swgSchema, debugPath), debugPath);
		} else if (swgSchema.get$ref() != null) {
			// Case of a pass-trough type
			DTO soaSuperType = (DTO) getSoaExposedTypeFrom$ref(swgSchema.get$ref(), newDebugPath(debugPath, swgSchema.get$ref()));
			soaDto.setSupertype(soaSuperType);
		} else {
			// Terminal case of a structure defining properties
			buildSoaProperties(soaDto, swgSchema, getSwgProperties(swgSchema), debugPath);
		}

		return soaDto;
	}

	private Map<String, Schema> getAllSwgProperties(Schema swgSchema, List<String> debugPath) {
		Map<String, Schema> swgAllProperties = new HashMap<>();
		collectAllSwgProperties(swgAllProperties, swgSchema, debugPath);

		return swgAllProperties;
	}

	private void collectAllSwgProperties(Map<String, Schema> swgAllProperties, Schema swgSchema, List<String> debugPath) {
		swgAllProperties.putAll(getSwgProperties(swgSchema));
		if (swgSchema instanceof ComposedSchema) {
			ComposedSchema swgComposedSchema = (ComposedSchema) swgSchema;
			for (Schema swgSubSchema : swgComposedSchema.getAllOf()) {
				collectAllSwgProperties(swgAllProperties, swgSubSchema, newDebugPath(debugPath, "allOf"));
			}
		} else if (swgSchema.get$ref() != null) {
			Schema swgReferencedSchema = getReferencedSwgSchema(swgSchema.get$ref(), newDebugPath(debugPath, swgSchema.get$ref()));
			if (swgReferencedSchema != null) {
				collectAllSwgProperties(swgAllProperties, swgReferencedSchema, newDebugPath(debugPath, swgSchema.get$ref()));
			}
		}
	}

	private boolean isSwgGeneralizationSchema(Schema swgSchema) {
		if (!(swgSchema instanceof ComposedSchema)) {
			return false;
		}

		ComposedSchema swgComposedSchema = (ComposedSchema) swgSchema;
		if (swgComposedSchema.getAllOf() == null || swgComposedSchema.getAllOf().size() != 2) {
			return false;
		}

		Schema swgFirstSchema = swgComposedSchema.getAllOf().get(0);
		Schema swgSecondSchema = swgComposedSchema.getAllOf().get(1);

		if (swgFirstSchema.get$ref() != null && swgSecondSchema.get$ref() == null && isObject(swgSecondSchema)) {
			return true;
		}

		if (swgSecondSchema.get$ref() != null && swgFirstSchema.get$ref() == null && isObject(swgFirstSchema)) {
			return true;
		}

		return false;
	}

	private Schema getSwgParentSchema(Schema swgSchema) {
		ComposedSchema swgComposedSchema = (ComposedSchema) swgSchema;

		Schema swgFirstSchema = swgComposedSchema.getAllOf().get(0);
		Schema swgSecondSchema = swgComposedSchema.getAllOf().get(1);

		if (swgFirstSchema.get$ref() != null) {
			return swgFirstSchema;
		}

		return swgSecondSchema;
	}

	private Schema getSwgBaseSchema(Schema swgSchema) {
		ComposedSchema swgComposedSchema = (ComposedSchema) swgSchema;

		Schema swgFirstSchema = swgComposedSchema.getAllOf().get(0);
		Schema swgSecondSchema = swgComposedSchema.getAllOf().get(1);

		if (swgFirstSchema.get$ref() == null) {
			return swgFirstSchema;
		}

		return swgSecondSchema;
	}

	private void buildSoaProperties(StructuredType soaType, Schema swgEnclosingSchema, Map<String, Schema> swgProperties, List<String> debugPath) {
		for (String propertyKey : swgProperties.keySet()) {
			Schema swgProperty = swgProperties.get(propertyKey);
			Property soaProperty = createSoaProperty(soaType, swgEnclosingSchema, propertyKey, swgProperty, newDebugPath(debugPath, propertyKey));
			if (soaProperty == null) {
				logError(String.format("Unsupported property type : %s for key %s.", swgProperty.getClass().getName(), propertyKey), newDebugPath(debugPath, propertyKey));
			}
		}
	}

	private Property createSoaProperty(StructuredType soaType, Schema swgEnclosingSchema, String propertyKey, Schema swgPropertySchema, List<String> debugPath) {
		Property soaProperty = null;

		Schema swgUnwrappedSchema = unwrapSwgArrayOrComposedSchema(swgPropertySchema);
		if (swgUnwrappedSchema == null) {
			soaProperty = createSoaStringAttribute(soaType);
			logWarning(String.format("Untyped property (%s). Use String as the default type.", propertyKey), debugPath);
		} else if (isSwgPrimitiveType(swgUnwrappedSchema, debugPath)) {
			soaProperty = createSoaPrimitiveTypeAttribute(soaType, swgUnwrappedSchema, debugPath);
		} else if (swgUnwrappedSchema.get$ref() != null) {
			soaProperty = createSoaReferencedTypeProperty(soaType, swgUnwrappedSchema, debugPath);
		} else {
			soaProperty = createSoaInlineTypeProperty(soaType, propertyKey, swgUnwrappedSchema, debugPath);
		}

		if (soaProperty != null) {
			soaProperty.setName(propertyKey);
			if(!StringUtils.isNullOrWhite(swgUnwrappedSchema.getDescription())) {
				soaProperty.setDescription(swgUnwrappedSchema.getDescription());
			}

			soaProperty.setMultiplicity(computeSoaMultiplicity(
					swgEnclosingSchema.getRequired() != null && swgEnclosingSchema.getRequired().contains(propertyKey),
					swgPropertySchema));
		}

		copySwgExtensionsToSoa(swgPropertySchema, soaProperty);

		return soaProperty;
	}

	private Property createSoaReferencedTypeProperty(StructuredType soaType, Schema swgPropertySchema, List<String> debugPath) {
		Property soaProperty = null;

		switch (computeSoaType(swgPropertySchema, debugPath)) {
		case EnvironmentPackage.DTO:
			soaProperty = createSoaReferencedDtoReference(soaType, swgPropertySchema, debugPath);
			break;
		case EnvironmentPackage.ENUMERATION:
			soaProperty = createSoaReferencedEnumerationAttribute(soaType, swgPropertySchema, debugPath);
			break;
		}

		return soaProperty;
	}

	private Attribute createSoaReferencedEnumerationAttribute(StructuredType soaType, Schema swgPropertySchema, List<String> debugPath) {
		Attribute soaAttribute = EnvironmentFactory.eINSTANCE.createAttribute();
		soaType.getOwnedAttributes().add(soaAttribute);
		soaAttribute.setType((DataType) getSoaExposedTypeFrom$ref(swgPropertySchema.get$ref(), debugPath));

		return soaAttribute;
	}

	private Reference createSoaReferencedDtoReference(StructuredType soaType, Schema swgPropertySchema, List<String> debugPath) {
		Reference soaReference = EnvironmentFactory.eINSTANCE.createReference();
		soaType.getOwnedReferences().add(soaReference);
		soaReference.setReferencedType((StructuredType) getSoaExposedTypeFrom$ref(swgPropertySchema.get$ref(), debugPath));

		return soaReference;
	}

	private Type getSoaExposedTypeFrom$ref(String $ref, List<String> debugPath) {
		Type soaExposedType = null;
		if (!$ref.startsWith(COMPONENT_SCHEMA_$REF)) {
			logWarning("Unmanaged reference : " + $ref, debugPath);
		} else {
			String key = $ref.substring(COMPONENT_SCHEMA_$REF.length());
			soaExposedType = getSoaExposedTypeFromKey(key);
		}

		return soaExposedType;
	}

	private Property createSoaInlineTypeProperty(StructuredType soaType, String propertyKey, Schema swgPropertySchema, List<String> debugPath) {
		Property soaProperty = null;

		switch (computeSoaType(swgPropertySchema, debugPath)) {
		case EnvironmentPackage.DTO:
			soaProperty = createSoaInlineDtoReference(soaType, propertyKey, swgPropertySchema, debugPath);
			break;
		case EnvironmentPackage.ENUMERATION:
			soaProperty = createSoaInlineEnumerationAttribute(soaType, propertyKey, swgPropertySchema, debugPath);
			break;
		}

		return soaProperty;
	}

	private Reference createSoaInlineDtoReference(StructuredType soaType, String propertyKey, Schema swgPropertySchema, List<String> debugPath) {
		DTO soaDto = EnvironmentFactory.eINSTANCE.createDTO();

		updateSoaDto(soaDto, swgPropertySchema, debugPath);

		Reference soaReference = EnvironmentFactory.eINSTANCE.createReference();
		soaType.getOwnedReferences().add(soaReference);

		soaDto = registerSoaInlineType(soaReference, soaDto);

		soaReference.setReferencedType(soaDto);

		return soaReference;
	}

	private DTO declareSoaDto(Namespace soaNamespace, String dtoName) {
		DTO soaDto = EnvironmentFactory.eINSTANCE.createDTO();
		soaNamespace.getTypes().add(soaDto);
		soaDto.setName(dtoName);

		return soaDto;
	}

	private Attribute createSoaInlineEnumerationAttribute(StructuredType soaType, String propertyKey, Schema swgPropertySchema, List<String> debugPath) {
		Enumeration soaEnumeration = EnvironmentFactory.eINSTANCE.createEnumeration();

		updateSoaEnumeration(soaEnumeration, swgPropertySchema, debugPath);

		Attribute soaAttribute = EnvironmentFactory.eINSTANCE.createAttribute();
		soaType.getOwnedAttributes().add(soaAttribute);

		soaEnumeration = registerSoaInlineType(soaAttribute, soaEnumeration);

		soaAttribute.setType(soaEnumeration);

		return soaAttribute;
	}

	private Enumeration declareSoaEnumeration(Namespace soaNamespace, String enumerationName) {
		Enumeration soaEnumeration = EnvironmentFactory.eINSTANCE.createEnumeration();
		soaNamespace.getTypes().add(soaEnumeration);
		soaEnumeration.setName(enumerationName);

		return soaEnumeration;
	}

	private Attribute createSoaStringAttribute(StructuredType soaType) {
		Attribute soaAttribute = EnvironmentFactory.eINSTANCE.createAttribute();
		soaType.getOwnedAttributes().add(soaAttribute);
		soaAttribute.setType(getSoaPrimitiveTypeFromName(SOA_PRIMITIVE_TYPE_NAME_STRING));

		return soaAttribute;
	}

	private Attribute createSoaPrimitiveTypeAttribute(StructuredType soaType, Schema swgPropertySchema, List<String> debugPath) {
		Attribute soaAttribute = EnvironmentFactory.eINSTANCE.createAttribute();
		soaType.getOwnedAttributes().add(soaAttribute);
		DataType soaPrimitiveType = getSoaPrimitiveType(swgPropertySchema, debugPath);
		soaAttribute.setType(soaPrimitiveType);

		setSoaValueConstraints(soaAttribute, swgPropertySchema);

		return soaAttribute;
	}

	private DataType getSoaPrimitiveType(Schema swgSchema, List<String> debugPath) {
		if (swgSchema.get$ref() != null) {
			List<String> newDebugPath = newDebugPath(debugPath, swgSchema.get$ref());
			return getSoaPrimitiveType(getReferencedSwgSchema(swgSchema.get$ref(), newDebugPath), newDebugPath);
		}

		String primitiveTypeName = getPrimitiveTypeName(swgSchema);
		if (primitiveTypeName != null) {
			return getSoaPrimitiveTypeFromName(primitiveTypeName);
		} else {
			logWarning(String.format("Primitive type mapping not found for schema type=%s and format=%s.",
					OpenApiParserHelper.getSingleSchemaType(swgSchema), swgSchema.getFormat()), debugPath);
		}
		return null;
	}

	private DataType getSoaPrimitiveTypeFromName(String primitiveTypeName) {
		return soaEnvironment.getTypesDefinition().getTypes().stream()//
				.filter(DataType.class::isInstance).map(DataType.class::cast)//
				.filter(soaDataType -> primitiveTypeName.equals(soaDataType.getName()))//
				.findFirst().orElse(null);
	}

	private MultiplicityKind computeSoaMultiplicity(boolean required, Schema swgSchema) {
		int min = 0;
		int max = 1;

		if (isArraySchema(swgSchema)) {
			/**
			 * Workaround for bug documented in OpenApiParserHelper#isArraySchema.
			 */
			Schema swgArraySchema = swgSchema;
			if ((swgArraySchema.getMinItems() != null && swgArraySchema.getMinItems() > 0)) {
				min = 1;
			}

			max = -1;
			if (swgArraySchema.getMaxItems() != null && swgArraySchema.getMaxItems() == 1) {
				max = 1;
			}
		}

		if (required) {
			min = 1;
		}

		MultiplicityKind soaMultiplicity = null;
		if (min == 0 && max == 1) { // 0..1
			soaMultiplicity = MultiplicityKind.ZERO_ONE_LITERAL;
		} else if (min == 0 && max == -1) { // 0..*
			soaMultiplicity = MultiplicityKind.ZERO_STAR_LITERAL;
		} else if (min == 1 && max == 1) { // 1
			soaMultiplicity = MultiplicityKind.ONE_LITERAL;
		} else if (min == 1 && max == -1) { // 1..*
			soaMultiplicity = MultiplicityKind.ONE_STAR_LITERAL;
		}

		return soaMultiplicity;
	}

	private Map<String, Schema> getSwgProperties(Schema swgSchema) {
		Map<String, Schema> swgProperties = new HashMap<>();
		if (swgSchema.getProperties() != null) {
			swgProperties.putAll(swgSchema.getProperties());
		}
		return swgProperties;
	}

	private Type getSoaExposedTypeFromKey(String key) {
		Namespace soaNamespace = getOrCreateSoaTypesNamespace();
		List<String> segments = new ArrayList<>(Arrays.asList(key.split(QUALIFIED_PATH_SEPARATOR)));
		String typeName = segments.remove(segments.size() - 1);

		Iterator<String> i = segments.iterator();
		while (i.hasNext() && soaNamespace != null) {
			String segment = i.next();
			soaNamespace = NamespaceQueries.getNamespaceByName(soaNamespace, segment);
		}
		Type soaType = null;
		if (soaNamespace != null) {
			soaType = NamespaceQueries.getTypeByName(soaNamespace, typeName);
		}
		return soaType;
	}

	/**
	 * Sets the value of the {@link org.obeonetwork.dsl.soa.Contact} of a
	 * {@link Component} According to the {@link OpenAPI} {@link Contact}
	 * 
	 * @param soaComponent a {@link Component}
	 * @param swgContact   a {@link OpenAPI} {@link Contact}
	 */
	private void setSoaContactInformation(Component soaComponent, Contact swgContact) {
		if (swgContact != null && soaComponent.getContact() != null) {
			soaComponent.getContact().setEmail(swgContact.getEmail());
			soaComponent.getContact().setName(swgContact.getName());
			soaComponent.getContact().setURL(swgContact.getUrl());
		}
	}

	/**
	 * Sets the value of the {@link org.obeonetwork.dsl.soa.License} of a
	 * {@link Component} According to the {@link OpenAPI} {@link License}
	 * 
	 * @param soaComponent a {@link Component}
	 * @param swgLicense   a {@link OpenAPI} {@link License}
	 */
	private void setSoaLicenseInformation(Component soaComponent, License swgLicense) {
		if (swgLicense != null && soaComponent.getLicense() != null) {
			soaComponent.getLicense().setName(swgLicense.getName());
			soaComponent.getLicense().setURL(swgLicense.getUrl());
			soaComponent.getLicense().setIdentifier(swgLicense.getIdentifier());
		}
	}

	/**
	 * Sets the value of the {@link Information} of a {@link Component} According to
	 * the {@link OpenAPI} {@link Info}.
	 * 
	 * @param soaComponent   a {@link Component}
	 * @param swgInformation a {@link OpenAPI} {@link Info}
	 */
	private void setSoaInformation(Component soaComponent, Info swgInformation) {
		if (soaComponent.getInformation() != null && swgInformation != null) {
			soaComponent.getInformation().setTermsOfService(swgInformation.getTermsOfService());
			soaComponent.getInformation().setApiVersion(swgInformation.getVersion());
		}
	}

	private void copySwgExtensionsToSoa(Object swgElement, ObeoDSMObject soaElement) {
		PropertiesExtensionsHelper.addPropertiesExtensionsFromSwgToSoa(swgElement, soaElement);
	}

	/**
	 * Sets the constraints of the {@link ConstrainableElement} being created, if
	 * there are any on the given {@link Schema}.
	 * 
	 * @param soaConstrainableElement the (non-{@code null})
	 *                             {@link ConstrainableElement} being created.
	 * @param swgSchema               the (non-{@code null}) {@link Schema}.
	 */
	private static void setSoaValueConstraints(final ConstrainableElement soaConstrainableElement, final Schema swgSchema) {
		Objects.requireNonNull(soaConstrainableElement);
		Objects.requireNonNull(swgSchema);

		String minimum = null;
		String maximum = null;
		if (isTextual(soaConstrainableElement)) {
			if (swgSchema.getMinLength() != null) {
				minimum = swgSchema.getMinLength().toString();
			}
			if (swgSchema.getMaxLength() != null) {
				maximum = swgSchema.getMaxLength().toString();
			}
		} else {
			if (swgSchema.getMinimum() != null) {
				minimum = swgSchema.getMinimum().toString();
			}
			if (swgSchema.getMaximum() != null) {
				maximum = swgSchema.getMaximum().toString();
			}
		}
		final String pattern = swgSchema.getPattern();

		if (minimum != null) {
			soaConstrainableElement.setMinimum(minimum.toString());
		}
		if (maximum != null) {
			soaConstrainableElement.setMaximum(maximum.toString());
		}
		if (pattern != null) {
			soaConstrainableElement.setPattern(pattern);
		}
	}
	
	private List<String> newDebugPath(List<String> debugPath, String segment) {
		List<String> newDebugPath = new ArrayList<>(debugPath);
		newDebugPath.add(segment);
		return newDebugPath;
	}

}
