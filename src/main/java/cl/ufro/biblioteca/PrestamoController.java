package cl.ufro.biblioteca;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.http.HttpStatus;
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
        ResultadoValidacion resultado = validator.validar(solicitud.cadena());
        if (!resultado.cantidadCamposValida()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new RespuestaValidacion(false, null,
                resultado.errores(), Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString()));
        }
        if (resultado.esValido()) {
            return ResponseEntity.ok(new RespuestaValidacion(true, "Préstamo validado correctamente", null,
                Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString()));
        }
        return ResponseEntity.ok(new RespuestaValidacion(false, null, resultado.errores(),
            Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString()));
    }
}
