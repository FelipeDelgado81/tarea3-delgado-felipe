package cl.ufro.biblioteca;

import java.time.Clock;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint REST para validar solicitudes de préstamo.
 */
@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private final PrestamoValidator validator;
    private final Clock clock;

    public PrestamoController(PrestamoValidator validator, Clock clock) {
        this.validator = validator;
        this.clock = clock;
    }

    @PostMapping("/validar")
    public ResponseEntity<RespuestaValidacion> validar(@RequestBody SolicitudPrestamo solicitud) {
        throw new UnsupportedOperationException("Pendiente de implementar");
    }
}
