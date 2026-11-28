package com.linares.calidadaire.model;

public record ConcentracionEstacion(String estacion, String autoridadAmbiental, String municipio,
		String departamento, String tipoEstacion, double promedio, double representatividadTemporal,
		boolean cumpleNorma, boolean cumpleMeta2030) {
}
