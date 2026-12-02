# CAE-015 · Diseño de aislamiento multiinstitución

**Etapa 1 entregada para aprobación.** Este diseño concreta la propuesta CAE-007 de infraestructura compartida. Adopta el nombre solicitado `escuelas/{escuelaId}` como raíz canónica. El identificador interno es opaco, estable e inmutable. Un alias público, si se aprueba, sirve para seleccionar una escuela.

## Inventario del código disponible

Fuentes de repositorio revisadas. La existencia de documentos se conoce únicamente por el seed y las evidencias de pruebas locales, sin inspeccionar instancias ni datos en esta etapa.

| Colección actual | Uso observado | Destino propuesto bajo la escuela |
| --- | --- | --- |
| CAEAlumnos | Altas, consulta, importación, exportación, tutor incrustado, código de tutor y referencia de lector | `alumnos`, `vinculosTutor`, `asignacionesLector`, credenciales de activación separadas |
| CAEGrupos | Catálogo de grupos, altas, consulta y CSV | `grupos` |
| CAEHorariosGrupo | Horarios y excepciones referidos por grupo | `grupos/{grupoId}/horarios` |
| CAERegistros | Asistencia, retardos, monitoreo y limpieza | `registros`, con alumno canónico y procedencia |
| CAEAutorizacionesSalida | Por iniciales, grupo o general, con aplicación sobre asistencia | `autorizaciones` con ámbito y referencias locales |
| CAESuspensiones | Altas, consultas, monitoreo y revocación | `suspensiones` |
| CAEUsuariosSistema | Acceso por código, administración de usuarios y roles | `membresias`; cuenta de identidad separada |
| CAESystemParams | Parámetros consultados por SystemParamsService | `configuracion/operacion` para parámetros escolares; valores base y versión de esquema de plataforma pueden ser globales |

Spring Boot usa el cliente Java de servidor y servicios que actualmente consultan colecciones raíz. Las familias REST en el código cubren acceso, alumnos, grupos/horarios, autorizaciones, asistencia/retardos, monitoreo/exportación, suspensiones, usuarios y limpieza. La API inicial es la frontera de cada consumidor. React usa API HTTP relativa, el XLSM intercambia CSV con el portal y el firmware registra asistencia y consulta ping por HTTP. El script de carga de CAE-010/014 prepara datos sintéticos de administrador, alumnos, tutor y asistencia en un emulador. Referencias primarias del inventario. [Colecciones](../../backend/src/main/java/mx/edu/cetis117/asistencia/config/FirestoreCollections.java) · [REST existente](../api/REST_LEGADO.md) · [Excel](../../integrations/excel/README.md) · [Firmware](../../firmware/lectorRegistraAlumnos/README.md).

## Modelo y fuentes de autoridad

