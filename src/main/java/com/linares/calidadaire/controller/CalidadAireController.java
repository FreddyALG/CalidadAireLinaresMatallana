package com.linares.calidadaire.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.linares.calidadaire.model.Medicion;
import com.linares.calidadaire.model.Norma;
import com.linares.calidadaire.model.ResumenConcentracion;
import com.linares.calidadaire.model.ResumenContaminante;
import com.linares.calidadaire.model.ResumenExcedencias;
import com.linares.calidadaire.model.TendenciaAnual;
import com.linares.calidadaire.service.CalidadAireService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/calidad-aire")
@Tag(name = "Calidad del Aire", description = "Consulta y análisis de los datos de calidad del aire del IDEAM")
public class CalidadAireController {

	private final CalidadAireService servicio;
	private final String integrantes;

	public CalidadAireController(CalidadAireService servicio,
			@Value("${proyecto.integrantes}") String integrantes) {
		this.servicio = servicio;
		this.integrantes = integrantes;
	}

	@Operation(summary = "Integrantes del proyecto")
	@GetMapping("/autores")
	public ResponseEntity<String> autores() {
		return ResponseEntity.ok(integrantes + " - Programación por Componentes");
	}

	@Operation(summary = "Normas de calidad del aire (Resolución 2254 de 2017)")
	@GetMapping("/normas")
	public ResponseEntity<List<Norma>> normas() {
		return ResponseEntity.ok(servicio.obtenerNormas());
	}

	@Operation(summary = "Consultar mediciones con filtros opcionales")
	@GetMapping("/mediciones")
	public ResponseEntity<List<Medicion>> mediciones(
			@Parameter(description = "Contaminante", example = "PM2.5") @RequestParam(required = false) String variable,
			@Parameter(description = "Año", example = "2024") @RequestParam(required = false) Integer anio,
			@Parameter(description = "Departamento", example = "ANTIOQUIA") @RequestParam(required = false) String departamento,
			@Parameter(description = "Municipio", example = "MEDELLIN") @RequestParam(required = false) String municipio,
			@Parameter(description = "Máximo de resultados (1 a 1000)", example = "100") @RequestParam(defaultValue = "100") int limite) {
		return ResponseEntity.ok(servicio.buscarMediciones(variable, anio, departamento, municipio, limite));
	}

	@Operation(summary = "Concentración promedio anual por estación frente a la norma y la meta 2030")
	@GetMapping("/analisis/concentracion")
	public ResponseEntity<ResumenConcentracion> concentracion(
			@Parameter(description = "Contaminante (PM10, PM2.5 o NO2)", example = "PM2.5") @RequestParam String contaminante,
			@Parameter(description = "Año", example = "2024") @RequestParam int anio) {
		return ResponseEntity.ok(servicio.analizarConcentracion(contaminante, anio));
	}

	@Operation(summary = "Excedencias del límite de la norma por estación")
	@GetMapping("/analisis/excedencias")
	public ResponseEntity<ResumenExcedencias> excedencias(
			@Parameter(description = "Contaminante (PM10, PM2.5, SO2, NO2, O3 o CO)", example = "PM2.5") @RequestParam String contaminante,
			@Parameter(description = "Año", example = "2024") @RequestParam int anio) {
		return ResponseEntity.ok(servicio.analizarExcedencias(contaminante, anio));
	}

	@Operation(summary = "Tendencia anual de la concentración de un contaminante")
	@GetMapping("/analisis/tendencia")
	public ResponseEntity<List<TendenciaAnual>> tendencia(
			@Parameter(description = "Contaminante (PM10, PM2.5 o NO2)", example = "PM2.5") @RequestParam String contaminante,
			@Parameter(description = "Departamento", example = "ANTIOQUIA") @RequestParam(required = false) String departamento,
			@Parameter(description = "Municipio", example = "MEDELLIN") @RequestParam(required = false) String municipio) {
		return ResponseEntity.ok(servicio.analizarTendencia(contaminante, departamento, municipio));
	}

	@Operation(summary = "Resumen de cumplimiento de la norma por contaminante en un año")
	@GetMapping("/analisis/resumen")
	public ResponseEntity<List<ResumenContaminante>> resumen(
			@Parameter(description = "Año", example = "2024") @RequestParam int anio) {
		return ResponseEntity.ok(servicio.resumenAnual(anio));
	}
}
