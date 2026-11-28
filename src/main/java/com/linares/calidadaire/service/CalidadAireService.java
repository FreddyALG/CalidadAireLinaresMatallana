package com.linares.calidadaire.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.linares.calidadaire.model.ConcentracionEstacion;
import com.linares.calidadaire.model.ExcedenciaEstacion;
import com.linares.calidadaire.model.Medicion;
import com.linares.calidadaire.model.Norma;
import com.linares.calidadaire.model.ResumenConcentracion;
import com.linares.calidadaire.model.ResumenContaminante;
import com.linares.calidadaire.model.ResumenExcedencias;
import com.linares.calidadaire.model.TendenciaAnual;
import com.linares.calidadaire.repository.MedicionRepository;

@Service
public class CalidadAireService {

	// Criterio del IDEAM: una serie solo es válida si tiene al menos 75 % de datos válidos
	private static final double REPRESENTATIVIDAD_MINIMA = 75.0;

	// Resolución 2254 de 2017: Tabla 1 (límites) y metas 2030 de la Tabla 2, en µg/m3
	private static final List<Norma> NORMAS = List.of(
			new Norma("PM10", "Anual", 8760, 50, 30.0),
			new Norma("PM10", "24 horas", 24, 75, null),
			new Norma("PM2.5", "Anual", 8760, 25, 15.0),
			new Norma("PM2.5", "24 horas", 24, 37, null),
			new Norma("SO2", "24 horas", 24, 50, 20.0),
			new Norma("SO2", "1 hora", 1, 100, null),
			new Norma("NO2", "Anual", 8760, 60, 40.0),
			new Norma("NO2", "1 hora", 1, 200, null),
			new Norma("O3", "8 horas", 8, 100, null),
			new Norma("CO", "8 horas", 8, 5000, null),
			new Norma("CO", "1 hora", 1, 35000, null));

	// Registros del archivo (tiempo de exposición) que se usan para el promedio anual.
	// El archivo no tiene filas "anuales": el promedio anual de una estación es el campo Promedio de esas filas.
	private static final Map<String, Integer> DATOS_ANUALES = Map.of("PM10", 24, "PM2.5", 24, "NO2", 1);

	// Tiempo de exposición con el que se evalúan las excedencias (la columna ya viene calculada por el IDEAM)
	private static final Map<String, Integer> NORMA_CORTA = Map.of("PM10", 24, "PM2.5", 24, "SO2", 24,
			"NO2", 1, "O3", 8, "CO", 8);

	private static final Set<String> CONT_ANUAL = Set.of("PM10", "PM2.5", "NO2");
	private static final Set<String> CONT_EXCEDENCIAS = Set.of("PM10", "PM2.5", "SO2", "NO2", "O3", "CO");

	private final MedicionRepository repositorio;

	public CalidadAireService(MedicionRepository repositorio) {
		this.repositorio = repositorio;
	}

	public List<Norma> obtenerNormas() {
		return NORMAS;
	}

