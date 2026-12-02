# Arquitectura multiinstitución de CAE 2.0

**Misión CAE-007 · Propuesta para revisión del Product Owner**

Cada escuela es una institución con un identificador interno e inmutable, `tenantId`. Comparte la aplicación y los servicios de CAE 2.0 con otras escuelas. Sus administradores gestionan sus usuarios, grupos, alumnos, asistencia, dispositivos y marca dentro del ámbito institucional. Una persona puede pertenecer a varias escuelas y tener permisos distintos en cada una.

## Decisión de arquitectura

| Alternativa | Beneficio | Compromiso |
| --- | --- | --- |
| Aplicación, API y Firestore compartidos con rutas por institución | Un despliegue por ambiente, alta institucional sin infraestructura adicional y consultas naturalmente acotadas | El servicio compartido debe aplicar el aislamiento lógico. La capacidad y el impacto de incidentes de infraestructura se comparten |
| Aplicación y API compartidas con bases por institución | Mayor separación de datos y operación de copias por institución, según el diseño concreto | Más aprovisionamiento, credenciales o permisos, enrutamiento y administración de índices |
| Infraestructura dedicada por institución | Mayor separación de infraestructura y configuración | Más despliegues, supervisión y mantenimiento por escuela |

Se propone la primera opción para el lanzamiento. Se reconsiderará si aparecen requisitos de residencia, recuperación, capacidad o aislamiento que exijan infraestructura dedicada. Mantener la persistencia detrás de repositorios que reciben un contexto institucional facilita una futura separación. Cada ambiente de CAE 2.0 tendrá recursos y credenciales propios, independientes de CAE 1.0.

## Componentes y límites de confianza

```mermaid
flowchart LR
  Web["Portal React · Firebase Hosting"] --> API["API Spring Boot · Cloud Run"]
  Device["Dispositivos escolares"] --> API
  Web --> Identity["Proveedor de identidad"]
  API --> Jobs["Procesadores de tareas"]
  API --> Data["Firestore · datos por institución"]
  Jobs --> Data
  API --> Files["Almacenamiento · marca y archivos privados"]
  Jobs --> Files
```

| Componente | Responsabilidad |
| --- | --- |
| React en Firebase Hosting | Autenticación, selector de institución, interfaz administrativa y aplicación de tema. Limpia estado y caché privados al cerrar sesión o cambiar de escuela |
| Proveedor de identidad | Emite tokens para identificar cuentas. Se propone Firebase Authentication, sujeto a la decisión de integración |
| Spring Boot en Cloud Run | Verifica identidad, resuelve contexto institucional, autoriza cada operación y aplica reglas de negocio |
| Cloud Firestore | Guarda membresías, configuración y datos de cada institución bajo su ruta |
| Almacenamiento de objetos | Separa logotipos publicados, cargas temporales y exportaciones privadas mediante ubicaciones y permisos diferenciados |
| Procesadores de tareas | Ejecutan importaciones, exportaciones y agregados con un contexto institucional explícito y con identidad de servicio propia |

