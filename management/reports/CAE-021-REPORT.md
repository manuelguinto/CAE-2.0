# CAE-021 · Recuperación del módulo administrativo escolar

El menú anterior de la captura coincide con la estructura de AdminDashboard del árbol Git. La versión local reducía el área escolar a un catálogo conjunto. Se restauró la navegación horizontal y la pantalla inicial de consulta usando AdminStudents y las rutas escolares autenticadas. Se mantuvo la vista de plataforma y su formulario de alta de escuela.

Gemini Flash Lite propuso una distribución de módulos, separación por sesión y casos de aislamiento en una solicitud sintética, sin llamadas a herramientas. Al contrastar el resultado con las capturas, Codex usó el menú horizontal de la referencia en lugar del lateral ilustrativo y omitió el identificador de escuela de los formularios. Las imágenes se inspeccionaron localmente. No se reprodujeron datos de las capturas en este reporte.

| Módulo | Implementación | Diferencia pendiente frente a la referencia |
| --- | --- | --- |
| Consulta | Tabla existente, filtros por grupo, nombre e iniciales, paginación y registro de asistencia | Usa los campos disponibles en la API escolar |
| Registro | Altas existentes de grupo, alumno y horario, plantilla y exportaciones | Conserva el contrato escolar actual |
| Autorizaciones | Alumno o grupo, periodo y límite opcional de entrada | Conserva la semántica de la API escolar |
| Suspensiones | Alta, consulta y cancelación por alumno | Usa selección por alumno |
| Monitoreo | Resumen por fecha y grupo, CSV | Sin recuperar informes exclusivos del flujo anterior |
| Usuarios | Alta escolar desde el botón del módulo para el superusuario del plantel | El administrador sin ese rol conserva la restricción del backend |
| Documentación | Guía web existente | Ninguna en el enlace |
| Salida general | Confirmación y autorización circunscrita a la escuela de la sesión | Usa el intervalo de validez que admite el servicio actual |
| Plataforma | Conserva menú, listado y alta de escuela | Conserva los roles y el contrato actuales |

Cambios únicamente en React. Cloud, backend y contratos REST quedaron intactos. Compiló React y Vite local sirvió los módulos y la guía con HTTP 200. No se capturó evidencia nueva del navegador ni se hizo una prueba completa de escritura de cada pantalla con dos escuelas. Las capturas recibidas se usaron como referencia visual.

La comprobación REST adicional en el emulador agotó el plazo de 90 segundos durante el inicio de sesión ficticio. No se ejercitaron las operaciones de esa prueba. La compilación y la respuesta HTTP de los recursos de React sí se verificaron.
