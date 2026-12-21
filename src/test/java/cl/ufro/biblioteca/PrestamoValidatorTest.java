package cl.ufro.biblioteca;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class PrestamoValidatorTest {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 20);

    private PrestamoValidator validator;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(HOY.atStartOfDay(ZONA).toInstant(), ZONA);
        validator = new PrestamoValidator(new CatalogoLibros(), clock);
    }

    private static String cadena(String codigo, String rut, String tipo, String prestamo, String devolucion) {
        return String.join(",", codigo, rut, tipo, prestamo, devolucion);
    }

    private static String cadenaValidaCon(int campo, String valor) {
        String[] campos = {"INF-0001", "20.345.678-6", "estudiante", "2026-12-15", "2026-12-20"};
        campos[campo] = valor;
        return String.join(",", campos);
    }

    @Nested
    @DisplayName("Solicitud completa")
    class SolicitudCompleta {

        @ParameterizedTest
        @CsvSource({
            "INF-0001, 20.345.678-6, estudiante, 2026-12-15, 2026-12-20",
            "INF-0042, 12.345.678-5, docente, 2026-12-01, 2026-12-15",
            "MAT-0107, 10.000.013-K, funcionario, 2026-12-10, 2026-12-20",
            "FIS-0230, 11.111.111-1, estudiante, 2026-12-20, 2026-12-21",
            "HIS-0500, 9.876.543-3, docente, 2026-11-30, 2026-12-01"
        })
        @DisplayName("acepta solicitudes válidas")
        void aceptaSolicitudesValidas(String codigo, String rut, String tipo, String prestamo, String devolucion) {
            ResultadoValidacion resultado = validator.validar(cadena(codigo, rut, tipo, prestamo, devolucion));

            assertThat(resultado.esValido()).isTrue();
            assertThat(resultado.errores()).isEmpty();
        }

        @Test
        @DisplayName("informa todos los errores en el orden de la cadena")
        void informaErroresEnOrden() {
            ResultadoValidacion resultado = validator.validar("inf-1,123,alumno,20-12-2026,2026/12/25");

            assertThat(resultado.esValido()).isFalse();
            assertThat(resultado.errores()).containsExactly(
                new ErrorCampo("codigo_libro", "Formato de código no válido"),
                new ErrorCampo("rut_usuario", "Formato de RUT no válido"),
                new ErrorCampo("tipo_usuario", "Tipo de usuario no válido"),
                new ErrorCampo("fecha_prestamo", "Formato de fecha no válido"),
                new ErrorCampo("fecha_devolucion", "Formato de fecha no válido"));
        }
    }

    @Nested
    @DisplayName("Cantidad de campos")
    class CantidadDeCampos {

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {
            "",
            "INF-0001,20.345.678-6,estudiante,2026-12-15",
            "INF-0001,20.345.678-6,estudiante,2026-12-15,2026-12-20,extra",
            "INF-0001,20.345.678-6,estudiante,2026-12-15,2026-12-20,"
        })
        @DisplayName("rechaza cadenas que no tienen exactamente 5 campos")
        void rechazaCantidadIncorrecta(String cadena) {
            ResultadoValidacion resultado = validator.validar(cadena);

            assertThat(resultado.cantidadCamposValida()).isFalse();
            assertThat(resultado.esValido()).isFalse();
            assertThat(resultado.errores()).containsExactly(
                new ErrorCampo("cadena", "La cadena debe contener exactamente 5 campos"));
        }
    }

    @Nested
    @DisplayName("codigo_libro")
    class CodigoLibro {

        @ParameterizedTest
        @ValueSource(strings = {"inf-0001", "INF0001", "IN-0001", "INFO-0001", "INF-001", "INF-00011", "", " INF-0001"})
        @DisplayName("rechaza códigos con formato no válido")
        void rechazaFormato(String codigo) {
            assertThat(validator.validar(cadenaValidaCon(0, codigo)).errores())
                .containsExactly(new ErrorCampo("codigo_libro", "Formato de código no válido"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"ABC-1234", "INF-9999"})
        @DisplayName("rechaza códigos que no están en el catálogo")
        void rechazaCodigoInexistente(String codigo) {
            assertThat(validator.validar(cadenaValidaCon(0, codigo)).errores())
                .containsExactly(new ErrorCampo("codigo_libro", "Código no encontrado en el catálogo"));
        }
    }

    @Nested
    @DisplayName("rut_usuario")
    class RutUsuario {

        @ParameterizedTest
        @ValueSource(strings = {"20345678-6", "20.345.6786", "20.345.678-k", "123.345.678-6", "20.345.678-", "20 345 678-6", ""})
        @DisplayName("rechaza RUT con formato no válido")
        void rechazaFormato(String rut) {
            assertThat(validator.validar(cadenaValidaCon(1, rut)).errores())
                .containsExactly(new ErrorCampo("rut_usuario", "Formato de RUT no válido"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"20.345.678-5", "12.345.678-K", "10.000.013-0", "11.111.111-2"})
        @DisplayName("rechaza RUT con dígito verificador incorrecto")
        void rechazaDigitoVerificador(String rut) {
            assertThat(validator.validar(cadenaValidaCon(1, rut)).errores())
                .containsExactly(new ErrorCampo("rut_usuario", "Dígito verificador incorrecto"));
        }
    }

    @Nested
    @DisplayName("tipo_usuario")
    class TipoUsuario {

        @ParameterizedTest
        @ValueSource(strings = {"Estudiante", "DOCENTE", "alumno", "", " funcionario"})
        @DisplayName("rechaza tipos no permitidos")
        void rechazaTipo(String tipo) {
            assertThat(validator.validar(cadenaValidaCon(2, tipo)).errores())
                .containsExactly(new ErrorCampo("tipo_usuario", "Tipo de usuario no válido"));
        }
    }

    @Nested
    @DisplayName("fecha_prestamo")
    class FechaPrestamo {

        @ParameterizedTest
        @ValueSource(strings = {"2026/12/15", "15-12-2026", "2026-2-15", "2026-02-30", "2026-13-01", ""})
        @DisplayName("rechaza fechas con formato no válido")
        void rechazaFormato(String fecha) {
            assertThat(validator.validar(cadenaValidaCon(3, fecha)).errores())
                .containsExactly(new ErrorCampo("fecha_prestamo", "Formato de fecha no válido"));
        }

        @Test
        @DisplayName("rechaza fechas posteriores a hoy")
        void rechazaFechaFutura() {
            assertThat(validator.validar(cadenaValidaCon(3, "2026-12-21")).errores()).contains(
                new ErrorCampo("fecha_prestamo", "La fecha de préstamo no puede ser posterior a la fecha actual"));
        }
    }

    @Nested
    @DisplayName("fecha_devolucion")
    class FechaDevolucion {

        @ParameterizedTest
        @ValueSource(strings = {"2026/12/20", "2026-12-32", "2026-1-20", ""})
        @DisplayName("rechaza fechas con formato no válido")
        void rechazaFormato(String fecha) {
            assertThat(validator.validar(cadenaValidaCon(4, fecha)).errores())
                .containsExactly(new ErrorCampo("fecha_devolucion", "Formato de fecha no válido"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"2026-12-15", "2026-12-10"})
        @DisplayName("rechaza devoluciones que no son posteriores al préstamo")
        void rechazaDevolucionNoPosterior(String devolucion) {
            assertThat(validator.validar(cadenaValidaCon(4, devolucion)).errores()).containsExactly(
                new ErrorCampo("fecha_devolucion", "La fecha de devolución debe ser posterior a la fecha de préstamo"));
        }

        @ParameterizedTest
        @CsvSource({
            "estudiante, 2026-12-01, 2026-12-08",
            "funcionario, 2026-12-01, 2026-12-11",
            "docente, 2026-12-01, 2026-12-15"
        })
        @DisplayName("acepta el plazo máximo de cada tipo de usuario")
        void aceptaPlazoMaximo(String tipo, String prestamo, String devolucion) {
            assertThat(validator.validar(cadena("INF-0001", "20.345.678-6", tipo, prestamo, devolucion)).esValido())
                .isTrue();
        }

        @ParameterizedTest
        @CsvSource({
            "estudiante, 2026-12-01, 2026-12-09",
            "funcionario, 2026-12-01, 2026-12-12",
            "docente, 2026-12-01, 2026-12-16"
        })
        @DisplayName("rechaza plazos mayores al máximo del tipo de usuario")
        void rechazaPlazoExcedido(String tipo, String prestamo, String devolucion) {
            assertThat(validator.validar(cadena("INF-0001", "20.345.678-6", tipo, prestamo, devolucion)).errores())
                .containsExactly(new ErrorCampo("fecha_devolucion",
                    "El plazo excede el máximo permitido para el tipo de usuario"));
        }

        @Test
        @DisplayName("no compara con el préstamo si este tiene formato no válido")
        void noComparaSiPrestamoInvalido() {
            List<ErrorCampo> errores = validator.validar(cadenaValidaCon(3, "2026/12/15")).errores();

            assertThat(errores).isNotEmpty().extracting(ErrorCampo::campo).doesNotContain("fecha_devolucion");
        }

        @Test
        @DisplayName("no revisa el plazo si el tipo de usuario no es válido")
        void noRevisaPlazoSiTipoInvalido() {
            List<ErrorCampo> errores = validator.validar(
                cadena("INF-0001", "20.345.678-6", "alumno", "2026-11-01", "2026-12-20")).errores();

            assertThat(errores).containsExactly(new ErrorCampo("tipo_usuario", "Tipo de usuario no válido"));
        }

        @Test
        @DisplayName("solo valida el formato de la devolución si el tipo de usuario no es válido")
        void soloValidaFormatoSiTipoInvalido() {
            List<ErrorCampo> errores = validator.validar(
                cadena("INF-0042", "20.345.678-6", "alumno", "2026-11-10", "2026-11-05")).errores();

            assertThat(errores).containsExactly(new ErrorCampo("tipo_usuario", "Tipo de usuario no válido"));
        }
    }
}
