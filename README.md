# API Calidad del Aire en Colombia

Proyecto final – Programación por Componentes (Universidad Distrital).
Microservicio REST que lee los datos abiertos de calidad del aire del IDEAM y entrega los mismos análisis
que hace el IDEAM en sus indicadores, comparando contra la norma colombiana (Resolución 2254 de 2017).

Spring Boot 4 · JDK 21 · Maven · Swagger (springdoc-openapi).

## 1. Contexto: calidad del aire en Colombia
- La contaminación del aire afecta sobre todo a las zonas urbanas e industriales (Bogotá, Valle de Aburrá, Bucaramanga, Cali, Sogamoso, entre otras).
  El contaminante que más preocupa por sus efectos en la salud es el **material particulado** (PM10 y sobre todo PM2.5).
- **Contaminantes criterio** (los que regula la norma): PM10, PM2.5, SO2, NO2, O3 y CO.
- **Quién mide:** las autoridades ambientales (CAR y autoridades de grandes centros urbanos) operan los Sistemas de Vigilancia de
  Calidad del Aire (SVCA) y están obligadas a reportar sus datos al **SISAIRE** (Resolución 651 de 2010), que administra el **IDEAM**.
  El IDEAM valida y consolida esa información, publica el *Informe del Estado de la Calidad del Aire en Colombia* y los datos en datos.gov.co.
- **Norma vigente:** Resolución 2254 de 2017 de MinAmbiente (niveles máximos permisibles desde 2018 y metas a 2030):

| Contaminante | Tiempo de exposición | Límite (µg/m³) | Meta 2030 (µg/m³) |
|---|---|---|---|
| PM10 | Anual / 24 horas | 50 / 75 | 30 (anual) |
| PM2.5 | Anual / 24 horas | 25 / 37 | 15 (anual) |
| SO2 | 24 horas / 1 hora | 50 / 100 | 20 (24 horas) |
| NO2 | Anual / 1 hora | 60 / 200 | 40 (anual) |
| O3 | 8 horas | 100 | – |
| CO | 8 horas / 1 hora | 5.000 / 35.000 | – |

  Según el parágrafo 2 del artículo 2, el cumplimiento se evalúa **por cada estación**; no es válido promediar varias estaciones.

## 2. Fuente de datos escogida
| | |
|---|---|
| Conjunto | **Calidad del Aire en Colombia (Promedio Anual)** |
| Publica | IDEAM – Operación Estadísticas de Monitoreo y Seguimiento de la Calidad del Aire |
| Enlace | https://www.datos.gov.co/d/kekd-7v7h |
| Cobertura | 2011 – 2025 · 530 estaciones · 29 departamentos · 233 municipios |
| Archivo | `src/main/resources/data/calidad_aire_colombia_promedio_anual.csv` (descargado el 26-11-2026, 30.665 filas) |

Se escogió porque es la fuente **oficial y nacional** (consolida lo que todas las autoridades reportan al SISAIRE),
su ficha define cada columna y ya trae los estadísticos que usa el IDEAM en sus indicadores.

**Columnas que usa la API (según la ficha del conjunto):**
| Columna | Definición |
|---|---|
| Autoridad Ambiental / Estación | Quién opera la estación y su nombre |
| Variable / Unidades | Contaminante o variable meteorológica medida y su unidad (µg/m³) |
| Tiempo de exposición (horas) | Período de referencia de la Res. 2254 con el que se evalúa el dato (1, 8, 24 h) |
| Año | Año de la medición |
| Promedio, Mediana, Percentil 98, Máximo, Mínimo | Estadísticos anuales de la concentración |
| Representatividad Temporal | % del tiempo del período con datos válidos |
| Excedencias límite actual / % / Días de excedencias | Veces (y días) que se superó el límite vigente para ese tiempo de exposición |
| Departamento, Municipio, Tipo de Estación | Ubicación y tipo (fija o indicativa) |

**Problemas encontrados en los datos (y cómo se resolvieron):**
- **Registros duplicados:** casi todas las filas vienen dos veces con los mismos valores (solo cambia el formato, p. ej. `20.0` y `20`).
  La API elimina duplicados con la clave *autoridad + estación + variable + tiempo de exposición + año* → quedan unos 16.700 registros reales.
- **ID de estación no confiable:** 1.176 filas usan el ID genérico `99999`, por eso no se usa el ID como clave.
- **Nombres inconsistentes:** "AMAGA" y "AMAGÁ", "Anserma" y "ANSERMA", "Bogotá, D.C.". Los filtros de departamento y municipio
  ignoran tildes y mayúsculas y buscan por contenido (`bogota` encuentra "Bogotá, D.C.").
- **Representatividad vacía o "N/A"** en 148 filas: esas filas no entran en los análisis.

## 3. Análisis que replica la API (indicadores del IDEAM)
1. **Concentración promedio anual** (PM10, PM2.5, NO2): promedio anual de cada estación comparado con la norma anual y la meta 2030;
   número y porcentaje de estaciones que cumplen.
2. **Excedencias** (PM10, PM2.5, SO2, NO2, O3, CO): cuántas veces cada estación superó el límite de corto plazo (24 h, 8 h o 1 h)
   y cuántas estaciones tuvieron al menos una excedencia.
3. **Tendencia** 2011–2025 de un contaminante (nacional, por departamento o municipio).
4. **Resumen de un año**: porcentaje de estaciones que cumplen la norma para cada contaminante criterio.

