# CAE-015 · Etapa 5 · Excel VBA

La plantilla de v2 se distribuye como una copia adicional. Las macros v2 cargan o descargan archivos CSV en el backend de laboratorio, bajo la escuela elegida y un permiso validado por el backend. El libro se conserva independiente del demo anterior.

## Uso

Abre el XLSM v2 en Excel de escritorio. Las macros de la API aparecen con Alt+F8 como CaeV2CargarAlumnos, CaeV2CargarGrupos, CaeV2DescargarAlumnos y CaeV2DescargarGrupos. El proceso de Excel recibe una credencial temporal del laboratorio; se conserva exclusivamente en memoria durante la llamada. Selecciona la escuela y el CSV correspondiente.

Para alumnos, el encabezado es idAlumno,idGrupo,matricula,nombre. Para grupos es idGrupo,nombre. El encabezado opcional escuelaId se valida contra la escuela activa en cada fila. Las macros v2 usan un CSV de ese esquema. Los botones históricos conservan su formato y no convierten archivos al esquema v2. Los horarios continúan en la hoja y el flujo histórico de CSV, mientras la configuración v2 se opera por su API propia.

## Pruebas

En Excel COM se importó el mismo módulo VBA en un libro desechable y se ejecutaron ocho verificaciones con el backend del emulador dedicado. Se confirmó alta en A, rechazo 422 de un lote que incluía un grupo exclusivo de B, ausencia de escrituras parciales, exportaciones separadas, rechazo 403 al tutor y ausencia de archivo para el acceso denegado. Los valores de prueba se generaron en memoria. El comando reproducible es node tests/escuelas/excel-v2.mjs.

El responsable Excel fue /root/excel015. El orquestador /root conectó la descarga y ejecutó la prueba de transporte. Se añadieron CaeCsvV2.bas, la copia XLSM, el empaquetador y las pruebas de laboratorio. Sin eliminar archivos.

Resultado de preservación confirmado. El candidato inicial cambiaba solo xl/vbaProject.bin. Al reabrirlo Excel requirió persistir el nombre de código de tres hojas. En el archivo final cambiaron el proyecto VBA y únicamente esos identificadores internos de las tres hojas. Excel confirmó cuatro hojas, 10 componentes VBA frente a 9 y texto original de los nueve componentes. Se conservaron fórmulas, celdas, tablas, estilos y dibujos. Original de demostración preservado. [Plantilla v2](../../frontend/public/plantillas/CAE2-Carga-Masiva-V2.xlsm).

