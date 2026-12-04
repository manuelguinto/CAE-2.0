# CAE-020 · Inicio de sesión por código desde React local

Responsable y validación: orquestador Codex. 3 de diciembre de 2026. Sin agentes ni servicios externos de IA.

## Diagnóstico confirmado

- React ejecuta primero POST /api/v2/sesiones/codigo. Ante 401, ejecuta POST /api/acceso/validar para conservar el acceso legado de tutores y personal. El 401 de la primera ruta es identidad_no_valida de Spring, antes de emitir un token. La consulta /api/v2/me/escuelas ocurre después de una sesión escolar válida.
- Al comenzar, 5173 apuntaba a 8384, backend del emulador. Ese proceso consulta demo-cae2 / (default) / CAEUsuariosSistema en 127.0.0.1:8287. El documento real está en cae-controlasistenciaescolar / (default) / CAEUsuariosSistema/cae-plataforma-local-cloud.
- La lectura de Cloud mostró documento activo, rol SYSADMIN, EsSuperUsuario y accesoSoloLocal activos, sin escuela. codigoHash está presente, pero su formato no corresponde al verificador admitido. No hay verificador anterior compatible ni campo de huella. Se revisó la forma en memoria. No se puede atribuir la escritura a una persona ni confirmar su procedencia con esos campos.
- Las altas oficiales usan PBKDF2-HMAC-SHA256 con sal en codigoHash y una reserva global HMAC en indicesCodigosEscolares en la misma transacción. La cuenta especial tiene además una vía de lectura directa por identificador reservado que exige un verificador. Una edición directa puede omitir el índice; no se comprobó la existencia de una reserva para el valor incompatible. React envía texto JSON y el backend conserva ceros iniciales.
- La habilitación local en Cloud exige que el backend sea local, ligado a 127.0.0.1, fuera del emulador y con CAE_PLATFORM_LOCAL_CLOUD_DEMO habilitado, además del documento reservado y marcado accesoSoloLocal. Origin y Referer no participan en esa autorización.

## Cambios

- App.jsx y api.js: se aplica el mismo plazo a la sesión principal y al acceso alternativo. Ante error o vencimiento se abandona «Validando…» y se muestra el mensaje correspondiente.
- SystemAccessCodes.java: las cuentas de acceso exclusivamente local nunca comparan un valor en texto plano para autenticarse. La restricción de entorno y la unicidad permanecen vigentes.
- SchoolRestIsolationTest.java: alta oficial, código con ceros iniciales, reintento inválido, denegación de una cuenta marcada solo local y rechazo de un verificador incompatible en ambas rutas.

## Restablecimiento propuesto, sujeto a autorización

1. Limitar la operación a CAEUsuariosSistema/cae-plataforma-local-cloud del proyecto y base indicados. Confirmar el estado activo, las autorizaciones, el bloqueo local y la versión del documento. Obtener el código en un canal local seguro, sin argumentos de consola, archivos, reportes ni salida estándar.
2. Ejecutar la operación de mantenimiento autenticada con ADC local y la misma clave persistente de búsqueda que usa el backend. Aplicar la validación global compartida de SystemAccessCodes, derivar la reserva HMAC y generar un verificador PBKDF2 con sal aleatoria. En una transacción, actualizar codigoHash y la reserva, conservar permisos e identificadores y abortar si el código pertenece a otra cuenta o el documento cambió. La ruta especial usa la credencial reservada por el servidor.
3. Verificar con el titular desde el proxy local. Confirmar que un código incorrecto se rechaza y que el acceso desde un backend fuera del perfil permitido continúa bloqueado. No añadir codigoHuella ni codigoVerificador.
4. No se ejecutó ninguna escritura de recuperación en Cloud. Se requiere autorización expresa antes del paso 2.

## Verificación y entorno final

- El backend sintético respondió 401 identidad_no_valida sin token en codigo, seguido de 200 con valido=false en validar. Esto distingue el rechazo de credencial de la validación de una sesión.
- La lógica de React se ejercitó con un 401 seguido de rechazo alternativo y con un tiempo de espera vencido. En ambos casos mostró un error, desactivó «Validando…» y liberó el intento.
- Vite en 5173 quedó conectado al backend de CAE 2.0 en 8383, con Firestore Cloud y permiso solo para loopback. El GET sin token a /api/v2/me/escuelas devolvió el 401 esperado por el proxy, sin probar la credencial de Cloud.
- El control visual se detuvo porque la herramienta no pudo verificar la URL de la ventana de Chrome. Las pruebas de HTTP y de lógica del cliente no dependen de esa herramienta.
- Prueba de integración aprobada en una base de datos nueva del emulador: creación oficial, inicio de sesión con ceros iniciales, 401 para un código incorrecto, 403 para una cuenta exclusivamente local aun con Origin y Referer locales, y rechazo del formato incompatible en las dos rutas. El acceso real sigue pendiente del restablecimiento autorizado.

## Restablecimiento autorizado y verificado

Se actualizó solo codigoHash de la cuenta indicada y se migró su reserva existente al esquema actual tras comprobar que pertenecía a la misma cuenta. El código se verificó con PBKDF2 y sal, sin publicarlo en el reporte. La API local por 5173 devolvió 200 para la sesión de plataforma, 200 para el listado de escuelas y 200 para la validación de usuario del sistema. Se cerró la sesión de prueba con 204. No se requirió desplegar ni reiniciar el backend. Estado final: completado.
