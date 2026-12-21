package cl.ufro.biblioteca;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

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
        List<ErrorCampo> errores = new ArrayList<>();
        if (cadena == null) {
            errores.add(new ErrorCampo("cadena", "La cadena debe contener exactamente 5 campos"));
            return new ResultadoValidacion(false, errores);
        }
        String[] campos = cadena.split(",", -1);
        if (campos.length != 5) {
            errores.add(new ErrorCampo("cadena", "La cadena debe contener exactamente 5 campos"));
            return new ResultadoValidacion(false, errores);
        }

        // codigo_libro
        if (!campos[0].matches("^[A-Z]{3}-\\d{4}$")) {
            errores.add(new ErrorCampo("codigo_libro", "Formato de código no válido"));
        } else if (!catalogo.existe(campos[0])) {
            errores.add(new ErrorCampo("codigo_libro", "Código no encontrado en el catálogo"));
        }

        // rut_usuario
        if (!campos[1].matches("^\\d{1,2}\\.\\d{3}\\.\\d{3}-[\\dK]$")) {
            errores.add(new ErrorCampo("rut_usuario", "Formato de RUT no válido"));
        } else {
            String numero = campos[1].substring(0, campos[1].indexOf('-')).replace(".", "");
            int suma = 0;
            int factor = 2;
            for (int i = numero.length() - 1; i >= 0; i--) {
                suma = suma + (numero.charAt(i) - '0') * factor;
                factor++;
                if (factor > 7) {
                    factor = 2;
                }
            }
            int resto = 11 - (suma % 11);
            String dv;
            if (resto == 11) {
                dv = "0";
            } else if (resto == 10) {
                dv = "K";
            } else {
                dv = String.valueOf(resto);
            }
            if (!campos[1].endsWith("-" + dv)) {
                errores.add(new ErrorCampo("rut_usuario", "Dígito verificador incorrecto"));
            }
        }

        // tipo_usuario
        boolean tipoValido = campos[2].equals("estudiante") || campos[2].equals("docente")
            || campos[2].equals("funcionario");
        if (!tipoValido) {
            errores.add(new ErrorCampo("tipo_usuario", "Tipo de usuario no válido"));
        }

        // fecha_prestamo
        LocalDate prestamo = null;
        try {
            prestamo = LocalDate.parse(campos[3],
                DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT));
        } catch (Exception e) {
            errores.add(new ErrorCampo("fecha_prestamo", "Formato de fecha no válido"));
        }
        if (prestamo != null && prestamo.isAfter(LocalDate.now(clock))) {
            errores.add(new ErrorCampo("fecha_prestamo", "La fecha de préstamo no puede ser posterior a la fecha actual"));
            prestamo = null;
        }

        // fecha_devolucion
        LocalDate devolucion = null;
        try {
            devolucion = LocalDate.parse(campos[4],
                DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT));
        } catch (Exception e) {
            errores.add(new ErrorCampo("fecha_devolucion", "Formato de fecha no válido"));
        }
        if (devolucion != null && prestamo != null) {
            if (!devolucion.isAfter(prestamo)) {
                errores.add(new ErrorCampo("fecha_devolucion", "La fecha de devolución debe ser posterior a la fecha de préstamo"));
            } else if (tipoValido) {
                long dias = ChronoUnit.DAYS.between(prestamo, devolucion);
                int maximo;
                if (campos[2].equals("estudiante")) {
                    maximo = 7;
                } else if (campos[2].equals("funcionario")) {
                    maximo = 10;
                } else {
                    maximo = 14;
                }
                if (dias > maximo) {
                    errores.add(new ErrorCampo("fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"));
                }
            }
        }

        return new ResultadoValidacion(true, errores);
    }
}
