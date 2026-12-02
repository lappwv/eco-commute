# EcoCommute — Movilidad Urbana Sostenible en Lima (Trabajo Final)

> ### 🌐 Enlaces Oficiales de Despliegue y Repositorios (Arquitectura Separada)
> - **Repositorio Backend (Spring Boot 3.3.3 + PostgreSQL 16):** [https://github.com/lappwv/eco-commute](https://github.com/lappwv/eco-commute)
> - **Repositorio Frontend (Angular 18 + Angular Material + Landing):** [https://github.com/lappwv/eco-commute-frontend](https://github.com/lappwv/eco-commute-frontend) · ([`paulollito29-sketch/eco-commute-frontend`](https://github.com/paulollito29-sketch/eco-commute-frontend))
> - **Web Application SPA en Producción:** [https://lappwv.github.io/eco-commute/app/](https://lappwv.github.io/eco-commute/app/) · Mirror Vercel: [https://eco-commute-frontend.vercel.app/app/](https://eco-commute-frontend.vercel.app/app/)
> - **Landing Page Pública (`es_419` / `en_US`):** [https://lappwv.github.io/eco-commute/](https://lappwv.github.io/eco-commute/) · Mirror Vercel: [https://eco-commute-frontend.vercel.app/](https://eco-commute-frontend.vercel.app/)
> - **API Backend en Render (Health Check):** [https://ecocommute-backend-a14m.onrender.com/health](https://ecocommute-backend-a14m.onrender.com/health)
> - **Documentación OpenAPI 3.0 / Swagger UI (35 operaciones: 34 bajo `/api/v1` + `/health`):** [https://ecocommute-backend-a14m.onrender.com/swagger-ui.html](https://ecocommute-backend-a14m.onrender.com/swagger-ui.html)
> - **Tablero de Gestión (Kanban: To Do, In Process, To Review, Done):** [https://lappwv.github.io/eco-commute/board/](https://lappwv.github.io/eco-commute/board/)

EcoCommute es una plataforma web full-stack orientada a incentivar la movilidad urbana sostenible en Lima Metropolitana, alineada con el **ODS 11 (Meta 11.2: Proporcionar acceso a sistemas de transporte seguros, asequibles, accesibles y sostenibles para todos)** mediante planificación de rutas ecoeficientes con **OSRM**, cuantificación de CO₂ evitado, gamificación con EcoPuntos, medallas, retos comunitarios, catálogo de recompensas, rankings por distrito y recomendaciones inteligentes explicadas con **Google Gemini (`gemini-3.8-flash`)**.

---

## 👥 Equipo de Desarrollo y Responsabilidades (Sprints 1–4)

- **Rodrigo Condor Silvera** — Arquitectura full-stack, seguridad Spring Security + JWT, interceptores/guardias en Angular 18, OpenAPI 3.0 y despliegue continuo (Render + GitHub Pages).
- **Jeampiero Ramos** — Integración geoespacial OSRM + Leaflet, motor de cálculo de CO₂ (`CarbonCalculatorService`) y CRUD completo de viajes (`HU03`, `HU04`, `HU05`).
- **Odar Alcocer** — Sistema de gamificación, progresión de niveles, acreditación de EcoPuntos y desbloqueo automático de medallas (`HU06`, `HU10`, `HU11`).
- **Paulo Espinoza** — Ranking competitivo ciudadano e interdistrital en Lima, validación heurística y pruebas de controladores (`HU08`).
- **Matías Mariños** — Dashboard analítico, integración con Google Gemini (`HU07`, `HU09`), internacionalización (`es_419`/`en_US`), accesibilidad WCAG 2.1 AA y Landing Page.
- **Diego Avalos** — Catálogo y canje de recompensas (`ECO-XXXXXX`), retos comunitarios y panel administrativo RBAC (`ROLE_ADMIN`) (`HU12`, `HU13`, `HU14`).

---

## 📋 Gestión Ágil del Proyecto y Tableros (Sprints 1, 2, 3 y 4)

- **Product Backlog & Sprint Backlogs 1–4:** [docs/product-backlog.md](docs/product-backlog.md)
- **Tablero del Sprint 1:** [docs/sprint-1-board.md](docs/sprint-1-board.md)
- **Tablero del Sprint 2:** [docs/sprint-2-board.md](docs/sprint-2-board.md)
- **Tablero del Sprint 3:** [docs/sprint-3-board.md](docs/sprint-3-board.md)
- **Tablero del Sprint 4:** [docs/sprint-4-board.md](docs/sprint-4-board.md)
- **Guía de Contribución y Gitflow:** [CONTRIBUTING.md](CONTRIBUTING.md)

---

## 🏗️ Arquitectura Implementada (Backend)

- **Backend RESTful API (`backend/`):** Java 21 + Spring Boot 3.3.3 + Spring Security (JWT stateless + RBAC `@PreAuthorize`) + Spring Data JPA / Hibernate + Bean Validation + 35 operaciones documentadas en OpenAPI 3.0 / Swagger UI.
- **Base de Datos (`database/`):** PostgreSQL 16 en producción (Render Managed PostgreSQL) y H2 en memoria para la suite de 136 pruebas automatizadas. El perfil `prod` se activa solo cuando el entorno define `DB_HOST` o `SPRING_DATASOURCE_URL`; sin base configurada arranca el perfil `local` con H2 (la consola H2 queda apagada dentro del contenedor Docker).
- **Servicios Externos:** Ruteo geoespacial con **OSRM** usando un perfil real por medio (auto, bici y pie en routing.openstreetmap.de, configurable con `OSRM_CAR_URL`, `OSRM_BIKE_URL`, `OSRM_FOOT_URL`; respaldo en router.project-osrm.org y luego fallback geodésico Haversine) e inteligencia artificial generativa con **Google Gemini (`gemini-3.8-flash`, configurable con `GEMINI_MODEL`)** y **OpenAI** como segunda opción, ambos con fallback heurístico determinista si no hay API key o el servicio falla.
- **Frontend:** Separado en el repositorio independiente [`lappwv/eco-commute-frontend`](https://github.com/lappwv/eco-commute-frontend) (copia inicial en [`paulollito29-sketch/eco-commute-frontend`](https://github.com/paulollito29-sketch/eco-commute-frontend)), desplegado en Vercel ([https://eco-commute-frontend.vercel.app/](https://eco-commute-frontend.vercel.app/)) y GitHub Pages ([https://lappwv.github.io/eco-commute/](https://lappwv.github.io/eco-commute/)).

---

## 📁 Estructura del Repositorio

```text
backend/                 API RESTful en Spring Boot 3.3.3 (Java 21) con 35 operaciones REST y 136 tests automatizados
database/                Esquema DDL y scripts SQL para PostgreSQL
docs/                    Product Backlog priorizado por valor de negocio, tableros de Sprints 1–4 y documentación
assets/                  Recursos gráficos del informe y diagramas de arquitectura
render.yaml              Blueprint de infraestructura como código (Backend Docker + PostgreSQL)
```

---

## ✅ Verificación y Ejecución Local

### 1. Backend (Spring Boot 3 + 136 Tests Automatizados)

Requiere **JDK 21** (con JDK 17 no compila). Verifica con `java -version` o define `JAVA_HOME` apuntando a un JDK 21.

```bash
cd backend
./mvnw.cmd clean test
./mvnw.cmd spring-boot:run
```

- **Endpoints expuestos:** 34 rutas bajo `/api/v1/*` y `/health` (`Auth`, `Routes`, `Trips`, `Dashboard`, `Gamification`, `Leaderboard`, `Rewards`, `Challenges`, `Admin`, `Health`).
- **Swagger UI local:** `http://localhost:8080/swagger-ui.html`
- **Idiomas del API (i18n):** `es_419` por defecto y `en_US` con el header `Accept-Language: en-US` (mensajes de error y validación).

#### Variables de entorno (Render)

| Variable | Uso |
| --- | --- |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Conexión a PostgreSQL; con `DB_HOST` se activa el perfil `prod` |
| `JWT_SECRET` | Secreto de firma de los JWT (Render lo genera) |
| `CORS_ALLOWED_ORIGINS` | Opcional. Por defecto: GitHub Pages, `eco-commute-frontend*.vercel.app` y localhost |
| `GEMINI_API_KEY`, `GEMINI_MODEL` | IA con Gemini (por defecto `gemini-2.5-flash`) |
| `OPENAI_API_KEY` | IA con OpenAI como alternativa |

### 2. Credenciales de Demostración

| Rol | Correo | Contraseña | Capacidades |
| --- | --- | --- | --- |
| **Ciudadano (`ROLE_USER`)** | `demo@ecocommute.org` | `Demo123!` | Planificador OSRM+IA, CRUD de viajes propios, Dashboard, EcoPerfil, Ranking y Canje de Recompensas |
| **Administrador (`ROLE_ADMIN`)** | `admin@ecocommute.org` | `Admin123!` | Todas las funciones ciudadanas + Panel Admin (`/admin`) con CRUD de recompensas y retos |
