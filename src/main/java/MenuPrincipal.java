public class MenuPrincipal {
    private void impMenu (){
        System.out.println("""
                    GMM-JAVA | GESTOR MULTIPROCESO
                    Sistema operativo: Windows / Linux
                    Version de Java: ...
                    Procesadores disponibles: ...
                    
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
                """);
    }

    public void menu (){
        impMenu();
    }
}
