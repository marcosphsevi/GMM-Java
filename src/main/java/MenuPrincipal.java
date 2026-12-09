public class MenuPrincipal {
    private void impMenu (String so, String java, int cpus){
        System.out.printf("""
                    GMM-JAVA | GESTOR MULTIPROCESO
                    Sistema operativo: %s
                    Version de Java: %s
                    Procesadores disponibles: %d
                    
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
        String so = System.getProperty("os.name");
        String java = System.getProperty("java.version");
        int cpus = Runtime.getRuntime().availableProcessors();
        while (true){
            impMenu(so, java, cpus);
        }
    }
}
