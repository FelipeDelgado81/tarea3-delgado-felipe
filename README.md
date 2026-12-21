# Tarea 3 - Ingeniería de Software

Validador de solicitudes de préstamo de libros para la Biblioteca Central de la Universidad de La Frontera.

- **Estudiante:** Felipe Delgado
- **Usuario de GitHub:** [FelipeDelgado81](https://github.com/FelipeDelgado81)

## Requisitos

- Java 21
- Maven 3.9 o superior (o el wrapper incluido `./mvnw`)

## Ejecutar

```bash
./mvnw spring-boot:run
```

## Ejecutar las pruebas y la cobertura

```bash
./mvnw clean test
```

El reporte de cobertura de JaCoCo queda en `target/site/jacoco/index.html`.

## Uso del endpoint

`POST /api/prestamos/validar` recibe un JSON con la cadena `codigo,rut,tipo,fecha_prestamo,fecha_devolucion`.

```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena":"INF-0042,12.345.678-5,docente,2026-12-10,2026-12-20"}'
```

Solicitud válida (HTTP 200):

```json
{"valido":true,"mensaje":"Préstamo validado correctamente","timestamp":"2026-12-21T20:04:54Z"}
```

Solicitud con errores de campo (HTTP 200), por ejemplo `INF-0001,12.345.678-K,alumno,2026-12-15,2026-12-30`:

```json
{"valido":false,"errores":[{"campo":"rut_usuario","mensaje":"Dígito verificador incorrecto"},{"campo":"tipo_usuario","mensaje":"Tipo de usuario no válido"}],"timestamp":"2026-12-21T20:04:54Z"}
```

Si la cadena no tiene exactamente 5 campos, o el cuerpo no trae `cadena`, responde HTTP 400:

```json
{"valido":false,"errores":[{"campo":"cadena","mensaje":"La cadena debe contener exactamente 5 campos"}],"timestamp":"2026-12-21T20:04:54Z"}
```

## Informe SonarQube

Análisis hecho con SonarQube Community Build 26.12 en local, sobre la rama `develop`, con el perfil de calidad **Sonar way comprehensive** para Java. El perfil por defecto de esta versión ("Sonar way core") no reportaba ningún problema.

### Antes

![SonarQube antes](docs/SonarQube_Antes.png)

### Después

![SonarQube después](docs/SonarQube_Despues.png)

### Métricas

| Métrica | Antes | Después |
|---|---|---|
| Bugs | 2 (B) | 0 (A) |
| Vulnerabilidades | 0 (A) | 0 (A) |
| Cobertura | 95,6 % | 95,5 % |
| Code Smells | 2 (A) | 0 (A) |

Esta versión de SonarQube muestra las métricas con otros nombres en las capturas: **Bugs** corresponde a *Reliability*, **Vulnerabilidades** a *Security* y **Code Smells** a *Maintainability* (problemas abiertos de cada tipo, con su nota entre paréntesis). En ambos análisis el Quality Gate fue *Passed*, la duplicación 0,0 % y no hubo Security Hotspots.

La captura "Después" es del análisis final de `develop`, que incluye un arreglo posterior de la regla 5 del validador; por eso la cobertura pasó de 95,6 % a 95,5 %.

Antes había 3 problemas en total. El panel suma 2 + 2 porque `java:S9438` cuenta a la vez como Bug y como Code Smell.

### Cambios realizados

| Commit | Regla | Problema | Cambio |
|---|---|---|---|
| `e3fc78a` | `java:S9438` | El campo `codigos` de `CatalogoLibros` nunca se reasigna y no era `final`. | Se declaró `private final`. |
| `9c6e166` | `java:S1854` | Asignación inútil a `linea` al leer la cabecera del CSV. | Se lee la cabecera sin guardarla en una variable. |
| `431b99a` | `java:S5841` | `doesNotContain` sobre una lista que podría estar vacía, lo que haría pasar la prueba sin comprobar nada. | Se agregó `isNotEmpty()` antes de la aserción. |
| `0715b20` | `java:S2677` | Al corregir S1854 quedó un `readLine()` cuyo resultado se descartaba; SonarQube lo reportó en el análisis siguiente. | El CSV se lee con `lines().skip(1)`. |
| `72700da` | — | No corresponde a un problema de SonarQube: es documentación. | Se agregó este informe y el ejemplo de uso del endpoint al README. |
