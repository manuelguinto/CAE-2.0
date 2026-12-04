# CAE-024 · Corrección del menú administrativo y edición de usuarios

Responsable: Codex. La regresión de CAE-023 enviaba las sesiones escolares al catálogo simplificado y sustituyó la edición por un directorio de lectura. Se recuperaron la cabecera, los siete accesos y la consulta de alumnos como pantalla inicial. Los formularios de registro, autorizaciones, suspensiones, monitoreo y salida general siguen conectados a la sesión escolar. Usuarios de Sistema presenta el directorio existente del plantel.

La plataforma conserva la creación de escuelas y vuelve a mostrar Editar por usuario. El nuevo PUT /api/v2/usuarios-sistema/{documentoId} exige una sesión de plataforma. Actualiza nombre, rol operativo, puesto y estado; la escuela y la marca EsSuperUsuario no se modifican. Un código nuevo se guarda con PBKDF2 y reserva de unicidad. Un campo de código vacío conserva el anterior.

Archivos: AccountWorkspace.jsx, SchoolWorkspace.jsx, OnboardingController.java, OnboardingService.java y SchoolRestIsolationTest.java. La presentación reutiliza AdminFrame.jsx, AdminStudents.jsx y SchoolOperation.jsx. Las pruebas de edición usan usuarios ficticios en Firestore aislado. El entorno accesible queda en http://127.0.0.1:5173/ con el backend en 8383.

## Resultados

- React compiló. El renderizado ficticio confirmó que el administrador escolar abre Consulta de alumnos, ve los siete módulos y carece de alta global. La sesión de plataforma conserva Crear escuela.
- 10 pruebas REST aprobadas en Firestore aislado. La sesión de plataforma editó a un usuario ficticio y conservó su escuela y marca de privilegio. La misma edición con una sesión escolar recibió HTTP 403.
- React 5173 y Spring Boot 8383 reiniciados. El directorio de plataforma devolvió HTTP 200 mediante el proxy. La ruta de edición devolvió 404 para un identificador inexistente. La edición válida se verificó exclusivamente con datos ficticios.
