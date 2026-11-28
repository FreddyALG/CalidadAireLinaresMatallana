package com.linares.calidadaire.model;

// Límites en µg/m3. Para la norma anual: tiempoExposicion = "Anual" y horas = 8760
public record Norma(String contaminante, String tiempoExposicion, int horas, double limite, Double meta2030) {
}
