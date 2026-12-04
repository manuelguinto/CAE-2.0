# CAE-018 · Credenciales de usuarios del sistema y alta escolar

Solicitud del Product Owner: conservar codigoHash como único campo de credencial, mantener accesos compatibles, retirar el nombre de usuario del alta de escuela, admitir códigos de longitud libre, asegurar unicidad concurrente y global, y probar con datos ficticios. Preparar la limpieza sin eliminar campos sin autorización. Sin acceso a CAE 1.0, datos reales, commits, push ni despliegues.

Responsable: Codex, revisión de seguridad y compatibilidad en la sesión principal por tratar credenciales y transacciones. Sin envío externo. Alcance: React, backend, pruebas y seguimiento de esta misión. Estimación: una sesión. Hitos: inventario 20%, contrato y credenciales 40%, integración 60%, pruebas 80%, entrega 100%.

## Instrucciones originales

Corrige en CAE 2.0 el almacenamiento del código de acceso de los usuarios del sistema y el formulario de creación de escuelas. Sigue AGENTS.md y management/WORKFLOW.md para registrar, validar y reportar la misión.

1. Conservar `codigoHash` como único campo de credencial

En `CAEUsuariosSistema`, usa el campo existente `codigoHash` como único campo de credencial del usuario. Retira `codigoHuella` y `codigoVerificador` de los modelos, escrituras y flujos de autenticación cuando se haya resuelto la compatibilidad con los registros existentes.

Antes de preparar la limpieza de Firestore, revisa qué registros ya tienen un `codigoHash` válido y qué ocurriría con los que dependan de los campos que se van a retirar. Conserva los accesos vigentes siempre que el formato lo permita. Si algún usuario requiere restablecer su código, documenta cómo hacerlo antes de aplicar la limpieza. Solicita mi autorización antes de eliminar campos de registros existentes en Firestore.

2. Quitar «Nombre de usuario» del formulario de creación de escuela

Elimina el campo visible «Nombre de usuario», su validación y su envío en la solicitud de creación. Ajusta el backend para que la creación de la escuela funcione sin ese dato. Si `idUsuario` es necesario como identificador interno, asígnalo en el servidor siguiendo las convenciones del proyecto. Conserva los identificadores de los usuarios existentes.

3. Permitir códigos de longitud libre y evitar duplicados

Quita el mínimo de caracteres en React y en el backend. Acepta códigos de un solo carácter, conserva los ceros iniciales y evita exigir una combinación particular de letras, números o símbolos. Trata el código como texto. Un código vacío no puede usarse para iniciar sesión.

Valida la unicidad en el backend al crear un usuario o cambiar su código. Si el mismo código ya identifica a otra persona, rechaza el guardado y muestra «Ese código de acceso ya está en uso», sin revelar quién lo tiene. Permite que una persona conserve su propio código al editar sus datos.

Aplica la unicidad entre escuelas si el inicio de sesión identifica a la persona solo por el código. Si existe un contexto de escuela autenticado antes de identificar al usuario, documenta el alcance de unicidad que corresponde a ese flujo. La validación debe detectar dos códigos iguales aunque sus hashes sean distintos por el uso de sal y evitar que dos solicitudes simultáneas asignen el mismo código. Conserva el esquema seguro de hashing y no guardes ni registres el código en texto claro.

4. Verificar y entregar

Prueba con datos ficticios la creación de una escuela sin nombre de usuario, el acceso con un código de un carácter, la conservación de ceros iniciales, la edición sin cambiar el código, el rechazo de un duplicado y el intento de guardado simultáneo. Verifica el acceso de los usuarios que ya tienen un `codigoHash` válido y cubre el caso entre dos escuelas según el flujo de autenticación.

Entrega los cambios de React y backend, los resultados de las pruebas y el procedimiento propuesto para limpiar los registros existentes. Trabaja exclusivamente en CAE 2.0. No accedas a CAE 1.0, no uses datos reales y no hagas commits, push ni despliegues.
