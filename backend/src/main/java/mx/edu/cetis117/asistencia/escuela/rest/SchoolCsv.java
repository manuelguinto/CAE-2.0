package mx.edu.cetis117.asistencia.escuela.rest;

import jakarta.servlet.http.HttpServletRequest;
import mx.edu.cetis117.asistencia.escuela.intercambio.SchoolDataExchange;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.DuplicateHeaderMode;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SchoolCsv {
    private static final int MAX_BYTES = 128 * 1024;
    private static final CSVFormat INPUT = CSVFormat.RFC4180.builder().setHeader().setSkipHeaderRecord(true)
            .setAllowMissingColumnNames(false).setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW).get();

    private SchoolCsv() {}

    static List<Map<String, String>> read(HttpServletRequest request, Set<String> required) throws IOException {
        return read(request, required, Set.of());
    }

    static List<Map<String, String>> read(HttpServletRequest request, Set<String> required, Set<String> optional) throws IOException {
        byte[] bytes = request.getInputStream().readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) {
            throw new InvalidSchoolCsvException();
        }
        String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        try (CSVParser csv = CSVParser.parse(text, INPUT)) {
            var headers = new HashSet<>(csv.getHeaderNames());
            headers.remove("escuelaId");
            headers.removeAll(optional);
            if (!headers.equals(required)) {
                throw new InvalidSchoolCsvException();
            }
            List<Map<String, String>> rows = new ArrayList<>();
            for (var row : csv) {
                if (!row.isConsistent() || rows.size() == SchoolDataExchange.MAX_FILAS) {
                    throw new InvalidSchoolCsvException();
                }
                rows.add(row.toMap());
            }
            return rows;
        } catch (java.io.UncheckedIOException invalid) {
            throw new InvalidSchoolCsvException();
        }
    }

    static String write(List<String> headers, List<List<?>> rows) {
        StringWriter buffer = new StringWriter();
        try (CSVPrinter csv = new CSVPrinter(buffer, CSVFormat.RFC4180)) {
            csv.printRecord(headers);
            for (var row : rows) {
                csv.printRecord(row.stream().map(SchoolCsv::safeCell).toList());
            }
        } catch (IOException impossible) {
            throw new IllegalStateException("No se pudo preparar el archivo.", impossible);
        }
        return buffer.toString();
    }

    private static Object safeCell(Object value) {
        if (value instanceof String text && !text.isEmpty()) {
            String trimmed = text.stripLeading();
            if ("\t\r\n".indexOf(text.charAt(0)) >= 0
                    || (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)) {
                return "'" + text;
            }
        }
        return value;
    }
}
