package mx.edu.cetis117.asistencia.escuela;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Transaction;
import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SchoolAttendanceTimeline {
    private SchoolAttendanceTimeline() {}

    public static Map<String, Event> listar(Transaction tx, DocumentReference school,
            String studentId, String groupId, ZoneId zone) throws Exception {
        var registros = new LinkedHashMap<String, Event>();
        var hoy = java.time.LocalDate.now(zone);
        var autorizaciones = school.collection("autorizaciones");
        for (var row : tx.get(autorizaciones.whereEqualTo("idAlumno", studentId)).get().getDocuments()) {
            if ("ALUMNO".equals(row.getString("tipo"))) agregarAutorizacion(row, hoy, zone, registros);
        }
        if (groupId != null && groupId.matches("[A-Za-z0-9_-]{1,128}")) {
            for (var row : tx.get(autorizaciones.whereEqualTo("idGrupo", groupId)).get().getDocuments()) {
                if ("GRUPO".equals(row.getString("tipo"))) agregarAutorizacion(row, hoy, zone, registros);
            }
        }
        for (var row : tx.get(school.collection("suspensiones").whereEqualTo("idAlumno", studentId))
                .get().getDocuments()) {
            if (!Boolean.TRUE.equals(row.getBoolean("activo"))) continue;
            var inicio = instante(row.get("fechaInicio"));
            var fin = instante(row.get("fechaFin"));
            if (inicio == null || (fin != null && !fin.isAfter(inicio))) continue;
            var dia = inicio.atZone(zone).toLocalDate();
            var ultimo = fin == null ? hoy : fin.minusNanos(1).atZone(zone).toLocalDate();
            if (!dia.isAfter(hoy) && !dia.isAfter(ultimo)) {
                registros.put("suspension:" + row.getId(), new Event(dia.toString(), "Suspendido",
                        null, null, row.getString("motivo"), row.getString("severidad")));
            }
        }
        return registros;
    }

    private static void agregarAutorizacion(DocumentSnapshot row, java.time.LocalDate hoy, ZoneId zone,
            Map<String, Event> registros) {
        if (!Boolean.TRUE.equals(row.getBoolean("activo"))) return;
        String direccion = row.getString("direccion");
        boolean entrada = "ENTRADA".equals(direccion);
        if (!entrada && !"SALIDA".equals(direccion) && direccion != null) return;
        var inicio = instante(row.get("inicio"));
        if (inicio == null) return;
        var dia = inicio.atZone(zone).toLocalDate();
        if (!dia.isAfter(hoy)) {
            String prefijo = entrada ? "entrada:" : "salida:";
            registros.put(prefijo + row.getId(), new Event(dia.toString(),
                    entrada ? "AutorizacionEntrada" : "AutorizacionSalida",
                    entrada ? "ENTRADA" : "SALIDA", row.getString("horaEntradaLimite"),
                    row.getString("motivo"), null));
        }
    }

    private static Instant instante(Object value) {
        if (value instanceof Timestamp time) {
            return Instant.ofEpochSecond(time.getSeconds(), time.getNanos());
        }
        return value instanceof java.util.Date time ? time.toInstant() : null;
    }

    public record Event(String fechaEscolar, String estado, String tipoHorarioAutorizacion,
                        String horaEntradaLimite, String motivo, String severidad) {
        public Map<String, Object> fields() {
            var result = new LinkedHashMap<String, Object>();
            result.put("fechaEscolar", fechaEscolar);
            result.put("estado", estado);
            result.put("tipoHorarioAutorizacion", tipoHorarioAutorizacion);
            result.put("horaEntradaLimite", horaEntradaLimite);
            result.put("motivo", motivo);
            result.put("severidad", severidad);
            return result;
        }
    }
}
