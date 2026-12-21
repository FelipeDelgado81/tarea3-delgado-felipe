package cl.ufro.biblioteca;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Respuesta del endpoint de validación.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RespuestaValidacion(Boolean valido, String mensaje, List<ErrorCampo> errores, String timestamp) {
}
