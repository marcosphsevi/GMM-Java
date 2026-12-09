package comunicacion;

import comunicacion.ComunicacionPadreHijo.Intercambio;
import comunicacion.ComunicacionPadreHijo.Resultado;
import comunicacion.GestorFlujos.Captura;
import util.Consola;
import util.Rutas;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Interfaz de consola del módulo 4: entrada, salida y registros. */
public class MenuComunicacion {
    private final GestorFlujos flujos = new GestorFlujos();
    private final ComunicacionPadreHijo comunicacion = new ComunicacionPadreHijo();
    private final Path directorio = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();

    public void ejecutar() {
        boolean volver = false;
        while (!volver) {
            imprimirMenu();
            try {
                switch (Consola.leerEntero("Seleccione una opcion: ")) {
                    case 1 -> capturarSalida();
                    case 2 -> capturarErrores();
                    case 3 -> combinarFlujos();
                    case 4 -> registrarEnFicheros(false);
                    case 5 -> registrarEnFicheros(true);
                    case 6 -> comunicarConHijo(true);
                    case 7 -> comunicarConHijo(false);
                    case 8 -> heredarConsola();
                    case 0 -> volver = true;
                    default -> System.out.println("Opción no válida.");
                }
            } catch (IOException | IllegalArgumentException | UnsupportedOperationException e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        }
    }

    private void imprimirMenu() {
        System.out.println("""

                ===== GESTION DE ENTRADA/SALIDA Y LOGS =====
                    [1] Capturar salida estándar
                    [2] Capturar errores (flujos separados)
                    [3] Combinar flujos y comparar
                    [4] Guardar en ficheros (sobrescribir)
                    [5] Guardar en ficheros (añadir)
                    [6] Comunicación con EcoLector (orden de fin)
                    [7] Comunicación con EcoLector (cerrando la entrada)
                    [8] Herencia de consola (inheritIO)
                    [0] Volver""");
    }

    // --------------------------------

    private void capturarSalida() throws IOException {
        List<String> comando = GestorFlujos.comandoSoloSalida();
        Captura c = flujos.capturarSeparado(comando, directorio);
        System.out.println("\n--- Salida estándar (getInputStream) ---");
        System.out.println("Comando: " + String.join(" ", comando));
        System.out.println(textoOVacio(c.salida()));
        System.out.println("Código de salida: " + c.codigoSalida());
    }

    private void capturarErrores() throws IOException {
        List<String> comando = GestorFlujos.comandoConError();
        Captura c = flujos.capturarSeparado(comando, directorio);
        System.out.println("\n--- Flujos separados ---");
        System.out.println("Comando: " + String.join(" ", comando));
        System.out.println("[stdout] getInputStream():\n" + textoOVacio(c.salida()));
        System.out.println("[stderr] getErrorStream():\n" + textoOVacio(c.errores()));
        System.out.println("Código de salida: " + c.codigoSalida());
    }

    // --------------------------------

    private void combinarFlujos() throws IOException {
        List<String> comando = GestorFlujos.comandoConError();
        Captura separada = flujos.capturarSeparado(comando, directorio);
        Captura combinada = flujos.capturarCombinado(comando, directorio);

        System.out.println("\n--- FLUJOS SEPARADOS ---");
        System.out.println("[stdout]:\n" + textoOVacio(separada.salida()));
        System.out.println("[stderr]:\n" + textoOVacio(separada.errores()));

        System.out.println("\n--- FLUJOS COMBINADOS (redirectErrorStream(true)) ---");
        System.out.println("[stdout + stderr]:\n" + textoOVacio(combinada.salida()));
        System.out.println("[getErrorStream()]:\n" + textoOVacio(combinada.errores()));

        System.out.println("""

                DIFERENCIAS
                - Separados: se sabe qué es salida y qué es error y se pueden guardar en sitios distintos.
                  Hay que leer ambos flujos a la vez (aquí, uno en otro hilo); si no, el hijo puede bloquearse.
                - Combinados: un único flujo con el orden real de llegada, pero ya no se distingue
                  qué líneas eran errores. Es más simple y evita ese bloqueo.""");
    }

    // --------------------------------

    private void registrarEnFicheros(boolean anexar) throws IOException {
        Path salida = Rutas.logs().resolve("salida.log");
        Path errores = Rutas.logs().resolve("errores.log");
        flujos.guardarEnFicheros(GestorFlujos.comandoConError(), directorio, salida, errores, anexar);
        System.out.println("\nModo: " + (anexar ? "AÑADIR (se conserva lo anterior)"
                : "SOBRESCRIBIR (se borra lo anterior)"));
        System.out.println("Salida estándar -> " + salida);
        System.out.println("Errores         -> " + errores);
        System.out.println("Repite la opción para comprobar la diferencia entre ambos modos.");
    }

    // --------------------------------

    private void comunicarConHijo(boolean enviarOrdenFin) throws IOException {
        List<String> mensajes = pedirMensajes();
        Resultado r = comunicacion.conversar(mensajes, enviarOrdenFin);
        System.out.println("\n--- Conversación con EcoLector ---");
        for (Intercambio i : r.intercambios()) {
            System.out.println("Padre envía:    " + i.enviado());
            System.out.println("Hijo responde:  " + i.respuesta());
        }
        System.out.println("Fin por:        " + (enviarOrdenFin ? "orden FIN" : "cierre de la entrada"));
        System.out.println("Hijo al acabar: " + r.despedida());
        System.out.println("Código de salida del hijo: " + r.codigoSalida());
    }

    private List<String> pedirMensajes() {
        System.out.println("Escribe mensajes para EcoLector (línea vacía para terminar).");
        System.out.println("Si no escribes ninguno se usan unos de ejemplo.");
        List<String> lista = new ArrayList<>();
        while (true) {
            String texto = Consola.leerTexto("  Mensaje " + (lista.size() + 1) + ": ");
            if (texto.isEmpty()) break;
            lista.add(texto);
        }
        return lista.isEmpty() ? List.of("hola", "procesos y servicios", "áéíóú ñ") : lista;
    }

    // --------------------------------

    private void heredarConsola() throws IOException {
        System.out.println("\nEl hijo escribe DIRECTAMENTE en esta consola (inheritIO):");
        int codigo = flujos.heredarConsola(GestorFlujos.comandoSoloSalida(), directorio);
        System.out.println("Código de salida: " + codigo);
        System.out.println("El padre no ha capturado nada: la salida no ha pasado por getInputStream().");
        System.out.println("Por eso inheritIO() es incompatible con capturar o redirigir: se prueba aparte.");
    }

    private String textoOVacio(String texto) {
        return texto == null || texto.isBlank() ? "  (vacío)" : texto;
    }
}