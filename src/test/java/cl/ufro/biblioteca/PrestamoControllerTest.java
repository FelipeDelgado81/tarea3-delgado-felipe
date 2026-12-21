package cl.ufro.biblioteca;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PrestamoControllerTest {

    private static final String TIMESTAMP_ISO = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z";

    @LocalServerPort
    private int puerto;

    @Autowired
    private ObjectMapper mapper;

    private final HttpClient cliente = HttpClient.newHttpClient();

    private HttpResponse<String> post(String cuerpo) throws IOException, InterruptedException {
        HttpRequest peticion = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + puerto + "/api/prestamos/validar"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
            .build();
        return cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postCadena(String cadena) throws IOException, InterruptedException {
        return post(mapper.writeValueAsString(new SolicitudPrestamo(cadena)));
    }

    @Test
    @DisplayName("responde 200 con valido=true para una solicitud válida")
    void solicitudValida() throws Exception {
        HttpResponse<String> respuesta = postCadena("INF-0001,20.345.678-6,estudiante,2026-12-15,2026-12-20");
        JsonNode json = mapper.readTree(respuesta.body());

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(json.get("valido").asBoolean()).isTrue();
        assertThat(json.get("mensaje").asString()).isEqualTo("Préstamo validado correctamente");
        assertThat(json.has("errores")).isFalse();
        assertThat(json.get("timestamp").asString()).matches(TIMESTAMP_ISO);
    }

    @Test
    @DisplayName("responde 200 con la lista de errores para una solicitud inválida")
    void solicitudInvalida() throws Exception {
        HttpResponse<String> respuesta = postCadena("INF-0001,20.345.678-5,alumno,2026-12-15,2026-12-20");
        JsonNode json = mapper.readTree(respuesta.body());

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(json.get("valido").asBoolean()).isFalse();
        assertThat(json.has("mensaje")).isFalse();
        assertThat(json.get("errores")).hasSize(2);
        assertThat(json.get("errores").get(0).get("campo").asString()).isEqualTo("rut_usuario");
        assertThat(json.get("errores").get(0).get("mensaje").asString()).isEqualTo("Dígito verificador incorrecto");
        assertThat(json.get("errores").get(1).get("campo").asString()).isEqualTo("tipo_usuario");
        assertThat(json.get("timestamp").asString()).matches(TIMESTAMP_ISO);
    }

    @Test
    @DisplayName("responde 400 si la cadena no tiene 5 campos")
    void cantidadDeCamposIncorrecta() throws Exception {
        HttpResponse<String> respuesta = postCadena("INF-0001,20.345.678-6,estudiante");
        JsonNode json = mapper.readTree(respuesta.body());

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json.get("valido").asBoolean()).isFalse();
        assertThat(json.get("errores").get(0).get("campo").asString()).isEqualTo("cadena");
        assertThat(json.get("errores").get(0).get("mensaje").asString())
            .isEqualTo("La cadena debe contener exactamente 5 campos");
    }

    @Test
    @DisplayName("responde 400 si el cuerpo no trae la cadena")
    void cuerpoSinCadena() throws Exception {
        HttpResponse<String> respuesta = post("{}");
        JsonNode json = mapper.readTree(respuesta.body());

        assertThat(respuesta.statusCode()).isEqualTo(400);
        assertThat(json.get("errores").get(0).get("campo").asString()).isEqualTo("cadena");
    }
}
