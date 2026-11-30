package backend.web;

import backend.domain.gateway.AsistenteGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AsistenteControllerTest {

    private static final String RUTA = "/api/v1/asistente";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AsistenteGateway gateway;

    @BeforeEach
    void configurado() {
        when(gateway.estaConfigurado()).thenReturn(true);
    }

    private static RequestPostProcessor usuario(String uid) {
        return jwt().jwt(j -> j.subject(uid)).authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static String cuerpo(String pregunta) {
        return "{\"pregunta\":\"" + pregunta + "\"}";
    }

    @Test
    void respondeConElCatalogoEnLasInstrucciones() throws Exception {
        when(gateway.responder(anyString(), anyString())).thenReturn("  El más barato es Nu, $0 anual.  ");

        mockMvc.perform(post(RUTA).with(usuario("uid-asis-ok"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("¿Cuál es la tarjeta más barata?")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respuesta").value("El más barato es Nu, $0 anual."));

        ArgumentCaptor<String> instrucciones = ArgumentCaptor.forClass(String.class);
        verify(gateway).responder(instrucciones.capture(), org.mockito.ArgumentMatchers.eq("¿Cuál es la tarjeta más barata?"));
        assertTrue(instrucciones.getValue().contains("BBVA Azul"));
        assertTrue(instrucciones.getValue().contains("costo $748 anual"));
    }

    @Test
    void sinTokenEs401() throws Exception {
        mockMvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(cuerpo("hola")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void preguntaVaciaOLargaEs400() throws Exception {
        mockMvc.perform(post(RUTA).with(usuario("uid-asis-400"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo("   ")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(RUTA).with(usuario("uid-asis-400"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo("a".repeat(301))))
                .andExpect(status().isBadRequest());
        verify(gateway, never()).responder(anyString(), anyString());
    }

    @Test
    void laPregunta21DeLaHoraEs429() throws Exception {
        when(gateway.responder(anyString(), anyString())).thenReturn("ok");
        for (int i = 0; i < 20; i++) {
            mockMvc.perform(post(RUTA).with(usuario("uid-asis-429"))
                            .contentType(MediaType.APPLICATION_JSON).content(cuerpo("pregunta " + i)))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post(RUTA).with(usuario("uid-asis-429"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo("una más")))
                .andExpect(status().isTooManyRequests());
        // Otro usuario no se ve afectado.
        mockMvc.perform(post(RUTA).with(usuario("uid-asis-otro"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo("hola")))
                .andExpect(status().isOk());
    }

    @Test
    void sinLlaveOGeminiCaidoEs503() throws Exception {
        when(gateway.estaConfigurado()).thenReturn(false);
        mockMvc.perform(post(RUTA).with(usuario("uid-asis-503"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo("hola")))
                .andExpect(status().isServiceUnavailable());

        when(gateway.estaConfigurado()).thenReturn(true);
        when(gateway.responder(anyString(), anyString())).thenThrow(new IllegalStateException("timeout"));
        mockMvc.perform(post(RUTA).with(usuario("uid-asis-503"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo("hola")))
                .andExpect(status().isServiceUnavailable());
    }
}
