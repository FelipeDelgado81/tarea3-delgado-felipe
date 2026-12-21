package cl.ufro.biblioteca;

import java.util.List;

/**
 * Resultado de validar una cadena de préstamo.
 *
 * @param cantidadCamposValida si la cadena tenía exactamente 5 campos
 * @param errores errores encontrados, en el orden de los campos
 */
public record ResultadoValidacion(boolean cantidadCamposValida, List<ErrorCampo> errores) {

    public boolean esValido() {
        throw new UnsupportedOperationException("Pendiente de implementar");
    }
}
