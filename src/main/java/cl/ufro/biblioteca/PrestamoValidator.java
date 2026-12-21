package cl.ufro.biblioteca;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

/**
 * Valida las cadenas de solicitud de préstamo con el formato
 * {@code codigo,rut,tipo,fecha_prestamo,fecha_devolucion}.
 */
@Service
public class PrestamoValidator {

    private static final String CAMPO_CADENA = "cadena";
    private static final String CAMPO_CODIGO = "codigo_libro";
    private static final String CAMPO_RUT = "rut_usuario";
    private static final String CAMPO_TIPO = "tipo_usuario";
    private static final String CAMPO_PRESTAMO = "fecha_prestamo";
    private static final String CAMPO_DEVOLUCION = "fecha_devolucion";

    private static final String MSG_CANTIDAD_CAMPOS = "La cadena debe contener exactamente 5 campos";
    private static final String MSG_FORMATO_CODIGO = "Formato de código no válido";
    private static final String MSG_CODIGO_NO_ENCONTRADO = "Código no encontrado en el catálogo";
    private static final String MSG_FORMATO_RUT = "Formato de RUT no válido";
    private static final String MSG_DIGITO_VERIFICADOR = "Dígito verificador incorrecto";
    private static final String MSG_TIPO = "Tipo de usuario no válido";
    private static final String MSG_FORMATO_FECHA = "Formato de fecha no válido";
    private static final String MSG_PRESTAMO_FUTURO = "La fecha de préstamo no puede ser posterior a la fecha actual";
    private static final String MSG_DEVOLUCION_NO_POSTERIOR =
        "La fecha de devolución debe ser posterior a la fecha de préstamo";
    private static final String MSG_PLAZO_EXCEDIDO = "El plazo excede el máximo permitido para el tipo de usuario";

    private static final int CANTIDAD_CAMPOS = 5;
    private static final Pattern FORMATO_CODIGO = Pattern.compile("^[A-Z]{3}-\\d{4}$");
    private static final Pattern FORMATO_RUT = Pattern.compile("^\\d{1,2}\\.\\d{3}\\.\\d{3}-[\\dK]$");
    private static final DateTimeFormatter FORMATO_FECHA =
        DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final Map<String, Integer> PLAZO_MAXIMO_DIAS =
        Map.of("estudiante", 7, "funcionario", 10, "docente", 14);

    private final CatalogoLibros catalogo;
    private final Clock clock;

    public PrestamoValidator(CatalogoLibros catalogo, Clock clock) {
        this.catalogo = catalogo;
        this.clock = clock;
    }

    public ResultadoValidacion validar(String cadena) {
        String[] campos = cadena == null ? new String[0] : cadena.split(",", -1);
        if (campos.length != CANTIDAD_CAMPOS) {
            return new ResultadoValidacion(false, List.of(new ErrorCampo(CAMPO_CADENA, MSG_CANTIDAD_CAMPOS)));
        }

        List<ErrorCampo> errores = new ArrayList<>();
        validarCodigo(campos[0], errores);
        validarRut(campos[1], errores);
        boolean tipoValido = validarTipo(campos[2], errores);
        LocalDate prestamo = validarFechaPrestamo(campos[3], errores);
        validarFechaDevolucion(campos[4], prestamo, tipoValido ? campos[2] : null, errores);
        return new ResultadoValidacion(true, errores);
    }

    private void validarCodigo(String codigo, List<ErrorCampo> errores) {
        if (!FORMATO_CODIGO.matcher(codigo).matches()) {
            errores.add(new ErrorCampo(CAMPO_CODIGO, MSG_FORMATO_CODIGO));
        } else if (!catalogo.existe(codigo)) {
            errores.add(new ErrorCampo(CAMPO_CODIGO, MSG_CODIGO_NO_ENCONTRADO));
        }
    }

    private void validarRut(String rut, List<ErrorCampo> errores) {
        if (!FORMATO_RUT.matcher(rut).matches()) {
            errores.add(new ErrorCampo(CAMPO_RUT, MSG_FORMATO_RUT));
            return;
        }
        String numero = rut.substring(0, rut.indexOf('-')).replace(".", "");
        char digitoVerificador = rut.charAt(rut.length() - 1);
        if (calcularDigitoVerificador(numero) != digitoVerificador) {
            errores.add(new ErrorCampo(CAMPO_RUT, MSG_DIGITO_VERIFICADOR));
        }
    }

    /** Calcula el dígito verificador de un RUT con el algoritmo módulo 11. */
    static char calcularDigitoVerificador(String numero) {
        int suma = 0;
        int factor = 2;
        for (int i = numero.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(numero.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) {
            return '0';
        }
        if (resto == 10) {
            return 'K';
        }
        return Character.forDigit(resto, 10);
    }

    private boolean validarTipo(String tipo, List<ErrorCampo> errores) {
        boolean valido = PLAZO_MAXIMO_DIAS.containsKey(tipo);
        if (!valido) {
            errores.add(new ErrorCampo(CAMPO_TIPO, MSG_TIPO));
        }
        return valido;
    }

    /** Devuelve la fecha de préstamo si es válida, o {@code null} si no lo es. */
    private LocalDate validarFechaPrestamo(String texto, List<ErrorCampo> errores) {
        LocalDate prestamo = leerFecha(texto);
        if (prestamo == null) {
            errores.add(new ErrorCampo(CAMPO_PRESTAMO, MSG_FORMATO_FECHA));
            return null;
        }
        if (prestamo.isAfter(LocalDate.now(clock))) {
            errores.add(new ErrorCampo(CAMPO_PRESTAMO, MSG_PRESTAMO_FUTURO));
            return null;
        }
        return prestamo;
    }

    private void validarFechaDevolucion(String texto, LocalDate prestamo, String tipo, List<ErrorCampo> errores) {
        LocalDate devolucion = leerFecha(texto);
        if (devolucion == null) {
            errores.add(new ErrorCampo(CAMPO_DEVOLUCION, MSG_FORMATO_FECHA));
            return;
        }
        if (prestamo == null) {
            return;
        }
        if (!devolucion.isAfter(prestamo)) {
            errores.add(new ErrorCampo(CAMPO_DEVOLUCION, MSG_DEVOLUCION_NO_POSTERIOR));
            return;
        }
        if (tipo == null) {
            return;
        }
        if (ChronoUnit.DAYS.between(prestamo, devolucion) > PLAZO_MAXIMO_DIAS.get(tipo)) {
            errores.add(new ErrorCampo(CAMPO_DEVOLUCION, MSG_PLAZO_EXCEDIDO));
        }
    }

    private static LocalDate leerFecha(String texto) {
        try {
            return LocalDate.parse(texto, FORMATO_FECHA);
        } catch (Exception e) {
            return null;
        }
    }
}
