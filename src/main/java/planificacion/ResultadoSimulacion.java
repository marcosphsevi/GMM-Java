package planificacion;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ResultadoSimulacion {
    /** procesoId == null significa CPU inactiva. */
    public record Segmento(String procesoId, int inicio, int fin) {}
    public record Metricas(String id, int llegada, int rafaga, int finalizacion,
                           int retorno, int espera, int respuesta) {}

    private final String algoritmo;
    private final List<Segmento> gantt = new ArrayList<>();
    private final List<Metricas> metricas = new ArrayList<>();

    public ResultadoSimulacion(String algoritmo) { this.algoritmo = algoritmo; }

    /** Añade un tramo; si continúa al anterior del mismo proceso, lo fusiona. */
    public void registrar(String procesoId, int inicio, int fin) {
        if (!gantt.isEmpty()) {
            Segmento ultimo = gantt.get(gantt.size() - 1);
            boolean mismo = java.util.Objects.equals(ultimo.procesoId(), procesoId);
            if (mismo && ultimo.fin() == inicio) {
                gantt.set(gantt.size() - 1, new Segmento(procesoId, ultimo.inicio(), fin));
                return;
            }
        }
        gantt.add(new Segmento(procesoId, inicio, fin));
    }

    public void calcularMetricas(List<ProcesoCpu> procesos) {
        for (ProcesoCpu p : procesos) {
            int retorno = p.getFinalizacion() - p.getLlegada();
            int espera = retorno - p.getRafaga();
            int respuesta = p.getPrimeraEjecucion() - p.getLlegada();
            metricas.add(new Metricas(p.getId(), p.getLlegada(), p.getRafaga(),
                    p.getFinalizacion(), retorno, espera, respuesta));
        }
    }

    /** Cambios entre dos procesos distintos (la CPU inactiva no cuenta). */
    public int cambiosContexto() {
        int cambios = 0;
        for (int i = 1; i < gantt.size(); i++) {
            String a = gantt.get(i - 1).procesoId(), b = gantt.get(i).procesoId();
            if (a != null && b != null && !a.equals(b)) cambios++;
        }
        return cambios;
    }

    public double mediaEspera()    { return metricas.stream().mapToInt(Metricas::espera).average().orElse(0); }
    public double mediaRetorno()   { return metricas.stream().mapToInt(Metricas::retorno).average().orElse(0); }
    public double mediaRespuesta() { return metricas.stream().mapToInt(Metricas::respuesta).average().orElse(0); }

    public String getAlgoritmo() { return algoritmo; }
    public List<Segmento> getGantt() { return gantt; }
    public List<Metricas> getMetricas() { return metricas; }

    public String ganttTexto() {
        return gantt.stream()
                .map(s -> (s.procesoId() == null ? "INACTIVA" : s.procesoId()) + "[" + s.inicio() + "-" + s.fin() + "]")
                .collect(Collectors.joining(" | "));
    }
}
