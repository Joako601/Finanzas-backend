package backend.external;

import backend.domain.gateway.AsistenteGateway;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Adaptador HTTP hacia la API de Gemini (`generateContent`). La llave viaja en la cabecera
 * `x-goog-api-key` (nunca en la URL, que puede quedar en logs) y solo en este cliente.
 */
@Component
public class GeminiClient implements AsistenteGateway {

    /** Un modelo de lenguaje tarda más que una API de datos: lectura de 15 s en vez de 8 s. */
    private static final Duration TIMEOUT_LECTURA = Duration.ofSeconds(15);

    private final RestClient restClient;
    private final String apiKey;
    private final String modelo;

    @Autowired
    public GeminiClient(
            RestClient.Builder restClientBuilder,
            @Value("${finanzas.external.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${finanzas.external.gemini.api-key:}") String apiKey,
            @Value("${finanzas.external.gemini.modelo:gemini-3.5-flash-lite}") String modelo) {
        this(restClientBuilder.clone().requestFactory(fabricaConTimeoutLargo()), baseUrl, apiKey, modelo, true);
    }

    /** Para pruebas: usa el builder tal cual (p. ej. enlazado a `MockRestServiceServer`). */
    GeminiClient(RestClient.Builder builder, String baseUrl, String apiKey, String modelo, boolean yaClonado) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.modelo = modelo == null ? "" : modelo.trim();
        RestClient.Builder b = (yaClonado ? builder : builder.clone()).baseUrl(baseUrl);
        if (!this.apiKey.isEmpty()) {
            b = b.defaultHeader("x-goog-api-key", this.apiKey);
        }
        this.restClient = b.build();
    }

    private static JdkClientHttpRequestFactory fabricaConTimeoutLargo() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(TIMEOUT_LECTURA);
        return factory;
    }

    @Override
    public boolean estaConfigurado() {
        return !apiKey.isEmpty() && !modelo.isEmpty();
    }

    @Override
    public String responder(String instrucciones, String pregunta) {
        Map<String, Object> cuerpo = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", instrucciones))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", pregunta)))),
                "generationConfig", Map.of("temperature", 0.2, "maxOutputTokens", 400));
        GeminiResponse respuesta = restClient.post()
                .uri("/models/{modelo}:generateContent", modelo)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .body(GeminiResponse.class);
        return extraerTexto(respuesta);
    }

    static String extraerTexto(GeminiResponse respuesta) {
        if (respuesta == null || respuesta.candidates() == null || respuesta.candidates().isEmpty()) {
            return "";
        }
        Candidato primero = respuesta.candidates().get(0);
        if (primero == null || primero.content() == null || primero.content().parts() == null) {
            return "";
        }
        // Los modelos con razonamiento pueden mandar partes `thought`; solo se devuelve la respuesta.
        return primero.content().parts().stream()
                .filter(Objects::nonNull)
                .filter(p -> !Boolean.TRUE.equals(p.thought()))
                .map(Parte::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining())
                .strip();
    }

    record GeminiResponse(List<Candidato> candidates) { }

    record Candidato(Contenido content) { }

    record Contenido(List<Parte> parts) { }

    record Parte(String text, Boolean thought) { }
}
