package util;

import java.util.Scanner;

public class Consola {
    private static final Scanner sc = new Scanner(System.in);

    public static String leerTexto(String mensaje) {
        System.out.print(mensaje);
        if (!sc.hasNextLine()) {
            throw new IllegalStateException("Entrada cerrada: no hay más datos que leer.");
        }
        String input = sc.nextLine();
        return input.trim();
    }

    public static int leerEntero(String mensaje) {
        while (true) {
            String texto = leerTexto(mensaje);
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException e) {
                System.out.println("Entrada no válida: escribe un número entero.");
            }
        }
    }
}
