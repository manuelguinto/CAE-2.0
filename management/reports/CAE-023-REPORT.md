# CAE-023 · Plataforma, credenciales y directorio escolar

Responsable: Codex. Cambios locales en CAE 2.0. Sin despliegue en Cloud Run ni cambios manuales en Firestore.

- Se reincorporó la sesión por código en la pantalla de inicio. Los operadores globales ven Configuración de sistema, el alta escolar y el directorio. El superusuario escolar conserva el alta del administrador de su plantel.
- GET /api/v2/usuarios-sistema consulta todos los registros solo para PLATAFORMA. Para ADMINISTRADOR y SUPERUSUARIO escolar, la consulta a CAEUsuariosSistema filtra escuelaId de la sesión. La respuesta omite credenciales e incluye la escuela. Los usuarios legados sin plantel no ganan acceso a otros registros.
- Las altas y cambios de código reutilizan el verificador no reversible PBKDF2-HMAC-SHA256 con sal en codigoHash y su índice HMAC. Los códigos se envían como texto, conservan ceros iniciales y no se migraron registros existentes.
- Archivos: OnboardingController.java, OnboardingService.java, SchoolRestIsolationTest.java, App.jsx, api.js, LoginView.jsx, AccountWorkspace.jsx, escuelas/api.js y vite.config.js.
- React se compiló. El perfil local carga Vite en 5173 y Spring Boot en 8383 con Firestore Cloud. Las altas de prueba se realizan solo en el emulador.

## Verificación final

- 10 pruebas REST con Firestore aislado, todas aprobadas. La plataforma ve usuarios de dos escuelas; el administrador ve únicamente la suya, y un intento de seleccionar otra mediante el parámetro escuelaId recibe HTTP 400. El código del nuevo administrador se guardó como PBKDF2 y permitió iniciar sesión conservando los ceros iniciales. El listado no incluyó hashes.
- React compiló y el renderizado ficticio mostró el alta global para plataforma y el acceso a Usuarios de Sistema para el administrador escolar.
- Desde 5173, el inicio de sesión real de plataforma, el listado de escuelas y el directorio devolvieron HTTP 200. Se cerró la sesión de prueba. Arranque local verificado: React 5173 y REST 8383.
