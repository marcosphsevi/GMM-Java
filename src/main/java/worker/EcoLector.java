package worker;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Programa hijo del módulo 4. Lee líneas de su entrada estándar y responde con
 * una línea por cada una. Termina con código 0 al recibir "FIN" o al cerrarse la entrada.
 */
public class EcoLector {
    public static final String ORDEN_FIN = "FIN";

    public static void main(String[] args) throws IOException {
        // UTF-8 explícito en ambos extremos para que no se rompan los acentos
        PrintStream salida = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        int lineas = 0;
        try (BufferedReader entrada =
                     new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = entrada.readLine()) != null) {
                if (linea.trim().equalsIgnoreCase(ORDEN_FIN)) {
                    salida.println("FIN recibido. Líneas procesadas: " + lineas);
                    return;
                }
                lineas++;
                salida.println("ECO " + lineas + ": " + linea.toUpperCase()
                        + " (" + linea.length() + " caracteres)");
            }
            salida.println("Entrada cerrada. Líneas procesadas: " + lineas);
        }
    }
}