	public List<Medicion> buscarMediciones(String variable, Integer anio, String departamento,
			String municipio, int limite) {
		if (limite < 1 || limite > 1000) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El límite debe estar entre 1 y 1000");
		}
		return repositorio.findAll().stream()
				.filter(m -> coincide(m.getVariable(), variable))
				.filter(m -> anio == null || m.getAnio() == anio)
				.filter(m -> contiene(m.getDepartamento(), departamento))
				.filter(m -> contiene(m.getMunicipio(), municipio))
				.limit(limite)
				.collect(Collectors.toList());
	}

	// Indicador IDEAM "Concentración promedio anual"
	public ResumenConcentracion analizarConcentracion(String contaminante, int anio) {
		String cont = validarContaminante(contaminante, CONT_ANUAL);
		List<Medicion> filas = filasAnuales(cont, anio, null, null);
		if (filas.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No hay datos válidos de " + cont + " para el año " + anio);
		}
		Norma norma = buscarNorma(cont, 8760);
		double limite = norma.limite();
		double meta = norma.meta2030();

		// Según el parágrafo 2 del art. 2 de la Res. 2254 el cumplimiento se evalúa por estación
		List<ConcentracionEstacion> estaciones = filas.stream()
				.sorted(Comparator.comparing(Medicion::getPromedio).reversed())
				.map(m -> new ConcentracionEstacion(m.getEstacion(), m.getAutoridadAmbiental(), m.getMunicipio(),
						m.getDepartamento(), m.getTipoEstacion(), m.getPromedio(),
						m.getRepresentatividadTemporal(), m.getPromedio() <= limite, m.getPromedio() <= meta))
				.collect(Collectors.toList());

		int cumplen = (int) estaciones.stream().filter(ConcentracionEstacion::cumpleNorma).count();
		return new ResumenConcentracion(cont, anio, limite, meta, estaciones.size(), cumplen,
				redondear(cumplen * 100.0 / estaciones.size()), estaciones);
	}

	// Indicador IDEAM "Excedencias"
	public ResumenExcedencias analizarExcedencias(String contaminante, int anio) {
		String cont = validarContaminante(contaminante, CONT_EXCEDENCIAS);
		int horas = NORMA_CORTA.get(cont);
		List<Medicion> filas = repositorio.findAll().stream()
				.filter(m -> cont.equals(m.getVariable()))
				.filter(m -> m.getTiempoExposicionHoras() == horas)
				.filter(m -> m.getAnio() == anio)
				.filter(this::esValida)
				.filter(m -> m.getExcedencias() != null)
				.sorted(Comparator.comparing(Medicion::getExcedencias).reversed())
				.collect(Collectors.toList());
		if (filas.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No hay datos válidos de " + cont + " para el año " + anio);
		}
		Norma norma = buscarNorma(cont, horas);

		List<ExcedenciaEstacion> estaciones = filas.stream()
				.map(m -> new ExcedenciaEstacion(m.getEstacion(), m.getAutoridadAmbiental(), m.getMunicipio(),
						m.getDepartamento(), m.getExcedencias(), m.getPorcentajeExcedencias(),
						m.getDiasExcedencias(), m.getMaximo(), m.getRepresentatividadTemporal()))
				.collect(Collectors.toList());

		int conExcedencias = (int) estaciones.stream().filter(e -> e.excedencias() > 0).count();
		int total = estaciones.stream().mapToInt(ExcedenciaEstacion::excedencias).sum();
		return new ResumenExcedencias(cont, anio, norma.tiempoExposicion(), norma.limite(), estaciones.size(),
				conExcedencias, total, redondear(conExcedencias * 100.0 / estaciones.size()), estaciones);
	}

	public List<TendenciaAnual> analizarTendencia(String contaminante, String departamento, String municipio) {
		String cont = validarContaminante(contaminante, CONT_ANUAL);
		double limite = buscarNorma(cont, 8760).limite();

		// Se agrupan por año (TreeMap = orden ascendente)
		Map<Integer, List<Medicion>> porAnio = filasAnuales(cont, null, departamento, municipio).stream()
				.collect(Collectors.groupingBy(Medicion::getAnio, TreeMap::new, Collectors.toList()));
		if (porAnio.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No hay datos válidos de " + cont + " con los filtros indicados");
		}

		List<TendenciaAnual> resultado = new ArrayList<>();
		for (Map.Entry<Integer, List<Medicion>> e : porAnio.entrySet()) {
			List<Medicion> filas = e.getValue();
			// El promedio entre estaciones es solo descriptivo (la norma se evalúa por estación)
			double promedio = filas.stream().mapToDouble(Medicion::getPromedio).average().orElse(0);
			double maximo = filas.stream().mapToDouble(Medicion::getPromedio).max().orElse(0);
			int cumplen = (int) filas.stream().filter(m -> m.getPromedio() <= limite).count();
			resultado.add(new TendenciaAnual(e.getKey(), filas.size(), redondear(promedio), redondear(maximo),
					cumplen, redondear(cumplen * 100.0 / filas.size())));
		}
		return resultado;
	}

	public List<ResumenContaminante> resumenAnual(int anio) {
		List<ResumenContaminante> lista = new ArrayList<>();

		for (String cont : List.of("PM10", "PM2.5", "NO2")) {
			try {
				ResumenConcentracion r = analizarConcentracion(cont, anio);
				lista.add(new ResumenContaminante(cont, "Anual: " + r.normaAnual() + " µg/m3",
						r.estacionesEvaluadas(), r.estacionesCumplen(), r.porcentajeCumplimiento()));
			} catch (ResponseStatusException e) {
				// sin datos (404) para ese contaminante: se omite; otro error se relanza
				if (e.getStatusCode() != HttpStatus.NOT_FOUND) throw e;
			}
		}

		for (String cont : List.of("SO2", "O3", "CO")) {
			try {
				ResumenExcedencias r = analizarExcedencias(cont, anio);
				// Una estación cumple si no tiene excedencias
				int cumplen = r.estacionesEvaluadas() - r.estacionesConExcedencias();
				lista.add(new ResumenContaminante(cont, r.tiempoExposicion() + ": " + r.limite() + " µg/m3",
						r.estacionesEvaluadas(), cumplen,
						redondear(cumplen * 100.0 / r.estacionesEvaluadas())));
			} catch (ResponseStatusException e) {
				// sin datos (404) para ese contaminante: se omite; otro error se relanza
				if (e.getStatusCode() != HttpStatus.NOT_FOUND) throw e;
			}
		}

		if (lista.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay datos para el año " + anio);
		}
		return lista;
	}

	// Filas válidas para el promedio anual (anio, departamento y municipio opcionales)
	private List<Medicion> filasAnuales(String cont, Integer anio, String departamento, String municipio) {
		int horas = DATOS_ANUALES.get(cont);
		return repositorio.findAll().stream()
				.filter(m -> cont.equals(m.getVariable()))
				.filter(m -> m.getTiempoExposicionHoras() == horas)
				.filter(m -> anio == null || m.getAnio() == anio)
				.filter(this::esValida)
				.filter(m -> m.getPromedio() != null)
				.filter(m -> contiene(m.getDepartamento(), departamento))
				.filter(m -> contiene(m.getMunicipio(), municipio))
				.collect(Collectors.toList());
	}

	// Igualdad sin tildes ni mayúsculas (para la variable: con contains "NO" coincidiría con "NO2");
	// filtro null o vacío = no filtra
	private boolean coincide(String valor, String filtro) {
		if (filtro == null || filtro.isBlank()) {
			return true;
		}
		return normalizar(valor).equals(normalizar(filtro));
	}

	// Para departamento y municipio: el texto contiene el filtro (ej. "bogota" encuentra "Bogotá, D.C.")
	private boolean contiene(String valor, String filtro) {
		if (filtro == null || filtro.isBlank()) {
			return true;
		}
		return normalizar(valor).contains(normalizar(filtro));
	}

	private String normalizar(String texto) {
		if (texto == null) {
			return "";
		}
		String sinTildes = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return sinTildes.toUpperCase();
	}

	private double redondear(double valor) {
		return Math.round(valor * 100.0) / 100.0;
	}

	private String validarContaminante(String contaminante, Set<String> permitidos) {
		String buscado = normalizar(contaminante);
		for (String p : permitidos) {
			if (normalizar(p).equals(buscado)) {
				return p;
			}
		}
		List<String> ordenados = permitidos.stream().sorted().collect(Collectors.toList());
		throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El contaminante " + contaminante
				+ " no es válido para este análisis. Use: " + String.join(", ", ordenados));
	}

	private Norma buscarNorma(String contaminante, int horas) {
		return NORMAS.stream()
				.filter(n -> n.contaminante().equals(contaminante) && n.horas() == horas)
				.findFirst()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"No hay norma para " + contaminante + " con " + horas + " horas"));
	}

	private boolean esValida(Medicion m) {
		return m.getRepresentatividadTemporal() != null
				&& m.getRepresentatividadTemporal() >= REPRESENTATIVIDAD_MINIMA;
	}
}
