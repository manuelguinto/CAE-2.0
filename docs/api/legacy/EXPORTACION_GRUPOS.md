# Exportación de grupos

La ruta `GET /api/grupos/exportar` permite recuperar el catálogo de grupos para el intercambio con Excel. Verifica el contrato en el controlador y el servicio de exportación, y toma sus pruebas como referencia de las columnas. En laboratorio compara la salida con los grupos sintéticos cargados e incluye un caso con horarios vacíos.
