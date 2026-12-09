package procesos;

import entorno.InfoSistema;
import entorno.InfoSistema.SistemaOperativo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class LanzadorProcesos {
    private static final Charset CODIFICACION =
            Charset.forName(System.getProperty("native.encoding", Charset.defaultCharset().name()));

    private final HistorialEjecuciones historial;
    private final InfoSistema infoSistema = new InfoSistema();

    public record DetalleEjecucion(ResultadoEjecucion registro, String salida, String mensaje) {}
    public record CasoPrueba(String titulo, List<String> comando, Path directorio, Long timeoutSegundos) {}

    public LanzadorProcesos(HistorialEjecuciones historial) {
        this.historial = historial;
    }

    public DetalleEjecucion ejecutarEsperandoFin(List<String> comando, Path directorio) {
        String textoCmd = String.join(" ", comando);
        LocalDateTime inicio = LocalDateTime.now();
        Process proceso = null;

        try {
            proceso = crearProcessBuilder(comando, directorio).start();
            String salida = leerSalida(proceso);
            int codigo = proceso.waitFor();
            EstadoProceso estado = (codigo == 0) ? EstadoProceso.COMPLETADO : EstadoProceso.ERROR;
            ResultadoEjecucion reg = registrar(proceso, textoCmd, inicio, codigo, estado);
            return new DetalleEjecucion(reg, salida, "Finalizado con waitFor() (código " + codigo + ")");
        } catch (IOException e) {
            ResultadoEjecucion reg = registrar(null, textoCmd, inicio, null, EstadoProceso.ERROR);
            return new DetalleEjecucion(reg, "", "No se pudo iniciar o leer el proceso: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            cancelarEscalonado(proceso);
            Integer codigo = obtenerCodigoSiTermino(proceso);
            ResultadoEjecucion reg = registrar(proceso, textoCmd, inicio, codigo, EstadoProceso.CANCELADO);
            return new DetalleEjecucion(reg, "", "Espera interrumpida; proceso cancelado.");
        }
    }

    public DetalleEjecucion ejecutarConLimiteTiempo(List<String> comando, Path directorio, long timeoutSegundos) {
        String textoCmd = String.join(" ", comando);
        LocalDateTime inicio = LocalDateTime.now();
        Process proceso = null;

        try {
            proceso = crearProcessBuilder(comando, directorio).start();
            boolean terminadoATiempo = proceso.waitFor(Math.max(1L, timeoutSegundos), TimeUnit.SECONDS);

            if (!terminadoATiempo) {
                System.out.println("  [Aviso] El proceso (PID " + proceso.pid()
                        + ") sigue ejecutándose tras " + timeoutSegundos + " s. Cancelando...");
                cancelarEscalonado(proceso);
                Integer codigoTrasCancelar = obtenerCodigoSiTermino(proceso);
                EstadoProceso estadoFinal = proceso.isAlive() ? EstadoProceso.TIMEOUT : EstadoProceso.CANCELADO;
                ResultadoEjecucion reg = registrar(proceso, textoCmd, inicio, codigoTrasCancelar, estadoFinal);
                return new DetalleEjecucion(reg, "",
                        "Superado el tiempo máximo (" + timeoutSegundos + " s); estado final: " + estadoFinal);
            }

            if (!proceso.isAlive()) {
                int codigo = proceso.exitValue();
                String salida = leerSalida(proceso);
                EstadoProceso estado = (codigo == 0) ? EstadoProceso.COMPLETADO : EstadoProceso.ERROR;
                ResultadoEjecucion reg = registrar(proceso, textoCmd, inicio, codigo, estado);
                return new DetalleEjecucion(reg, salida,
                        "Finalizado dentro del límite de tiempo (código " + codigo + ")");
            }

            ResultadoEjecucion reg = registrar(proceso, textoCmd, inicio, null, EstadoProceso.TIMEOUT);
            return new DetalleEjecucion(reg, "", "El proceso sigue activo tras la espera.");
        } catch (IOException e) {
            ResultadoEjecucion reg = registrar(null, textoCmd, inicio, null, EstadoProceso.ERROR);
            return new DetalleEjecucion(reg, "", "Error al iniciar el proceso: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            cancelarEscalonado(proceso);
            Integer codigo = obtenerCodigoSiTermino(proceso);
            ResultadoEjecucion reg = registrar(proceso, textoCmd, inicio, codigo, EstadoProceso.CANCELADO);
            return new DetalleEjecucion(reg, "", "Espera interrumpida; proceso cancelado.");
        }
    }

    public void cancelarEscalonado(Process proceso) {
        if (proceso == null || !proceso.isAlive()) {
            return;
        }
        proceso.destroy();
        try {
            if (!proceso.waitFor(2, TimeUnit.SECONDS) && proceso.isAlive()) {
                proceso.destroyForcibly();
                proceso.waitFor(5, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            proceso.destroyForcibly();
        }
    }

    public List<CasoPrueba> crearBateriaPruebas(Path directorioTrabajo) {
        String classpath = System.getProperty("java.class.path", "target/classes");
        String javaBin = Path.of(System.getProperty("java.home"), "bin",
                infoSistema.detectarSistema() == SistemaOperativo.WINDOWS ? "java.exe" : "java").toString();

        List<String> cmdExito = infoSistema.detectarSistema() == SistemaOperativo.WINDOWS
                ? List.of("cmd.exe", "/c", "echo Ejecucion correcta")
                : List.of("sh", "-c", "echo Ejecucion correcta");

        List<String> cmdInexistente = List.of("ejecutable_inexistente_gmm_999");

        List<String> cmdCodigoError = infoSistema.detectarSistema() == SistemaOperativo.WINDOWS
                ? List.of("cmd.exe", "/c", "exit /b 2")
                : List.of("sh", "-c", "exit 2");

        List<String> cmdLargoTimeout = List.of(javaBin, "-cp", classpath,
                ProcesoAuxiliarSalida.class.getName(), "0", "8");

        List<String> cmdAuxExit3 = List.of(javaBin, "-cp", classpath,
                ProcesoAuxiliarSalida.class.getName(), "3", "0");

        List<String> cmdAuxExit0 = List.of(javaBin, "-cp", classpath,
                ProcesoAuxiliarSalida.class.getName(), "0", "0");

        List<CasoPrueba> casos = new ArrayList<>();
        casos.add(new CasoPrueba("1. Proceso completado correctamente", cmdExito, directorioTrabajo, null));
        casos.add(new CasoPrueba("2. Ejecutable inexistente", cmdInexistente, directorioTrabajo, null));
        casos.add(new CasoPrueba("3. Código de salida distinto de cero (exit 2)", cmdCodigoError, directorioTrabajo, null));
        casos.add(new CasoPrueba("4. Supera tiempo máximo (duerme 8 s, timeout 2 s)", cmdLargoTimeout, directorioTrabajo, 2L));
        casos.add(new CasoPrueba("5. Clase auxiliar con System.exit(3)", cmdAuxExit3, directorioTrabajo, null));
        casos.add(new CasoPrueba("6. Clase auxiliar con System.exit(0)", cmdAuxExit0, directorioTrabajo, null));
        return casos;
    }

    private ProcessBuilder crearProcessBuilder(List<String> comando, Path directorio) {
        ProcessBuilder pb = new ProcessBuilder(comando);
        if (directorio != null) {
            pb.directory(directorio.toFile());
        }
        pb.redirectErrorStream(true);
        return pb;
    }

    private String leerSalida(Process proceso) throws IOException {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(proceso.getInputStream(), CODIFICACION))) {
            return br.lines().collect(Collectors.joining(System.lineSeparator()));
        }
    }

    private Integer obtenerCodigoSiTermino(Process proceso) {
        if (proceso == null || proceso.isAlive()) {
            return null;
        }
        return proceso.exitValue();
    }

    private ResultadoEjecucion registrar(Process proceso, String comando, LocalDateTime inicio,
                                         Integer codigoSalida, EstadoProceso estado) {
        LocalDateTime fin = LocalDateTime.now();
        long duracionMs = Math.max(0L, Duration.between(inicio, fin).toMillis());
        String pid = (proceso != null) ? String.valueOf(proceso.pid()) : "-";
        ResultadoEjecucion resultado = new ResultadoEjecucion(
                pid, comando, inicio, fin, duracionMs, codigoSalida, estado);
        historial.agregar(resultado);
        return resultado;
    }
}