| Ruta propuesta | Contenido y restricciones |
| --- | --- |
| `escuelas/esc-demo-a` y `escuelas/esc-demo-b` | Nombre, estado, zona horaria, versión de esquema y fechas; configuración operativa y marca en documentos separados. Los criterios de asistencia y calendarios son escolares. |
| `escuelas/esc-demo-a/membresias/uid-demo-a` | UID, permisos/rol, grupos asignados, estado y versión de autorización. Una cuenta puede tener membresías distintas. |
| `escuelas/esc-demo-a/grupos/grp-01/horarios/base` | Grupo y su horario institucional. |
| `escuelas/esc-demo-a/alumnos/alu-01` | Datos escolares, matrícula local, grupo y estado. Los datos privados del tutor se proyectan por permiso. |
| `escuelas/esc-demo-a/vinculosTutor/vin-01` | UID de tutor, alumno y vigencia. Credenciales de invitación con verificador separado, caducidad y consumo transaccional. |
| `escuelas/esc-demo-a/dispositivos/disp-01` | Estado, alcance, instalación y versión de credencial. `asignacionesLector/{clave}` resuelve referencias seudónimas por instalación/dispositivo hacia alumnos locales. |
| `escuelas/esc-demo-a/registros/reg-01` | Alumno, dispositivo, entrada/salida UTC, fecha escolar, estado y autorización aplicada, si existe. |
| `escuelas/esc-demo-a/autorizaciones/aut-01` | Tipo alumno/grupo/general escolar, términos, vigencia, actor y relaciones con registros de la misma escuela. |
| `escuelas/esc-demo-a/suspensiones/sus-01` | Alumno, vigencia, motivo de acceso restringido y autor institucional. |
| `escuelas/esc-demo-a/{trabajos,auditoria,clavesUnicas,deduplicacion}/{id}` | Resultado/estado privado, decisiones auditables, reservas de claves de negocio y eventos idempotentes. Los trabajos son opcionales cuando el tamaño exige procesamiento asíncrono. |
| `cuentas/{uid}`, `cuentas/{uid}/escuelas/{escuelaId}` | Estado de identidad y puntero privado para enumerar membresías propias. La membresía canónica se revalida. |
| `aliasEscuelas/{alias}`, `identidadesDispositivo/{credentialId}`, `despachos/{id}` | Localizadores privados gestionados solo por backend. Confirma contra registros canónicos. Aplican si se requiere alias, despacho o verificación por credencial opaca. |
| `catalogosGlobales/{catalogoId}` | Taxonomías y valores base comunes, versionados y de escritura exclusiva de plataforma. Sin expedientes, horarios, códigos ni configuración escolar. |

Los dos planteles pueden tener `grp-01`, `alu-01` y la misma matrícula. El identificador de una entidad se interpreta como par **escuela, ID local**. La normalización tipada conserva ceros cuando sean significativos; la transición resuelve explícitamente equivalencias texto/número. Un valor que solo existe en B no resuelve dentro de A. Si existe en ambas, cada escuela resuelve su propio documento. Se reservan claves y se aplican cambios de integridad en la misma transacción. Se conserva evidencia de procedencia para importaciones, cambios y migraciones.

```mermaid
flowchart LR
  W[React] --> A[API Spring Boot]
  X[Excel mediante portal o sesión delegada] --> A
  D[Dispositivo provisionado] --> A
  A --> V[Identidad verificada y permisos vigentes]
  V --> C[Contexto de escuela autorizado]
  C --> R[Servicios y repositorios acotados]
  R --> S1[escuelas / esc-demo-a]
  R --> S2[escuelas / esc-demo-b]
  C --> J[Trabajo privado con contexto revalidado]
  J --> R
```

## Identidad, autorización y persistencia

