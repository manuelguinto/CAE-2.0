# CAE-036 · Código del tutor al registrar alumnos

Codex directo. Causa: el alta escolar guardaba el contacto en tutor, pero no asignaba codigoTutorHash.

Se genera un código de seis dígitos con un generador criptográfico cuando se guarda un tutor y el alumno todavía no tiene código. Se conserva cualquier código existente en una edición. El mismo guardado transaccional reserva el código en el índice del proyecto y lo guarda en el alumno del plantel autenticado. Se consulta el índice de códigos del sistema y la colección histórica de alumnos para evitar reutilizar un código registrado allí. El código no se incluye en el listado y se consulta desde el detalle administrativo autorizado.

La corrección abarca persistencia y consulta administrativa. La vía histórica de inicio de sesión del tutor sigue leyendo CAEAlumnos. No se migró ni duplicó información ni se implementó en esta misión un inicio de sesión para alumnos de la colección institucional. Los códigos existentes fuera del índice de reservas no fueron migrados.

Cambios: SchoolDomainService.java, SchoolRepository.java, SystemAccessCodes.java, SchoolIsolationTest.java y SchoolRestIsolationTest.java. Sin despliegue en Cloud. El backend del portal local conserva Firestore Cloud; la prueba autorizada con datos ficticios se ejecuta en la base aislada de QA.
Prueba REST final: Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 23.80 s -- in mx.edu.cetis117.asistencia.rest.SchoolRestIsolationTest. El alta nueva guarda un código de seis dígitos; la edición lo conserva y el administrador del otro plantel recibe 404. En el primer ensayo la fixture ya tenía un valor preexistente y la prueba esperaba generación; se ajustó para validar explícitamente conservación y usar un alumno nuevo. Verificación del entorno local: React respondió HTTP 200 y el detalle sin sesión devolvió HTTP 401.
