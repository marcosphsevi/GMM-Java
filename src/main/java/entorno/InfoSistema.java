package entorno;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class InfoSistema {

    public enum SistemaOperativo { WINDOWS, LINUX, OTRO }

    private static final String NO_DISPONIBLE = "no disponible";
    private static final long MB = 1024 * 1024;

    /** M1.4: reconoce Windows y Linux; cualquier otro sistema es OTRO. */
    public SistemaOperativo detectarSistema() {
        String nombre = propiedad("os.name").toLowerCase(Locale.ROOT);
        if (nombre.startsWith("windows")) return SistemaOperativo.WINDOWS;
        if (nombre.startsWith("linux")) return SistemaOperativo.LINUX;
        return SistemaOperativo.OTRO;
    }

    /** M1.1: propiedades del sistema mediante System.getProperty(). */
    public Map<String, String> propiedadesSistema() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("Sistema operativo", propiedad("os.name"));
        datos.put("Versión del sistema", propiedad("os.version"));
        datos.put("Arquitectura", propiedad("os.arch"));
        datos.put("Versión de Java", propiedad("java.version"));
        datos.put("Directorio de trabajo", propiedad("user.dir"));
        datos.put("Directorio personal", propiedad("user.home"));
        datos.put("Directorio temporal", propiedad("java.io.tmpdir"));
        return datos;
    }

    /** M1.2: datos de la JVM mediante Runtime.getRuntime(). */
    public Map<String, String> infoJvm() {
        Runtime runtime = Runtime.getRuntime();
        long maxima = runtime.maxMemory();
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("Procesadores disponibles", String.valueOf(runtime.availableProcessors()));
        datos.put("Memoria total del heap", runtime.totalMemory() / MB + " MB");
        datos.put("Memoria libre del heap", runtime.freeMemory() / MB + " MB");
        datos.put("Memoria máxima de la JVM", maxima == Long.MAX_VALUE ? "sin límite" : maxima / MB + " MB");
        return datos;
    }

    /** M1.3: variables de entorno relevantes mediante ProcessBuilder.environment(). */
    public Map<String, String> variablesEntorno() {
        Map<String, String> env = new ProcessBuilder().environment();
        Map<String, String> datos = new LinkedHashMap<>();
        for (String nombre : variablesRelevantes()) {
            datos.put(nombre, env.getOrDefault(nombre, NO_DISPONIBLE));
        }
        return datos;
    }

    private String[] variablesRelevantes() {
        return switch (detectarSistema()) {
            case WINDOWS -> new String[]{"PATH", "JAVA_HOME", "TEMP", "TMP"};
            case LINUX -> new String[]{"PATH", "JAVA_HOME", "HOME"};
            case OTRO -> new String[]{"PATH", "JAVA_HOME"};
        };
    }

    /** Lee una propiedad sin lanzar excepciones si no existe o no hay permiso. */
    private String propiedad(String clave) {
        try {
            String valor = System.getProperty(clave);
            return valor != null ? valor : NO_DISPONIBLE;
        } catch (SecurityException e) {
            return NO_DISPONIBLE;
        }
    }
}