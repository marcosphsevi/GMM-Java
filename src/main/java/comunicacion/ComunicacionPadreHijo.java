package comunicacion;

import worker.EcoLector;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Comunicación bidireccional con EcoLector. */
public class ComunicacionPadreHijo {

    public record Intercambio(String enviado, String respuesta) {}
    public record Resultado(List<Intercambio> intercambios, String despedida, int codigoSalida) {}

    private static final long ESPERA_FINAL_SEGUNDOS = 5;

    /**
     * Envía cada mensaje al hijo y lee su respuesta (una línea por mensaje).
     */
    public Resultado conversar(List<String> mensajes, boolean enviarOrdenFin) throws IOException {
        if (mensajes == null || mensajes.isEmpty()) {
            throw new IllegalArgumentException("Debe haber al menos un mensaje.");
        }
        for (String m : mensajes) {
            if (m.trim().equalsIgnoreCase(EcoLector.ORDEN_FIN)) {
                throw new IllegalArgumentException(
                        "'" + EcoLector.ORDEN_FIN + "' es la orden de finalización, no se puede enviar como dato.");
            }
        }

        // Misma JVM y mismo classpath que el padre: no depende de rutas del equipo
        String java = ProcessHandle.current().info().command().orElse("java");
        String classpath = System.getProperty("java.class.path");
        List<String> comando = List.of(java, "-cp", classpath, EcoLector.class.getName());

        Process proceso = new ProcessBuilder(comando)
                .redirectError(ProcessBuilder.Redirect.INHERIT) // los errores del hijo salen por nuestra consola
                .start();
        try {
            List<Intercambio> intercambios = new ArrayList<>();
            String despedida;
            try (PrintWriter escritor = new PrintWriter(
                    new OutputStreamWriter(proceso.getOutputStream(), StandardCharsets.UTF_8), true);
                 BufferedReader lector = new BufferedReader(
                         new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8))) {

                for (String mensaje : mensajes) {
                    escritor.println(mensaje);
                    String respuesta = lector.readLine();
                    if (respuesta == null) {
                        throw new IOException("El hijo cerró la comunicación antes de tiempo.");
                    }
                    intercambios.add(new Intercambio(mensaje, respuesta));
                }
                if (enviarOrdenFin) {
                    escritor.println(EcoLector.ORDEN_FIN);
                } else {
                    escritor.close(); // cerrar getOutputStream() = fin de entrada para el hijo
                }
                despedida = lector.readLine();
            }
            return new Resultado(intercambios, despedida, esperarFin(proceso));
        } finally {
            if (proceso.isAlive()) proceso.destroyForcibly(); // no dejar hijos huérfanos
        }
    }

    private static int esperarFin(Process proceso) throws IOException {
        try {
            if (!proceso.waitFor(ESPERA_FINAL_SEGUNDOS, TimeUnit.SECONDS)) {
                throw new IOException("El hijo no terminó en " + ESPERA_FINAL_SEGUNDOS + " s.");
            }
            return proceso.exitValue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Espera interrumpida", e);
        }
    }
}