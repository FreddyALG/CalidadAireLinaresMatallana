package com.linares.calidadaire.model;

public class Medicion {

	private String idEstacion;
	private String autoridadAmbiental;
	private String estacion;
	private String variable;
	private String unidades;
	private String departamento;
	private String municipio;
	private String tipoEstacion;
	private Double latitud;
	private Double longitud;
	private Double promedio;
	private Double representatividadTemporal;
	private Double porcentajeExcedencias;
	private Double mediana;
	private Double percentil98;
	private Double maximo;
	private Double minimo;
	private Integer numeroDatos;
	private Integer excedencias;
	private Integer diasExcedencias;
	private int tiempoExposicionHoras;
	private int anio;

	public Medicion() {
	}

	public String getIdEstacion() { return idEstacion; }
	public void setIdEstacion(String idEstacion) { this.idEstacion = idEstacion; }

	public String getAutoridadAmbiental() { return autoridadAmbiental; }
	public void setAutoridadAmbiental(String autoridadAmbiental) { this.autoridadAmbiental = autoridadAmbiental; }

	public String getEstacion() { return estacion; }
	public void setEstacion(String estacion) { this.estacion = estacion; }

	public String getVariable() { return variable; }
	public void setVariable(String variable) { this.variable = variable; }

	public String getUnidades() { return unidades; }
	public void setUnidades(String unidades) { this.unidades = unidades; }

	public String getDepartamento() { return departamento; }
	public void setDepartamento(String departamento) { this.departamento = departamento; }

	public String getMunicipio() { return municipio; }
	public void setMunicipio(String municipio) { this.municipio = municipio; }

	public String getTipoEstacion() { return tipoEstacion; }
	public void setTipoEstacion(String tipoEstacion) { this.tipoEstacion = tipoEstacion; }

	public Double getLatitud() { return latitud; }
	public void setLatitud(Double latitud) { this.latitud = latitud; }

	public Double getLongitud() { return longitud; }
	public void setLongitud(Double longitud) { this.longitud = longitud; }

	public Double getPromedio() { return promedio; }
	public void setPromedio(Double promedio) { this.promedio = promedio; }

	public Double getRepresentatividadTemporal() { return representatividadTemporal; }
	public void setRepresentatividadTemporal(Double representatividadTemporal) { this.representatividadTemporal = representatividadTemporal; }

	public Double getPorcentajeExcedencias() { return porcentajeExcedencias; }
	public void setPorcentajeExcedencias(Double porcentajeExcedencias) { this.porcentajeExcedencias = porcentajeExcedencias; }

	public Double getMediana() { return mediana; }
	public void setMediana(Double mediana) { this.mediana = mediana; }

	public Double getPercentil98() { return percentil98; }
	public void setPercentil98(Double percentil98) { this.percentil98 = percentil98; }

	public Double getMaximo() { return maximo; }
	public void setMaximo(Double maximo) { this.maximo = maximo; }

	public Double getMinimo() { return minimo; }
	public void setMinimo(Double minimo) { this.minimo = minimo; }

	public Integer getNumeroDatos() { return numeroDatos; }
	public void setNumeroDatos(Integer numeroDatos) { this.numeroDatos = numeroDatos; }

	public Integer getExcedencias() { return excedencias; }
	public void setExcedencias(Integer excedencias) { this.excedencias = excedencias; }

	public Integer getDiasExcedencias() { return diasExcedencias; }
	public void setDiasExcedencias(Integer diasExcedencias) { this.diasExcedencias = diasExcedencias; }

	public int getTiempoExposicionHoras() { return tiempoExposicionHoras; }
	public void setTiempoExposicionHoras(int tiempoExposicionHoras) { this.tiempoExposicionHoras = tiempoExposicionHoras; }

	public int getAnio() { return anio; }
	public void setAnio(int anio) { this.anio = anio; }
}
