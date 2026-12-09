package procesos;

/**
 * Programa Java auxiliar para probar códigos de salida con System.exit(n)
 * y esperas prolongadas para forzar timeouts/cancelaciones.
 * Argumentos: <codigoSalida> [segundosEspera]
 */
public class ProcesoAuxiliarSalida {
    public static void main(String[] args) {
        int codigo = 0;
        int segundosEspera = 0;

        if (args.length >= 1) {
            try {
                codigo = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                codigo = 1;
            }
        }
        if (args.length >= 2) {
            try {
                segundosEspera = Math.max(0, Integer.parseInt(args[1]));
            } catch (NumberFormatException ignored) {
                segundosEspera = 0;
            }
        }

        if (segundosEspera > 0) {
            System.out.println("Esperando " + segundosEspera + " segundos...");
            try {
                Thread.sleep(segundosEspera * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.exit(130);
            }
        }

        System.out.println("Saliendo con código " + codigo);
        System.exit(codigo);
    }
}