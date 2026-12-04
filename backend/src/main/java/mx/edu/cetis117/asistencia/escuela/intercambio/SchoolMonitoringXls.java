package mx.edu.cetis117.asistencia.escuela.intercambio;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class SchoolMonitoringXls {
    public enum Reporte { RESUMEN, FALTAS, RETARDOS, FALTAS_GRUPO, SUSPENSIONES_ACTIVAS }

    private static final List<?> GRUPOS = List.of("Grupo", "Inscritos", "Suspendidos",
            "Alumnos considerados", "Registrados", "Faltas", "Asistencia (%)");
    private static final List<?> SUSPENSIONES = List.of("Inicio", "Fin", "Grupo", "Alumno",
            "Iniciales", "Estado", "Severidad", "Motivo");

    private SchoolMonitoringXls() {}

    public static byte[] escribir(SchoolReports.Detalle data, Reporte tipo, String grupo,
                                  String nombre, String iniciales) throws IOException {
        try (var libro = new HSSFWorkbook(); var bytes = new ByteArrayOutputStream()) {
            switch (tipo) {
                case RESUMEN -> {
                    hoja(libro, "Resumen", List.of("Indicador", "Valor"), List.of(
                            List.of("Alumnos registrados", data.grupos().stream().mapToInt(SchoolReports.GrupoDetalle::registrados).sum()),
                            List.of("Alumnos que faltaron", data.faltas().size()),
                            List.of("Suspendidos", data.grupos().stream().mapToInt(SchoolReports.GrupoDetalle::suspendidos).sum()),
                            List.of("Alumnos con retardo", data.retardos().size())));
                    hoja(libro, "Asistencia por grupo", GRUPOS, grupos(data, null));
                    hoja(libro, "Suspensiones críticas", SUSPENSIONES, data.suspensiones().stream()
                            .filter(row -> List.of("critica", "crítica").contains(normalizar(row.severidad())))
                            .map(SchoolMonitoringXls::suspension).toList());
                }
                case FALTAS -> hoja(libro, "Faltas", List.of("Grupo", "Alumno", "Iniciales", "Estado"),
                        data.faltas().stream().filter(row -> coincide(row.idGrupo(), row.nombre(), row.iniciales(),
                                grupo, nombre, iniciales))
                                .map(row -> List.of(row.grupo(), row.nombre(), row.iniciales(), row.estado())).toList());
                case RETARDOS -> hoja(libro, "Retardos", List.of("Grupo", "Alumno", "Iniciales", "Hora programada",
                                "Entrada", "Minutos de retardo"),
                        data.retardos().stream().filter(row -> coincide(row.idGrupo(), row.nombre(), row.iniciales(),
                                grupo, nombre, iniciales)).map(row -> Arrays.asList(row.grupo(), row.nombre(),
                                        row.iniciales(), row.horaProgramada(), row.horaEntrada(), row.minutosRetardo())).toList());
                case FALTAS_GRUPO -> hoja(libro, "Faltas por grupo", GRUPOS, grupos(data, grupo));
                case SUSPENSIONES_ACTIVAS -> hoja(libro, "Suspensiones", SUSPENSIONES, data.suspensiones().stream()
                        .filter(row -> coincide(row.idGrupo(), row.nombre(), row.iniciales(), grupo, nombre, iniciales))
                        .map(SchoolMonitoringXls::suspension).toList());
            }
            libro.write(bytes);
            return bytes.toByteArray();
        }
    }

    private static List<List<Object>> grupos(SchoolReports.Detalle data, String filtro) {
        return data.grupos().stream().filter(row -> coincideGrupo(row.idGrupo(), filtro))
                .map(row -> List.<Object>of(row.grupo(), row.inscritos(), row.suspendidos(), row.elegibles(),
                        row.registrados(), row.faltas(), row.porcentajeAsistencia())).toList();
    }

    private static List<?> suspension(SchoolReports.Suspension row) {
        return Arrays.asList(row.fechaInicio(), row.fechaFin(), row.grupo(), row.nombre(),
                row.iniciales(), "Activa", row.severidad(), row.motivo());
    }

    private static boolean coincide(String id, String nombre, String iniciales, String grupo,
                                    String filtroNombre, String filtroIniciales) {
        return coincideGrupo(id, grupo) && normalizar(nombre).contains(normalizar(filtroNombre))
                && normalizar(iniciales).contains(normalizar(filtroIniciales));
    }

    private static String normalizar(String value) {
        return Objects.toString(value, "").strip().toLowerCase(Locale.forLanguageTag("es"));
    }

    private static boolean coincideGrupo(String grupo, String filtro) {
        return filtro == null || filtro.isBlank() || filtro.equals(grupo);
    }

    private static void hoja(HSSFWorkbook libro, String nombre, List<?> encabezados, List<? extends List<?>> datos) {
        var estilo = libro.createCellStyle();
        var fuente = libro.createFont();
        fuente.setBold(true);
        fuente.setColor(IndexedColors.WHITE.getIndex());
        estilo.setFont(fuente);
        estilo.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        int max = org.apache.poi.ss.SpreadsheetVersion.EXCEL97.getMaxRows() - 1;
        for (int offset = 0; offset == 0 || offset < datos.size(); offset += max) {
            var hoja = libro.createSheet(offset == 0 ? nombre : nombre + " " + (1 + offset / max));
            var encabezado = hoja.createRow(0);
            for (int c = 0; c < encabezados.size(); c++) {
                var celda = encabezado.createCell(c);
                celda.setCellValue(encabezados.get(c).toString());
                celda.setCellStyle(estilo);
                hoja.setColumnWidth(c, Math.max(4200, encabezados.get(c).toString().length() * 350));
            }
            int limite = Math.min(datos.size(), offset + max);
            for (int i = offset; i < limite; i++) {
                var fila = hoja.createRow(i - offset + 1);
                List<?> valores = datos.get(i);
                for (int c = 0; c < valores.size(); c++) {
                    var celda = fila.createCell(c);
                    Object valor = valores.get(c);
                    if (valor instanceof Number numero) celda.setCellValue(numero.doubleValue());
                    else celda.setCellValue(Objects.toString(valor, ""));
                }
            }
            hoja.createFreezePane(0, 1);
        }
    }
}
