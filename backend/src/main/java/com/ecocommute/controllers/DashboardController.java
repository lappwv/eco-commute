package com.ecocommute.controllers;

import com.ecocommute.dto.CommunityImpactDTO;
import com.ecocommute.dto.DashboardSummaryDTO;
import com.ecocommute.entities.User;
import com.ecocommute.services.AiRouteAdvisorService;
import com.ecocommute.services.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "HU07, HU09 - Dashboard personal, impacto comunitario y recomendaciones ecológicas")
public class DashboardController {

    private final DashboardService dashboardService;
    private final AiRouteAdvisorService aiRouteAdvisorService;

    public DashboardController(DashboardService dashboardService, AiRouteAdvisorService aiRouteAdvisorService) {
        this.dashboardService = dashboardService;
        this.aiRouteAdvisorService = aiRouteAdvisorService;
    }

    @GetMapping("/summary")
    @Operation(
            summary = "HU07 - Resumen personal unificado de impacto, viajes y balance",
            description = "HU07: Retorna el resumen del dashboard del usuario autenticado con CO2 total ahorrado, distancia, viajes, puntos, nivel, evolución semanal de CO2 e insignias."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Dashboard obtenido exitosamente"),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado o token inválido")
    })
    public ResponseEntity<DashboardSummaryDTO> getUserDashboard(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        return ResponseEntity.ok(dashboardService.getUserDashboard(user.getId()));
    }

    @GetMapping("/recommendations")
    @Operation(
            summary = "HU09 - Recomendacion personalizada con Google Gemini (respaldo OpenAI y heuristico)",
            description = "HU09: Genera una recomendacion a partir de los viajes, km, CO2 evitado y medio mas usado del usuario. Usa Google Gemini si hay GEMINI_API_KEY, luego OpenAI, y si no hay IA disponible aplica reglas heuristicas con los mismos datos."
    )
    public ResponseEntity<Map<String, String>> getRecommendations(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        DashboardSummaryDTO summary = dashboardService.getUserDashboard(user.getId());
        String firstName = summary.fullName() == null ? "" : summary.fullName().split(" ")[0];
        return ResponseEntity.ok(aiRouteAdvisorService.generateDashboardRecommendation(
                firstName, summary.totalDistanceKm(), summary.totalCo2SavedKg(), summary.totalTrips(), summary.tripsByMode()));
    }

    @GetMapping("/community-impact")
    @Operation(summary = "HU07 - Impacto ambiental comunitario acumulado (CO2, km limpios, usuarios activos y árboles)")
    public ResponseEntity<CommunityImpactDTO> getCommunityImpact() {
        return ResponseEntity.ok(dashboardService.getCommunityImpact());
    }
}
