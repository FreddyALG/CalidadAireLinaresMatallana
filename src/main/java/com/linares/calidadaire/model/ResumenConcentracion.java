package com.linares.calidadaire.model;

import java.util.List;

public record ResumenConcentracion(String contaminante, int anio, double normaAnual, double meta2030,
		int estacionesEvaluadas, int estacionesCumplen, double porcentajeCumplimiento,
		List<ConcentracionEstacion> estaciones) {
}
