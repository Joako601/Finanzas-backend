package backend.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Pregunta en lenguaje natural sobre el catálogo. */
public record PreguntaAsistenteRequest(
        @NotBlank(message = "Escribe una pregunta.")
        @Size(max = 300, message = "La pregunta no puede pasar de 300 caracteres.")
        String pregunta) {
}
