package com.linares.calidadaire.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI openAPI(@Value("${proyecto.integrantes}") String integrantes) {
		return new OpenAPI().info(new Info()
				.title("API Calidad del Aire en Colombia")
				.version("1.0")
				.description("Análisis de los promedios anuales de calidad del aire reportados al SISAIRE "
						+ "(IDEAM, datos.gov.co conjunto kekd-7v7h) frente a la Resolución 2254 de 2017. "
						+ "Programación por Componentes - Universidad Distrital. Integrantes: " + integrantes));
	}
}
