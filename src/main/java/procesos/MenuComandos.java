package procesos;

import procesos.EjecutorComandos.Informe;
import procesos.EjecutorComandos.Operacion;
import util.Consola;

import java.nio.file.Path;
import java.util.List;

/** Interfaz de consola del ejecutor de comandos (módulo 2). */
public class MenuComandos {
    private final EjecutorComandos ejecutor;

    public MenuComandos(HistorialEjecuciones historial) {
        this.ejecutor = new EjecutorComandos(historial);
    }

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            imprimirMenu();
            int opcion = Consola.leerEntero("Seleccione una opcion: ");
            if (opcion == 0) {
                volver = true;
            } else if (opcion >= 1 && opcion <= Operacion.values().length) {
                ejecutarOperacion(Operacion.values()[opcion - 1]);
            } else {
                System.out.println("Opción no válida.");
            }
        }
    }

    private void imprimirMenu() {
        System.out.println("\n===== EJECUTOR MULTIPLATAFORMA DE COMANDOS =====");
        Operacion[] operaciones = Operacion.values();
        for (int i = 0; i < operaciones.length; i++) {
            System.out.printf("    [%d] %s%n", i + 1, operaciones[i].getDescripcion());
        }
        System.out.println("    [0] Volver");
    }

    private void ejecutarOperacion(Operacion operacion) {
        try {
            Path directorio = ejecutor.validarDirectorio(
                    Consola.leerTexto("Directorio de trabajo (Enter = actual): "));
            System.out.println("Directorio elegido: " + directorio);

            List<String> extra = List.of();
            if (operacion == Operacion.CLASE_JAVA) {
                extra = List.of(
                        Consola.leerTexto("Classpath (por ejemplo target/classes): "),
                        Consola.leerTexto("Nombre completo de la clase: "));
            }
            mostrar(ejecutor.ejecutar(operacion, directorio, extra));
        } catch (IllegalArgumentException e) {
            System.out.println("ERROR: " + e.getMessage());
        }
    }

    private void mostrar(Informe informe) {
        System.out.println("\nComando: " + informe.comando());
        System.out.println("Directorio de trabajo: " + informe.directorio());
        if (!informe.salida().isEmpty()) {
            System.out.println("--- Salida ---");
            System.out.println(informe.salida());
            System.out.println("--------------");
        }
        System.out.println("Resultado: " + informe.resultado() + " (" + informe.resultado().getExplicacion() + ")");
        System.out.println("Detalle: " + informe.detalle());
    }
}