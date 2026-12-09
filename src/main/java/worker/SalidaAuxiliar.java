package worker;

import worker.ProcesadorFichero.EstadisticasFichero;

import java.nio.file.Path;

/**
 * Proceso hijo auxiliar para analizar un fichero y devolver su resumen por stdout.
 * Argumento: <rutaFichero>
 */
public class SalidaAuxiliar {
    public static void main(String[] args) {
        if (args.length < 1 || args[0].isBlank()) {
            System.err.println("Uso: SalidaAuxiliar <rutaFichero>");
            System.exit(1);
        }

        Path ruta = Path.of(args[0]);
        try {
            EstadisticasFichero stats = new ProcesadorFichero().analizar(ruta);
            System.out.printf("Fichero=%s | Lineas=%d | NoVacias=%d | Palabras=%d | Caracteres=%d | Bytes=%d%n",
                    stats.fichero().getFileName(),
                    stats.lineas(),
                    stats.lineasNoVacias(),
                    stats.palabras(),
                    stats.caracteres(),
                    stats.tamanoBytes());
            System.exit(0);
        } catch (Exception e) {
            System.err.println("Error procesando " + ruta + ": " + e.getMessage());
            System.exit(2);
        }
    }
}