package com.linares.calidadaire.model;

import java.util.List;

public record ResumenExcedencias(String contaminante, int anio, String tiempoExposicion, double limite,
		int estacionesEvaluadas, int estacionesConExcedencias, int totalExcedencias,
		double porcentajeEstacionesConExcedencias, List<ExcedenciaEstacion> estaciones) {
}
