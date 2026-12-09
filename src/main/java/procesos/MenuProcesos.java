package procesos;

import procesos.LanzadorProcesos.CasoPrueba;
import procesos.LanzadorProcesos.DetalleEjecucion;
import util.Consola;

import java.nio.file.Path;
import java.util.List;

public class MenuProcesos {
    private final HistorialEjecuciones historial;
    private final LanzadorProcesos lanzador;

    public MenuProcesos(HistorialEjecuciones historial) {
        this.historial = historial;
        this.lanzador = new LanzadorProcesos(historial);
    }

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            imprimirMenu();
            try {
                switch (Consola.leerEntero("Seleccione una opcion: ")) {
                    case 1 -> ejecutarBateriaCompleta();
                    case 2 -> ejecutarCasoIndividual();
                    case 3 -> ejecutarComandoPersonalizadoConTimeout();
                    case 4 -> historial.mostrar();
                    case 0 -> volver = true;
                    default -> System.out.println("Opción no válida.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        }
    }

    private void imprimirMenu() {
        System.out.println("""

                ===== CONTROL Y SUPERVISIÓN DE PROCESOS =====
                    [1] Ejecutar batería completa de pruebas (6 casos)
                    [2] Ejecutar un caso concreto de la batería
                    [3] Lanzar comando con límite de tiempo (timeout)
                    [4] Ver historial de ejecuciones
                    [0] Volver""");
    }

    private void ejecutarBateriaCompleta() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        List<CasoPrueba> casos = lanzador.crearBateriaPruebas(dir);
        System.out.println("\nIniciando batería de " + casos.size() + " pruebas...");
        for (CasoPrueba caso : casos) {
            ejecutarCaso(caso);
        }
        System.out.println("\nBatería finalizada.");
    }

    private void ejecutarCasoIndividual() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        List<CasoPrueba> casos = lanzador.crearBateriaPruebas(dir);
        System.out.println("\nCasos disponibles:");
        for (int i = 0; i < casos.size(); i++) {
            System.out.printf("  [%d] %s%n", i + 1, casos.get(i).titulo());
        }
        int indice = Consola.leerEntero("Elige un caso (1-" + casos.size() + "): ") - 1;
        if (indice < 0 || indice >= casos.size()) {
            System.out.println("Caso fuera de rango.");
            return;
        }
        ejecutarCaso(casos.get(indice));
    }

    private void ejecutarCaso(CasoPrueba caso) {
        System.out.println("\n--- " + caso.titulo() + " ---");
        DetalleEjecucion detalle = (caso.timeoutSegundos() != null)
                ? lanzador.ejecutarConLimiteTiempo(caso.comando(), caso.directorio(), caso.timeoutSegundos())
                : lanzador.ejecutarEsperandoFin(caso.comando(), caso.directorio());
        imprimirDetalle(detalle);
    }

    private void ejecutarComandoPersonalizadoConTimeout() {
        String linea = Consola.leerTexto("Comando y argumentos separados por espacios: ");
        if (linea.isBlank()) {
            System.out.println("El comando no puede estar vacío.");
            return;
        }
        int timeout = Consola.leerEntero("Tiempo máximo en segundos: ");
        if (timeout <= 0) {
            System.out.println("El tiempo máximo debe ser mayor que cero.");
            return;
        }
        List<String> partes = List.of(linea.trim().split("\\s+"));
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        DetalleEjecucion detalle = lanzador.ejecutarConLimiteTiempo(partes, dir, timeout);
        imprimirDetalle(detalle);
    }

    private void imprimirDetalle(DetalleEjecucion detalle) {
        ResultadoEjecucion r = detalle.registro();
        System.out.printf("  Estado: %s | PID: %s | Duración: %d ms | Exit: %s%n",
                r.estado(), r.pid(), r.duracionMs(),
                r.codigoSalida() != null ? r.codigoSalida() : "-");
        System.out.println("  Detalle: " + detalle.mensaje());
        if (detalle.salida() != null && !detalle.salida().isBlank()) {
            System.out.println("  Salida:  " + detalle.salida().replace(System.lineSeparator(), " | "));
        }
    }
}