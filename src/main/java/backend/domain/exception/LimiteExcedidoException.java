package backend.domain.exception;

/** Se lanza cuando un usuario supera el número de peticiones permitidas en una ventana de tiempo. */
public class LimiteExcedidoException extends RuntimeException {

    public LimiteExcedidoException(String message) {
        super(message);
    }
}
