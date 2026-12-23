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
package org.obeonetwork.dsl.soa.gen.swagger.utils;

import static org.obeonetwork.dsl.soa.gen.swagger.Activator.logError;

import java.io.IOException;
import java.io.OutputStream;

import org.eclipse.core.runtime.IStatus;
import org.obeonetwork.dsl.soa.Component;
import org.obeonetwork.dsl.soa.gen.swagger.SoaToSwaggerBuilder;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.JsonGenerationException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.swagger.v3.core.util.Json31;
import io.swagger.v3.core.util.OpenAPI30To31;
import io.swagger.v3.core.util.Yaml31;
import io.swagger.v3.oas.models.OpenAPI;

public class SwaggerExportUtil {

	public enum MapperType {
		YAML, JSON;
	}

	public static SwaggerExportResult export(Component soaComponent, MapperType outputType, OutputStream outputStream) {
		SoaToSwaggerBuilder swgBuilder = new SoaToSwaggerBuilder(soaComponent);
		int status = swgBuilder.build();
		if (status == IStatus.ERROR) {
			return new SwaggerExportResult(null, status);
		}

		OpenAPI swgOpenAPI = swgBuilder.getOpenAPI();
		convertSwgOpenAPITo31(swgOpenAPI);
		try {
			writeSwgOpenAPI(swgOpenAPI, outputType, outputStream);
		} catch (JsonGenerationException e) {
			logError("Json generation exception.", e);
			status = IStatus.ERROR;
		} catch (JsonMappingException e) {
			logError("Json mapping exception.", e);
			status = IStatus.ERROR;
		} catch (IOException e) {
			logError("I/O exception.", e);
			status = IStatus.ERROR;
		}
		return new SwaggerExportResult(swgOpenAPI, status);
	}

	private static void convertSwgOpenAPITo31(OpenAPI swgOpenAPI) {
		new OpenAPI30To31().process(swgOpenAPI);
		swgOpenAPI.setJsonSchemaDialect(null);
	}

	private static void writeSwgOpenAPI(OpenAPI swgOpenAPI, MapperType outputType, OutputStream outputStream)
			throws IOException {
		ObjectMapper swgMapper = switch (outputType) {
		case JSON -> Json31.mapper();
		case YAML -> Yaml31.mapper();
		};
		swgMapper.setSerializationInclusion(Include.NON_NULL);
		swgMapper.setSerializationInclusion(Include.NON_EMPTY);
		// Keep named map entries even if their values are empty.
		swgMapper.setDefaultPropertyInclusion(
				JsonInclude.Value.construct(JsonInclude.Include.NON_EMPTY, JsonInclude.Include.ALWAYS));
		swgMapper.enable(MapperFeature.USE_ANNOTATIONS);
		swgMapper.writerWithDefaultPrettyPrinter().writeValue(outputStream, swgOpenAPI);
	}

	public static class SwaggerExportResult {
		private final OpenAPI swgOpenAPI;
		private final int status;

		public SwaggerExportResult(OpenAPI swgOpenAPI, int status) {
			super();
			this.swgOpenAPI = swgOpenAPI;
			this.status = status;
		}

		public OpenAPI getSwagger() {
			return swgOpenAPI;
		}

		public int getStatus() {
			return status;
		}
	}
}
