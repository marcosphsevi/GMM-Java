package planificacion;

import java.util.List;

public interface Planificador {
    String nombre();
    ResultadoSimulacion simular(List<ProcesoCpu> procesos);
}
