package backend.external;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Contrato de `generateContent`: llave en cabecera (no en URL) y solo el texto que no es razonamiento. */
class GeminiClientTest {

    @Test
    void mandaLlaveEnCabeceraYDevuelveSoloLaRespuesta() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(builder, "https://gemini.test/v1beta", "llave-secreta", "modelo-x", false);

        server.expect(requestTo("https://gemini.test/v1beta/models/modelo-x:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "llave-secreta"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"systemInstruction\"")))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"role":"model","parts":[
                          {"text":"pensando...","thought":true},
                          {"text":"La más barata es "},{"text":"Nu, $0."}]}}]}
                        """, MediaType.APPLICATION_JSON));

        assertEquals("La más barata es Nu, $0.", client.responder("reglas", "¿la más barata?"));
        server.verify();
    }

    @Test
    void sinCandidatosDevuelveVacioYSinLlaveNoEstaConfigurado() {
        assertEquals("", GeminiClient.extraerTexto(new GeminiClient.GeminiResponse(null)));
        assertFalse(new GeminiClient(RestClient.builder(), "https://gemini.test", " ", "m", false).estaConfigurado());
    }
}
