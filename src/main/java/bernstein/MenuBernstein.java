package bernstein;

import bernstein.AnalizadorBernstein.Dependencia;
import bernstein.AnalizadorBernstein.TipoConflicto;
import util.Consola;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Interfaz de consola del analizador de dependencias de Bernstein (módulo 6). */
public class MenuBernstein {
    private static final int MINIMO_MATRIZ = 4;

    private final AnalizadorBernstein analizador = new AnalizadorBernstein();
    private final List<Tarea> tareas = new ArrayList<>();

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            imprimirMenu();
            try {
                switch (Consola.leerEntero("Seleccione una opcion: ")) {
                    case 1 -> definirTareas();
                    case 2 -> cargarEjemplo();
                    case 3 -> listarTareas();
                    case 4 -> analizarPareja();
                    case 5 -> mostrarMatriz();
                    case 6 -> mostrarGrafo();
                    case 7 -> informeCompleto();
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

                ===== ANALIZADOR DE DEPENDENCIAS DE BERNSTEIN =====
                    [1] Definir tareas manualmente
                    [2] Cargar tareas de ejemplo
                    [3] Ver tareas definidas
                    [4] Analizar una pareja de tareas
                    [5] Matriz de compatibilidad
                    [6] Grafo de dependencias
                    [7] Informe completo
                    [0] Volver""");
    }

    // ----------------------------------------------------------------

    private void definirTareas() {
        if (!tareas.isEmpty()) {
            String r = Consola.leerTexto("Ya hay " + tareas.size() + " tareas. ¿Descartarlas? (s/n): ");
            if (r.equalsIgnoreCase("s")) tareas.clear();
        }
        System.out.println("Escribe las variables separadas por comas (puede quedar vacío).");
        System.out.println("Deja el identificador vacío para terminar.");
        while (true) {
            String id = Consola.leerTexto("Identificador de la tarea: ");
            if (id.isEmpty()) break;
            if (buscarIndice(id) >= 0) {
                System.out.println("Ya existe una tarea con ese identificador.");
                continue;
            }
            Set<String> lectura = leerConjunto("  Variables que lee L(" + id + "): ");
            Set<String> escritura = leerConjunto("  Variables que escribe E(" + id + "): ");
            try {
                tareas.add(new Tarea(id, lectura, escritura));
            } catch (IllegalArgumentException e) {
                System.out.println("Tarea no válida: " + e.getMessage());
            }
        }
        System.out.println("Tareas definidas: " + tareas.size());
    }

    private void cargarEjemplo() {
        tareas.clear();
        tareas.add(new Tarea("P1", Set.of("a", "b"), Set.of("c")));
        tareas.add(new Tarea("P2", Set.of("c", "d"), Set.of("e")));
        tareas.add(new Tarea("P3", Set.of("f"), Set.of("a")));
        tareas.add(new Tarea("P4", Set.of("g"), Set.of("h")));
        tareas.add(new Tarea("P5", Set.of("i"), Set.of("c")));
        System.out.println("Cargadas " + tareas.size() + " tareas de ejemplo.");
        listarTareas();
    }

    private void listarTareas() {
        if (!hayTareas()) return;
        System.out.println("\nTAREAS DEFINIDAS (orden de referencia)");
        for (Tarea t : tareas) {
            System.out.printf("%-6s L = %-20s E = %s%n", t.id(), formato(t.lectura()), formato(t.escritura()));
        }
    }

    // -------------------------------------------------------

    private void analizarPareja() {
        if (!hayTareas(2)) return;
        listarTareas();
        int a = pedirIndice("Primera tarea: ");
        int b = pedirIndice("Segunda tarea: ");
        if (a == b) {
            System.out.println("Debes elegir dos tareas distintas.");
            return;
        }
        // Se respeta el orden de referencia: Pi es la que se definió antes
        diagnosticar(tareas.get(Math.min(a, b)), tareas.get(Math.max(a, b)));
    }

    private int pedirIndice(String mensaje) {
        while (true) {
            int i = buscarIndice(Consola.leerTexto(mensaje));
            if (i >= 0) return i;
            System.out.println("No existe ninguna tarea con ese identificador.");
        }
    }

    /** Imprime el diagnóstico justificando cada una de las tres condiciones. */
    private void diagnosticar(Tarea pi, Tarea pj) {
        boolean compatibles = analizador.sonCompatibles(pi, pj);
        System.out.println("\n" + pi.id() + " vs " + pj.id() + ": "
                + (compatibles ? "COMPATIBLES (pueden ejecutarse en paralelo)" : "NO compatibles"));
        condicion(1, "E(" + pi.id() + ") ∩ L(" + pj.id() + ")", analizador.raw(pi, pj), TipoConflicto.RAW);
        condicion(2, "L(" + pi.id() + ") ∩ E(" + pj.id() + ")", analizador.war(pi, pj), TipoConflicto.WAR);
        condicion(3, "E(" + pi.id() + ") ∩ E(" + pj.id() + ")", analizador.waw(pi, pj), TipoConflicto.WAW);
        if (compatibles) {
            System.out.println("  Las tres condiciones se cumplen: no hay dependencia entre ambas.");
        } else {
            System.out.println("  Al menos una condición se incumple: deben respetar el orden "
                    + pi.id() + " -> " + pj.id() + ".");
        }
    }

    private void condicion(int numero, String expresion, Set<String> interseccion, TipoConflicto tipo) {
        if (interseccion.isEmpty()) {
            System.out.printf("  [%d] %s = ∅ -> se cumple%n", numero, expresion);
        } else {
            System.out.printf("  [%d] %s = %s -> SE INCUMPLE, conflicto %s (%s)%n",
                    numero, expresion, formato(interseccion), tipo, tipo.getExplicacion());
        }
    }

    // ----------------------------------------------------------------

    private void mostrarMatriz() {
        if (!hayTareas()) return;
        if (tareas.size() < MINIMO_MATRIZ) {
            System.out.println("Aviso: el enunciado pide evaluar al menos " + MINIMO_MATRIZ
                    + " tareas y hay " + tareas.size() + ".");
        }
        boolean[][] m = analizador.matriz(tareas);
        int ancho = Math.max(4, tareas.stream().mapToInt(t -> t.id().length()).max().orElse(2) + 2);
        String formatoCelda = "%-" + ancho + "s";

        System.out.println("\nMATRIZ DE COMPATIBILIDAD (OK = compatibles, X = incompatibles, - = misma tarea)");
        System.out.printf(formatoCelda, "");
        for (Tarea t : tareas) System.out.printf(formatoCelda, t.id());
        System.out.println();
        for (int i = 0; i < tareas.size(); i++) {
            System.out.printf(formatoCelda, tareas.get(i).id());
            for (int j = 0; j < tareas.size(); j++) {
                System.out.printf(formatoCelda, i == j ? "-" : (m[i][j] ? "OK" : "X"));
            }
            System.out.println();
        }
    }

    // ----------------------------------------------------------------

    private void mostrarGrafo() {
        if (!hayTareas()) return;
        List<Dependencia> aristas = analizador.grafo(tareas);
        System.out.println("\nGRAFO DE DEPENDENCIAS (origen -> destino [tipo: variables])");
        if (aristas.isEmpty()) {
            System.out.println("No existen dependencias: todas las tareas pueden ejecutarse en paralelo.");
            return;
        }
        aristas.forEach(a -> System.out.println("  " + a));

        System.out.println("\nTareas sin ninguna dependencia:");
        List<String> libres = new ArrayList<>();
        for (Tarea t : tareas) {
            boolean conectada = aristas.stream()
                    .anyMatch(a -> a.origen().equals(t.id()) || a.destino().equals(t.id()));
            if (!conectada) libres.add(t.id());
        }
        System.out.println("  " + (libres.isEmpty() ? "ninguna" : String.join(", ", libres)));
    }

    // ------------------------------------------------------------

    private void informeCompleto() {
        if (!hayTareas(2)) return;
        listarTareas();
        System.out.println("\nDIAGNOSTICO POR PAREJAS");
        for (int i = 0; i < tareas.size(); i++) {
            for (int j = i + 1; j < tareas.size(); j++) {
                diagnosticar(tareas.get(i), tareas.get(j));
            }
        }
        mostrarMatriz();
        mostrarGrafo();
    }

    // ------------------------------------------------------------

    private boolean hayTareas() {
        return hayTareas(1);
    }

    private boolean hayTareas(int minimo) {
        if (tareas.size() < minimo) {
            System.out.println("Necesitas al menos " + minimo + " tarea(s) definida(s). Usa la opción 1 o 2.");
            return false;
        }
        return true;
    }

    private int buscarIndice(String id) {
        for (int i = 0; i < tareas.size(); i++) {
            if (tareas.get(i).id().equalsIgnoreCase(id.trim())) return i;
        }
        return -1;
    }

    /** Lee "a, b, c" y devuelve el conjunto {a, b, c}, descartando vacíos y duplicados. */
    private Set<String> leerConjunto(String mensaje) {
        Set<String> conjunto = new TreeSet<>();
        for (String parte : Consola.leerTexto(mensaje).split(",")) {
            String variable = parte.trim();
            if (!variable.isEmpty()) conjunto.add(variable);
        }
        return conjunto;
    }

    private String formato(Set<String> conjunto) {
        return conjunto.isEmpty() ? "∅" : "{" + String.join(", ", conjunto) + "}";
    }
}
