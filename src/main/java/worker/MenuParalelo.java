package worker;

import util.Consola;
import util.Rutas;
import worker.Lanzador.ResultadoWorker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MenuParalelo {
    private final Lanzador lanzador = new Lanzador();

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            imprimirMenu();
            try {
                switch (Consola.leerEntero("Seleccione una opcion: ")) {
                    case 1 -> procesarCarpetaDatos();
                    case 2 -> procesarRutasManuales();
                    case 3 -> crearFicherosDemo();
                    case 0 -> volver = true;
                    default -> System.out.println("Opción no válida.");
                }
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        }
    }

    private void imprimirMenu() {
        System.out.println("""

                ===== PROCESAMIENTO PARALELO DE FICHEROS =====
                    [1] Procesar todos los ficheros de la carpeta 'datos'
                    [2] Indicar rutas de ficheros manualmente
                    [3] Generar ficheros de ejemplo en 'datos'
                    [0] Volver""");
    }

    private void procesarCarpetaDatos() throws IOException {
        Path carpetaDatos = Rutas.datos();
        List<Path> ficheros;
        try (var stream = Files.list(carpetaDatos)) {
            ficheros = stream.filter(Files::isRegularFile).sorted().toList();
        }
        if (ficheros.isEmpty()) {
            System.out.println("No hay ficheros en " + carpetaDatos + ". Usa la opción [3] para crear unos de prueba.");
            return;
        }
        ejecutarYMostrar(ficheros);
    }

    private void procesarRutasManuales() throws IOException {
        System.out.println("Escribe rutas de ficheros una a una (línea vacía para lanzar):");
        List<Path> ficheros = new ArrayList<>();
        while (true) {
            String entrada = Consola.leerTexto("  Fichero " + (ficheros.size() + 1) + ": ");
            if (entrada.isBlank()) break;
            ficheros.add(Path.of(entrada));
        }
        ejecutarYMostrar(ficheros);
    }

    private void crearFicherosDemo() throws IOException {
        Path carpetaDatos = Rutas.datos();
        escribirSiVacio(carpetaDatos.resolve("texto_prueba.txt"),
                "Primera linea de prueba\nSegunda linea con mas palabras\n\nUltima linea\n");
        escribirSiVacio(carpetaDatos.resolve("log_muestra.txt"),
                "INFO Inicio del sistema\nWARN Disco al 75%\nINFO Proceso finalizado\n");
        escribirSiVacio(carpetaDatos.resolve("notas.txt"),
                "Repasar procesos e hilos\nComprobar tuberias y flujos\n");
        System.out.println("Ficheros listos en: " + carpetaDatos);
    }

    private void escribirSiVacio(Path destino, String contenido) throws IOException {
        if (!Files.exists(destino) || Files.size(destino) == 0) {
            Files.writeString(destino, contenido, StandardCharsets.UTF_8);
        }
    }

    private void ejecutarYMostrar(List<Path> ficheros) throws IOException {
        long inicioTotal = System.nanoTime();
        List<ResultadoWorker> resultados = lanzador.procesarEnParalelo(ficheros);
        long totalMs = (System.nanoTime() - inicioTotal) / 1_000_000L;

        System.out.println("\n--- RESULTADOS DEL PROCESAMIENTO PARALELO ---");
        for (ResultadoWorker r : resultados) {
            System.out.printf("PID=%d | Exit=%d | %d ms | %s%n",
                    r.pid(), r.codigoSalida(), r.duracionMs(), r.salida());
        }
        System.out.println("Tiempo total de la tanda: " + totalMs + " ms");
    }
}