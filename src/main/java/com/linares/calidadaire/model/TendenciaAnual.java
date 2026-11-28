package com.linares.calidadaire.model;

public record TendenciaAnual(int anio, int estacionesEvaluadas, double promedioEstaciones,
		double maximoEstacion, int estacionesCumplen, double porcentajeCumplimiento) {
}
