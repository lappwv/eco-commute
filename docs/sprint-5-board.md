# Sprint 5 Board — EcoCommute (Trabajo Final — Mejora Continua)

> **Objetivo del Sprint 5:** Aplicar mejora continua integral sobre el Trabajo Final entregado: migración de las pantallas a **Angular Material** (`mat-card`, `mat-table`, `mat-form-field`, `mat-autocomplete`, `mat-chip`, `MatDialog`, `MatSnackBar`) con tema verde de marca, **buscador autocompletable en vivo de todas las calles, lugares y 43 distritos de Lima y Callao (`LimaPlacesService` + OpenStreetMap Nominatim/Photon)** con inversión de ruta (`⇅`), botón de limpieza (`✕`) y pines `A`/`B` arrastrables, diálogo de confirmación al eliminar viajes, sincronización exacta con `CarbonEmissionService`, tabla de **Ranking Interdistrital de Lima**, cupones `ECO-XXXXXX`, internacionalización completa (`es_419`/`en_US`), **Responsive Web Design** en móviles (`375px`), tablets (`768px`) y escritorio (`1280px`–`1920px`), y suite de pruebas automatizadas de frontend (**Karma + Jasmine**, 93 casos). El backend se mantiene estable en **35 operaciones REST** y **128 pruebas automatizadas**.

## Sprint Backlog 5 (4.2.5.1)

| Task ID | Engineering Task Title | User Story | Estimation | Assigned To | Branch / Module | Status |
| --- | --- | --- | --- | --- | --- | --- |
| T39 | Migrar las 8 pantallas a Angular Material (`mat-card`, `mat-table`, `mat-form-field`, `mat-chip`, `MatDialog`, `MatSnackBar`) con tema verde de marca | Transversal | 8h | Diego Avalos | `frontend-angular/src/material-theme.scss` | Done |
| T40 | Diccionario real `es_419`/`en_US` en `I18nService`, alternancia persistente y traducción completa de pantallas, pie de página y landing | HU01, HU02 | 8h | Diego Avalos, Jeampiero Ramos | `services/i18n.service.ts`, `landing/i18n.js` | Done |
| T41 | Filtros por medio de transporte y periodo (todos, 7 y 30 días), contador `X de Y`, estado vacío y animación del viaje nuevo en bitácora | HU04, HU05 | 7h | Diego Avalos, Jeampiero Ramos | `components/trips/` | Done |
| T42 | Resumen semanal en Mi Impacto (total, mejor día, promedio y días activos), count-up animado en KPIs y gráfico semanal ajustado | HU07 | 5h | Diego Avalos | `components/dashboard/` | Done |
| T43 | Hacer responsive la web app y la landing en móviles, tablets y escritorio (menú hamburguesa y header sin desborde `1021–1320 px`) | Transversal | 7h | Jeampiero Ramos | `frontend-angular/src/styles.css`, `landing/styles.css` | Done |
| T44 | Accesibilidad WCAG 2.1 AA: `aria-pressed` en chips y filtros, foco visible global, `prefers-reduced-motion` y contraste en modo oscuro | Transversal | 5h | Diego Avalos, Jeampiero Ramos | `components/`, `styles.css` | Done |
| T45 | Suite Karma + Jasmine: 15 archivos `*.spec.ts` (62 casos) sobre componentes, `ApiService`, `AuthService` e `I18nService` | Transversal | 8h | Diego Avalos | `frontend-angular/src/app/**/*.spec.ts` | Done |
| T46 | Landing: animaciones (ciclista, calculadora, línea de tiempo), pie de página rediseñado, Open Graph en landing y app, términos en i18n | Transversal | 6h | Odar Alcocer, Jeampiero Ramos | `landing/`, `frontend-angular/src/index.html` | Done |
| T47 | Documentar estructura, ejecución, pantallas y decisiones de diseño del frontend y sincronizar el informe final (35 operaciones REST y 128 tests) | Transversal | 4h | Diego Avalos, Rodrigo Condor | `README.md`, `docs/` | Done |

**Total estimado:** 58 horas · **Completado:** 100% (9/9 tareas en estado `Done`).
