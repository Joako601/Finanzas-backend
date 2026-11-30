package backend.web.controller;

import backend.domain.service.AsistenteService;
import backend.web.config.OpenApiConfig;
import backend.web.dto.PreguntaAsistenteRequest;
import backend.web.dto.RespuestaAsistenteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/asistente")
@Tag(name = "Asistente del catálogo", description = "Preguntas en lenguaje natural sobre el catálogo (Gemini)")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
public class AsistenteController {

    private final AsistenteService asistenteService;

    public AsistenteController(AsistenteService asistenteService) {
        this.asistenteService = asistenteService;
    }

    @PostMapping
    @Operation(summary = "Preguntar al asistente del catálogo",
            description = "Máximo 300 caracteres y 20 preguntas por hora por usuario.")
    public RespuestaAsistenteResponse preguntar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PreguntaAsistenteRequest request) {
        return new RespuestaAsistenteResponse(asistenteService.preguntar(jwt.getSubject(), request.pregunta()));
    }
}
