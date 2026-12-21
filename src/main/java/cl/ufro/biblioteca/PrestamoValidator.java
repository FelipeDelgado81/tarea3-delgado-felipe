package cl.ufro.biblioteca;

import java.time.Clock;

import org.springframework.stereotype.Service;

/**
 * Valida las cadenas de solicitud de préstamo con el formato
 * {@code codigo,rut,tipo,fecha_prestamo,fecha_devolucion}.
 */
@Service
public class PrestamoValidator {

    private final CatalogoLibros catalogo;
    private final Clock clock;

    public PrestamoValidator(CatalogoLibros catalogo, Clock clock) {
        this.catalogo = catalogo;
        this.clock = clock;
    }

    public ResultadoValidacion validar(String cadena) {
        throw new UnsupportedOperationException("Pendiente de implementar");
    }
}
