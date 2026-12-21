package cl.ufro.biblioteca;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Catálogo de libros de la biblioteca, cargado desde {@code libros.csv}.
 */
@Component
public class CatalogoLibros {

    private final List<String> codigos = new ArrayList<>();

    public CatalogoLibros() {
        try {
            BufferedReader lector = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/libros.csv"), StandardCharsets.UTF_8));
            lector.readLine(); // salta la cabecera
            String linea;
            while ((linea = lector.readLine()) != null) {
                if (!linea.isBlank()) {
                    codigos.add(linea.split(",")[0].trim());
                }
            }
            lector.close();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo leer el catálogo", e);
        }
    }

    public boolean existe(String codigo) {
        return codigos.contains(codigo);
    }
}
