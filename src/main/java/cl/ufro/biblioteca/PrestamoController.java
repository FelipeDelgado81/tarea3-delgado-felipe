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

    private static final String MENSAJE_VALIDO = "Préstamo validado correctamente";

    private final PrestamoValidator validator;
    private final Clock clock;

    public PrestamoController(PrestamoValidator validator, Clock clock) {
        this.validator = validator;
        this.clock = clock;
    }

    @PostMapping("/validar")
    public ResponseEntity<RespuestaValidacion> validar(@RequestBody SolicitudPrestamo solicitud) {
        ResultadoValidacion resultado = validator.validar(solicitud.cadena());
        String timestamp = timestampActual();

        if (resultado.esValido()) {
            return ResponseEntity.ok(new RespuestaValidacion(true, MENSAJE_VALIDO, null, timestamp));
        }
        RespuestaValidacion respuesta = new RespuestaValidacion(false, null, resultado.errores(), timestamp);
        HttpStatus estado = resultado.cantidadCamposValida() ? HttpStatus.OK : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(estado).body(respuesta);
    }

    private String timestampActual() {
        return Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
