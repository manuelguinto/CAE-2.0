import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

class SanitizeTemplate {
    public static void main(String[] args) throws Exception {
        if (args.length != 2 || Files.exists(Path.of(args[1]))) {
            throw new IllegalArgumentException("Indica libro de origen y ruta de destino nueva.");
        }
        try (var in = new ZipInputStream(Files.newInputStream(Path.of(args[0])));
             var out = new ZipOutputStream(Files.newOutputStream(Path.of(args[1])))) {
            for (ZipEntry entry; (entry = in.getNextEntry()) != null; ) {
                String name = entry.getName();
                out.putNextEntry(new ZipEntry(name));
                switch (name) {
                    case "xl/workbook.xml" -> out.write(readXml(in)
                            .replaceAll("(?s)<mc:AlternateContent\\b[^>]*>\\s*<mc:Choice\\b[^>]*>\\s*<x15ac:absPath\\b[^>]*/>\\s*</mc:Choice>\\s*</mc:AlternateContent>", "")
                            .getBytes(StandardCharsets.UTF_8));
                    case "docProps/core.xml" -> out.write(readXml(in)
                            .replaceAll("(?s)<dc:creator(?:\\s[^>]*)?>.*?</dc:creator>", "<dc:creator>CAE 2.0</dc:creator>")
                            .replaceAll("(?s)<cp:lastModifiedBy(?:\\s[^>]*)?>.*?</cp:lastModifiedBy>", "<cp:lastModifiedBy>CAE 2.0</cp:lastModifiedBy>")
                            .getBytes(StandardCharsets.UTF_8));
                    default -> in.transferTo(out);
                }
                out.closeEntry();
            }
        }
    }

    private static String readXml(InputStream input) throws Exception {
        return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    }
}
