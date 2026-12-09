package worker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ProcesadorFichero {

    public long contarVocal(Path fichero, char vocal) throws IOException {
        if (fichero == null || !Files.exists(fichero) || !Files.isRegularFile(fichero)) {
            throw new IOException("El fichero no existe o no es un archivo regular: " + fichero);
        }

        char objetivoMin = Character.toLowerCase(vocal);
        char objetivoMay = Character.toUpperCase(vocal);
        String contenido = Files.readString(fichero, StandardCharsets.UTF_8);

        long contador = 0;
        for (int i = 0; i < contenido.length(); i++) {
            char c = contenido.charAt(i);
            if (c == objetivoMin || c == objetivoMay) {
                contador++;
            }
        }
        return contador;
    }
}