package bernstein;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

//Lógica de las condiciones de Bernstein. No imprime nada: la interacción

public class AnalizadorBernstein {

    /** Tipos de dependencia entre dos tareas Pi y Pj (Pi antes que Pj). */
    public enum TipoConflicto {
        /** Read After Write: Pj lee algo que escribe Pi. Incumple E(Pi) ∩ L(Pj) = ∅. */
        RAW("Pj lee lo que escribe Pi"),
        /** Write After Read: Pj escribe algo que lee Pi. Incumple L(Pi) ∩ E(Pj) = ∅. */
        WAR("Pj escribe lo que lee Pi"),
        /** Write After Write: ambas escriben lo mismo. Incumple E(Pi) ∩ E(Pj) = ∅. */
        WAW("ambas escriben la misma variable");

        private final String explicacion;

        TipoConflicto(String explicacion) { this.explicacion = explicacion; }

        public String getExplicacion() { return explicacion; }
    }

    /** Conflicto de un tipo concreto entre dos tareas, con las variables que lo provocan. */
    public record Conflicto(TipoConflicto tipo, Set<String> variables) {}

    /** Arista del grafo: origen -> destino (origen se define antes que destino). */
    public record Dependencia(String origen, String destino, TipoConflicto tipo, Set<String> variables) {
        @Override
        public String toString() {
            return origen + " -> " + destino + " [" + tipo + ": " + String.join(", ", variables) + "]";
        }
    }

    /** Variables en conflicto RAW: E(i) ∩ L(j). */
    public Set<String> raw(Tarea i, Tarea j) {
        return interseccion(i.escritura(), j.lectura());
    }

    /** Variables en conflicto WAR: L(i) ∩ E(j). */
    public Set<String> war(Tarea i, Tarea j) {
        return interseccion(i.lectura(), j.escritura());
    }

    /** Variables en conflicto WAW: E(i) ∩ E(j). */
    public Set<String> waw(Tarea i, Tarea j) {
        return interseccion(i.escritura(), j.escritura());
    }

    /** Lista de conflictos entre i y j (vacía si son compatibles). */
    public List<Conflicto> analizar(Tarea i, Tarea j) {
        List<Conflicto> conflictos = new ArrayList<>();
        Set<String> raw = raw(i, j);
        Set<String> war = war(i, j);
        Set<String> waw = waw(i, j);
        if (!raw.isEmpty()) conflictos.add(new Conflicto(TipoConflicto.RAW, raw));
        if (!war.isEmpty()) conflictos.add(new Conflicto(TipoConflicto.WAR, war));
        if (!waw.isEmpty()) conflictos.add(new Conflicto(TipoConflicto.WAW, waw));
        return conflictos;
    }

    public boolean sonCompatibles(Tarea i, Tarea j) {
        return analizar(i, j).isEmpty();
    }

    /** Matriz de compatibilidad N×N (la diagonal se considera true y no se muestra). */
    public boolean[][] matriz(List<Tarea> tareas) {
        int n = tareas.size();
        boolean[][] m = new boolean[n][n];
        for (int a = 0; a < n; a++) {
            for (int b = 0; b < n; b++) {
                m[a][b] = a == b || sonCompatibles(tareas.get(Math.min(a, b)), tareas.get(Math.max(a, b)));
            }
        }
        return m;
    }

    /** Aristas del grafo: solo de i a j con i anterior a j, respetando el orden de definición. */
    public List<Dependencia> grafo(List<Tarea> tareas) {
        List<Dependencia> aristas = new ArrayList<>();
        for (int a = 0; a < tareas.size(); a++) {
            for (int b = a + 1; b < tareas.size(); b++) {
                Tarea ti = tareas.get(a), tj = tareas.get(b);
                for (Conflicto c : analizar(ti, tj)) {
                    aristas.add(new Dependencia(ti.id(), tj.id(), c.tipo(), c.variables()));
                }
            }
        }
        return aristas;
    }

    private Set<String> interseccion(Set<String> a, Set<String> b) {
        Set<String> resultado = new TreeSet<>(a);
        resultado.retainAll(b);
        return resultado;
    }
}