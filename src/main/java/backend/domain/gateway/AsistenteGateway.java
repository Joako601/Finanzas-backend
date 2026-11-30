package backend.domain.gateway;

/** Puerto hacia el modelo de lenguaje que responde preguntas sobre el catálogo (Gemini, llave en `GEMINI_API_KEY`). */
public interface AsistenteGateway {

    boolean estaConfigurado();

    /** Devuelve el texto de la respuesta, o vacío si el modelo no entregó nada utilizable. */
    String responder(String instrucciones, String pregunta);
}
