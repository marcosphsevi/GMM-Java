package worker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Proceso hijo del Módulo 05.
 * Argumentos: <rutaFichero> <vocal> <ficheroResultado> <ficheroErrores>
 */
public class SalidaAuxiliar {
    public static void main(String[] args) {
        if (args.length < 4) {
            System.err.println("Uso: SalidaAuxiliar <rutaFichero> <vocal> <ficheroResultado> <ficheroErrores>");
            System.exit(1);
        }

        Path rutaEntrada = Path.of(args[0]);
        char vocal = Character.toUpperCase(args[1].charAt(0));
        Path ficheroResultado = Path.of(args[2]);
        Path ficheroErrores = Path.of(args[3]);

        try {
            long total = new ProcesadorFichero().contarVocal(rutaEntrada, vocal);
            asegurarPadre(ficheroResultado);
            String textoResultado = "Fichero: " + rutaEntrada.getFileName()
                    + System.lineSeparator()
                    + "Vocal: " + vocal
                    + System.lineSeparator()
                    + "Apariciones: " + total
                    + System.lineSeparator();
            Files.writeString(ficheroResultado, textoResultado, StandardCharsets.UTF_8);
            System.exit(0);
        } catch (Exception e) {
            try {
                asegurarPadre(ficheroErrores);
                String textoError = "[" + LocalDateTime.now() + "] Vocal " + vocal
                        + " | Error: " + e.getMessage() + System.lineSeparator();
                Files.writeString(ficheroErrores, textoError, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
            }
            System.err.println("Error en vocal " + vocal + ": " + e.getMessage());
            System.exit(2);
        }
    }

    private static void asegurarPadre(Path ruta) throws IOException {
        Path padre = ruta.getParent();
        if (padre != null) {
            Files.createDirectories(padre);
        }
    }
}