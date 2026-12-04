# CAE-048 · Preservar datos al editar alumnos

Codex directo. El editor ya no muestra ni envía matrícula o iniciales. El servidor ignora esos atributos incluso si una versión anterior del formulario los envía. Se envían solo campos cambiados y con valor, incluido el administrador que cambia un dato del tutor; el backend mezcla los campos de contacto y conserva los anteriores que llegaron vacíos u omitidos. El proceso de alta conserva su esquema.

El detalle administrativo resuelve al alumno y sus registros por identificador dentro del plantel. Ahora abre también el historial de alumnos inactivos sin matrícula ni iniciales. Para la búsqueda por iniciales se usan las guardadas y, si faltan, se obtienen a partir del nombre en la interfaz. No se sobreescribieron ni se reconstruyeron datos históricos en Firestore.

Sin despliegue Cloud ni operaciones sobre registros reales.
Resultados: dos pruebas REST aprobadas y React compilado. Se preservaron matrícula, iniciales y contacto previo pese a valores vacíos. Se abrió una bitácora ficticia sin matrícula ni iniciales. El primer ensayo falló por una interfaz interna retirada durante la limpieza; se restauró y pasó la repetición. React local HTTP 200 y detalle sin sesión HTTP 401.
