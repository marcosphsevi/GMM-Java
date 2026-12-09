package procesos;

import procesos.EjecutorComandos.Informe;
import procesos.EjecutorComandos.Operacion;
import util.Consola;

import java.nio.file.Path;
import java.util.List;

/** Interfaz de consola para el ejecutor multiplataforma de comandos (módulo 2). */
public class MenuComandos {
    private final EjecutorComandos ejecutor;
    private Path directorioTrabajo;

    public MenuComandos(HistorialEjecuciones historial) {
        this.ejecutor = new EjecutorComandos(historial);
        this.directorioTrabajo = ejecutor.validarDirectorio("");
    }

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            imprimirMenu();
            try {
                switch (Consola.leerEntero("Seleccione una opcion: ")) {
                    case 1 -> ejecutarOperacion(Operacion.LISTAR_ARCHIVOS, null);
                    case 2 -> ejecutarOperacion(Operacion.INFO_RED, null);
                    case 3 -> ejecutarOperacion(Operacion.NOMBRE_EQUIPO, null);
                    case 4 -> ejecutarOperacion(Operacion.VERSION_JAVA, null);
                    case 5 -> ejecutarClaseJava();
                    case 6 -> cambiarDirectorio();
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

                ===== EJECUTOR MULTIPLATAFORMA DE COMANDOS =====
                Directorio de trabajo: %s
                    [1] %s
                    [2] %s
                    [3] %s
                    [4] %s
                    [5] %s
                    [6] Cambiar directorio de trabajo
                    [0] Volver""".formatted(
                directorioTrabajo,
                Operacion.LISTAR_ARCHIVOS.getDescripcion(),
                Operacion.INFO_RED.getDescripcion(),
                Operacion.NOMBRE_EQUIPO.getDescripcion(),
                Operacion.VERSION_JAVA.getDescripcion(),
                Operacion.CLASE_JAVA.getDescripcion()
        ));
    }

    private void cambiarDirectorio() {
        String entrada = Consola.leerTexto("Nueva ruta del directorio (vacío para usar el directorio actual): ");
        Path nuevo = ejecutor.validarDirectorio(entrada);
        this.directorioTrabajo = nuevo;
        System.out.println("Directorio de trabajo actualizado a: " + directorioTrabajo);
    }

    private void ejecutarClaseJava() {
        String classpathDefecto = System.getProperty("java.class.path", "target/classes");
        String claseDefecto = "procesos.ProcesoAuxiliarSalida";

        String classpath = Consola.leerTexto(
                "Classpath [campo vacío = " + classpathDefecto + "]: ");
        if (classpath.isBlank()) {
            classpath = classpathDefecto;
        }

        String clase = Consola.leerTexto(
                "Nombre completo de la clase [campo vacío = " + claseDefecto + "]: ");
        if (clase.isBlank()) {
            clase = claseDefecto;
        }

        ejecutarOperacion(Operacion.CLASE_JAVA, List.of(classpath, clase));
    }

    private void ejecutarOperacion(Operacion operacion, List<String> extra) {
        Informe informe = ejecutor.ejecutar(operacion, directorioTrabajo, extra);
        System.out.println("\n--- RESULTADO: " + operacion.getDescripcion() + " ---");
        System.out.println("Comando ejecutado:     " + informe.comando());
        System.out.println("Directorio de trabajo: " + informe.directorio());
        System.out.println("Estado / Resultado:    " + informe.resultado() + " - " + informe.resultado().getExplicacion());
        if (informe.codigoSalida() != null) {
            System.out.println("Código de salida:      " + informe.codigoSalida());
        }
        if (informe.detalle() != null && !informe.detalle().isBlank()) {
            System.out.println("Detalle:               " + informe.detalle());
        }
        System.out.println("Salida del proceso:");
        if (informe.salida() == null || informe.salida().isBlank()) {
            System.out.println("  (sin salida)");
        } else {
            System.out.println(informe.salida());
        }
    }
}