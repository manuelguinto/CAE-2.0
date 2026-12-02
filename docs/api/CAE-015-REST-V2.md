# REST v2 de CAE 2.0 · CAE-015

Consulta el [modelo aprobado](../architecture/CAE-015-DESIGN.md) y el [mapa de colecciones](../architecture/CAE-015-DIAGRAMA.html).

## Identidad y ámbito

Las solicitudes usan Authorization Bearer. GET /api/v2/me/escuelas devuelve una lista de objetos con escuelaId y nombre. La API comprueba cuenta, membresía y escuela activas. Para cada operación escolar, coloca la escuela elegida en /api/v2/escuelas/{escuelaId}. Un selector adicional en consulta o cabecera X-Escuela-Id, si se incluye, debe aparecer una vez y coincidir. Cada transacción vuelve a comprobar los permisos. El cliente utiliza el nombre visible de la escuela como confirmación del contexto, mientras que la API decide el acceso a partir de la membresía vigente. El lector solo opera en su escuela y con su permiso propio.

Para laboratorio, el verificador HS256 requiere habilitación expresa, servidor y Firestore en loopback, clave efímera de al menos 32 bytes e identificadores de emisor y audiencia configurados. El token requiere sub, tipo PERSONA o DISPOSITIVO, iss, aud, iat y exp. Los dispositivos incluyen escuelaId y versionCredencial. El límite de vigencia es de 15 minutos. Ninguna clave se incorpora a React, Excel o firmware. La integración de un emisor real se decide y verifica por separado.

## Operaciones implementadas

Los sufijos de la tabla se resuelven bajo el prefijo escolar. Un listado JSON es un objeto indexado por identificador. Las fechas de eventos se envían como instantes ISO 8601 y las fechas de monitoreo como el día escolar yyyy-mm-dd.

| Método y sufijo | Solicitud y resultado |
| --- | --- |
| GET /grupos, /alumnos | Listados autorizados con 200 |
| PUT /grupos/{grupoId} | JSON nombre, 204 |
| PUT /alumnos/{alumnoId} | JSON nombre y grupoId, 204. Grupo activo en la misma escuela |
| GET /grupos/{grupoId}/horarios | Horarios del grupo, 200 |
| PUT /grupos/{grupoId}/horarios/{horarioId} | JSON entrada y salida en hora local, 204 |
| GET /alumnos/{alumnoId}/registros | Registros del alumno visible, 200 |
| GET /alumnos/{alumnoId}/suspensiones | Suspensiones del alumno con permiso de gestión, 200 |
| POST /suspensiones | JSON id, alumnoId, inicio, fin opcional y motivo, 201 |
| DELETE /suspensiones/{suspensionId} | Cancelación lógica, 204 |
| POST /autorizaciones | JSON id, tipo ALUMNO/GRUPO/GENERAL, inicio, fin y motivo. Referencias aplicables alumnoId, grupoId y registroId. Para entrada se admite direccion ENTRADA y horaEntradaLimite. Devuelve 201 |
| POST /asistencia/eventos | JSON eventoId, referenciaLector, instante y direccion ENTRADA/SALIDA. Opcionales registroId y autorizacionId. Devuelve 200 con registroId. El mismo evento y contenido conserva el registro |
| GET /monitoreo, /monitoreo/exportacion | Consulta fecha y grupoId opcional. Resumen JSON o CSV de grupos visibles |
| GET /alumnos/exportacion, /grupos/exportacion | CSV del plantel con permiso EXPORTAR. Alumnos admite un filtro grupoId |
| POST /alumnos/importaciones, /grupos/importaciones | Cuerpo text/csv con permiso IMPORTAR y respuesta JSON filasProcesadas |

## Archivos CSV

CSV de comas en UTF-8, con encabezados idAlumno,idGrupo,matricula,nombre para alumnos e idGrupo,nombre para grupos. La carga admite una columna opcional escuelaId. Cuando exista, debe coincidir con la ruta en cada fila. Se aceptan hasta 100 filas y 128 KiB por solicitud. Cualquier fila inválida detiene la transacción. Las claves de tutor y de lector se mantienen fuera de los archivos. Las exportaciones neutralizan celdas que una hoja de cálculo podría interpretar como fórmulas.

## Respuestas

| HTTP | Interpretación |
| --- | --- |
| 400 | JSON, filtro o selector inválido |
| 401 | Credencial ausente o inválida |
| 403 | Identidad activa sin permiso en una escuela accesible |
| 404 | Escuela o recurso no disponible para ese actor. La respuesta no distingue un recurso ajeno de uno inexistente |
| 422 | Archivo inválido o fila con datos o referencias inválidas |

Las respuestas de v2 llevan Cache-Control no-store. El contrato anterior se conserva para la demostración local durante la transición. Las etapas de React, XLSM y Arduino deberán verificar su propia integración con v2.

La especificación [OpenAPI 3.0](CAE-015-REST-V2.openapi.json) enumera las rutas. GET /alumnos permite q por nombre o ID y grupoId, ambos sobre resultados ya acotados. GET /membresias lista la proyección de membresías; PUT /membresias/{uid} guarda rol, activo, permisos y grupos para una cuenta existente. La API mantiene su referencia privada en la misma transacción.

En asistencia, 409 indica que el mismo eventoId ya se recibió con contenido distinto. Una retransmisión idéntica devuelve el mismo registroId y no genera otro registro. La prueba HTTP de dos lectores ficticios verificó ese comportamiento y ambos rechazos cruzados.
