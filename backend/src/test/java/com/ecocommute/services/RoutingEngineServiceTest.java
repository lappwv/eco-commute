package com.ecocommute.services;

import com.ecocommute.dto.AiInsightDTO;
import com.ecocommute.dto.CoordinateRequestDTO;
import com.ecocommute.dto.RouteOptionDTO;
import com.ecocommute.dto.RoutePlanRequestDTO;
import com.ecocommute.dto.RoutePlanResponseDTO;
import com.ecocommute.entities.TransportMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoutingEngineServiceTest {

    @Mock
    private CarbonEmissionService carbonEmissionService;

    @Mock
    private AiRouteAdvisorService aiAdvisorService;

    private RoutingEngineService routingEngineService;

    @BeforeEach
    void setUp() {
        routingEngineService = new RoutingEngineService(carbonEmissionService, aiAdvisorService);
        RestClient restClient = mock(RestClient.class, RETURNS_DEEP_STUBS);
        ReflectionTestUtils.setField(routingEngineService, "restClient", restClient);
        lenient().when(restClient.get().uri(anyString()).retrieve().body(Map.class)).thenReturn(Map.of(
                "code", "Ok",
                "routes", List.of(
                        Map.of("distance", 4000.0, "duration", 600.0,
                                "geometry", Map.of("coordinates", List.of(
                                        List.of(-77.0543, -12.0897), List.of(-77.0285, -12.0965)))),
                        Map.of("distance", 4500.0, "duration", 720.0,
                                "geometry", Map.of("coordinates", List.of(
                                        List.of(-77.0543, -12.0897), List.of(-77.04, -12.09),
                                        List.of(-77.0285, -12.0965)))))));

    }

    @Test
    @DisplayName("Debe generar plan de rutas con 3 alternativas (Baseline, Directa, Corredor Verde)")
    void testPlanRoutesSuccess() {
        assertPlanRoutesWithAi(null);
    }

    @Test
    @DisplayName("Debe invocar IA cuando la optimización está activada")
    void testPlanRoutesWithAiEnabled() {
        assertPlanRoutesWithAi(true);
    }

    private void assertPlanRoutesWithAi(Boolean enableAiOptimization) {
        RoutePlanRequestDTO request = new RoutePlanRequestDTO(
                new CoordinateRequestDTO(-12.0897, -77.0543),
                new CoordinateRequestDTO(-12.0965, -77.0285),
                "BICYCLE",
                enableAiOptimization);

        when(carbonEmissionService.calculateBaselineEmissionGrams(anyDouble())).thenReturn(1445.0);
        when(carbonEmissionService.calculateModeEmissionGrams(eq(TransportMode.BICYCLE), anyDouble())).thenReturn(0.0);
        when(carbonEmissionService.calculatePoints(eq(TransportMode.BICYCLE), anyDouble(), anyInt())).thenReturn(45);
        when(aiAdvisorService.generateRouteInsight(anyDouble(), anyDouble(), anyDouble(), anyDouble(), any(),
                anyDouble(), anyDouble(), anyInt(), anyBoolean()))
                .thenReturn(new AiInsightDTO(95, 90, 65.0, "Óptima con ciclovías", "500 kcal quemadas", 0.05,
                        "Ruta de prueba", "Gemini"));

        RoutePlanResponseDTO response = routingEngineService.planRoutes(request, 1);

        assertNotNull(response.baselineCarRoute());
        assertNotNull(response.standardProfileRoute());
        assertNotNull(response.aiGreenCorridorRoute());
        assertEquals("route-ai-green-corridor", response.recommendedRouteId());

        RouteOptionDTO green = response.aiGreenCorridorRoute();
        assertTrue(green.isAiRecommended());
        assertEquals("Ruta de prueba", green.aiInsight().ecoReasoning());
        assertEquals(TransportMode.BICYCLE, green.mode());
        assertEquals(4.0, response.baselineCarRoute().distanceKm());
        assertEquals(10, response.baselineCarRoute().durationMinutes());
        assertEquals(4.0, response.standardProfileRoute().distanceKm());
        assertEquals(4.5, green.distanceKm());
        assertEquals(17, green.durationMinutes());
        assertEquals(List.of(-12.0897, -77.0543), green.pathCoordinates().getFirst());
        assertEquals(List.of(-12.0965, -77.0285), green.pathCoordinates().getLast());

        verify(aiAdvisorService).generateRouteInsight(
                eq(-12.0897), eq(-77.0543), eq(-12.0965), eq(-77.0285), eq(TransportMode.BICYCLE),
                anyDouble(), anyDouble(), anyInt(), eq(true));
        verifyNoMoreInteractions(aiAdvisorService);
    }
    @Test
    @DisplayName("Debe conservar 3 alternativas sin invocar IA cuando la optimización está desactivada")
    void testPlanRoutesWithAiDisabled() {
        RoutePlanRequestDTO request = new RoutePlanRequestDTO(
                new CoordinateRequestDTO(-12.0897, -77.0543),
                new CoordinateRequestDTO(-12.0965, -77.0285),
                "BICYCLE",
                false);

        when(carbonEmissionService.calculateBaselineEmissionGrams(anyDouble())).thenReturn(1445.0);
        when(carbonEmissionService.calculateModeEmissionGrams(eq(TransportMode.BICYCLE), anyDouble())).thenReturn(0.0);
        when(carbonEmissionService.calculatePoints(eq(TransportMode.BICYCLE), anyDouble(), anyInt())).thenReturn(45);

        RoutePlanResponseDTO response = routingEngineService.planRoutes(request, 1);

        assertNotNull(response.baselineCarRoute());
        assertNotNull(response.standardProfileRoute());
        RouteOptionDTO green = response.aiGreenCorridorRoute();
        assertNotNull(green);
        assertEquals("route-ai-green-corridor", response.recommendedRouteId());
        assertEquals(response.recommendedRouteId(), green.id());
        assertEquals(TransportMode.BICYCLE, green.mode());
        assertEquals(4.0, response.baselineCarRoute().distanceKm());
        assertEquals(10, response.baselineCarRoute().durationMinutes());
        assertEquals(4.0, response.standardProfileRoute().distanceKm());
        assertEquals(4.5, green.distanceKm());
        assertEquals(17, green.durationMinutes());
        assertEquals(List.of(-12.0897, -77.0543), green.pathCoordinates().getFirst());
        assertEquals(List.of(-12.0965, -77.0285), green.pathCoordinates().getLast());

        assertFalse(green.isAiRecommended());
        assertNull(green.aiInsight());
        assertEquals("🌿 Corredor Verde", green.title());
        assertFalse(green.pathCoordinates().isEmpty());
        assertTrue(green.distanceKm() > 0);
        assertTrue(green.durationMinutes() > 0);
        assertEquals(55, green.potentialPoints());
        verifyNoInteractions(aiAdvisorService);
    }

    @Test
    @DisplayName("HU03: sin OSRM estima distancias pero no inventa trazados en linea recta")
    void testPlanRoutesWithOsrmUnavailable() {
        RestClient restClient = (RestClient) ReflectionTestUtils.getField(routingEngineService, "restClient");
        when(restClient.get().uri(anyString()).retrieve().body(Map.class))
                .thenThrow(new IllegalStateException("OSRM unavailable"));
        RoutePlanRequestDTO request = new RoutePlanRequestDTO(
                new CoordinateRequestDTO(-12.0897, -77.0543),
                new CoordinateRequestDTO(-12.0965, -77.0285), "WALKING", false);

        RoutePlanResponseDTO response = routingEngineService.planRoutes(request, 1);

        assertNotNull(response.baselineCarRoute());
        assertNotNull(response.standardProfileRoute());
        assertNotNull(response.aiGreenCorridorRoute());
        assertTrue(response.baselineCarRoute().distanceKm() > 0);
        assertTrue(response.standardProfileRoute().durationMinutes() > 0);
        assertEquals(TransportMode.WALKING, response.aiGreenCorridorRoute().mode());
        assertTrue(response.baselineCarRoute().pathCoordinates().isEmpty());
        assertTrue(response.standardProfileRoute().pathCoordinates().isEmpty());
        assertTrue(response.aiGreenCorridorRoute().pathCoordinates().isEmpty());
        assertNull(response.aiGreenCorridorRoute().aiInsight());
        verifyNoInteractions(aiAdvisorService);
    }

    @Test
    @DisplayName("Pide cada medio a su propio servidor OSRM (auto y bicicleta)")
    void testBicycleUsesBikeProfileServer() {
        List<String> urls = stubOsrm(url -> osrmBody(url.contains("routed-bike") ? 3800.0 : 4200.0));

        RoutePlanResponseDTO response = routingEngineService.planRoutes(request("BICYCLE"), 1);

        assertTrue(urls.stream().anyMatch(u -> u.startsWith("https://routing.openstreetmap.de/routed-car/")));
        assertTrue(urls.stream().anyMatch(u -> u.startsWith("https://routing.openstreetmap.de/routed-bike/")));
        assertTrue(urls.stream().noneMatch(u -> u.contains("router.project-osrm.org")));
        assertEquals(4.2, response.baselineCarRoute().distanceKm());
        assertEquals(3.8, response.standardProfileRoute().distanceKm());
    }

    @Test
    @DisplayName("Caminata usa el servidor OSRM de peatones y no el de autos")
    void testWalkingUsesFootProfileServer() {
        List<String> urls = stubOsrm(url -> osrmBody(url.contains("routed-foot") ? 3500.0 : 4200.0));

        RoutePlanResponseDTO response = routingEngineService.planRoutes(request("WALKING"), 1);

        assertTrue(urls.stream().anyMatch(u -> u.startsWith("https://routing.openstreetmap.de/routed-foot/")));
        assertEquals(3.5, response.standardProfileRoute().distanceKm());
        assertEquals(TransportMode.WALKING, response.standardProfileRoute().mode());
    }

    @Test
    @DisplayName("Si el servidor del medio falla, usa el OSRM de respaldo con el perfil del medio")
    void testFallsBackWhenModeServerFails() {
        List<String> urls = stubOsrm(url -> url.contains("routed-foot") ? null : osrmBody(4100.0));

        RoutePlanResponseDTO response = routingEngineService.planRoutes(request("WALKING"), 1);

        assertTrue(urls.stream().anyMatch(u -> u.startsWith("https://router.project-osrm.org/route/v1/foot/")));
        assertEquals(4.1, response.standardProfileRoute().distanceKm());
    }

    @Test
    @DisplayName("Respeta las URLs configuradas por propiedades")
    void testUsesConfiguredOsrmUrls() {
        ReflectionTestUtils.setField(routingEngineService, "osrmBikeUrl", "http://osrm-bici.local/");
        ReflectionTestUtils.setField(routingEngineService, "osrmFootUrl", "");

        assertEquals("http://osrm-bici.local/", routingEngineService.osrmBaseUrlFor(TransportMode.BICYCLE));
        assertEquals("https://router.project-osrm.org", routingEngineService.osrmBaseUrlFor(TransportMode.WALKING));
        assertEquals("https://routing.openstreetmap.de/routed-car", routingEngineService.osrmBaseUrlFor(TransportMode.CAR_SOLO));

        List<String> urls = stubOsrm(url -> osrmBody(4000.0));
        routingEngineService.planRoutes(request("BICYCLE"), 1);
        assertTrue(urls.stream().anyMatch(u -> u.startsWith("http://osrm-bici.local/route/v1/")));
    }

    private RoutePlanRequestDTO request(String profile) {
        return new RoutePlanRequestDTO(
                new CoordinateRequestDTO(-12.0897, -77.0543),
                new CoordinateRequestDTO(-12.0965, -77.0285), profile, false);
    }

    private Map<String, Object> osrmBody(double distanceMeters) {
        return Map.of("code", "Ok", "routes", List.of(
                Map.of("distance", distanceMeters, "duration", 600.0,
                        "geometry", Map.of("coordinates", List.of(
                                List.of(-77.0543, -12.0897), List.of(-77.0285, -12.0965))))));
    }

    /** Reemplaza el RestClient por uno que responde segun la URL; null simula un servidor caido. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private List<String> stubOsrm(Function<String, Map<String, Object>> responder) {
        List<String> urls = new ArrayList<>();
        RestClient client = mock(RestClient.class);
        RestClient.RequestHeadersUriSpec uriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        when(client.get()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenAnswer(inv -> {
            String url = inv.getArgument(0);
            urls.add(url);
            Map<String, Object> body = responder.apply(url);
            RestClient.RequestHeadersSpec headersSpec = mock(RestClient.RequestHeadersSpec.class);
            RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
            when(headersSpec.retrieve()).thenReturn(responseSpec);
            if (body == null) {
                when(responseSpec.body(Map.class)).thenThrow(new IllegalStateException("OSRM caido"));
            } else {
                when(responseSpec.body(Map.class)).thenReturn(body);
            }
            return headersSpec;
        });
        ReflectionTestUtils.setField(routingEngineService, "restClient", client);
        return urls;
    }
}
