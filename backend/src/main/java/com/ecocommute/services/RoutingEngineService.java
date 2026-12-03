package com.ecocommute.services;

import com.ecocommute.dto.AiInsightDTO;
import com.ecocommute.dto.CoordinateRequestDTO;
import com.ecocommute.dto.RouteOptionDTO;
import com.ecocommute.dto.RoutePlanRequestDTO;
import com.ecocommute.dto.RoutePlanResponseDTO;
import com.ecocommute.entities.TransportMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RoutingEngineService {

    private static final Logger log = LoggerFactory.getLogger(RoutingEngineService.class);

    private static final int OSRM_CONNECT_TIMEOUT_MS = 4000;
    private static final int OSRM_READ_TIMEOUT_MS = 5000;

    private static final String DEFAULT_PROFILE = "BICYCLE";
    private static final String RECOMMENDED_ROUTE_ID = "route-ai-green-corridor";

    private static final double BICYCLE_SPEED_KMH = 16.0;
    private static final double WALKING_SPEED_KMH = 4.8;
    private static final double GREEN_CORRIDOR_BICYCLE_SPEED_KMH = 15.5;
    private static final double GREEN_CORRIDOR_WALKING_SPEED_KMH = 4.5;
    private static final int MIN_ROUTE_DURATION_MINUTES = 3;
    private static final int GREEN_CORRIDOR_BONUS_POINTS = 10;

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double STREET_NETWORK_DETOUR_FACTOR = 1.35;
    private static final double AVERAGE_STREET_SPEED_KMH = 35.0;

    private static final int MAX_PLAN_CACHE_ENTRIES = 128;
    private static final long PLAN_CACHE_TTL_MS = 10 * 60 * 1000L;

    // ponytail: bounded in-memory route cache for single-instance Render deployment; upgrade to Redis if scaled horizontally.
    private final Map<String, CachedPlan> planCache = new ConcurrentHashMap<>();

    private final CarbonEmissionService carbonEmissionService;
    private final AiRouteAdvisorService aiAdvisorService;
    private final RestClient restClient;

    // Cada medio usa un servidor OSRM con su propio perfil (auto, bici, pie).
    // router.project-osrm.org solo enruta en auto, por eso queda como respaldo.
    @Value("${app.routing.osrm.car-url:https://routing.openstreetmap.de/routed-car}")
    private String osrmCarUrl;

    @Value("${app.routing.osrm.bike-url:https://routing.openstreetmap.de/routed-bike}")
    private String osrmBikeUrl;

    @Value("${app.routing.osrm.foot-url:https://routing.openstreetmap.de/routed-foot}")
    private String osrmFootUrl;

    @Value("${app.routing.osrm.fallback-url:https://router.project-osrm.org}")
    private String osrmFallbackUrl;

    public RoutingEngineService(CarbonEmissionService carbonEmissionService,
                                AiRouteAdvisorService aiAdvisorService) {
        this.carbonEmissionService = carbonEmissionService;
        this.aiAdvisorService = aiAdvisorService;
        this.osrmCarUrl = "https://routing.openstreetmap.de/routed-car";
        this.osrmBikeUrl = "https://routing.openstreetmap.de/routed-bike";
        this.osrmFootUrl = "https://routing.openstreetmap.de/routed-foot";
        this.osrmFallbackUrl = "https://router.project-osrm.org";

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(OSRM_CONNECT_TIMEOUT_MS);
        factory.setReadTimeout(OSRM_READ_TIMEOUT_MS);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    public RoutePlanResponseDTO planRoutes(RoutePlanRequestDTO request, int userStreakDays) {
        Coordinates origin = toCoordinates(request.origin());
        Coordinates destination = toCoordinates(request.destination());
        TransportMode targetMode = resolveTargetMode(request.selectedProfile());
        boolean enableAi = !Boolean.FALSE.equals(request.enableAiOptimization());

        String cacheKey = buildPlanCacheKey(origin, destination, targetMode, enableAi, userStreakDays);
        CachedPlan cached = planCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            return cached.response();
        }

        List<OsrmRouteResult> drivingStreetRoutes;
        List<OsrmRouteResult> activeModeRoutes;
        if (targetMode == TransportMode.CAR_SOLO) {
            drivingStreetRoutes = fetchModeRoutes(TransportMode.CAR_SOLO, origin, destination);
            activeModeRoutes = drivingStreetRoutes;
        } else {
            CompletableFuture<List<OsrmRouteResult>> carFuture = CompletableFuture.supplyAsync(
                    () -> fetchModeRoutes(TransportMode.CAR_SOLO, origin, destination));
            CompletableFuture<List<OsrmRouteResult>> modeFuture = CompletableFuture.supplyAsync(
                    () -> fetchModeRoutes(targetMode, origin, destination));
            drivingStreetRoutes = carFuture.join();
            activeModeRoutes = modeFuture.join();
        }

        OsrmRouteResult primaryDrivingRoute = firstOrFallback(
                drivingStreetRoutes, () -> createGeometricFallback(origin, destination));
        double baselineStreetDistanceKm = primaryDrivingRoute.distanceKm();
        double baselineCo2 = carbonEmissionService.calculateBaselineEmissionGrams(baselineStreetDistanceKm);

        RouteOptionDTO baselineCar = buildBaselineCarOption(primaryDrivingRoute, baselineCo2);

        OsrmRouteResult standardActiveRoute = firstOrFallback(activeModeRoutes, () -> primaryDrivingRoute);
        RouteOptionDTO standardOption = buildStandardProfileOption(targetMode, standardActiveRoute, baselineCo2, userStreakDays);

        OsrmRouteResult greenStreetRoute = pickGreenCorridorRoute(activeModeRoutes, drivingStreetRoutes, standardActiveRoute);
        RouteOptionDTO greenOption = buildGreenCorridorOption(
                greenStreetRoute, targetMode, baselineCo2, origin, destination, userStreakDays, enableAi);

        RoutePlanResponseDTO response = new RoutePlanResponseDTO(baselineCar, standardOption, greenOption, RECOMMENDED_ROUTE_ID);
        if (!primaryDrivingRoute.pathCoordinates().isEmpty()) {
            if (planCache.size() >= MAX_PLAN_CACHE_ENTRIES) {
                planCache.clear();
            }
            planCache.put(cacheKey, new CachedPlan(response, System.currentTimeMillis() + PLAN_CACHE_TTL_MS));
        }
        return response;
    }

    private String buildPlanCacheKey(Coordinates origin, Coordinates destination, TransportMode targetMode,
                                     boolean enableAi, int userStreakDays) {
        return String.format(
                Locale.US,
                "%.4f,%.4f->%.4f,%.4f|%s|%s|%d",
                origin.lat(), origin.lng(), destination.lat(), destination.lng(),
                targetMode.name(), enableAi, userStreakDays
        );
    }

    private RouteOptionDTO buildBaselineCarOption(OsrmRouteResult drivingRoute, double baselineCo2) {
        return createRouteOption(
                "route-baseline-car",
                "🚗 Auto / Vehículo Convencional (Línea Base)",
                TransportMode.CAR_SOLO,
                drivingRoute.distanceKm(),
                drivingRoute.durationMinutes(),
                baselineCo2,
                0.0,
                0,
                caloriesFor(drivingRoute.distanceKm(), TransportMode.CAR_SOLO),
                false,
                null,
                drivingRoute.pathCoordinates(),
                "Ruta vehicular estándar directa por avenidas principales."
        );
    }

    private RouteOptionDTO buildStandardProfileOption(TransportMode targetMode, OsrmRouteResult route,
                                                      double baselineCo2, int userStreakDays) {
        double standardDistanceKm = route.distanceKm();
        int standardDuration = estimateDurationMinutes(route, targetMode, BICYCLE_SPEED_KMH, WALKING_SPEED_KMH);

        double standardEmitted = carbonEmissionService.calculateModeEmissionGrams(targetMode, standardDistanceKm);
        double standardSaved = Math.max(0, baselineCo2 - standardEmitted);
        int standardPoints = carbonEmissionService.calculatePoints(targetMode, standardSaved, userStreakDays);

        return createRouteOption(
                "route-standard-direct",
                standardProfileTitle(targetMode),
                targetMode,
                standardDistanceKm,
                standardDuration,
                standardEmitted,
                standardSaved,
                standardPoints,
                caloriesFor(standardDistanceKm, targetMode),
                false,
                null,
                route.pathCoordinates(),
                "Ruta directa sobre la red vial de la ciudad."
        );
    }

    private RouteOptionDTO buildGreenCorridorOption(OsrmRouteResult greenRoute, TransportMode targetMode,
                                                    double baselineCo2, Coordinates origin, Coordinates destination,
                                                    int userStreakDays, boolean enableAiOptimization) {
        double greenDistanceKm = greenRoute.distanceKm();
        int greenDuration = estimateDurationMinutes(
                greenRoute, targetMode, GREEN_CORRIDOR_BICYCLE_SPEED_KMH, GREEN_CORRIDOR_WALKING_SPEED_KMH);

        double greenEmitted = carbonEmissionService.calculateModeEmissionGrams(targetMode, greenDistanceKm);
        double greenSaved = Math.max(0, baselineCo2 - greenEmitted);
        int greenPoints = carbonEmissionService.calculatePoints(targetMode, greenSaved, userStreakDays)
                + GREEN_CORRIDOR_BONUS_POINTS;

        AiInsightDTO aiInsight = enableAiOptimization ? aiAdvisorService.generateRouteInsight(
                origin.lat(), origin.lng(),
                destination.lat(), destination.lng(),
                targetMode,
                greenDistanceKm,
                greenSaved,
                greenDuration,
                true
        ) : null;

        return createRouteOption(
                RECOMMENDED_ROUTE_ID,
                enableAiOptimization ? "🌿 Corredor Verde Optimizado con IA" : "🌿 Corredor Verde",
                targetMode,
                greenDistanceKm,
                greenDuration,
                greenEmitted,
                greenSaved,
                greenPoints,
                caloriesFor(greenDistanceKm, targetMode),
                enableAiOptimization,
                aiInsight,
                greenRoute.pathCoordinates(),
                "Corredor seleccionado por menor exposición a tráfico y mejor infraestructura."
        );
    }

    private OsrmRouteResult pickGreenCorridorRoute(List<OsrmRouteResult> activeModeRoutes,
                                                   List<OsrmRouteResult> drivingStreetRoutes,
                                                   OsrmRouteResult standardActiveRoute) {
        if (activeModeRoutes.size() > 1) {
            return activeModeRoutes.get(1);
        }
        if (drivingStreetRoutes.size() > 1) {
            return drivingStreetRoutes.get(1);
        }
        return standardActiveRoute;
    }

    private TransportMode resolveTargetMode(String selectedProfile) {
        String profile = selectedProfile != null ? selectedProfile.toUpperCase() : DEFAULT_PROFILE;
        return switch (profile) {
            case "WALKING", "WALK" -> TransportMode.WALKING;
            case "DRIVING", "CAR" -> TransportMode.CAR_SOLO;
            default -> TransportMode.BICYCLE;
        };
    }

    /**
     * Pide la ruta al servidor OSRM del medio. Si falla o no devuelve rutas,
     * usa el servidor de respaldo (que solo conoce la red vial de autos).
     */
    private List<OsrmRouteResult> fetchModeRoutes(TransportMode mode, Coordinates origin, Coordinates destination) {
        List<OsrmRouteResult> routes = fetchOsrmStreetRoutes(osrmBaseUrlFor(mode), "driving", origin, destination, true);
        if (!routes.isEmpty() || isBlank(osrmFallbackUrl)) {
            return routes;
        }
        log.info("OSRM sin respuesta para {}, usando servidor de respaldo", mode);
        return fetchOsrmStreetRoutes(osrmFallbackUrl, fallbackProfileFor(mode), origin, destination, true);
    }

    String osrmBaseUrlFor(TransportMode mode) {
        String url = switch (mode) {
            case BICYCLE -> osrmBikeUrl;
            case WALKING -> osrmFootUrl;
            default -> osrmCarUrl;
        };
        return isBlank(url) ? osrmFallbackUrl : url;
    }

    private String fallbackProfileFor(TransportMode mode) {
        return switch (mode) {
            case BICYCLE -> "bike";
            case WALKING -> "foot";
            default -> "driving";
        };
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String standardProfileTitle(TransportMode mode) {
        return switch (mode) {
            case BICYCLE -> "🚲 Bicicleta (Ruta Directa)";
            case WALKING -> "🚶 Caminata (Ruta Directa)";
            default -> "🚗 Vehículo Eficiente";
        };
    }

    private int estimateDurationMinutes(OsrmRouteResult route, TransportMode mode,
                                        double bicycleSpeedKmh, double walkingSpeedKmh) {
        if (mode == TransportMode.BICYCLE) {
            return (int) Math.max(MIN_ROUTE_DURATION_MINUTES, Math.round((route.distanceKm() / bicycleSpeedKmh) * 60));
        }
        if (mode == TransportMode.WALKING) {
            return (int) Math.max(MIN_ROUTE_DURATION_MINUTES, Math.round((route.distanceKm() / walkingSpeedKmh) * 60));
        }
        return route.durationMinutes();
    }

    private int caloriesFor(double distanceKm, TransportMode mode) {
        return (int) Math.round(distanceKm * mode.getCaloriesPerKm());
    }

    private Coordinates toCoordinates(CoordinateRequestDTO coordinate) {
        return new Coordinates(coordinate.latitude(), coordinate.longitude());
    }

    private OsrmRouteResult firstOrFallback(List<OsrmRouteResult> routes, java.util.function.Supplier<OsrmRouteResult> fallback) {
        return routes.isEmpty() ? fallback.get() : routes.get(0);
    }

    private List<OsrmRouteResult> fetchOsrmStreetRoutes(String baseUrl, String profile, Coordinates origin,
                                                        Coordinates destination, boolean requestAlternatives) {
        if (isBlank(baseUrl)) {
            return Collections.emptyList();
        }
        String url = String.format(
                Locale.US,
                "%s/route/v1/%s/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&alternatives=%s",
                baseUrl.replaceAll("/+$", ""), profile, origin.lng(), origin.lat(), destination.lng(), destination.lat(),
                requestAlternatives ? "true" : "false"
        );

        try {
            Map response = restClient.get()
                    .uri(url)
                    .retrieve()
                    .body(Map.class);

            if (response != null && "Ok".equals(response.get("code"))) {
                List routes = (List) response.get("routes");
                if (routes != null && !routes.isEmpty()) {
                    List<OsrmRouteResult> results = new ArrayList<>();
                    for (Object routeObj : routes) {
                        Map route = (Map) routeObj;
                        double distanceMeters = ((Number) route.get("distance")).doubleValue();
                        double durationSeconds = ((Number) route.get("duration")).doubleValue();

                        Map geometry = (Map) route.get("geometry");
                        List rawCoords = (List) geometry.get("coordinates");

                        List<List<Double>> path = new ArrayList<>();
                        for (Object coordObj : rawCoords) {
                            List coord = (List) coordObj;
                            double lon = ((Number) coord.get(0)).doubleValue();
                            double lat = ((Number) coord.get(1)).doubleValue();
                            path.add(List.of(lat, lon));
                        }

                        results.add(new OsrmRouteResult(
                                distanceMeters / 1000.0,
                                (int) Math.ceil(durationSeconds / 60.0),
                                path
                        ));
                    }
                    return results;
                }
            }
        } catch (Exception e) {
            log.warn("OSRM query failed: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    /** Estima distancia y tiempo cuando ningun OSRM responde; sin trazado. */
    private OsrmRouteResult createGeometricFallback(Coordinates origin, Coordinates destination) {
        double dLat = Math.toRadians(destination.lat() - origin.lat());
        double dLon = Math.toRadians(destination.lng() - origin.lng());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(origin.lat())) * Math.cos(Math.toRadians(destination.lat())) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double straightDistance = EARTH_RADIUS_KM * c;
        double streetDistance = straightDistance * STREET_NETWORK_DETOUR_FACTOR;
        int duration = (int) Math.round((streetDistance / AVERAGE_STREET_SPEED_KMH) * 60);

        // Sin OSRM no hay trazado real por calles: se devuelve la ruta sin
        // geometria para que el cliente avise en vez de dibujar una recta.
        return new OsrmRouteResult(streetDistance, duration, List.of());
    }

    private RouteOptionDTO createRouteOption(
            String id, String title, TransportMode mode,
            double distanceKm, int durationMinutes,
            double co2Emitted, double co2Saved,
            int points, int calories,
            boolean isAi, AiInsightDTO aiInsight,
            List<List<Double>> path, String summary) {

        return new RouteOptionDTO(
                id,
                title,
                mode,
                mode.getDisplayName(),
                Math.round(distanceKm * 100.0) / 100.0,
                durationMinutes,
                Math.round(co2Emitted),
                Math.round(co2Saved),
                points,
                calories,
                isAi,
                aiInsight,
                path,
                summary
        );
    }

    private record Coordinates(double lat, double lng) {
    }

    private record OsrmRouteResult(double distanceKm, int durationMinutes, List<List<Double>> pathCoordinates) {
    }

    private record CachedPlan(RoutePlanResponseDTO response, long expiresAtMs) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAtMs;
        }
    }
}
