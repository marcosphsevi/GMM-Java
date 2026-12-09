package worker;

import util.Consola;
import util.Rutas;
import worker.Lanzador.DetalleVocal;
import worker.Lanzador.InformeEjecucion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class MenuParalelo {
    private final Lanzador lanzador = new Lanzador();

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            imprimirMenu();
            try {
                switch (Consola.leerEntero("Seleccione una opcion: ")) {
                    case 1 -> ejecutarModo(false);
                    case 2 -> ejecutarModo(true);
                    case 3 -> compararModos();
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

                ===== PROCESAMIENTO PARALELO DE FICHEROS (5 VOCALES) =====
                    [1] Ejecutar en modo SECUENCIAL
                    [2] Ejecutar en modo CONCURRENTE
                    [3] Comparar ejecución SECUENCIAL vs CONCURRENTE
                    [0] Volver""");
    }

    private Path pedirFicheroEntrada() throws IOException {
        Path defecto = Rutas.datos().resolve("texto_prueba.txt");
        String entrada = Consola.leerTexto("Ruta del fichero [vacío = " + defecto + "]: ");
        Path elegido = entrada.isBlank() ? defecto : Path.of(entrada);
        if (!Files.exists(elegido) || !Files.isRegularFile(elegido)) {
            throw new IOException("El fichero no existe: " + elegido);
        }
        return elegido;
    }

    private void ejecutarModo(boolean concurrente) throws IOException {
        Path fichero = pedirFicheroEntrada();
        Path salida = Rutas.resultados();
        InformeEjecucion informe = lanzador.ejecutar(fichero, salida, concurrente);
        imprimirInforme(informe, null);
    }

    private void compararModos() throws IOException {
        Path fichero = pedirFicheroEntrada();
        Path salida = Rutas.resultados();

        InformeEjecucion secuencial = lanzador.ejecutar(fichero, salida, false);
        InformeEjecucion concurrente = lanzador.ejecutar(fichero, salida, true);

        imprimirInforme(concurrente, secuencial.duracionMs());
        System.out.println("""
                Nota: la ejecución concurrente no siempre es más rápida en ficheros pequeños
                porque crear 5 procesos JVM tiene un coste de arranque superior al trabajo de lectura.""");
    }

    private void imprimirInforme(InformeEjecucion informe, Long tiempoSecuencialMs) {
        System.out.println("\nANALISIS DEL FICHERO");
        System.out.println("Fichero: " + informe.ficheroEntrada().getFileName());
        System.out.println("Modalidad: " + (informe.concurrente() ? "CONCURRENTE" : "SECUENCIAL"));
        System.out.println("Procesos lanzados: " + informe.detalles().size());

        for (DetalleVocal d : informe.detalles()) {
            String estado = d.correcto() ? "Finalizado" : "Error (exit " + d.codigoSalida() + ")";
            System.out.printf("%c -> %s | %s | %s%n",
                    d.vocal(),
                    d.ficheroResultado().getFileName(),
                    estado,
                    d.resumenResultado());
        }

        if (tiempoSecuencialMs != null) {
            System.out.println("Tiempo secuencial: " + tiempoSecuencialMs + " ms");
            System.out.println("Tiempo concurrente: " + informe.duracionMs() + " ms");
        } else {
            System.out.println("Tiempo total (" + (informe.concurrente() ? "concurrente" : "secuencial")
                    + "): " + informe.duracionMs() + " ms");
        }
        System.out.println("Estado de la operacion: " + (informe.todoCorrecto() ? "COMPLETADA" : "CON ERRORES"));
    }
}