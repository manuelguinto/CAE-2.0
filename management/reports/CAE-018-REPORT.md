# CAE-018 · Credenciales y alta escolar

Responsable y validación: Codex en la sesión principal, por tratar credenciales y transacciones. Inicio 3 de diciembre de 2026. Sin agentes adicionales ni IA externa.

## Cambios

- Alta de escuelas en React y REST sin nombre de usuario. El servidor genera el identificador del nuevo superusuario y conserva los identificadores anteriores.
- React conserva los códigos como texto. Los formularios de alta y el acceso por código aceptan desde un carácter. Un campo de edición vacío conserva la credencial. El secreto de plataforma definido por variables de entorno mantiene su política propia.
- Los nuevos códigos se escriben exclusivamente en codigoHash con un verificador PBKDF2-HMAC-SHA256, sal aleatoria y 600 000 iteraciones. La reserva global vive en indicesCodigosEscolares, con un identificador HMAC y una referencia al propietario. La reserva y la actualización se confirman en la misma transacción. Si falta CAE_CODE_LOOKUP_KEY, las escrituras que asignan un código fallan de forma segura.
- La unicidad abarca todas las escuelas porque el acceso web empieza con el código, antes de saber la escuela. Se preserva la comprobación contra códigos de tutor ya registrados. Un código reservado por otra persona devuelve 409 sin identificar a su titular. La compatibilidad consulta los verificadores históricos para detectar duplicados aunque tengan sales distintas.
- Archivos: SchoolPortal.jsx, LoginView.jsx, SystemUsersModule.jsx y escuelas/api.js. Backend: OnboardingService, SystemAccessCodes, UsuarioSistemaService, AdministracionUsuarioSistemaService, CrearUsuarioSistemaRequest, SchoolRestErrors y ApiExceptionHandler. Pruebas: SchoolRestIsolationTest. No se eliminaron archivos.

## Inventario y procedimiento propuesto de limpieza

El inventario se hizo sobre código y registros sintéticos. Queda pendiente clasificar los documentos de Cloud, ya que esta ejecución usa exclusivamente datos ficticios. Eliminar los campos anteriores sigue sujeto a aprobación expresa.

| Formato observado en los flujos | Acción propuesta |
| --- | --- |
| codigoHash PBKDF2 indexado y comprobable | Mantenerlo. Verificar que la reserva identifique al documento correcto. |
| codigoHash PBKDF2 anterior, sin índice comprobado | Conservar el verificador y la búsqueda de compatibilidad. Completar la reserva al restablecer o verificar el código con su titular. |
| codigoVerificador PBKDF2 anterior | Copiar el verificador en formato anterior a codigoHash, sin volver a hashear el verificador. Conservar temporalmente ambos campos. Validar inicio de sesión y unicidad. Una huella anterior por sí sola no prueba el código. |
| codigoHash legado que almacenaba un código literal | Convertir el literal localmente a PBKDF2 y crear la reserva HMAC en una operación atómica. Evitar exportar el valor, incluirlo en reportes o consultarlo desde el navegador. |
| Ausente, malformado, ambiguo, duplicado o formato no reconocido | Retener los campos y revisar el caso. Si no se puede demostrar la correspondencia con el código anterior, restablecerlo. |

1. Con autorización separada para la fase de datos, ejecutar una revisión de solo lectura en CAE 2.0, sin exportar credenciales. Contar los formatos anteriores, casos ambiguos y reservas incoherentes. Verificar que todos los escritores usen la misma clave HMAC estable. Preparar un respaldo protegido y evitar escritores de la versión anterior durante la migración.
2. Ensayar la conversión con dos escuelas ficticias. Para un código duplicado o que requiera restablecimiento, un administrador autorizado verifica a la persona por un canal separado, cambia el código en el flujo de edición autorizado para ese registro y entrega el nuevo valor por un canal privado. Confirma acceso y escuela con el titular, sin pedirle el valor anterior. Si la cuenta carece de un flujo habilitado para su administrador, preparar una intervención de plataforma autorizada antes de limpiar.
3. Para hashes con sal, la huella global no se puede reconstruir sin el código original. Si no existe una reserva comprobable, conservar la lectura de compatibilidad hasta verificar el código con el titular o restablecerlo. Reconciliar reservas obsoletas o inconsistentes antes de eliminar campos.
4. Tras una prueba de acceso por formato y escuela, presentar el plan de cambios y solicitar autorización expresa para eliminar codigoHuella y codigoVerificador. Retirar la lectura de compatibilidad únicamente después de confirmar que no quedan registros dependientes. Los escritores anteriores no son una reversión compatible con los hashes nuevos.

La transición tiene un coste de lectura y verificación sobre el catálogo histórico. Admitir códigos de un carácter reduce su resistencia a intentos de adivinación. La sal y la transacción protegen el almacenamiento y la unicidad, respectivamente. Esta misión no cambia el control de intentos vigente.

## Verificación de interfaz y alcance

- Compilación local de React completada. Prueba del cliente HTTP comprobó el texto exacto del rechazo y el envío del código en JSON con ceros iniciales.
- El login React envía el código por POST, también cuando usa la ruta de acceso anterior. Archivos adicionales afectados por ese cambio: frontend/src/api.js, AccesoController y AccesoService. Los consumidores antiguos conservan el GET existente.
- Validé la estructura JSON del seguimiento y la resolución de los enlaces relativos en disco. La ficha contiene los pasos para repetir las pruebas.
- La ejecución de pruebas usa Firestore aislado con proyecto sintético. No se realizó un despliegue, un reinicio del backend conectado a Cloud ni una operación sobre registros existentes.

## Resultado final

- Backend: 51 pruebas aprobadas, 0 fallos, 0 errores, 0 omitidas. Incluye la creación sin nombre de usuario, acceso de un carácter, ceros iniciales y rechazo del código vacío, edición con el mismo código y con el campo omitido, hash compatible sin índice, verificador en campo anterior y conflicto entre escuelas.
- Concurrencia: dos solicitudes simultáneas para el mismo código devolvieron HTTP 201 y HTTP 409. También se comprobó el conflicto con un hash histórico sin índice.
- Estado: implementación verificada. Inventario y limpieza de Cloud pendientes de autorización. Finalización: 2026-12-03T11:00:35.0277240-06:00.
