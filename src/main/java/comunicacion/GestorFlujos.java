package comunicacion;

import entorno.InfoSistema;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Collectors;

/**
 * Mecanismos de entrada/salida de procesos hijo (módulo 4):
 * captura separada, captura combinada, volcado a ficheros y herencia de consola.
 */
public class GestorFlujos {

    /** Resultado de una ejecución con los flujos capturados. */
    public record Captura(String salida, String errores, int codigoSalida) {}

    // Los comandos del sistema escriben en la codificación nativa
    private static final Charset CODIFICACION =
            Charset.forName(System.getProperty("native.encoding", Charset.defaultCharset().name()));
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ---------------- Comandos de demostración ----------------

    /** Comando que solo escribe en la salida estándar. */
    public static List<String> comandoSoloSalida() {
        return segunSistema(
                List.of("cmd.exe", "/c", "echo Hola desde el proceso hijo"),
                List.of("sh", "-c", "echo 'Hola desde el proceso hijo'"));
    }

    /** error controlado. Escribe en stdout y en stderr, intercalando. */
    public static List<String> comandoConError() {
        return segunSistema(
                List.of("cmd.exe", "/c", "echo linea normal 1 & echo ERROR controlado 1>&2 & echo linea normal 2"),
                List.of("sh", "-c", "echo 'linea normal 1'; echo 'ERROR controlado' >&2; echo 'linea normal 2'"));
    }

    private static List<String> segunSistema(List<String> windows, List<String> linux) {
        return switch (new InfoSistema().detectarSistema()) {
            case WINDOWS -> windows;
            case LINUX -> linux;
            case OTRO -> throw new UnsupportedOperationException(
                    "Sistema no soportado para los comandos de demostración.");
        };
    }

    // ---------------- captura separada ----------------

    /**
     * Captura stdout (getInputStream) y stderr (getErrorStream) por separado.
     * El error se lee en otro hilo: si se leyeran uno tras otro, un hijo que llenase
     * la tubería de errores se bloquearía.
     */
    public Captura capturarSeparado(List<String> comando, Path directorio) throws IOException {
        Process proceso = crear(comando, directorio, false).start();
        proceso.getOutputStream().close(); // el hijo no espera datos

        CompletableFuture<String> errores =
                CompletableFuture.supplyAsync(() -> leerSinExcepcion(proceso.getErrorStream()));
        String salida = leer(proceso.getInputStream());
        int codigo = esperar(proceso);
        try {
            return new Captura(salida, errores.join(), codigo);
        } catch (CompletionException e) {
            throw new IOException("Error al leer el flujo de errores", e.getCause());
        }
    }

    // ---------------- flujos combinados ----------------

    /** Con redirectErrorStream(true), stderr viaja por el mismo flujo que stdout. */
    public Captura capturarCombinado(List<String> comando, Path directorio) throws IOException {
        Process proceso = crear(comando, directorio, true).start();
        proceso.getOutputStream().close();
        String salida = leer(proceso.getInputStream());
        int codigo = esperar(proceso);
        return new Captura(salida, "", codigo); // getErrorStream() está vacío
    }

    // ---------------- registro en ficheros ----------------


    //Guarda la salida y los errores en ficheros distintos.

    public Captura guardarEnFicheros(List<String> comando, Path directorio,
                                     Path ficheroSalida, Path ficheroErrores, boolean anexar) throws IOException {
        Captura captura = capturarSeparado(comando, directorio);
        String cabecera = "=== " + LocalDateTime.now().format(FECHA) + " | " + String.join(" ", comando)
                + System.lineSeparator();
        escribir(ficheroSalida, cabecera + captura.salida(), anexar);
        escribir(ficheroErrores, cabecera + captura.errores(), anexar);
        return captura;
    }

    private static void escribir(Path fichero, String texto, boolean anexar) throws IOException {
        OpenOption[] opciones = anexar
                ? new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.APPEND}
                : new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE};
        try (BufferedWriter escritor = Files.newBufferedWriter(fichero, StandardCharsets.UTF_8, opciones)) {
            escritor.write(texto);
            escritor.newLine();
        }
    }

    // ---------------- herencia de consola ----------------

    /** El hijo usa directamente la consola del padre; el padre no captura nada. */
    public int heredarConsola(List<String> comando, Path directorio) throws IOException {
        validar(comando);
        Process proceso = new ProcessBuilder(comando)
                .directory(directorio.toFile())
                .inheritIO()
                .start();
        return esperar(proceso);
    }

    // ---------------- Utilidades ----------------

    private static ProcessBuilder crear(List<String> comando, Path directorio, boolean combinar) {
        validar(comando);
        ProcessBuilder pb = new ProcessBuilder(comando);
        if (directorio != null) pb.directory(directorio.toFile());
        return pb.redirectErrorStream(combinar);
    }

    private static void validar(List<String> comando) {
        if (comando == null || comando.isEmpty()) {
            throw new IllegalArgumentException("El comando no puede estar vacío.");
        }
    }

    private static String leer(InputStream flujo) throws IOException {
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(flujo, CODIFICACION))) {
            return lector.lines().collect(Collectors.joining(System.lineSeparator()));
        }
    }

    private static String leerSinExcepcion(InputStream flujo) {
        try {
            return leer(flujo);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static int esperar(Process proceso) throws IOException {
        try {
            return proceso.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            proceso.destroyForcibly();
            throw new IOException("Espera interrumpida", e);
        }
    }
}