Criterio del IDEAM aplicado en todos los análisis: una serie solo es válida si tiene **representatividad temporal ≥ 75 %**.

> El Índice de Calidad del Aire (ICA) no se calcula porque necesita concentraciones horarias o diarias,
> y este conjunto trae estadísticos anuales (los datos crudos están en otro conjunto del IDEAM, `g4t8-zkc3`, mucho más pesado).

### Resultados que entrega la API (ejemplo con los datos descargados)
- **PM2.5, 2024** (`/analisis/concentracion`): 101 estaciones válidas, 98 cumplen la norma anual de 25 µg/m³ (97,03 %).
  No cumplen: Mochuelo (Bogotá, 35,7), Carvajal–Sevillana (Bogotá, 33,3) y Tráfico Centro (Medellín, 28,5).
- **Tendencia PM2.5** (`/analisis/tendencia`): el promedio entre estaciones bajó de 26,0 µg/m³ (2016) a 15,1 (2024) y 12,3 (2025),
  y el porcentaje de estaciones que cumplen pasó de 55,6 % a 97,0 %. Ojo: la red creció de 18 a 101 estaciones, así que es una lectura descriptiva.
- **PM10, 2024** (`/analisis/excedencias`): 59 de 116 estaciones (50,9 %) superaron al menos una vez el límite de 24 h (75 µg/m³);
  la que más: Carvajal–Sevillana (Bogotá) con 136 excedencias.
- **Resumen 2024** (`/analisis/resumen`): cumplen PM10 95,7 % · PM2.5 97,0 % · NO2 100 % · CO 96,8 % · SO2 79,5 % · **O3 30,8 %**
  (el ozono es el contaminante con más estaciones que superan su límite de 8 horas).

## 4. Ejecutar
Requisito: **Java 21** (no hace falta instalar Maven; el wrapper lo descarga la primera vez, con internet).
Los comandos se ejecutan **dentro de la carpeta del proyecto** (donde están `pom.xml` y `mvnw.cmd`); si no, sale el error
*"El término '.\mvnw.cmd' no se reconoce"*.
```powershell
cd C:\Users\klina\Proyecto\Componentes\plantilla-api\CalidadAireLinaresMatallana
.\mvnw.cmd spring-boot:run
```
Se detiene con `Ctrl + C`.
- Swagger UI: http://localhost:8080/swagger-ui.html
- Pruebas: `.\mvnw.cmd test`
- Generar el ejecutable: `.\mvnw.cmd clean package` → `target\CalidadAire-0.0.1-SNAPSHOT.jar` (incluye los datos), se corre con `java -jar CalidadAire-0.0.1-SNAPSHOT.jar`.
- Eclipse: `File > Import > Existing Maven Projects` y ejecutar `CalidadAireApplication`.

## 5. Endpoints (todos GET, base `/calidad-aire`)
| Ruta | Descripción |
|---|---|
| `/autores` | Integrantes del grupo |
| `/normas` | Límites de la Resolución 2254 de 2017 y metas 2030 |
| `/mediciones?variable=&anio=&departamento=&municipio=&limite=100` | Consulta de los datos (filtros opcionales) |
| `/analisis/concentracion?contaminante=PM2.5&anio=2024` | Estaciones que cumplen / no cumplen la norma anual |
| `/analisis/excedencias?contaminante=PM10&anio=2024` | Excedencias de la norma de corto plazo por estación |
| `/analisis/tendencia?contaminante=PM2.5&departamento=&municipio=` | Evolución por año |
| `/analisis/resumen?anio=2024` | % de estaciones que cumplen, por contaminante |

Códigos de respuesta: **200** correcto · **400** contaminante no válido para el análisis o límite fuera de rango · **404** no hay datos válidos para ese filtro.

## 6. Estructura
```
com.linares.calidadaire
├── CalidadAireApplication
├── config      OpenApiConfig            (información de Swagger)
├── controller  CalidadAireController    (endpoints)
├── service     CalidadAireService       (normas, filtros y análisis)
├── repository  MedicionRepository       (lee el CSV y quita duplicados)
└── model       Medicion, Norma y los resultados de los análisis (records)
```

## 7. Diagramas
Carpeta `docs/`: `diagrama-clases.drawio` y `diagrama-componentes.drawio`.
Se abren en draw.io (escritorio) o en https://app.diagrams.net; para el `.png`: `Archivo > Exportar como > PNG`.

## Enviar el proyecto a otro PC
- **Solo para correrlo:** enviar `target\CalidadAire-0.0.1-SNAPSHOT.jar` (≈ 29 MB, ya trae los datos). En el otro PC basta **Java 21**: `java -jar CalidadAire-0.0.1-SNAPSHOT.jar`.
- **Código fuente:** comprimir la carpeta **sin** `target\` (se regenera). En el otro PC: Java 21 + internet la primera vez y `.\mvnw.cmd spring-boot:run`.

## 8. Fuentes
- IDEAM – Calidad del Aire en Colombia (Promedio Anual): https://www.datos.gov.co/d/kekd-7v7h
- Resolución 2254 de 2017 (MinAmbiente): https://www.alcaldiabogota.gov.co/sisjur/normas/Norma1.jsp?i=82634
- IDEAM – Hojas metodológicas de los indicadores de calidad del aire: https://bart.ideam.gov.co/indiecosistemas/ind/aire/hm/
