package com.linares.calidadaire.repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.linares.calidadaire.model.Medicion;

@Repository
public class MedicionRepository {

	private static final Logger log = LoggerFactory.getLogger(MedicionRepository.class);

	private final List<Medicion> mediciones;

	public MedicionRepository(@Value("${calidadaire.datos.archivo}") String archivo) {
		InputStream in = getClass().getClassLoader().getResourceAsStream(archivo);
		if (in == null) {
			throw new IllegalStateException("No se encontró el archivo de datos en el classpath: " + archivo);
		}

		// El archivo del IDEAM trae casi todos los registros repetidos dos veces (solo cambia el
		// formato, p. ej. "20.0" vs "20") y el ID de estación no es confiable (muchos usan 99999).
		// Por eso se deduplica con una clave natural y se queda la primera aparición.
		Map<String, Medicion> unicas = new LinkedHashMap<>();
		int leidas = 0;

		try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			String encabezado = br.readLine();
			if (encabezado == null) {
				throw new IllegalStateException("El archivo de datos está vacío: " + archivo);
			}
			// Quitar el BOM si viene
			if (encabezado.startsWith("﻿")) {
				encabezado = encabezado.substring(1);
			}
			Map<String, Integer> col = new HashMap<>();
			List<String> nombres = separarCampos(encabezado);
			for (int i = 0; i < nombres.size(); i++) {
				col.put(nombres.get(i).trim(), i);
			}

			String linea;
			while ((linea = br.readLine()) != null) {
				if (linea.isBlank()) {
					continue;
				}
				leidas++;
				List<String> c = separarCampos(linea);

				Medicion m = new Medicion();
				m.setIdEstacion(texto(c, col, "ID Estacion"));
				m.setAutoridadAmbiental(texto(c, col, "Autoridad Ambiental"));
				m.setEstacion(texto(c, col, "Estación"));
				m.setLatitud(aDouble(texto(c, col, "Latitud")));
				m.setLongitud(aDouble(texto(c, col, "Longitud")));
				m.setVariable(texto(c, col, "Variable"));
				m.setUnidades(texto(c, col, "Unidades"));
				Integer horas = aEntero(texto(c, col, "Tiempo de exposición (horas)"));
				m.setTiempoExposicionHoras(horas == null ? 0 : horas);
				Integer anio = aEntero(texto(c, col, "Año"));
				m.setAnio(anio == null ? 0 : anio);
				m.setPromedio(aDouble(texto(c, col, "Promedio")));
				m.setNumeroDatos(aEntero(texto(c, col, "No. de datos")));
				m.setRepresentatividadTemporal(aDouble(texto(c, col, "Representatividad Temporal")));
				m.setExcedencias(aEntero(texto(c, col, "Excedencias limite actual")));
				m.setPorcentajeExcedencias(aDouble(texto(c, col, "Porcentaje excedencias limite actual")));
				m.setMediana(aDouble(texto(c, col, "Mediana")));
				m.setPercentil98(aDouble(texto(c, col, "Percentil 98")));
				m.setMaximo(aDouble(texto(c, col, "Máximo")));
				m.setMinimo(aDouble(texto(c, col, "Mínimo")));
				m.setDiasExcedencias(aEntero(texto(c, col, "Días de excedencias")));
				m.setDepartamento(texto(c, col, "Nombre del Departamento"));
				m.setMunicipio(texto(c, col, "Nombre del Municipio"));
				m.setTipoEstacion(texto(c, col, "Tipo de Estación"));

				String clave = m.getAutoridadAmbiental() + "|" + m.getEstacion() + "|" + m.getVariable()
						+ "|" + m.getTiempoExposicionHoras() + "|" + m.getAnio();
				unicas.putIfAbsent(clave, m);
			}
		} catch (IOException e) {
			throw new IllegalStateException("Error leyendo el archivo de datos: " + archivo, e);
		}

		this.mediciones = List.copyOf(unicas.values());
		log.info("Datos de calidad del aire: {} filas leídas, {} sin duplicados", leidas, mediciones.size());
	}

	public List<Medicion> findAll() {
		return mediciones;
	}

	// Devuelve el valor de una columna por nombre (null si no existe o la línea es corta)
	private String texto(List<String> campos, Map<String, Integer> col, String nombre) {
		Integer i = col.get(nombre);
		if (i == null || i >= campos.size()) {
			return null;
		}
		return campos.get(i).trim();
	}

	// Separa por comas respetando campos entre comillas dobles ("" = comilla escapada)
	private List<String> separarCampos(String linea) {
		List<String> campos = new ArrayList<>();
		StringBuilder sb = new StringBuilder();
		boolean entreComillas = false;
		for (int i = 0; i < linea.length(); i++) {
			char ch = linea.charAt(i);
			if (ch == '"') {
				if (entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
					sb.append('"');
					i++;
				} else {
					entreComillas = !entreComillas;
				}
			} else if (ch == ',' && !entreComillas) {
				campos.add(sb.toString());
				sb.setLength(0);
			} else {
				sb.append(ch);
			}
		}
		campos.add(sb.toString());
		return campos;
	}

	private Double aDouble(String s) {
		if (s == null || s.isBlank() || s.equalsIgnoreCase("N/A") || s.equalsIgnoreCase("NA")) {
			return null;
		}
		try {
			return Double.parseDouble(s.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	// Hay valores tipo "7.0", por eso se parsea como double
	private Integer aEntero(String s) {
		Double d = aDouble(s);
		return d == null ? null : d.intValue();
	}
}
