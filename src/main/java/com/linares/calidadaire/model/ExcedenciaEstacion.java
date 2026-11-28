package com.linares.calidadaire.model;

public record ExcedenciaEstacion(String estacion, String autoridadAmbiental, String municipio,
		String departamento, int excedencias, Double porcentajeExcedencias, Integer diasExcedencias,
		Double maximo, double representatividadTemporal) {
}
