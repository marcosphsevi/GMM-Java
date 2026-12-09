package worker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ProcesadorFichero {

    public record EstadisticasFichero(
            Path fichero,
            long lineas,
            long lineasNoVacias,
            long palabras,
            long caracteres,
            long tamanoBytes) {}

    public EstadisticasFichero analizar(Path ruta) throws IOException {
        if (ruta == null || !Files.exists(ruta) || !Files.isRegularFile(ruta)) {
            throw new IOException("El fichero no existe o no es un archivo regular: " + ruta);
        }

        List<String> lineas = Files.readAllLines(ruta, StandardCharsets.UTF_8);
        long totalLineas = lineas.size();
        long noVacias = 0;
        long palabras = 0;
        long caracteres = 0;

        for (String linea : lineas) {
            caracteres += linea.length();
            if (!linea.isBlank()) {
                noVacias++;
                String[] tokens = linea.trim().split("\\s+");
                palabras += tokens.length;
            }
        }

        long bytes = Files.size(ruta);
        return new EstadisticasFichero(ruta, totalLineas, noVacias, palabras, caracteres, bytes);
    }
}