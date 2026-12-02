# Colecciones de Firestore en CAE 2.0

El backend usa el prefijo `CAE` seguido de un nombre en PascalCase. [FirestoreCollections.java](../../backend/src/main/java/mx/edu/cetis117/asistencia/config/FirestoreCollections.java) centraliza los nombres persistentes.

| Nombre anterior | Nombre nuevo | Uso |
| --- | --- | --- |
| `alumnos` | `CAEAlumnos` | Catálogo de alumnos, consulta, importación, exportación y vínculo con tutor |
| `autorizacionesSalida` | `CAEAutorizacionesSalida` | Autorizaciones, consulta de grupos y seguimiento de asistencia |
| `grupo` | `CAEGrupos` | Catálogo de grupos, consulta, importación, exportación y resolución de horarios |
| `horarioGrupo` | `CAEHorariosGrupo` | Horarios de entrada y salida por grupo |
| `registro` | `CAERegistros` | Lecturas y movimientos de asistencia, consultas, monitoreo y limpieza |
| `suspensiones` | `CAESuspensiones` | Consulta, alta, actualización, monitoreo y limpieza de suspensiones |
| `suspenciones` | `CAESuspensiones` | Grafía histórica presente solo en la limpieza total. El conteo se informa en `suspensiones` y la clave histórica `suspenciones` se conserva con valor 0 |
| `systemParams` | `CAESystemParams` | Lectura de parámetros de operación |
| `usuariosSistema` | `CAEUsuariosSistema` | Acceso, administración, consultas de nombres y limpieza de usuarios |

Las ocho colecciones resultantes están en la raíz. El código migrado carece de subcolecciones y llamadas a `collectionGroup`. Los horarios, turnos y datos del tutor que se guardan dentro de documentos conservan su representación previa.

## Referencias dinámicas y compatibilidad

- El alta individual, la importación CSV y la limpieza de catálogos reciben los selectores internos `alumnos` y `grupo`. El backend los resuelve a las constantes de colección antes de acceder a Firestore.
- La limpieza total dirige cada operación a una constante. Los conteos mantienen las claves anteriores del REST. La protección del usuario Sys Admin actúa sobre `CAEUsuariosSistema`.
- Los IDs calculados de asistencia, autorizaciones, horarios y catálogos conservan su lógica. Las referencias obtenidas desde instantáneas pertenecen a la colección consultada. Se preservan los campos, los endpoints y la jerarquía de documentos.
- Firestore distingue los nombres anteriores y nuevos. Los documentos ya existentes bajo los nombres anteriores se conservan y quedan fuera de las lecturas y limpiezas nuevas. La copia o transformación de esos documentos requiere una migración explícita. La jerarquía multiinstitución pertenece a una misión separada.
