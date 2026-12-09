package procesos;

public record ResultadoEjecucion(String pid, String comando, java.time.LocalDateTime inicio, java.time.LocalDateTime fin, long duracionMs, Integer codigoSalida, EstadoProceso estado) {}
