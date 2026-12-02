# Referencia REST editable

El contrato está en los [controladores Spring](../../backend/src/main/java/mx/edu/cetis117/asistencia/controller). Usa la API local en `http://127.0.0.1:8080` y una base de prueba. Esta síntesis conserva rutas de negocio y omite configuraciones y ejemplos operativos.

| Flujo | Ruta base o acción |
| --- | --- |
| Disponibilidad | `GET /api/ping` |
| Acceso mediante código | `GET /api/acceso/validar?codigo=…` |
| Grupos, alumnos y catálogos | `/api/grupos`, `/api/alumnos`, `/api/alumnos/consulta` |
| Horarios de grupo | `/api/grupos/{idGrupo}/horarios` |
| Registro, retardos y limpieza de registros | `/api/asistencia/registrar`, `/api/asistencia/retardos`, `/api/registros/limpieza` |
| Autorizaciones y suspensiones | `/api/autorizaciones`, `/api/suspensiones` |
| Monitoreo y cuentas | `/api/monitoreo`, `/api/usuarios-sistema` |
| Exportación | `/api/alumnos/exportar`, `/api/grupos/exportar` |
| Limpieza de datos de prueba | `/api/datos/limpieza`, `/api/datos/limpieza-total` |

Las operaciones de limpieza eliminan datos. Consulta sus contratos y ejecútalas únicamente sobre una instancia local desechable con datos sintéticos. Los detalles de cargas, horarios y altas están en [legacy](legacy/README.md).
