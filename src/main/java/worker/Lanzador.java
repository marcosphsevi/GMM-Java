package worker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Lanzador {

    public static final char[] VOCALES = {'A', 'E', 'I', 'O', 'U'};

    public record DetalleVocal(
            char vocal,
            Path ficheroResultado,
            Path ficheroErrores,
            int codigoSalida,
            String resumenResultado,
            boolean correcto) {}

    public record InformeEjecucion(
            Path ficheroEntrada,
            boolean concurrente,
            long duracionMs,
            List<DetalleVocal> detalles) {

        public boolean todoCorrecto() {
            return detalles.stream().allMatch(DetalleVocal::correcto);
        }
    }

    private record ProcesoLanzado(
            char vocal,
            Path ficheroResultado,
            Path ficheroErrores,
            Process proceso) {}

    public InformeEjecucion ejecutar(Path ficheroEntrada, Path carpetaSalida, boolean concurrente)
            throws IOException {
        if (ficheroEntrada == null || !Files.exists(ficheroEntrada) || !Files.isRegularFile(ficheroEntrada)) {
            throw new IOException("El fichero de entrada no existe: " + ficheroEntrada);
        }
        Files.createDirectories(carpetaSalida);

        long inicioNs = System.nanoTime();
        List<DetalleVocal> detalles = concurrente
                ? ejecutarConcurrente(ficheroEntrada, carpetaSalida)
                : ejecutarSecuencial(ficheroEntrada, carpetaSalida);
        long duracionMs = (System.nanoTime() - inicioNs) / 1_000_000L;

        return new InformeEjecucion(ficheroEntrada, concurrente, duracionMs, detalles);
    }

    private List<DetalleVocal> ejecutarSecuencial(Path ficheroEntrada, Path carpetaSalida) throws IOException {
        List<DetalleVocal> detalles = new ArrayList<>();
        for (char vocal : VOCALES) {
            ProcesoLanzado lanzado = iniciarProceso(ficheroEntrada, carpetaSalida, vocal);
            detalles.add(esperarYLeer(lanzado));
        }
        return detalles;
    }

    private List<DetalleVocal> ejecutarConcurrente(Path ficheroEntrada, Path carpetaSalida) throws IOException {
        List<ProcesoLanzado> lanzados = new ArrayList<>();
        try {
            for (char vocal : VOCALES) {
                lanzados.add(iniciarProceso(ficheroEntrada, carpetaSalida, vocal));
            }
            List<DetalleVocal> detalles = new ArrayList<>();
            for (ProcesoLanzado lanzado : lanzados) {
                detalles.add(esperarYLeer(lanzado));
            }
            return detalles;
        } finally {
            for (ProcesoLanzado lanzado : lanzados) {
                if (lanzado.proceso().isAlive()) {
                    lanzado.proceso().destroyForcibly();
                }
            }
        }
    }

    private ProcesoLanzado iniciarProceso(Path ficheroEntrada, Path carpetaSalida, char vocal) throws IOException {
        Path res = carpetaSalida.resolve("Resultado_" + vocal + ".txt");
        Path err = carpetaSalida.resolve("Errores_" + vocal + ".txt");
        Files.deleteIfExists(res);
        Files.deleteIfExists(err);

        String javaBin = ProcessHandle.current().info().command().orElse("java");
        String classpath = System.getProperty("java.class.path", "target/classes");

        List<String> comando = List.of(
                javaBin,
                "-cp",
                classpath,
                SalidaAuxiliar.class.getName(),
                ficheroEntrada.toAbsolutePath().toString(),
                String.valueOf(vocal),
                res.toAbsolutePath().toString(),
                err.toAbsolutePath().toString());

        Process proceso = new ProcessBuilder(comando)
                .inheritIO()
                .start();
        return new ProcesoLanzado(vocal, res, err, proceso);
    }

    private DetalleVocal esperarYLeer(ProcesoLanzado lanzado) throws IOException {
        int codigo;
        try {
            codigo = lanzado.proceso().waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            lanzado.proceso().destroyForcibly();
            throw new IOException("Espera interrumpida en la vocal " + lanzado.vocal(), e);
        }

        boolean ok = (codigo == 0) && Files.exists(lanzado.ficheroResultado());
        String resumen = ok
                ? Files.readString(lanzado.ficheroResultado(), StandardCharsets.UTF_8).replaceAll("\\R+", " | ").trim()
                : "Sin resultado (ver " + lanzado.ficheroErrores().getFileName() + ")";

        return new DetalleVocal(
                lanzado.vocal(),
                lanzado.ficheroResultado(),
                lanzado.ficheroErrores(),
                codigo,
                resumen,
                ok);
    }
}