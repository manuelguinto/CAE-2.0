# CAE-023 · Acceso de plataforma, credenciales y directorio escolar

Solicitud: incorporar vista de plataforma, conservar hashing de administradores y limitar el directorio a la escuela o a toda la plataforma según la sesión. Ejecutar React y REST localmente. Sin cambios visuales fuera de estos flujos.

Responsable: Codex. Hitos: inventario 20%, autorización y hashing 40%, React 60%, pruebas 80%, arranque local 100%. Firestore Cloud se conserva para el arranque local y el emulador se usa para pruebas con altas ficticias.

## Implementación

React mantiene la vista anterior para los accesos de tutor y personal legado. El inicio por código abre la vista de plataforma o del plantel según la sesión validada. El directorio protegido deriva la escuela de esa sesión y no recibe un selector de escuela del cliente. El operador global ve todos los registros. Un superusuario de plantel conserva su alcance escolar y puede crear administradores del mismo plantel.
