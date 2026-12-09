package procesos;

import entorno.InfoSistema;
import entorno.InfoSistema.SistemaOperativo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** Ejecuta un conjunto controlado de comandos equivalentes en Windows y Linux. */
public class EjecutorComandos {

    public enum Operacion {
        LISTAR_ARCHIVOS("Listar archivos"),
        INFO_RED("Mostrar información de red"),
        NOMBRE_EQUIPO("Obtener nombre del equipo"),
        VERSION_JAVA("Consultar versión de Java"),
        CLASE_JAVA("Ejecutar una clase Java auxiliar");

        private final String descripcion;

        Operacion(String descripcion) { this.descripcion = descripcion; }

        public String getDescripcion() { return descripcion; }
    }

    /** M2.4: los tres tipos de fallo se distinguen del caso correcto. */
    public enum Resultado {
        EXITO("El proceso terminó correctamente"),
        CODIGO_ERROR("El proceso se inició, pero devolvió un código de error"),
        NO_SE_PUDO_INICIAR("El programa no pudo iniciarse"),
        NO_DISPONIBLE("Comando no disponible en este sistema operativo");

        private final String explicacion;

        Resultado(String explicacion) { this.explicacion = explicacion; }

        public String getExplicacion() { return explicacion; }
    }

    public record Informe(String comando, Path directorio, String salida,
                          Integer codigoSalida, Resultado resultado, String detalle) {}

    // Los comandos del sistema escriben en la codificación nativa (en Windows suele no ser UTF-8)
    private static final Charset CODIFICACION =
            Charset.forName(System.getProperty("native.encoding", Charset.defaultCharset().name()));

    private final InfoSistema info = new InfoSistema();
    private final HistorialEjecuciones historial;

    public EjecutorComandos(HistorialEjecuciones historial) {
        this.historial = historial;
    }

    /** M2.3: comprueba que el directorio existe y es accesible. Vacío = directorio actual. */
    public Path validarDirectorio(String texto) {
        Path ruta = (texto == null || texto.isBlank() ? Path.of(System.getProperty("user.dir")) : Path.of(texto))
                .toAbsolutePath().normalize();
        if (!Files.exists(ruta)) throw new IllegalArgumentException("El directorio no existe: " + ruta);
        if (!Files.isDirectory(ruta)) throw new IllegalArgumentException("No es un directorio: " + ruta);
        if (!Files.isReadable(ruta)) throw new IllegalArgumentException("Sin permisos de acceso: " + ruta);
        return ruta;
    }

    /**
     * Ejecuta la operación en el directorio indicado.
     * @param extra argumentos adicionales (solo CLASE_JAVA: classpath y nombre de la clase)
     */
    public Informe ejecutar(Operacion operacion, Path directorio, List<String> extra) {
        List<List<String>> alternativas = comandosPara(operacion, extra);
        if (alternativas.isEmpty()) {
            return new Informe("-", directorio, "", null, Resultado.NO_DISPONIBLE,
                    "Sistema no soportado: " + System.getProperty("os.name"));
        }
        LocalDateTime inicio = LocalDateTime.now();
        IOException ultimoError = null;
        String ultimoComando = "";
        for (List<String> comando : alternativas) { // prueba cada alternativa (ip addr -> ifconfig)
            try {
                return lanzar(comando, directorio);
            } catch (IOException e) {
                ultimoError = e;
                ultimoComando = String.join(" ", comando);
            }
        }
        registrar(null, ultimoComando, inicio, null, EstadoProceso.ERROR);
        Resultado tipo = alternativas.size() > 1 ? Resultado.NO_DISPONIBLE : Resultado.NO_SE_PUDO_INICIAR;
        return new Informe(ultimoComando, directorio, "", null, tipo, ultimoError.getMessage());
    }

    /** M2.2: cada argumento va por separado, nunca concatenado en un solo String. */
    private List<List<String>> comandosPara(Operacion operacion, List<String> extra) {
        SistemaOperativo so = info.detectarSistema();
        if (so == SistemaOperativo.OTRO) return List.of();
        boolean windows = so == SistemaOperativo.WINDOWS;
        return switch (operacion) {
            case LISTAR_ARCHIVOS -> windows
                    ? List.of(List.of("cmd.exe", "/c", "dir"))
                    : List.of(List.of("ls", "-la"));
            case INFO_RED -> windows
                    ? List.of(List.of("ipconfig"))
                    : List.of(List.of("ip", "addr"), List.of("ifconfig"));
            case NOMBRE_EQUIPO -> List.of(List.of("hostname"));
            case VERSION_JAVA -> List.of(List.of("java", "-version"));
            case CLASE_JAVA -> {
                if (extra == null || extra.size() < 2 || extra.get(0).isBlank() || extra.get(1).isBlank()) {
                    throw new IllegalArgumentException("Indica el classpath y el nombre de la clase.");
                }
                yield List.of(List.of("java", "-cp", extra.get(0), extra.get(1)));
            }
        };
    }

    private Informe lanzar(List<String> comando, Path directorio) throws IOException {
        if (directorio == null || !Files.isDirectory(directorio) || !Files.isReadable(directorio)) {
            throw new IOException("El directorio de trabajo no es válido o no es accesible: " + directorio);
        }
        String texto = String.join(" ", comando);
        LocalDateTime inicio = LocalDateTime.now();
        Process proceso = new ProcessBuilder(comando)
                .directory(directorio.toFile())   // M2.3
                .redirectErrorStream(true)        // java -version escribe en stderr
                .start();
        proceso.getOutputStream().close();        // el hijo no espera datos por su entrada

        String salida;
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(proceso.getInputStream(), CODIFICACION))) {
            salida = lector.lines().collect(Collectors.joining(System.lineSeparator()));
        }
        int codigo;
        try {
            codigo = proceso.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            proceso.destroyForcibly();
            throw new IOException("Ejecución interrumpida", e);
        }
        boolean correcto = codigo == 0;
        registrar(String.valueOf(proceso.pid()), texto, inicio, codigo,
                correcto ? EstadoProceso.COMPLETADO : EstadoProceso.ERROR);
        return new Informe(texto, directorio, salida, codigo,
                correcto ? Resultado.EXITO : Resultado.CODIGO_ERROR, "Código de salida: " + codigo);
    }

    private void registrar(String pid, String comando, LocalDateTime inicio, Integer codigo, EstadoProceso estado) {
        LocalDateTime fin = LocalDateTime.now();
        historial.agregar(new ResultadoEjecucion(pid, comando, inicio, fin,
                Duration.between(inicio, fin).toMillis(), codigo, estado));
    }
}