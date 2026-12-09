package planificacion;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public class RoundRobin implements Planificador {
    private final int quantum;

    public RoundRobin(int quantum) {
        if (quantum <= 0) throw new IllegalArgumentException("El quantum debe ser mayor que cero.");
        this.quantum = quantum;
    }

    @Override
    public String nombre() { return "Round Robin (q=" + quantum + ")"; }

    @Override
    public ResultadoSimulacion simular(List<ProcesoCpu> originales) {
        List<ProcesoCpu> procesos = originales.stream()
                .map(ProcesoCpu::copia)
                .sorted(Comparator.comparingInt(ProcesoCpu::getLlegada).thenComparing(ProcesoCpu::getId))
                .toList();
        ResultadoSimulacion resultado = new ResultadoSimulacion(nombre());
        Deque<ProcesoCpu> cola = new ArrayDeque<>();
        int t = 0, siguiente = 0, terminados = 0;

        while (terminados < procesos.size()) {
            siguiente = encolarLlegados(procesos, cola, siguiente, t);
            if (cola.isEmpty()) { // CPU inactiva
                int llegada = procesos.get(siguiente).getLlegada();
                resultado.registrar(null, t, llegada);
                t = llegada;
                continue;
            }
            ProcesoCpu p = cola.poll();
            int uso = Math.min(quantum, p.getRestante());
            p.ejecutar(t, uso);
            resultado.registrar(p.getId(), t, t + uso);
            t += uso;
            // Primero entran los que llegan justo ahora, después se reencola el que acaba de usar la CPU
            siguiente = encolarLlegados(procesos, cola, siguiente, t);
            if (p.terminado()) terminados++; else cola.add(p);
        }
        resultado.calcularMetricas(procesos);
        return resultado;
    }

    private int encolarLlegados(List<ProcesoCpu> procesos, Deque<ProcesoCpu> cola, int siguiente, int t) {
        while (siguiente < procesos.size() && procesos.get(siguiente).getLlegada() <= t) {
            cola.add(procesos.get(siguiente++));
        }
        return siguiente;
    }
}
