import bernstein.MenuBernstein;
import comunicacion.MenuComunicacion;
import entorno.MenuEntorno;
import planificacion.MenuPlanificacion;
import procesos.HistorialEjecuciones;
import procesos.MenuComandos;
import procesos.MenuProcesos;
import util.Consola;

public class MenuPrincipal {
    private final HistorialEjecuciones historial = new HistorialEjecuciones();

    private void impMenu (String so, String java, int cpus){
        System.out.printf("""
                
                GMM-JAVA | GESTOR MULTIPROCESO
                =================
                Sistema operativo: %s
                Version de Java: %s
                Procesadores disponibles: %d
                =================
                    [0] Salir
                    [1] Informacion del sistema
                    [2] Ejecutor multiplataforma de comandos
                    [3] Control y supervision de procesos
                    [4] Gestion de entrada/salida y logs
                    [5] Procesamiento paralelo de ficheros
                    [6] Analisis de dependencias de Bernstein
                    [7] Simulador de planificacion de CPU
                    [8] Consultar registros de ejecucion
                Seleccione una opcion:
                """, so, java, cpus);
    }

    public void menu (){
        int opcion;
        String so = System.getProperty("os.name");
        String java = System.getProperty("java.version");
        int cpus = Runtime.getRuntime().availableProcessors();
        do {
            impMenu(so, java, cpus);
            opcion = Consola.leerEntero("");
            try {
                switch (opcion){
                    case 0 ->{
                        System.out.println("SALIR");
                    }
                    case 1 -> new MenuEntorno().ejecutar();
                    case 2 -> new MenuComandos(historial).ejecutar();
                    case 3 -> new MenuProcesos(historial).ejecutar();
                    case 4 -> new MenuComunicacion().ejecutar();
                    case 5 ->{

                    }
                    case 6 -> new MenuBernstein().ejecutar();
                    case 7 -> new MenuPlanificacion().ejecutar();
                    case 8 -> historial.mostrar();
                    default ->{
                        System.out.println("La opción no se contempla, elige una opción disponible");
                    }
                }
            }catch (Exception e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        } while (opcion != 0);
        System.out.println("Cerrando programa...");
    }
}
