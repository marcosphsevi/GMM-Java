package util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Centraliza las rutas relativas del proyecto y garantiza que existen. */
public class Rutas {
    private static final Path RAIZ = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();

    private Rutas() {}

    public static Path datos() throws IOException { return asegurar("datos"); }
    public static Path resultados() throws IOException { return asegurar("resultados"); }
    public static Path logs() throws IOException { return asegurar("logs"); }

    private static Path asegurar(String nombre) throws IOException {
        Path carpeta = RAIZ.resolve(nombre);
        Files.createDirectories(carpeta); // no falla si ya existe
        return carpeta;
    }
}