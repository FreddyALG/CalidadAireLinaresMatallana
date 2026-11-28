package com.linares.calidadaire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.text.Normalizer;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.linares.calidadaire.model.Medicion;
import com.linares.calidadaire.model.ResumenConcentracion;
import com.linares.calidadaire.repository.MedicionRepository;
import com.linares.calidadaire.service.CalidadAireService;

@SpringBootTest
class CalidadAireApplicationTests {

	@Autowired
	private MedicionRepository repositorio;

	@Autowired
	private CalidadAireService servicio;

	@Test
	void datosCarganSinDuplicados() {
		int total = repositorio.findAll().size();
		assertTrue(total > 16000 && total < 30665);
	}

	@Test
	void concentracionPm25Valida() {
		ResumenConcentracion r = servicio.analizarConcentracion("PM2.5", 2024);
		assertTrue(r.estacionesEvaluadas() > 0);
		assertTrue(r.estaciones().stream().allMatch(e -> e.representatividadTemporal() >= 75));
	}

	@Test
	void contaminanteNoDistingueMayusculas() {
		ResumenConcentracion a = servicio.analizarConcentracion("PM2.5", 2024);
		ResumenConcentracion b = servicio.analizarConcentracion("pm2.5", 2024);
		assertEquals(a, b);
	}

	@Test
	void contaminanteInvalidoLanza400() {
		ResponseStatusException e = assertThrows(ResponseStatusException.class,
				() -> servicio.analizarConcentracion("XYZ", 2024));
		assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
	}

	@Test
	void municipioFiltraPorContenido() {
		List<Medicion> lista = servicio.buscarMediciones("PM2.5", 2024, null, "bogota", 10);
		assertFalse(lista.isEmpty());
		assertTrue(lista.stream().allMatch(m -> Normalizer
				.normalize(m.getMunicipio(), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
				.toUpperCase().contains("BOGOTA")));
	}

	@Test
	void anioSinDatosLanza404() {
		ResponseStatusException e = assertThrows(ResponseStatusException.class,
				() -> servicio.analizarConcentracion("PM2.5", 2000));
		assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
	}
}
