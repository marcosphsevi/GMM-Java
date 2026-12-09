package planificacion;

import java.util.List;

public class Comparador {
    public static List<Planificador> algoritmos(int quantum) {
        return List.of(
                PlanificadorPorSeleccion.fcfs(),
                PlanificadorPorSeleccion.sjf(),
                PlanificadorPorSeleccion.srtf(),
                new RoundRobin(quantum),
                PlanificadorPorSeleccion.prioridadesNoExpropiativo(),
                PlanificadorPorSeleccion.prioridadesExpropiativo());
    }

    public static List<ResultadoSimulacion> comparar(List<ProcesoCpu> procesos, int quantum) {
        return algoritmos(quantum).stream().map(a -> a.simular(procesos)).toList();
    }
}
