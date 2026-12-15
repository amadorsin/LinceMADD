# Proyecto Lince — LinceOPS

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot%204-Java%2021-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Supabase-4169E1?logo=postgresql&logoColor=white)
![Render](https://img.shields.io/badge/Deploy-Render%20%2B%20Docker-46E3B7?logo=render&logoColor=black)

**LinceOPS** es la aplicación móvil del **Proyecto Lince** (DSY1105, Evaluación Final Transversal 2026-1): un MVP académico que apoya la operación en terreno de transfers, excursiones y servicios guiados de un receptivo turístico (caso Southbound). No reemplaza la operación oficial ni la asignación real de recursos, y solo usa datos de la API de pruebas, ficticios o anonimizados.

---

## 1. Integrantes

| Integrante | Rol en el equipo |
| :--- | :--- |
| **Matías Wenger** | Product Owner / Backend y despliegue / i18n, Dashboard, README y APK |
| **Darithza Cárdenas** | Software Developer / agrupación por reserva, validación operativa y tutorial |
| **David Soto** | Software Developer / Coordinación, regla de geocerca y avisos de cambio |
| **Amador Suárez** | GUI Developer / sincronización offline, Marcaje y Detalle |

Los aportes de cada integrante se ven en el historial (`git shortlog -sn`) y en los Pull Requests del repositorio.

---

## 2. Problema

La coordinación de servicios en terreno (quién hace qué servicio, a qué hora, con qué pasajeros y vuelo, y si realmente llegó al punto de recogida) se lleva con planillas, llamadas y mensajes. Eso provoca:

* Conductores y guías sin información actualizada (cambios de hora, de vuelo o de conductor que no llegan a tiempo).
* Ninguna evidencia verificable de llegada y término del servicio.
* Registros perdidos cuando no hay señal (aeropuertos, rutas de montaña, Patagonia).
* El coordinador no ve en un solo lugar qué servicios están activos, pendientes o con incidencias.

## 3. Solución

Una app Android nativa por rol, conectada a la **API de pruebas de Southbound** (catálogo operativo) y a una **API propia (`apiLince`)** para lo que registra la operación:

* Cada conductor o guía ve sus servicios agrupados por reserva, con pasajeros, idiomas, vuelo y equipo.
* El check-in y el check-out se marcan con **GPS dentro de una geocerca de 150 m**; fuera de rango el marcaje se rechaza y queda una incidencia auditable.
* El check-out pide un **informe de cierre** que queda en la bitácora del servicio.
* Sin conexión, los marcajes se guardan en el teléfono y se **sincronizan solos** al volver la señal.
* El coordinador tiene un Dashboard con KPI, una pantalla de Coordinación (supervisión, bitácoras, vuelos y equipo) y avisos cuando un servicio cambia.

---

## 4. Roles y funcionalidades

| Rol | Qué puede hacer |
| :--- | :--- |
| **Conductor** | Ver sus servicios (agrupados por reserva), confirmarlos, marcar Check-In / Check-Out con mapa y GPS, escribir bitácora e informe de cierre, bloquear días de disponibilidad. |
| **Guía** | Lo mismo que el conductor, con la nómina de pasajeros, idiomas y requerimientos. |
| **Administrador (coordinador)** | Dashboard con KPI clicables y distribución por oficina (SCL / PUX / PUQ), Coordinación en 4 pestañas (Supervisión de hitos e incidencias, Bitácoras, Vuelos, Equipo), asignación local de contingencia y campana de avisos de cambio. |

Funcionalidades comunes:

* **Detalle del servicio:** pasajeros e idiomas, vuelo, equipo (guía, conductor, vehículo), otros servicios de la misma reserva, historial y bitácora.
* **Vuelos:** actualizar o retrasar la hora del vuelo conservando el historial y **preparar el correo de aviso** (`mailto:`).
* **Avisos de cambio:** si un servicio cambia de fecha, hora, pickup, destino, conductor, guía o pasajeros, aparece la insignia *Modificado*, un banner en el detalle y el contador de la campana.
* **Tutorial por rol** en el primer inicio (se puede volver a abrir desde Perfil).
* **Bilingüe ES / EN** (cambio en Perfil, guardado con DataStore) y **tema claro / oscuro OLED**.

---

## 5. Reglas de negocio

| Regla | Dónde se valida | Prueba |
| :--- | :--- | :--- |
| Geocerca de **150 m** (Haversine) para check-in y check-out; fuera de rango → `HTTP 400` e incidencia `FUERA_DE_RADIO` | App (`utils/ReglaGeocerca.kt`) y backend (`GeocercaService`) | `ReglaGeocercaTest`, `ServiceRepositoryTest` |
| Ventana de puntualidad de **15 min** para el check-in → rechazo `HORARIO_INVALIDO` | Backend (`HitoService`); la app traduce el motivo | `RechazoMarcajeTest` |
| Check-out solo después del check-in, con **informe de cierre** | App (`EstadoMarcaje`, `InformeCierre`) | `EstadoMarcajeTest`, `InformeCierreTest` |
| Estado por participante: con conductor y guía, cada uno ve su propio avance | App (`Servicio.estadoPara`) | `ModelosLogicaTest`, `EstadoMarcajeTest` |
| Campos obligatorios: bitácora, motivo de rechazo, hora de vuelo válida (`HH:mm`) y transiciones de estado permitidas | App (`model/ValidacionOperativa.kt`) | `ValidacionOperativaTest` |
| Bloqueo de disponibilidad con **7 días** de anticipación mínima → `HTTP 400` | Backend (`DisponibilidadService`) | Swagger / prueba manual |
| Cola offline **idempotente** (clave `servicioId_usuarioId_tipo`), reintento exponencial y fin de reintentos ante rechazo de negocio | App (`SincronizarHitosWorker`) | `SincronizarHitosWorkerTest` |
| Detección de cambios de un servicio entre lo guardado y lo nuevo | App (`DetectorCambiosServicio`) | `DetectorCambiosServicioTest`, `AvisoCambioFlujoTest` |
| Porcentajes del Dashboard que siempre suman 100 % (método del mayor resto) | App (`utils/ResumenDashboard.kt`) | `ResumenDashboardTest` |

---

## 6. Arquitectura

```text
LinceMADD/
├── LinceOPS/          # App Android (Kotlin + Jetpack Compose + MVVM + Room + WorkManager)
├── apiLince/          # API propia (Java 21 + Spring Boot 4 + Spring Security JWT + JPA + Docker)
├── docs/              # Diseño (logo, diagrama UML, prototipos) y evidencias de clase
└── entrega/           # APK firmada
```

* **App (`LinceOPS`):** MVVM en capas `ui` → `viewmodel` → `repository` → `network` / `data/local` / `data/sync`. `ServiceViewModel` expone un `StateFlow<ServiceUiState>`; las pantallas son Compose con Navigation.
* **Persistencia local:** Room v6 (tablas `servicios`, `hitos_pendientes`, `avisos_cambio`) y DataStore para idioma y tutorial.
* **Offline-first:** si no hay red o el servidor responde `5xx`, el marcaje se guarda en `hitos_pendientes` y `SincronizarHitosWorker` (WorkManager, `NetworkType.CONNECTED`) lo envía al volver la conexión.

```text
[Pantallas Compose] → [ServiceViewModel] → [ServiceRepository] ─┬→ Southbound API (Retrofit)
                                                               ├→ apiLince (Retrofit + JWT)
                                                               └→ Room ←→ SincronizarHitosWorker
```

---

## 7. APIs y endpoints

### 7.1 API de pruebas de Southbound (solo lectura)

Base: `https://ws.southbound.travel/lince-api/` — requiere `SOUTHBOUND_API_KEY` (ver sección 12).

| Endpoint | Uso en la app |
| :--- | :--- |
| `GET health` | Comprobar disponibilidad |
| `GET api/v1/servicios`, `GET api/v1/servicios/{id}` | Lista y detalle de servicios (TR, GS, EX) |
| `GET api/v1/guias`, `GET api/v1/guias/{id}` | Guías |
| `GET api/v1/transportistas`, `GET api/v1/transportistas/{id}` | Transportistas y vehículos |
| `GET api/v1/clientes`, `GET api/v1/clientes/{id}` | Agencias / clientes |
| `GET api/v1/catalogos` | Catálogos |
| `GET api/v1/resumen` | Resumen por oficina (SCL, PUX, PUQ) |

### 7.2 API propia `apiLince` (Render + Docker + PostgreSQL en Supabase)

* **Base:** `https://lincemadd.onrender.com` (plan gratuito: la primera petición puede tardar cerca de un minuto mientras el servidor despierta).
* **Swagger UI:** [https://lincemadd.onrender.com/swagger-ui/index.html](https://lincemadd.onrender.com/swagger-ui/index.html)

| Módulo | Endpoints | Seguridad |
| :--- | :--- | :--- |
| Autenticación | `POST /api/auth/login` | Público (emite JWT) |
| Hitos y marcaje | `POST /api/hitos/marcaje`, `GET /api/hitos` | JWT |
| Geocercas | `GET /api/geocercas`, `PUT/PATCH /api/geocercas/{id}/radio` | JWT + rol |
| Incidencias | `POST /api/incidencias/registrar`, `GET /api/incidencias`, `GET /api/incidencias/servicio/{servicioId}` | JWT |
| Disponibilidad | `POST /api/disponibilidad/bloquear`, `GET /api/disponibilidad/mis-bloqueos`, `DELETE /api/disponibilidad/desbloquear/{fecha}` | JWT |
| Confirmaciones | `POST /api/confirmaciones/registrar`, `GET /api/confirmaciones/mias`, `GET /api/confirmaciones/servicio/{servicioId}` | JWT |

### 7.3 Manejo de errores

* `401` (token o API key inválida): la app vuelve al login o trabaja en modo sin conexión con los datos de Room.
* `400` con código de negocio (`FUERA_DE_GEOCERCA`, `HORARIO_INVALIDO`, `ERROR_VALIDACION`): se muestra el motivo traducido y el hito **no** se reintenta.
* Sin red o `5xx`: el marcaje queda en la cola offline y se ve el banner de pendientes.
* Logs en Logcat con las etiquetas `API_LINCE`, `API_BACKEND` y `API_HTTP`.

---

## 8. Mapa y GPS

* **Mapa:** OSMDroid con teselas de MapTiler (`MAPTILER_KEY`); si falta la clave usa teselas de Esri. Muestra el punto de recogida, la geocerca de 150 m y la posición del usuario (`ui/components/MapaOsm.kt`, `MapaRutaMarcaje.kt`).
* **GPS:** `FusedLocationProviderClient` con prioridad de alta precisión. Antes de marcar se calcula la distancia al punto (Haversine) y una píldora indica si está dentro o fuera del radio; el backend repite la validación.
* **Permisos:** la ubicación se pide en tiempo de ejecución; si se niega, el marcaje no se envía y se explica el motivo.

---

## 9. Datos reales vs datos de demostración

| Tipo | Datos | Origen |
| :--- | :--- | :--- |
| **Reales (API de pruebas Southbound)** | Servicios, tipo (TR, GS, EX), códigos, fecha, hora, pickup y destino, referencia de reserva, estado de asignación, cantidad de pasajeros (adultos, niños, total), guías, transportistas, vehículos y oficinas (SCL, PUX, PUQ) | `SouthboundApi` |
| **Demostración (generados)** | Nombres de pasajeros, idioma de cada pasajero, requerimientos especiales, datos de vuelo de los servicios de aeropuerto, bitácoras sembradas, coordenadas GPS de prueba y usuarios de acceso | `mappers/ServicioMappers.kt` (`generarPasajerosFicticios`, `generarInfoVueloSiAeropuerto`) y `DataSeeder` de `apiLince` |
| **Registrados por la operación** | Check-in, check-out, informe de cierre, bitácora escrita por el usuario, bloqueos de disponibilidad, incidencias, confirmaciones y avisos de cambio | Room en el dispositivo y `apiLince` |

La API de Southbound solo entrega cantidades de pasajeros, no nombres. Por eso la nómina y el vuelo generados llevan la marca `esDemo` y la app muestra los rótulos **"Nómina de demostración"** y **"Vuelo de demostración"**. Este repositorio no publica datos reales de clientes, pasajeros ni personal.

---

## 10. Identidad visual y prototipos

* **Logotipo:** [`docs/Diseno/LogotipoLince.png`](docs/Diseno/LogotipoLince.png)
* **Paleta (tema claro):** Principal `#4A7C59` · Secundario `#EAE6DE` · Fondo `#FAF6F0` · Texto `#222728` · Acento `#F8E0A8`. Modo oscuro OLED de alto contraste.
* **Diagrama de flujo UML:**

![Diagrama de Flujo UML - LinceOPS](docs/Diseno/flujo-usuario-uml.png)

* **Prototipos de pantallas (HTML):**
  * Acceso: [`docs/Diseno/Interfaces/InicioSesion`](docs/Diseno/Interfaces/InicioSesion)
  * Dashboard por rol: [`Manager/DashBoard`](docs/Diseno/Interfaces/Manager/DashBoard), [`Driver/DashBoard`](docs/Diseno/Interfaces/Driver/DashBoard), [`Guia/DashBoard`](docs/Diseno/Interfaces/Guia/DashBoard)
  * Servicios: [`Manager/Servicios`](docs/Diseno/Interfaces/Manager/Servicios), [`Driver/Servicios`](docs/Diseno/Interfaces/Driver/Servicios), [`Guia/Servicios`](docs/Diseno/Interfaces/Guia/Servicios)
  * Detalle de servicio: [`docs/Diseno/Interfaces/PopUpDetalles`](docs/Diseno/Interfaces/PopUpDetalles)
  * Marcaje: [`Driver/Marcaje`](docs/Diseno/Interfaces/Driver/Marcaje), [`Guia/Marcaje`](docs/Diseno/Interfaces/Guia/Marcaje)
  * Perfil y disponibilidad: [`Driver/Perfil`](docs/Diseno/Interfaces/Driver/Perfil), [`Guia/Perfil`](docs/Diseno/Interfaces/Guia/Perfil)
  * Gestión operativa: [`Manager/Gestión`](docs/Diseno/Interfaces/Manager/Gesti%C3%B3n)

---

## 11. Stack tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| Android | Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM, Coroutines y StateFlow |
| Persistencia y offline | Room 2.6, WorkManager 2.9, DataStore |
| Red y ubicación | Retrofit 2, OkHttp 4, Gson, Play Services Location, OSMDroid + MapTiler |
| Backend | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Springdoc OpenAPI |
| Infraestructura | PostgreSQL (Supabase), Docker, Render |
| Pruebas | JUnit 4, kotlinx-coroutines-test, fakes propios, Compose UI Test, JaCoCo |
| Gestión | GitHub (ramas por integrante y Pull Requests), Trello, Stitch, Mermaid |

---

## 12. Cómo ejecutar el proyecto

Requisitos: Android Studio, Android SDK 34 y un dispositivo o emulador con Android 7.0 o superior (minSdk 24).

1. Clonar el repositorio y abrir la carpeta `LinceOPS/` en Android Studio.
2. Copiar `LinceOPS/secrets.properties.example` como `LinceOPS/secrets.properties` y completar las claves (este archivo está en `.gitignore`):

   ```properties
   SOUTHBOUND_API_KEY=...
   MAPTILER_KEY=...
   ```

   Sin `SOUTHBOUND_API_KEY` la API responde `401` y la app funciona en modo sin conexión.
3. Ejecutar la configuración `app` (debug) o instalar la APK firmada (sección 14).

---

## 13. Pruebas automatizadas y cobertura

```bash
cd LinceOPS
./gradlew :app:testDebugUnitTest :app:jacocoTestReport   # unitarias + cobertura
./gradlew :app:connectedDebugAndroidTest                  # UI Compose (requiere dispositivo o emulador)
```

**Resultados (ejecución del 15-12-2026 sobre `main`):**

* **Pruebas unitarias (JVM):** `240` pruebas en 25 clases, `0` fallas (100 % aprobadas). Reporte: `LinceOPS/app/build/reports/tests/testDebugUnitTest/index.html`.
* **Cobertura JaCoCo:** **93 %** de instrucciones (12.569 de 13.464) y **78 %** de ramas (865 de 1.097) sobre la lógica de negocio. Reporte: `LinceOPS/app/build/reports/jacoco/jacocoTestReport/html/index.html`.
  * Por paquete: `model` 92 %, `mappers` 99 %, `repository` 92 %, `viewmodel` 93 %, `data.local` 96 %.
  * El reporte excluye clases de interfaz y plataforma (`ui`, `navigation`, `network`, `utils`, `data/sync` y clases generadas). Aun así `utils` y `data/sync` tienen pruebas propias (`ReglaGeocercaTest`, `ResumenDashboardTest`, `SincronizarHitosWorkerTest`, entre otras) que corren en `testDebugUnitTest`.
* **Pruebas de interfaz (Compose):** `LoginUiTest`, `MainActivityUiTest`, `MarcajeUiTest` y `DetalleUiTest`.

Qué cubren las pruebas unitarias: estado de asignación y de marcaje, campos obligatorios, regla GPS de 150 m, cambio y retraso de vuelo con historial, cola offline e idempotencia, detección de cambios y avisos, agrupación por reserva, informe de cierre, paridad de textos ES / EN (`StringsParidadTest`) y porcentajes del Dashboard.

---

## 14. APK firmada

* **Archivo:** [`entrega/LinceOPS-v1.0-release.apk`](entrega/LinceOPS-v1.0-release.apk) (versión 1.0, `versionCode 1`).
* **Instalación:** copiarla al teléfono y abrirla (permitir "instalar apps desconocidas"), o `adb install -r entrega/LinceOPS-v1.0-release.apk`.

**Cómo se generó:**

1. Se creó una keystore **fuera del repositorio** con `keytool -genkeypair -v -keystore <ruta>/lince-release.jks -alias lince -keyalg RSA -keysize 2048 -validity 10000`.
2. En `LinceOPS/secrets.properties` (ignorado por Git) se agregaron `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` y `RELEASE_KEY_PASSWORD`. `app/build.gradle.kts` las lee y firma el build `release`; si faltan, Gradle genera `app-release-unsigned.apk`.
3. `./gradlew :app:assembleRelease` genera `LinceOPS/app/build/outputs/apk/release/app-release.apk`.
4. Verificación: `apksigner verify --verbose app-release.apk` responde `Verifies` con el esquema v2.

**Seguridad:** la keystore (`*.jks`, `*.keystore`), `secrets.properties`, `local.properties` y `.env` están en `.gitignore`; ninguna clave, contraseña ni secreto se sube al repositorio. Las credenciales del backend se inyectan como variables de entorno en Render.

---

## 15. Evidencias

* Evidencias de clase: [`docs/evidencias/clase1`](docs/evidencias/clase1) (MVP) y [`docs/evidencias/clase02`](docs/evidencias/clase02) (diseño).
* Trabajo colaborativo: Pull Requests #35 a #39 (Coordinación y geocerca; i18n, datos de demostración y Dashboard; Detalle y Marcaje; correcciones de la prueba en dispositivo; agrupación por reserva y tutorial).
* Video de demostración de la entrega final: entregado en AVA.
