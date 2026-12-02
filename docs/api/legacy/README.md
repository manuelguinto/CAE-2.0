# API heredada en laboratorio local

La fuente editable en `backend/` conserva la API Spring Boot y los contratos de asistencia. La separación multiinstitución y el rediseño de identidad quedan para otras misiones. La configuración de CAE-008 limita la ejecución a loopback y requiere un emulador local de Firestore para operaciones persistentes.

Con Java 21 y Maven, ejecuta las pruebas desde `backend/` con `mvn test`. Si tienes un emulador Firestore local, inicia el proyecto de laboratorio `demo-cae2` con la base `(default)` y establece `FIRESTORE_EMULATOR_HOST` en `127.0.0.1:<puerto>` antes de ejecutar `mvn spring-boot:run`. La API rechaza destinos ajenos a loopback. Verifica `GET http://127.0.0.1:8080/api/ping` para disponibilidad. Carga únicamente catálogos y eventos ficticios que puedas descartar al terminar.

- [Altas individuales](ALTAS_INDIVIDUALES.md)
- [Exportación de alumnos](EXPORTACION_ALUMNOS.md) y [grupos](EXPORTACION_GRUPOS.md)
- [Horarios](HORARIOS_GRUPOS.md)
- [Importación CSV](IMPORTACION_CSV.md)
