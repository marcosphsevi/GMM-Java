package worker;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Lanzador {

    public record ResultadoWorker(
            Path fichero,
            long pid,
            int codigoSalida,
            String salida,
            long duracionMs) {}

    private record ProcesoActivo(Path fichero, Process proceso, long inicioNanos) {}

    public List<ResultadoWorker> procesarEnParalelo(List<Path> ficheros) throws IOException {
        if (ficheros == null || ficheros.isEmpty()) {
            throw new IllegalArgumentException("Debes indicar al menos un fichero.");
        }

        String javaBin = ProcessHandle.current().info().command().orElse("java");
        String classpath = System.getProperty("java.class.path", "target/classes");

        List<ProcesoActivo> activos = new ArrayList<>();
        try {
            for (Path fichero : ficheros) {
                List<String> comando = List.of(
                        javaBin,
                        "-cp",
                        classpath,
                        SalidaAuxiliar.class.getName(),
                        fichero.toAbsolutePath().toString());

                long inicio = System.nanoTime();
                Process proceso = new ProcessBuilder(comando)
                        .redirectErrorStream(true)
                        .start();
                proceso.getOutputStream().close();
                activos.add(new ProcesoActivo(fichero, proceso, inicio));
            }

            List<ResultadoWorker> resultados = new ArrayList<>();
            for (ProcesoActivo item : activos) {
                Process p = item.proceso();
                String salida = leerSalida(p);
                int codigo = esperarProceso(p);
                long duracionMs = (System.nanoTime() - item.inicioNanos()) / 1_000_000L;
                resultados.add(new ResultadoWorker(item.fichero(), p.pid(), codigo, salida, duracionMs));
            }
            return resultados;
        } finally {
            for (ProcesoActivo item : activos) {
                if (item.proceso().isAlive()) {
                    item.proceso().destroyForcibly();
                }
            }
        }
    }

    private String leerSalida(Process proceso) throws IOException {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8))) {
            return br.lines().collect(Collectors.joining(System.lineSeparator()));
        }
    }

    private int esperarProceso(Process proceso) throws IOException {
        try {
            return proceso.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            proceso.destroyForcibly();
            throw new IOException("Espera interrumpida durante el procesamiento paralelo", e);
        }
    }
}