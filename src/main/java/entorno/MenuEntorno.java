package entorno;

import entorno.InfoSistema.SistemaOperativo;

import java.util.Map;

/** Interfaz de consola del monitor de entorno (módulo 1). */
public class MenuEntorno {
    private final InfoSistema info = new InfoSistema();

    public void ejecutar() {
        System.out.println("\n===== MONITOR DE ENTORNO Y PROPIEDADES DEL SISTEMA =====");

        seccion("SISTEMA OPERATIVO", info.propiedadesSistema());
        mostrarPlataforma();

        seccion("JVM", info.infoJvm());
        System.out.println("  Nota: estas cantidades son memoria gestionada por la JVM,"
                + " no la RAM total del ordenador.");

        seccion("VARIABLES DE ENTORNO", info.variablesEntorno());
    }

    private void mostrarPlataforma() {
        SistemaOperativo so = info.detectarSistema();
        if (so == SistemaOperativo.OTRO) {
            System.out.println("  Plataforma: sistema no soportado para la ejecución de comandos específicos.");
        } else {
            System.out.println("  Plataforma reconocida: " + so);
        }
    }

    private void seccion(String titulo, Map<String, String> datos) {
        System.out.println("\n--- " + titulo + " ---");
        datos.forEach((clave, valor) -> System.out.printf("  %-28s %s%n", clave + ":", valor));
    }
}