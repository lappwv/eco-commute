# Participant Performance Report — Trabajo Final (TF)

> **Archivo oficial requerido por el Enunciado del Trabajo Final (Anexo B):**
> Nomenclatura sugerida al exportar a Word y PDF:
> `upc-pre-202620-1ASI0705-U202418511-grupo5-performance-tf.docx` y `.pdf`

| Campo | Detalle |
| :--- | :--- |
| **Universidad / Carrera** | Universidad Peruana de Ciencias Aplicadas (UPC) — Ingeniería de Sistemas de Información |
| **Curso / NRC / Ciclo** | `1ASI0705` Arquitectura de Aplicaciones Web · NRC `8247` · Ciclo `2026-20` |
| **Docente** | Elio Jefferson Navarrete Vilca |
| **Nombre de Startup** | EcoCommute Team (Grupo 5) |
| **Nombre de Producto** | **EcoCommute** — Plataforma Web de Movilidad Urbana Sostenible en Lima Metropolitana |
| **Entrega** | **TF (Trabajo Final — Sprints 1, 2, 3, 4 y 5)** |
| **Team Leader** | Condor Silvera, Rodrigo Sebastián (`U202418511`) |

---

## Evaluación de Desempeño por Integrante (Escala Oficial: 20 / 16 / 13 / 07 / 0)

| Ítem | Estudiante (Apellidos y Nombres) | Código | Responsabilidades Ejecutadas en el Proyecto (Sprints 1 al 5) | Cumplió a tiempo | Cumplió a destiempo | Cumplió parcialmente | No cumplió (Cero) | Puntaje Asignado |
| :---: | :--- | :---: | :--- | :---: | :---: | :---: | :---: | :---: |
| **1** | **Alcocer Vasquez, Odar Javier** | `U20241D581` | • Implementación del motor de gamificación (`GamificationService`), progresión de niveles y desbloqueo automático de medallas (`HU06`, `HU10`, `HU11` — `T07`, `T11`, `T17`).<br>• Desarrollo de `TripsComponent` (`/trips`) con previsualización en vivo de CO₂ y `GamificationComponent` (`/gamification`) en Angular 18 (`T28`, `T31`).<br>• Pulido visual de anillos de progreso de insignias y animaciones en Landing Page y Web App (`T46`). | **X** | | | | **20** |
| **2** | **Avalos Arias, Diego Alessandro** | `U20221D254` | • Implementación de `RewardController`, canjes transaccionales con emisión de códigos `ECO-XXXXXX` y pruebas de integración (`HU12`, `HU13`, `HU14` — `T13`, `T19`).<br>• Desarrollo de `RewardsComponent` (`/rewards`) y `AdminComponent` (`/admin`) protegido por `ROLE_ADMIN` en Angular 18 (`T33`, `T34`).<br>• Migración de las vistas a Angular Material (`T39`), diccionario bilingüe `es_419`/`en_US` (`T40`), filtros de bitácora (`T41`), resumen semanal (`T42`), accesibilidad `aria-pressed` (`T44`) y suite de 62 pruebas Karma + Jasmine (`T45`). | **X** | | | | **20** |
| **3** | **Condor Silvera, Rodrigo Sebastián** *(Team Leader)* | `U202418511` | • Definición de la arquitectura full-stack en Spring Boot 3.3.3 (Java 21) y Angular 18, seguridad stateless con Spring Security + JWT + BCrypt (`HU01`, `HU02` — `T01`, `T02`, `T03`, `T13`).<br>• Implementación de `AuthService`, `authInterceptor`, `authGuard`/`adminGuard` y `AuthComponent` (`/login`) (`T24`, `T25`).<br>• Exposición de las 35 operaciones en OpenAPI 3.0 / Swagger UI, verificación de las 128 pruebas automatizadas de backend (`T22`, `T36`), infraestructura Docker + Render Blueprint (`render.yaml` + PostgreSQL 16) y despliegue continuo en GitHub Pages (`T21`, `T37`, `T47`). | **X** | | | | **20** |
| **4** | **Espinoza Gamboa, Paulo Daniel** | `U202319631` | • Implementación de `LeaderboardController` y `LeaderboardService` con agregación distrital e interdistrital en Lima (`HU08`, `HU13` — `T09`, `T18`).<br>• Ampliación de pruebas de controladores (`TripControllerTest`, `LeaderboardControllerTest`, `ChallengeControllerTest`, `GamificationControllerTest`, `RouteControllerTest`, `HealthControllerTest`) y pruebas Karma/Jasmine del frontend (`LimaPlacesService`, guards y `LeaderboardComponent`) (`T30`).<br>• Desarrollo de `LeaderboardComponent` (`/leaderboard`) en Angular 18 (`T32`), conducción de entrevistas de validación con usuarios de los Segmentos 1 y 2, evaluación heurística de Nielsen (`T38`), separación de repositorios y despliegue en Vercel. | **X** | | | | **20** |
| **5** | **Mariños Alberca, Matias Santiago** | `U202220088` | • Implementación de `DashboardController`, `DashboardService` e integración con Google Gemini (`gemini-2.5-flash`) y fallback heurístico (`HU07`, `HU09` — `T08`, `T10`, `T14`).<br>• Diseño y desarrollo de la Landing Page pública bilingüe (`T12`, `T20`) y configuración base de la SPA Angular 18 (`T23`).<br>• Desarrollo de `DashboardComponent` (`/dashboard`), `TermsComponent` (`/terms`), auditoría de contraste WCAG 2.1 AA y resiliencia en `ApiService` (`T29`, `T35`). | **X** | | | | **20** |
| **6** | **Ramos Chauca, Jeampiero Sergio** | `U20241E361` | • Integración con cliente geoespacial OSRM y fallback geodésico Haversine (`RoutingEngineService`), entidades JPA de viajes y motor `CarbonEmissionService` (`HU03`, `HU04`, `HU05` — `T04`, `T05`, `T06`, `T15`, `T16`).<br>• Extensión del CRUD de viajes (`PUT` y `DELETE /api/v1/trips/{tripId}`) con validación de pertenencia (`T27`) y desarrollo de `RoutesPlannerComponent` (`/routes`) con mapas interactivos Leaflet (`T26`).<br>• Implementación de Responsive Web Design en móviles, tablets y escritorio (`T43`), animaciones de registro de viajes (`T41`), traducciones i18n (`T40`) y metadatos Open Graph (`T46`). | **X** | | | | **20** |
