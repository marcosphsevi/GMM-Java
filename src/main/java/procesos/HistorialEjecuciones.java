package procesos;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HistorialEjecuciones {
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final List<ResultadoEjecucion> registros = new ArrayList<>();

    public void agregar(ResultadoEjecucion resultado) {
        registros.add(resultado);
    }

    public List<ResultadoEjecucion> obtenerTodos() {
        return Collections.unmodifiableList(registros);
    }

    public boolean estaVacio() {
        return registros.isEmpty();
    }

    /** Imprime el historial en forma de tabla. */
    public void mostrar() {
        if (registros.isEmpty()) {
            System.out.println("Todavía no se ha ejecutado ningún proceso en esta sesión.");
            return;
        }
        System.out.printf("%-4s %-8s %-9s %-9s %-10s %-7s %-11s %s%n",
                "Nº", "PID", "Inicio", "Fin", "Duración", "Código", "Estado", "Comando");
        int n = 1;
        for (ResultadoEjecucion r : registros) {
            System.out.printf("%-4d %-8s %-9s %-9s %-10s %-7s %-11s %s%n",
                    n++,
                    r.pid() != null ? r.pid() : "-",
                    r.inicio().format(HORA),
                    r.fin().format(HORA),
                    r.duracionMs() + " ms",
                    r.codigoSalida() != null ? r.codigoSalida() : "-",
                    r.estado(),
                    r.comando());
        }
        long ok = registros.stream().filter(r -> r.estado() == EstadoProceso.COMPLETADO).count();
        System.out.println("\nTotal: " + registros.size() + " | Completados: " + ok
                + " | Con incidencias: " + (registros.size() - ok));
    }
}
