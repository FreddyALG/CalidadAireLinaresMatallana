package com.linares.calidadaire.model;

public record ResumenContaminante(String contaminante, String normaEvaluada, int estacionesEvaluadas,
		int estacionesCumplen, double porcentajeCumplimiento) {
}
