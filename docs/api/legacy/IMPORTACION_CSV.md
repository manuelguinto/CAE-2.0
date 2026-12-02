# Importación CSV

Importa primero grupos y luego alumnos. La importación de grupos usa `/api/grupos/importar`. El controlador `DatosController` documenta las rutas, el formato multipart y las variantes de importación disponibles. El servicio `ImportacionService` define columnas, errores de validación y el tratamiento de filas. Prueba con un CSV generado desde cero que incluya acentos, comillas, un grupo inexistente y un duplicado. La limpieza de catálogos y la limpieza total deben reservarse a una base de laboratorio desechable.
