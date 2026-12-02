import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

class PreserveCsvV2Workbook {
    private static final String VBA = "xl/vbaProject.bin";
    private static final Pattern SHEET = Pattern.compile("xl/worksheets/sheet[0-9]+[.]xml");
    private static final Pattern ROOT = Pattern.compile("<worksheet\\b[^>]*>");
    private static final Pattern PROPERTIES = Pattern.compile("<sheetPr\\b[^>]*>");
    private static final Pattern CODE_NAME = Pattern.compile("\\bcodeName=\"([A-Za-z][A-Za-z0-9_]*)\"");

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            throw new IllegalArgumentException("Indica XLSM fuente, copia Excel con VBA y ruta nueva.");
        }
        Path output = Path.of(args[2]);
        try (var source = new ZipFile(args[0]); var edited = new ZipFile(args[1])) {
            if (source.stream().anyMatch(entry -> entry.getName().contains("vbaProjectSignature"))) {
                throw new IllegalStateException("La fuente posee una firma VBA que requiere tratamiento separado.");
            }
            byte[] before = project(source);
            byte[] after = project(edited);
            if (Arrays.equals(before, after)) {
                throw new IllegalArgumentException("La copia no contiene cambios en el proyecto VBA.");
            }
            Map<String, byte[]> required = new LinkedHashMap<>();
            required.put(VBA, after);
            for (var sheet : source.stream().filter(entry -> SHEET.matcher(entry.getName()).matches()).toList()) {
                String beforeSheet = new String(entryBytes(source, sheet), StandardCharsets.UTF_8);
                ZipEntry excelSheet = edited.getEntry(sheet.getName());
                if (excelSheet == null) throw new IllegalStateException("Falta hoja en la copia Excel.");
                String afterSheet = new String(entryBytes(edited, excelSheet), StandardCharsets.UTF_8);
                String linked = linkSheetCodeName(beforeSheet, afterSheet);
                if (!linked.equals(beforeSheet)) required.put(sheet.getName(), linked.getBytes(StandardCharsets.UTF_8));
            }
            try (var stream = new ZipOutputStream(Files.newOutputStream(output, java.nio.file.StandardOpenOption.CREATE_NEW))) {
                for (var entries = source.entries(); entries.hasMoreElements();) {
                    ZipEntry original = entries.nextElement();
                    stream.putNextEntry(new ZipEntry(original.getName()));
                    if (required.containsKey(original.getName())) {
                        stream.write(required.get(original.getName()));
                    } else {
                        try (InputStream bytes = source.getInputStream(original)) {
                            bytes.transferTo(stream);
                        }
                    }
                    stream.closeEntry();
                }
            }
            try (var saved = new ZipFile(output.toFile())) {
                if (source.size() != saved.size() || !Arrays.equals(after, project(saved))) {
                    throw new IllegalStateException("La copia no conserva las partes esperadas.");
                }
                for (var entries = source.entries(); entries.hasMoreElements();) {
                    ZipEntry old = entries.nextElement();

                    ZipEntry same = saved.getEntry(old.getName());
                    byte[] expected = required.get(old.getName());
                    if (expected == null) expected = entryBytes(source, old);
                    if (same == null || !Arrays.equals(expected, entryBytes(saved, same))) {
                        throw new IllegalStateException("Parte alterada: " + old.getName());
                    }
                }
            }
        }
        System.out.println("XLSM verificado: proyecto VBA y codeNames de hojas sin identificador previo.");
    }

    private static String linkSheetCodeName(String original, String nativeCopy) {
        var nativeProperties = PROPERTIES.matcher(nativeCopy);
        if (!nativeProperties.find()) return original;
        var code = CODE_NAME.matcher(nativeProperties.group());
        if (!code.find()) return original;
        var previousProperties = PROPERTIES.matcher(original);
        if (previousProperties.find()) {
            var previousCode = CODE_NAME.matcher(previousProperties.group());
            if (previousCode.find()) {
                if (!previousCode.group(1).equals(code.group(1))) {
                    throw new IllegalStateException("Excel cambio el identificador de una hoja existente.");
                }
                return original;
            }
            int start = previousProperties.start() + "<sheetPr".length();
            return original.substring(0, start) + " codeName=\"" + code.group(1) + "\"" + original.substring(start);
        }
        var root = ROOT.matcher(original);
        if (!root.find()) throw new IllegalStateException("No se encontro el elemento de hoja.");
        int end = root.end();
        return original.substring(0, end) + "<sheetPr codeName=\"" + code.group(1) + "\"/>" + original.substring(end);
    }

    private static byte[] entryBytes(ZipFile file, ZipEntry entry) throws Exception {
        try (var stream = file.getInputStream(entry)) {
            return stream.readAllBytes();
        }
    }

    private static byte[] project(ZipFile book) throws Exception {
        ZipEntry entry = book.getEntry(VBA);
        if (entry == null) throw new IllegalArgumentException("El libro carece de proyecto VBA.");
        try (var stream = book.getInputStream(entry)) {
            return stream.readAllBytes();
        }
    }
}

