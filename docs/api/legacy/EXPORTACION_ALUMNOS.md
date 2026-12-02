# Exportación de alumnos

La ruta `GET /api/alumnos/exportar` genera un CSV de alumnos para el flujo de actualización de la plantilla. Consulta el servicio `ExportacionAlumnosService` para el orden y mapeo de columnas. En pruebas locales, verifica la cabecera, la codificación de nombres inventados con acentos y el caso de catálogo vacío. El archivo descargado se procesa con las fuentes VBA revisadas cuando exista un libro de prueba.
