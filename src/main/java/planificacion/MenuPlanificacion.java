package planificacion;

import util.Consola;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MenuPlanificacion {
    private static final String[] BANCO = {
            "P1(0,4), P2(1,3), P3(2,2), P4(3,1)",                 // 01
            "P1(0,7), P2(2,4), P3(4,1), P4(5,4)",                 // 02
            "P1(0,5), P2(1,4), P3(2,2)",                          // 03
            "P1(0,4,3), P2(1,3,1), P3(2,1,4), P4(3,2,2)",         // 04
            "P1(0,7,3), P2(2,4,1), P3(4,3,2)",                    // 05
            "P1(0,9), P2(1,5), P3(2,3), P4(3,5)",                 // 06
            "P1(0,6), P2(5,2), P3(6,1)",                          // 07
            "P1(0,10), P2(1,4), P3(2,2), P4(6,1)"                 // 08
    };

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            System.out.println("\n--- SIMULADOR DE PLANIFICACION DE CPU ---");
            System.out.println("[1] Ejecutar un caso del banco de pruebas");
            System.out.println("[0] Volver");
            switch (Consola.leerEntero("Seleccione una opcion: ")) {
                case 1 -> ejecutarCaso();
                case 0 -> volver = true;
                default -> System.out.println("Opción no válida.");
            }
        }
    }

    private void ejecutarCaso() {
        int numero = Consola.leerEntero("Número de caso (1-" + BANCO.length + "): ");
        if (numero < 1 || numero > BANCO.length) {
            System.out.println("Caso inexistente.");
            return;
        }
        int quantum = Consola.leerEntero("Quantum para Round Robin: ");
        List<ProcesoCpu> procesos = parsear(BANCO[numero - 1]);
        System.out.println("Procesos: " + BANCO[numero - 1]);

        List<ResultadoSimulacion> resultados = Comparador.comparar(procesos, quantum);
        for (ResultadoSimulacion r : resultados) {
            System.out.println("\n" + r.getAlgoritmo());
            System.out.println("Gantt: " + r.ganttTexto());
        }
        imprimirTabla(resultados);
    }

    private void imprimirTabla(List<ResultadoSimulacion> resultados) {
        System.out.println("\nCOMPARATIVA");
        System.out.printf("%-32s %8s %9s %10s %9s%n", "Algoritmo", "Espera", "Retorno", "Respuesta", "Cambios");
        for (ResultadoSimulacion r : resultados) {
            System.out.printf("%-32s %8.2f %9.2f %10.2f %9d%n",
                    r.getAlgoritmo(), r.mediaEspera(), r.mediaRetorno(),
                    r.mediaRespuesta(), r.cambiosContexto());
        }
    }

    /** Convierte "P1(0,4), P2(1,3,1)" en procesos. Prioridad por defecto: 1. */
    static List<ProcesoCpu> parsear(String texto) {
        Pattern patron = Pattern.compile("(\\w+)\\((\\d+),(\\d+)(?:,(\\d+))?\\)");
        Matcher m = patron.matcher(texto);
        List<ProcesoCpu> lista = new ArrayList<>();
        while (m.find()) {
            int prioridad = m.group(4) != null ? Integer.parseInt(m.group(4)) : 1;
            lista.add(new ProcesoCpu(m.group(1), Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)), prioridad));
        }
        return lista;
    }
}
