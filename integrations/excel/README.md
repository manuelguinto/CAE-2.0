# Fuentes editables de Excel para CAE 2.0

| M?dulo | Funci?n |
| --- | --- |
| HorariosGruposCSV.bas | Exporta grupos y horarios de entrada/salida en CSV |
| ImportarGruposCSV.bas | Valida CSV y actualiza grupos y horarios manteniendo los tipos no incluidos |
| ImportarAlumnosCSV.bas | Valida las 16 columnas de GET /api/alumnos/exportar y actualiza por idAlumno |

Las macros conservan los contratos de CSV, las validaciones, el orden de importaci?n y el tratamiento como texto de identificadores y valores con ceros a la izquierda. Los errores se informan junto al CSV. Los m?dulos leen o escriben archivos locales seleccionados en Excel, sin llamadas a la API. Los scripts de instalaci?n trabajan sobre nombres simples relativos a la carpeta lab de esta integraci?n y abren los libros con macros y actualizaci?n de enlaces desactivadas.

## Reconstrucci?n del libro distribuible

1. En Excel de escritorio aislado, reconstruir un XLSM vac?o a partir de una especificaci?n aprobada de hojas, columnas, tablas, rangos nombrados, f?rmulas y presentaci?n. Las macros y los arneses describen las hojas Control, Alumnos, Grupos y Grupos-Horarios, la tabla tblAlumnos y los encabezados de los intercambios. No contienen el conjunto completo de m?dulos, formularios, controles o f?rmulas del libro hist?rico.
2. Guardar un libro propio de CAE 2.0 en lab/ y revisar su contenido, macros, v?nculos y metadatos. Importar los tres archivos de vba/ con el editor VBA, o ejecutar los instaladores de tools/ con el nombre del archivo y acceso local autorizado al proyecto VBA. Ejemplo desde la ra?z, con un libro sint?tico que ya incluya las hojas y rangos: cscript.exe //nologo integrations/excel/tools/install-import.vbs prueba-local.xlsm.
3. Con conexiones externas bloqueadas, verificar macros, f?rmulas, formatos, tablas y botones, y probar ida y vuelta con CSV sint?ticos. Reci?n entonces aprobar un XLSM de distribuci?n y conectar su descarga en el portal.

Los arneses de tests/excel/ usan libros creados de cero y datos sint?ticos. Sus archivos de trabajo se generan bajo .work/. El arn?s test-parser.py requiere Python 3 y Windows Script Host. Los arneses VBS de integraci?n requieren Excel de escritorio aislado y acceso autorizado al proyecto VBA.

El libro hist?rico y sus respaldos se excluyeron de la migraci?n. Quedan pendientes la especificaci?n aprobada y la comprobaci?n de equivalencia integral del libro reconstruido.
