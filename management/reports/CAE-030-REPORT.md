# CAE-030 · Altas de alumnos y grupos por plantel

La persistencia escolar usa escuelas/{escuelaId}/alumnos/{alumnoId} y escuelas/{escuelaId}/grupos/{grupoId}. El segmento escuelaId se autoriza contra la sesión y los alumnos solo pueden vincularse a grupos válidos de ese plantel. No se añadió un campo de escuela controlado por el cliente ni se duplicaron colecciones en la raíz.

Se habilitó Datos del tutor en Alta de alumno. El PUT escolar acepta un objeto tutor opcional con nombre, parentesco, teléfono, teléfono alternativo y correo. El backend valida su forma y longitud, conserva los teléfonos como texto y guarda los datos dentro del documento escolar. Las actualizaciones que omiten tutor conservan el existente. La proyección del listado de alumnos no publica esos datos.

La aplicación de desarrollo usa el backend en 8383 y Firestore Cloud del proyecto cae-controlasistenciaescolar y base (default). La consulta de solo lectura encontró un documento en la colección de grupo alumnos. Las pruebas de escritura se ejecutaron por separado con datos ficticios y no se escribieron datos de prueba en Cloud.

Archivos: CatalogRegistration.jsx, catalogClient.js, SchoolDomainController.java, SchoolDomainService.java y SchoolRestIsolationTest.java.

## Verificación final

React compiló y el adaptador envió el objeto tutor con datos ficticios y teléfonos en texto. La prueba REST aprobó en un entorno de prueba aislado: persistencia del tutor en el plantel, omisión en el listado y rechazo de un grupo de otro plantel. La aplicación local y Spring Boot se reiniciaron con Cloud, con HTTP 200 para React y 401 en la ruta protegida sin sesión. La lectura de Cloud confirmó la existencia de la subcolección escolar de alumnos.
