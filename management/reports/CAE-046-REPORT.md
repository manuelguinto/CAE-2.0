# CAE-046 · Editar alumnos y regenerar código del tutor

Codex directo. Consulta de alumnos ofrece Editar en filas, tarjetas móviles y detalle. El formulario permite editar nombre completo, matrícula, iniciales, estado, grupo y datos del tutor. El identificador y los datos técnicos se conservan. El backend valida ámbito, grupo de destino y matrícula dentro del plantel.

El código se muestra en un campo de solo lectura. Generar código guarda de inmediato un nuevo valor de seis dígitos y su reserva en indicesCodigosEscolares en la misma transacción. La reserva guarda escuelaId e idAlumno; su identificador es una huella HMAC. Se conserva la reserva anterior para evitar reasignar un código revocado, y el login comprueba que el valor vigente coincida. El código manual anterior se puede reemplazar sin editar Firestore directamente.

No se modificaron registros reales ni se desplegó en Cloud.
Validación final de Spring Boot: dos pruebas REST sin fallos. El código nuevo inicia sesión, el anterior devuelve 403 tras regenerar, y se rechazan un grupo y un administrador de otro plantel. Verificación local: React HTTP 200, consulta de edición sin sesión HTTP 401.
Compilación final de React aprobada. Portal disponible en http://127.0.0.1:5173/.
