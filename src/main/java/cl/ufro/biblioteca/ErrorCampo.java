package cl.ufro.biblioteca;

/**
 * Error de validación asociado a un campo de la solicitud.
 */
public record ErrorCampo(String campo, String mensaje) {
}
