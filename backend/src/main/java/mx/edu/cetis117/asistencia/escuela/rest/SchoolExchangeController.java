package mx.edu.cetis117.asistencia.escuela.rest;

import jakarta.servlet.http.HttpServletRequest;
import mx.edu.cetis117.asistencia.escuela.SchoolAccess;
import mx.edu.cetis117.asistencia.escuela.SchoolContext;
import mx.edu.cetis117.asistencia.escuela.SchoolPermission;
import mx.edu.cetis117.asistencia.escuela.intercambio.SchoolDataExchange;
import mx.edu.cetis117.asistencia.escuela.intercambio.SchoolReports;
import mx.edu.cetis117.asistencia.escuela.intercambio.SchoolMonitoringXls;
import mx.edu.cetis117.asistencia.escuela.rest.auth.SchoolRestAuth;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static mx.edu.cetis117.asistencia.escuela.SchoolPermission.*;

@RestController
@RequestMapping("/api/v2/escuelas/{escuelaId}")
final class SchoolExchangeController {
    private static final Set<String> ALUMNOS = Set.of("idAlumno", "idGrupo", "matricula", "nombre");
    private static final Set<String> GRUPOS = Set.of("idGrupo", "nombre");
    private static final MediaType CSV = MediaType.parseMediaType("text/csv;charset=UTF-8");
    private final SchoolRestAuth auth;
    private final SchoolAccess access;
    private final SchoolDataExchange exchange;
    private final SchoolReports reports;

    SchoolExchangeController(SchoolRestAuth auth, SchoolAccess access, SchoolDataExchange exchange,
                             SchoolReports reports) {
        this.auth = auth;
        this.access = access;
        this.exchange = exchange;
        this.reports = reports;
    }

    @PostMapping(value = "/alumnos/importaciones", consumes = "text/csv")
    ResultadoCarga importarAlumnos(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            HttpServletRequest request) {
        var context = authorize(authorization, escuelaId, IMPORTAR);
        return new ResultadoCarga(importar(() -> exchange.importarAlumnos(context,
                SchoolCsv.read(request, ALUMNOS, Set.of("fingerprintId")).stream().map(fila -> new SchoolDataExchange.AlumnoFila(
                        fila.get("escuelaId"), fila.get("idAlumno"), fila.get("idGrupo"),
                        fila.get("matricula"), fila.get("nombre"), fila.get("fingerprintId"))).toList())));
    }

    @PostMapping(value = "/grupos/importaciones", consumes = "text/csv")
    ResultadoCarga importarGrupos(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            HttpServletRequest request) {
        var context = authorize(authorization, escuelaId, IMPORTAR);
        return new ResultadoCarga(importar(() -> exchange.importarGrupos(context,
                SchoolCsv.read(request, GRUPOS).stream().map(fila -> new SchoolDataExchange.GrupoFila(
                        fila.get("escuelaId"), fila.get("idGrupo"), fila.get("nombre"))).toList())));
    }

    @GetMapping(value = "/alumnos/exportacion", produces = "text/csv")
    ResponseEntity<String> exportarAlumnos(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String grupoId) {
        var rows = exchange.exportarAlumnos(authorize(authorization, escuelaId, EXPORTAR), grupoId);
        return archivo("alumnos", SchoolCsv.write(List.of("idAlumno", "idGrupo", "matricula", "nombre"),
                rows.stream().<List<?>>map(fila -> java.util.Arrays.asList(
                        fila.idAlumno(), fila.idGrupo(), fila.matricula(), fila.nombre())).toList()));
    }

    @GetMapping(value = "/grupos/exportacion", produces = "text/csv")
    ResponseEntity<String> exportarGrupos(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        var rows = exchange.exportarGrupos(authorize(authorization, escuelaId, EXPORTAR));
        return archivo("grupos", SchoolCsv.write(List.of("idGrupo", "nombre"),
                rows.stream().<List<?>>map(fila -> java.util.Arrays.asList(fila.idGrupo(), fila.nombre())).toList()));
    }

    @GetMapping("/monitoreo")
    Map<String, SchoolReports.ResumenGrupo> monitorear(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) String grupoId) {
        return reports.monitorear(authorize(authorization, escuelaId, MONITOREAR), fecha, grupoId);
    }

    @GetMapping("/monitoreo/detalle")
    SchoolReports.Detalle monitoreoDetallado(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return reports.monitoreoDetallado(authorize(authorization, escuelaId, MONITOREAR), fecha);
    }

    @GetMapping(value = "/monitoreo/exportacion", produces = "text/csv")
    ResponseEntity<String> exportarMonitoreo(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) String grupoId) {
        var resumen = reports.exportarResumen(authorize(authorization, escuelaId, EXPORTAR), fecha, grupoId);
        return archivo("monitoreo", SchoolCsv.write(
                List.of("idGrupo", "alumnosActivosActuales", "alumnosPresentes", "alumnosConRetardo"),
                resumen.entrySet().stream().<List<?>>map(row -> List.of(row.getKey(), row.getValue().alumnosActivosActuales(),
                        row.getValue().alumnosPresentes(), row.getValue().alumnosConRetardo())).toList()));
    }

    @GetMapping(value = "/monitoreo/excel", produces = "application/vnd.ms-excel")
    ResponseEntity<byte[]> exportarExcel(@PathVariable String escuelaId,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam SchoolMonitoringXls.Reporte tipo,
            @RequestParam(required = false) String grupoId,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String iniciales) throws IOException {
        var principal = auth.authenticateHuman(authorization);
        access.authorize(principal, escuelaId, EXPORTAR);
        var scope = access.authorize(principal, escuelaId, MONITOREAR);
        var datos = reports.monitoreoDetallado(scope, fecha);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"monitoreo-" + tipo.name().toLowerCase(java.util.Locale.ROOT) + "-" + fecha + ".xls\"")
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel"))
                .body(SchoolMonitoringXls.escribir(datos, tipo, grupoId, nombre, iniciales));
    }

    private SchoolContext authorize(String authorization, String escuelaId, SchoolPermission permission) {
        return access.authorize(auth.authenticateHuman(authorization), escuelaId, permission);
    }

    private static int importar(Carga carga) {
        try {
            return carga.procesar();
        } catch (IllegalArgumentException | IOException invalid) {
            throw new InvalidSchoolCsvException();
        }
    }

    private static ResponseEntity<String> archivo(String name, String content) {
        return ResponseEntity.ok().contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + ".csv\"")
                .body(content);
    }

    @FunctionalInterface
    private interface Carga {
        int procesar() throws IOException;
    }

    record ResultadoCarga(int filasProcesadas) {}
}
