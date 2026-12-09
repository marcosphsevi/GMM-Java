package bernstein;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public record Tarea(String id, Set<String> lectura, Set<String> escritura) {
    public Tarea {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("El id no puede estar vacío.");
        id = id.trim();
        lectura = Collections.unmodifiableSet(new TreeSet<>(lectura == null ? Set.<String>of() : lectura));
        escritura = Collections.unmodifiableSet(new TreeSet<>(escritura == null ? Set.<String>of() : escritura));
    }
}