La API es el punto de entrada para datos privados. El navegador presenta el token emitido por el proveedor de identidad y los dispositivos presentan su propia credencial. Ambos canales usan HTTPS y carecen de acceso directo a Firestore. Las cuentas de servicio usan IAM con permisos mínimos. El SDK de servidor está gobernado por IAM y omite las reglas de seguridad de Firestore, por lo que el aislamiento de las operaciones de servidor depende de la autorización y sus repositorios. Las reglas del acceso cliente deben denegar el acceso directo. [Condiciones de reglas de Firestore](https://firebase.google.com/docs/firestore/security/rules-conditions)

## Identidad y autorización

1. El backend valida firma, emisor, audiencia y vigencia del token. Obtiene el identificador de usuario de la identidad verificada.
2. El selector devuelve únicamente las instituciones con membresía activa de ese usuario. La URL institucional usa un alias público y la API identifica el ámbito solicitado de forma explícita. Si el usuario tiene varias instituciones o falta el ámbito, la selección debe resolverse antes de operar.
3. La API resuelve el identificador interno, valida que la institución esté activa y consulta la membresía para esa institución. Las identidades de dispositivo siguen el vínculo descrito en la sección de integraciones. El alias, un encabezado o un campo recibido son selectores sin autoridad.
4. La autorización evalúa rol, operación y alcance sobre el recurso. El contexto validado contiene al actor, su institución y permisos. Se pasa explícitamente a servicios, repositorios y trabajos. Los identificadores relacionados se validan bajo la misma institución antes de leer o escribir.
5. Se deniega por defecto ante identidad, membresía, ámbito, permiso o recurso inválido. Las respuestas de acceso deben evitar revelar la existencia de datos ajenos. La suspensión y la revocación bloquean nuevas operaciones aunque el token de identidad conserve vigencia. Se consulta la autorización vigente y se revalida al iniciar trabajos privados y antes de publicar resultados.

| Rol | Facultades propuestas |
| --- | --- |
| Operación de plataforma | Alta, suspensión y soporte de instituciones. El rol por sí solo carece de acceso a expedientes o asistencia. Un acceso de soporte excepcional requiere autorización, vigencia limitada y auditoría |
| Administración escolar | Administra membresías, grupos, alumnos, marca y dispositivos de su escuela. Las asignaciones se limitan a roles institucionales autorizados |
| Personal escolar | Consulta o registra asistencia según permisos y grupos asignados |
| Tutor | Consulta únicamente alumnos vinculados y autorizados dentro de su institución |
| Dispositivo | Registra eventos de asistencia y consulta la configuración mínima asignada a su propio registro |

El servidor aplica los mismos controles a solicitudes individuales, listados, reportes, descargas y operaciones masivas. Al cambiar de escuela, la interfaz descarta respuestas pendientes del contexto anterior y conserva únicamente los datos de la escuela seleccionada. Las respuestas privadas quedan fuera de cachés públicos y persistentes. Las claves de caché internas y de deduplicación incluyen el identificador de institución y, cuando corresponda, actor, permiso o dispositivo.

Las decisiones de acceso comprueban el estado vigente de la cuenta, institución y membresía, incluido cualquier cambio de rol. Las escrituras privilegiadas validan el estado y la versión de autorización dentro de su transacción para evitar confirmar un cambio con permisos revocados durante la operación.

## Modelo lógico de Firestore

| Ruta conceptual | Contenido |
| --- | --- |
| `institutions/{tenantId}` | Nombre, estado, zona horaria y configuración administrativa |
| `institutionAliases/{slug}` | Mapeo de alias único normalizado al identificador estable. Lectura gestionada por la API |
| `users/{uid}/institutionRefs/{tenantId}` | Índice privado para listar instituciones propias. La API confirma cada membresía vigente |
| `users/{uid}`, `jobDispatch/{dispatchId}` | Estado operativo de cuenta mantenido por el servidor y localizador interno al trabajo institucional, respectivamente |
| `institutions/{tenantId}/members/{uid}` | Membresía canónica, rol, estado y alcance |
| `institutions/{tenantId}/settings/branding` | Configuración de tema y versión de publicación |
| `institutions/{tenantId}/students/{studentId}`, `groups/{groupId}`, `guardianLinks/{linkId}` | Datos escolares y vínculos de acceso bajo la misma institución |
| `institutions/{tenantId}/attendanceEvents/{eventId}`, `devices/{deviceId}` | Eventos, dispositivos y referencias locales a cada institución |
| `institutions/{tenantId}/jobs/{jobId}`, `auditEvents/{auditId}` | Trabajos, estados, referencias a resultados y eventos de auditoría |

Las rutas abreviadas dentro de cada fila comparten el prefijo institucional. Las matrículas y otras claves de negocio son únicas dentro de una escuela según sus reglas de negocio. Cuando se requiere unicidad, se reserva una clave canónica dentro de la misma institución en la transacción que actualiza la entidad. Las asignaciones de membresía actualizan también su referencia inversa.

Los repositorios forman rutas desde el contexto validado, incluso para búsquedas por clave, cruces de referencias y consultas de conteos. Las consultas operativas se acotan a una subcolección institucional. Los flujos escolares carecen de consultas globales de grupos de colecciones. Se proponen índices por fecha y grupo, y por alumno y fecha, según el patrón efectivo de consultas. La paginación emplea orden estable y cursores vinculados al ámbito y a los filtros. Los agregados frecuentes se separan por institución y periodo. Se almacenan instantes en UTC y se calcula el día escolar con la zona horaria configurada.

## Alta y ciclo de vida institucional

- **Alta.** Operación de plataforma crea el identificador y alias, aplica un tema base y habilita una invitación para el primer administrador. El alta es idempotente. La institución se activa tras completar los pasos y comprobar que puede administrarse.
- **Operación.** El administrador escolar invita o revoca miembros, mantiene los datos autorizados y publica la marca. Las invitaciones son de un solo uso, caducan y se vinculan a la institución y al destinatario. La aceptación verifica la identidad y consume la invitación junto con el alta de membresía en una transacción. Los cambios de roles protegen de forma transaccional la continuidad del último administrador y quedan auditados.
- **Suspensión.** Se bloquean nuevas solicitudes y trabajos privados. Los procesos en ejecución verifican estado antes de operaciones posteriores y antes de entregar archivos. Se retira el tema público si la política de publicación lo requiere.
- **Baja y recuperación.** Se definen con el Product Owner conservación, exportación y eliminación. Una restauración se ensaya en un destino aislado antes de reintegrar una sola escuela y se verifican las referencias, objetos y límites institucionales. El proceso de eliminación autorizado contempla subcolecciones, objetos, referencias, copias y trabajos.

## Colores y logotipos

El administrador escolar edita colores primario, secundario y de acento y carga un logotipo. La vista previa muestra navegación, botones y estados antes de publicar. La API valida una paleta de valores hexadecimales, deriva colores de texto y controles y valida los pares de contraste de la interfaz según WCAG 2.2 AA (4.5:1 para texto normal, 3:1 para texto grande y 3:1 para componentes aplicables). El tema se aplica mediante propiedades de diseño predefinidas. Los estados incluyen texto o iconos además del color. [WCAG 2.2](https://www.w3.org/TR/WCAG22/)

Para el lanzamiento se proponen imágenes PNG, JPEG o WebP, con límites de bytes, dimensiones y píxeles. El servidor verifica el formato real, decodifica y vuelve a codificar la imagen para retirar metadatos y publica un objeto versionado asociado a la institución. La API recibe archivos y devuelve referencias propias a los logotipos. La configuración admite un recurso de marca y una paleta definidos, con exclusión de URLs externas, CSS arbitrario y contenido activo. La vista incluye texto alternativo cuando la imagen aporta información y conserva el nombre visible de la institución.

La marca se muestra inicialmente en la sesión autenticada de la institución seleccionada. Si el Product Owner autoriza mostrarla desde el inicio de sesión, el alias de una institución habilitada dará acceso únicamente a una proyección pública de nombre de presentación, paleta, versión y logotipo publicado. Si faltan datos o el archivo no carga, se usa el tema base accesible y el nombre de la escuela. Una carga fallida conserva la versión publicada. Cada publicación o reversión conmuta a una versión completa y registrada, tras comprobar la versión esperada. Las cachés de marca se aíslan por institución y versión. El retiro desactiva el puntero público y la entrega pública de objetos históricos, con una ventana de caché acotada.

## Dispositivos, importaciones y exportaciones

- Cada dispositivo registrado tiene identidad revocable, asignación a una institución y permisos mínimos. El servidor obtiene el ámbito desde la asignación verificada. La recepción valida referencias locales y deduplica con institución, dispositivo e identificador de evento. La aplicación central recibe solo los datos mínimos del evento de asistencia. El tratamiento de huellas queda fuera del alcance de esta propuesta.
- Las cargas masivas parten de un usuario autorizado y una escuela seleccionada. La API valida cada fila y sus referencias dentro del ámbito. El archivo carece de autoridad para cambiar de escuela. El trabajo registra iniciador, origen, institución, estado y resultado. Se usan claves idempotentes y validación vigente al ejecutar y al liberar resultados.
- El procesador autentica al emisor del mensaje y recibe un identificador opaco de despacho. Consulta el localizador privado, carga el registro canónico del trabajo y valida que coincidan la institución, la finalidad y el estado autorizados. Los valores de institución, rutas y permisos incluidos en el mensaje carecen de autoridad. Las tareas programadas derivan su ámbito de la configuración autorizada.
- Las exportaciones se guardan en rutas privadas por institución. La descarga pasa por la API autenticada, que vuelve a comprobar el permiso vigente y la pertenencia del resultado en cada solicitud. Se excluyen enlaces persistentes que por sí mismos otorguen acceso.

## Operación, riesgos y verificación futura

La auditoría registra institución, actor, acción, resultado, instante y correlación para cambios de roles, marca, dispositivos y exportaciones. Las bitácoras se restringen por función y excluyen secretos y cargas privadas completas. Las métricas de latencia, errores y volumen permiten detectar contención. Los límites de solicitudes y trabajos se aplican por institución, además de límites globales, y se calibran en el piloto.

| Riesgo | Criterio de validación futura |
| --- | --- |
| Acceso cruzado por identificador, filtro o referencia | Escuelas sintéticas A y B con claves de negocio coincidentes. Verificar lecturas, cambios, listados, trabajos y descargas con contextos propios y ajenos |
| Revocación desactualizada | Una cuenta con roles diferentes en A y B pierde acceso a A tras la revocación, incluso con token vigente. B conserva su funcionamiento autorizado |
| Cambios administrativos simultáneos | Una invitación admite una sola aceptación efectiva. Dos cambios de roles concurrentes deben dejar al menos un administrador activo. Un trabajo privado pierde acceso si se revoca su autorización antes de publicar |
| Cruce de caché o marca inaccesible | Abrir dos escuelas, cambiar de contexto, publicar y revertir versiones. Verificar que paletas, recursos y datos corresponden a la escuela activa. Probar colores inválidos, logotipo incorrecto, alternativa visual y contraste |
| Publicación de marca incorrecta | Rechazar a un rol sin permiso, una solicitud de otra escuela y una publicación con versión obsoleta. Publicar en B y comprobar que A conserva su paleta y logotipo. Una carga fallida conserva la versión publicada |
| Reintentos e integraciones | Repetir eventos y cargas válidas con datos sintéticos. Comprobar deduplicación y bloqueo de referencias o dispositivos de otra institución |
| Saturación o recuperación compartida | Ejecutar carga por institución, revisar latencia de una escuela vecina y ensayar restauración institucional con verificación de integridad y límites |

El orden propuesto para una implementación futura es identidad y autorización, persistencia institucional y pruebas de aislamiento, personalización, y después integraciones y operación. Quedan por confirmar visibilidad pública del tema, alcance de soporte excepcional, conservación, objetivos de recuperación y dimensionamiento del piloto. Los casos de la tabla son criterios de aceptación futuros.
