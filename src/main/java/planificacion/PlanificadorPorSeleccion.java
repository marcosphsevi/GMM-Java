package planificacion;

import java.util.Comparator;
import java.util.List;

/**
 * Algoritmo genérico: en cada instante elige, entre los procesos llegados,
 * el que gana según un criterio. Desempate estable: llegada y luego id.
 */
public class PlanificadorPorSeleccion implements Planificador {
    private final String nombre;
    private final Comparator<ProcesoCpu> criterio;
    private final boolean expropiativo;

    public PlanificadorPorSeleccion(String nombre, Comparator<ProcesoCpu> criterio, boolean expropiativo) {
        this.nombre = nombre;
        this.criterio = criterio.thenComparingInt(ProcesoCpu::getLlegada)
                .thenComparing(ProcesoCpu::getId);
        this.expropiativo = expropiativo;
    }

    public static PlanificadorPorSeleccion fcfs() {
        return new PlanificadorPorSeleccion("FCFS", Comparator.comparingInt(ProcesoCpu::getLlegada), false);
    }
    public static PlanificadorPorSeleccion sjf() {
        return new PlanificadorPorSeleccion("SJF", Comparator.comparingInt(ProcesoCpu::getRafaga), false);
    }
    public static PlanificadorPorSeleccion srtf() {
        return new PlanificadorPorSeleccion("SRTF", Comparator.comparingInt(ProcesoCpu::getRestante), true);
    }
    public static PlanificadorPorSeleccion prioridadesNoExpropiativo() {
        return new PlanificadorPorSeleccion("Prioridades (sin expropiación)",
                Comparator.comparingInt(ProcesoCpu::getPrioridad), false);
    }
    public static PlanificadorPorSeleccion prioridadesExpropiativo() {
        return new PlanificadorPorSeleccion("Prioridades (con expropiación)",
                Comparator.comparingInt(ProcesoCpu::getPrioridad), true);
    }

    @Override
    public String nombre() { return nombre; }

    @Override
    public ResultadoSimulacion simular(List<ProcesoCpu> originales) {
        List<ProcesoCpu> procesos = originales.stream().map(ProcesoCpu::copia).toList();
        ResultadoSimulacion resultado = new ResultadoSimulacion(nombre);
        int t = 0, terminados = 0;
        ProcesoCpu actual = null;

        while (terminados < procesos.size()) {
            if (actual == null || expropiativo) {
                actual = elegir(procesos, t);
            }
            if (actual == null) { // CPU inactiva hasta la siguiente llegada
                int siguiente = proximaLlegada(procesos, t);
                resultado.registrar(null, t, siguiente);
                t = siguiente;
                continue;
            }
            actual.ejecutar(t, 1);
            resultado.registrar(actual.getId(), t, t + 1);
            t++;
            if (actual.terminado()) {
                terminados++;
                actual = null;
            }
        }
        resultado.calcularMetricas(procesos);
        return resultado;
    }

    private ProcesoCpu elegir(List<ProcesoCpu> procesos, int t) {
        return procesos.stream()
                .filter(p -> p.getLlegada() <= t && !p.terminado())
                .min(criterio)
                .orElse(null);
    }

    private int proximaLlegada(List<ProcesoCpu> procesos, int t) {
        return procesos.stream()
                .filter(p -> !p.terminado() && p.getLlegada() > t)
                .mapToInt(ProcesoCpu::getLlegada)
                .min()
                .getAsInt();
    }
}