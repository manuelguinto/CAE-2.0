package mx.edu.cetis117.asistencia.escuela;

public enum SchoolCollection {
    GRUPOS("grupos"), ALUMNOS("alumnos"), REGISTROS("registros"), AUTORIZACIONES("autorizaciones"),
    SUSPENSIONES("suspensiones"), VINCULOS_TUTOR("vinculosTutor"), DISPOSITIVOS("dispositivos"),
    ASIGNACIONES_LECTOR("asignacionesLector"), MEMBRESIAS("membresias"), CONFIGURACION("configuracion"),
    DEDUPLICACION("deduplicacion"), AUDITORIA("auditoria"), CLAVES_UNICAS("clavesUnicas"), TRABAJOS("trabajos");

    private final String path;

    SchoolCollection(String path) {
        this.path = path;
    }

    String path() {
        return path;
    }
}