- **Personas.** Proponer proveedor de identidad verificada con tokens de corta duración. Validar firma, emisor, audiencia, vigencia y estado de sesión; el backend resuelve UID, escuela activa, membresía vigente, operación y alcance. Tutores acceden por vínculo autenticado. Si se requiere conservar códigos cortos durante transición, canjearlos mediante POST bajo escuela explícita, con expiración, límites por escuela/actor/origen, verificación protegida y respuesta genérica. Evitar consultas globales por código y retirarlos como credencial reutilizable.
- **Multiescuela.** Enumerar solo membresías activas del usuario. Seleccionar una escuela por petición. Si la URL y el cuerpo representan el alcance y discrepan, rechazar la solicitud; un selector jamás concede permisos. La escuela que falta debe seleccionarse antes de operar. React usa una generación de sesión por escuela, aborta peticiones y descarta respuestas de la anterior aunque lleguen tarde. Limpia cachés, navegación y formularios al cambiar o cerrar sesión.
- **Dispositivos.** Provisionar cada unidad con identidad revocable y permisos de registro y configuración mínima. La asignación activa determina la única escuela; cotejar cualquier selector contra ella antes de acceder a datos. Validar zonas/relojes según política, pertenencia del alumno y asignación del identificador lector. Deduplicar mediante escuela, dispositivo y ID de evento, con huella del contenido para detectar discrepancias y sin exportar plantillas biométricas. Una reasignación requiere nuevo aprovisionamiento y revocación de credenciales anteriores.
- **Excel y cargas.** La escuela se toma de la sesión autenticada del operador y de un selector validado. En la primera versión, el libro usa el portal para la sesión. Si se aprueba transporte directo del VBA, aplicar autorización delegada de vida corta y alcance de importación; no incrustar credenciales en la plantilla. Validar encabezados, límites y referencias fila a fila; el libro no selecciona el ámbito efectivo. Rechazar el lote si falla la validación previa. Para lotes extensos, preparar en staging institucional y publicar versiones validadas con un puntero transaccional o aprobar previamente una semántica explícita de lotes parciales. Revalidar identidad y permiso al ejecutar y al entregar resultados.
- **Backend.** Un constructor interno crea `SchoolContext` inmutable tras autenticar y autorizar. Servicios y repositorios exigen el contexto, construyen rutas a partir de él y reciben solo identificadores locales tipados. Se prohíben rutas completas del cliente, accesos a colecciones raíz desde el tráfico escolar y consultas globales de datos institucionales. Mantener el SDK dentro de adaptadores y verificar esa restricción con una prueba de dependencias. En trabajos, derivar escuela desde el registro canónico del despacho, revalidar permisos, estado y finalidad antes de operar y antes de entregar resultados.
- **Referencias.** En transacción, resolver alumno→grupo, horario→grupo, suspensión→alumno, autorización→alumno/grupo/registro y asistencia→alumno/dispositivo dentro de la misma ruta. Si hay un ID de registro, comprobar también que su alumno, fecha y estado concuerdan con la autorización. Las autorizaciones generales se aplican únicamente al plantel y al periodo válidos. Usar precondiciones de versión para cambios concurrentes y proteger altas y borrados con referencias reversas o bajas lógicas. La escritura y sus efectos deben respetar el mismo ámbito.
- **Lectura, búsqueda y exportación.** Construir consultas desde la subcolección, aplicar filtros permitidos y alcance del rol en servidor; conteos, reportes y CSV se derivan de ese mismo conjunto. Vincular cursores firmados a escuela, identidad y filtros. Verificar de nuevo al descargar; el archivo es privado y las claves de caché incluyen escuela, actor/permiso y parámetros. Respuestas privadas con `Cache-Control: no-store`. Excluir códigos, secretos y datos ajenos a la finalidad de DTO, exportaciones y logs.
- **Firestore.** Reglas cliente con denegación de acceso directo; React, Excel y Arduino solo vía API. IAM de privilegio mínimo y cuentas separadas por ambiente y función; migración tiene identidad temporal separada. El SDK Java omite reglas y puede alcanzar varias escuelas. La seguridad de sus operaciones depende de la autorización previa, repositorios acotados y validación de referencias, no de IAM por documento. Un compromiso de la identidad del servidor conserva un radio de impacto compartido. [Bibliotecas de servidor](https://firebase.google.com/docs/firestore/client/libraries) · [Pruebas de reglas](https://firebase.google.com/docs/firestore/security/test-rules-emulator).

## Matriz de permisos propuesta

Cada permiso requiere escuela activa y actor activo. Una operación omitida se deniega.

| Actor | Lectura / búsqueda | Modificación | Exportación / carga |
| --- | --- | --- | --- |
| Operación de plataforma | Metadatos operativos y catálogo global | Alta/suspensión de escuela y catálogo global | Sin operaciones ordinarias sobre expedientes |
| Administrador escolar | Datos institucionales, con proyecciones privadas según finalidad | Membresías permitidas, alumnos, grupos, horarios, suspensión, autorización, configuración y ciclo del dispositivo de su escuela | Permisos explícitos e independientes para importar/exportar |
| Personal escolar | Alumnos, asistencia y monitoreo de grupos asignados | Registro y autorizaciones de su alcance si se asigna permiso | Exportación solo si se concede y conserva el ámbito; sin carga por defecto |
| Tutor | Alumnos con vínculo activo y proyección de asistencia autorizada | Ninguna modificación administrativa | Sin exportación institucional ni carga |
| Dispositivo | Configuración mínima de su unidad | Eventos de asistencia idempotentes de su instalación | Sin acceso a expedientes o cargas |
| Trabajador interno | Solo trabajo institucional autorizado | Efectos previstos del trabajo | Por identidad de servicio y permiso vigente de iniciador |

La administración escolar no puede otorgar permisos de plataforma ni elevar su propio alcance. Los cambios de membresía se auditan y se protege el último administrador activo. Los borrados masivos actuales se retiran de la API escolar ordinaria. Un procedimiento excepcional de conservación o baja exige alcance, autorización y evidencia.

## Impacto REST y consumidores

Ruta de diseño `/api/v2/escuelas/{escuelaId}/...`; nombres definitivos y OpenAPI en etapa 3. `GET /api/v2/me/escuelas` ofrece el conjunto permitido. `401` para identidad ausente o inválida, `403` para permiso faltante en un ámbito accesible, `404` indistinguible para escuela inaccesible o recurso fuera del conjunto visible; `400` para formato o selectores incompatibles, `422` para referencias inválidas en filas sin indicar dónde existen, `409` para versiones o eventos discrepantes, `429` para límites. Los mensajes, conteos y respuestas de errores no revelan existencia ajena.

| Familia actual | Cambio propuesto | Consumidor |
| --- | --- | --- |
| `GET /api/acceso/validar?codigo=...` | Sesión de identidad y membresías. Canje temporal por POST si se aprueba. | React; sesión delegada para Excel si aplica |
| `/api/alumnos`, `/api/grupos`, horarios, suspensiones, usuarios-sistema | Prefijo institucional, autorización por operación, proyecciones y referencias locales. Usuarios del sistema pasan a gestión de membresías. | React y CSV |
| `/api/autorizaciones`, `/api/asistencia/retardos`, `/api/monitoreo` | Referencias locales, filtros autorizados y corte por zona escolar. | React |
| `/api/alumnos/exportar`, `/api/grupos/exportar`, `/api/monitoreo/exportar`, importación multipart | Permisos separados, CSV con esquema versionado, validación por fila, resultados privados vinculados a la escuela. | React, Excel |
| `/api/asistencia/registrar`, `/api/ping` | Registro con identidad de dispositivo y clave idempotente; salud técnica con respuesta mínima. | Firmware y operación local |
| `/api/datos/limpieza*`, `/api/registros/limpieza` | Retiro de interfaz normal o procedimiento privilegiado aprobado y acotado. | Operación |

React debe incluir selector y cambio de ámbito, revisar las descargas estáticas de la plantilla y mantener la API como autoridad. Excel conserva macros, fórmulas, formatos y protección; adapta macros de alumnos/grupos y horarios, y valida versiones de CSV. Arduino conserva interacción local; adapta autenticación, aprovisionamiento, HTTPS con validación de servidor, cola offline y reintentos limitados. Los eventos en cola retienen la identidad de instalación original, sin reetiquetarse al cambiar de escuela. Desactivar los caminos antiguos cuando se habiliten datos multiinstitución. Cualquier compatibilidad temporal para consumidores usa el mismo contexto validado en un entorno aislado; no se acepta una escuela predeterminada implícita.

## Índices y transición

Candidatos por subcolección, sujetos a plan de consultas real. Alumnos `activo,idGrupo,nombreOrdenado` y `activo,iniciales`; registros `alumnoId,fechaHoraEntrada DESC` y `grupoId,fechaHoraEntrada DESC` solo si se requiere dimensión histórica; autorizaciones `fechaEscolar,estado,tipo`; suspensiones `alumnoId,activo,fechaInicio DESC`; vínculos `uid,activo`; trabajos `estado,creadoEn`. Orden estable con ID y excepción de indexación para texto privado sin consultas. Matrículas, referencias de lector y eventos se resuelven mediante claves locales siguiendo las reglas de unicidad. Declarar índices como código en la etapa autorizada. Emulador para aislamiento y reglas; un ambiente de pruebas autorizado confirma índices y concurrencia de servicio. [Diferencias del emulador](https://firebase.google.com/docs/emulator-suite/connect_firestore).

1. Inventariar y clasificar únicamente datos de CAE 2.0 autorizados. Los seeds sintéticos pueden regenerarse directamente en dos escuelas. Si aparecen otros datos, detenerse hasta identificar pertenencia y autorización. No usar CAE 1.0.
2. Ensayar una transformación en seco con manifiesto de origen/destino y conteos. Resolver IDs texto/número y referencias por lector, grupos y autorizaciones. Registrar duplicados, referencias huérfanas y filas ambiguas en cuarentena sin asignarles escuela por defecto. Conservar recibos de conciliación sin datos sensibles.
3. Migrar en ambiente de ensayo con lotes idempotentes, protección frente a cambios simultáneos y reconciliación de conteos y vínculos. Alta nueva para credenciales de personas y dispositivos. Mantener las colecciones planas solo como fuente protegida; prohibir lectura dual como fallback del tráfico escolar. Verificar integridad y consultas por escuela antes del cambio.
4. Coordinar corte y reversión aprobados. Congelar escrituras antiguas, guardar evidencia y respaldos autorizados, confirmar paridad y activar el nuevo acceso solo cuando todos los consumidores requeridos pasen sus pruebas. La reversión segura pausa escrituras y usa un destino compatible y aislado; volver al acceso plano compartido expondría los datos. El borrado y la retención se autorizan por separado.

## Pruebas y aprobación por etapa

La suite se diseña con `esc-demo-a` y `esc-demo-b`, IDs compartidos para demostrar interpretación local, referencias exclusivas en B y atributos centinela ficticios. Incluye admin A/B, persona con dos membresías de permisos distintos, tutor A, operador de importación y dispositivo A/B. Para cada operación positiva de ambas escuelas, verificar que el mismo actor fuera de su ámbito obtiene el error previsto, sin cambios ajenos, sin contar registros ajenos y sin revelar su existencia. Comparar instantáneas antes/después y usar registros de auditoría sanitizados.

| Etapa | Criterio de aceptación y dependencia |
| --- | --- |
| 1 · Diseño | Inventario, modelo, permisos, contratos conceptuales, transición y estrategia revisados. Aprobación expresa del Product Owner para empezar etapa 2. |
| 2 · Servicios | Pruebas de repositorios con aislamiento por ruta, referencia grupo/alumno y autorización/registro, lecturas, mutaciones, concurrencia, revocación y trabajos. Emulador con dos escuelas; contratos aún sin implementar. |
| 3 · REST | OpenAPI aprobado y pruebas directas autorizadas en entorno sintético para IDs locales/ajenos, filtros, listados, búsquedas, cursor, exportación, carga, alcance de dispositivo y respuestas sin filtración. Pruebas de reglas cliente y validación autorizada de índices fuera del emulador cuando proceda. |
| 4 · React | Verificación por rol y escuela, doble membresía, cierre y cambio de contexto incluso con solicitudes pendientes, y resultados correctos de descarga. Usa API de etapa 3. |
| 5 · Excel | Abrir el XLSM en Excel de escritorio; preservar macros, fórmulas y formatos. Importar/leer/exportar una muestra por escuela, comprobar referencia ajena, fila con escuela contradictoria, reversión o commit acordado e idempotencia. Usa versión CSV y sesión aprobadas. |
| 6 · Arduino | Compilar firmware; probar registros correctos para ambos dispositivos, evento duplicado, credencial revocada, identificador fuera de su escuela y dispositivo sin provisión. Ensayo físico de lector, red y reinicio con el Product Owner; documentar hardware y configuración. |

### Puntos que requieren aprobación

- Confirmar infraestructura compartida, raíz `escuelas` y riesgo residual del SDK de servidor.
- Confirmar proveedor de identidad de personas, vigencia de transición de códigos de tutores, roles y membresías múltiples.
- Confirmar si Excel usa sesión del portal como ruta inicial o VBA delegado y cómo aprovisionar/revocar dispositivos.
- Confirmar catálogo global inicial, política de suspensión/baja y tratamiento de datos CAE 2.0 con pertenencia ambigua.
- Confirmar si se requiere publicar marca antes del acceso y cómo se realiza el corte de consumidores. Los detalles incompatibles de REST, datos, infraestructura y despliegue requieren las autorizaciones previstas en AGENTS.md.

Pruebas ejecutadas en esta etapa: revisión estática de código, contratos disponibles y documentación. Las pruebas de aislamiento son criterios de implementación pendientes.

### Precisiones de revisión

- La configuración Java versionada apunta al emulador loopback `demo-cae2`. Se encontró configuración de Hosting y quedan por definir los manifiestos de reglas e índices. El inventario se limita al repositorio.
- `CAESystemParams` incluye tolerancia y autorización de salida y el servicio escoge el primer documento. El destino debe ser `escuelas/{escuelaId}/configuracion/operacion`, con ID fijo y valores y zona propios. Normalizar en UTC y derivar el día escolar por zona de la institución.
- La autenticación existente reparte códigos entre consultas y cabeceras. Las rutas de registro y limpieza requieren controles explícitos en la transición. Centralizar autorizaciones y limitar CORS a orígenes aprobados. Retirar códigos de tutor e identificadores de lector de los CSV ordinarios.
- Las autorizaciones de alumno deben referirse a un ID canónico. Las iniciales pueden ayudar a buscar candidatos dentro de la escuela, con confirmación explícita si hay varias coincidencias.

## Complemento visual

[Diagrama HTML de colecciones y relaciones](CAE-015-DIAGRAMA.html). Incluye ejemplos de IDs coincidentes entre escuelas y una vista de los datos compartidos.

## Transición de etapa 2 a etapa 3

La etapa REST propone añadir una API versionada para trabajar con datos aislados. La selección de escuela irá en `/api/v2/escuelas/{escuelaId}`. La API verificará el principal y sus permisos antes de abrir el contexto escolar. La primera versión de contrato cubrirá estas familias.

| Familia propuesta | Consumidor y cambio visible |
| --- | --- |
| `GET /api/v2/me/escuelas` y sesión autenticada | React obtiene solo escuelas autorizadas. Los códigos en URL del portal demo salen del contrato nuevo. |
| `grupos`, `grupos/{id}/horarios`, `alumnos`, `suspensiones`, `autorizaciones`, `membresias` | React utiliza IDs locales y DTO por rol. Las referencias ajenas reciben respuesta genérica. |
| `alumnos/importaciones`, `grupos/importaciones`, `alumnos/exportacion`, `grupos/exportacion`, `monitoreo` | React y Excel usan archivos versionados, permisos independientes y lotes con validación completa previa. El CSV nuevo excluye credenciales de tutores y referencias de lector. |
| `asistencia/eventos` | El firmware usa identidad de dispositivo y un ID idempotente de evento. La API verifica la asignación a la escuela y mantiene separados los permisos humanos y del lector. |

Durante la transición, el contrato actual queda acotado al entorno demo. El cambio de consumidores, el corte de rutas anteriores, la creación de infraestructura y cualquier migración de datos requieren sus validaciones y autorizaciones correspondientes.
