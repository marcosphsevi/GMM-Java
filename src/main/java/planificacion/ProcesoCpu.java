package planificacion;

public class ProcesoCpu {
    private final String id;
    private final int llegada;
    private final int rafaga;
    private final int prioridad;
    private int restante;
    private int finalizacion = -1;
    private int primeraEjecucion = -1;

    public ProcesoCpu(String id, int llegada, int rafaga, int prioridad) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("El id no puede estar vacío.");
        if (llegada < 0) throw new IllegalArgumentException("La llegada no puede ser negativa.");
        if (rafaga <= 0) throw new IllegalArgumentException("La ráfaga debe ser mayor que cero.");
        this.id = id;
        this.llegada = llegada;
        this.rafaga = rafaga;
        this.prioridad = prioridad;
        this.restante = rafaga;
    }

    public ProcesoCpu(String id, int llegada, int rafaga) {
        this(id, llegada, rafaga, 1);
    }

    /** Copia limpia, para que cada algoritmo parta del mismo estado inicial. */
    public ProcesoCpu copia() {
        return new ProcesoCpu(id, llegada, rafaga, prioridad);
    }

    public void ejecutar(int instante, int unidades) {
        if (primeraEjecucion < 0) primeraEjecucion = instante;
        restante -= unidades;
        if (restante == 0) finalizacion = instante + unidades;
    }

    public boolean terminado() { return restante == 0; }
    public String getId() { return id; }
    public int getLlegada() { return llegada; }
    public int getRafaga() { return rafaga; }
    public int getPrioridad() { return prioridad; }
    public int getRestante() { return restante; }
    public int getFinalizacion() { return finalizacion; }
    public int getPrimeraEjecucion() { return primeraEjecucion; }
}
