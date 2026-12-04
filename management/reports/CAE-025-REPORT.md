# CAE-025 · Submenús administrativos y gestión escolar

Responsable: Codex. Referencia visual: componentes administrativos de e1ddc32. Se recuperó Usuarios de Sistema con la tabla, botones y formulario anteriores, y Registro con sus cuatro pestañas, incluidas carga masiva y horarios. Autorizaciones, suspensiones y monitoreo recuperan la organización de sus paneles anteriores con los datos y formularios que admite el contrato escolar. La consulta y el menú administrativo conservan sus componentes. Los informes históricos que requieren operaciones globales siguen fuera del alcance escolar.

El backend autoriza el alta, edición y desactivación de administradores del plantel autenticado. El alta genera un identificador cuando se omite y guarda el código con PBKDF2. La edición y desactivación verifican la escuela, el tipo de cuenta y que el objetivo no sea un superusuario. Un administrador no puede desactivarse a sí mismo ni elevar privilegios. El superusuario de plataforma conserva la gestión global.

Archivos: OnboardingService.java, SchoolRestIsolationTest.java, SystemUsersModule.jsx, AccountWorkspace.jsx, SchoolWorkspace.jsx, SchoolOperation.jsx y escuelas/api.js. React y el backend se ejecutan localmente con la configuración vigente. Las pruebas de alta y edición usan datos ficticios.

## Verificación final

- Compilación React y renderizado local aprobados. Se comprobó el botón Registrar usuario y la presencia de los paneles escolares de autorizaciones, suspensiones, monitoreo y salida. Vite entregó con HTTP 200 los módulos, la plantilla y la guía.
- 10 pruebas REST aprobadas en Firestore aislado. Un administrador pudo crear, editar y desactivar a otro administrador de su escuela. La petición a otra escuela fue rechazada, el rol almacenado permaneció administrativo y la desactivación propia devolvió HTTP 400.
- Frontend 5173 y backend 8383 activos. El proxy contestó HTTP 401 a la consulta sin sesión. No se realizó una prueba visual interactiva en navegador ni una escritura de cuentas en Cloud.
