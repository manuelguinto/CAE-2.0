# Manual editable del portal heredado

Guía de los flujos preservados a partir del manual de operación. Utiliza una base local con datos ficticios. Para acceso, usa una cuenta o código de tutor de prueba emitido por el entorno local.

## Portal de padres y tutores

Abre el portal local y valida el código ficticio. Consulta la asistencia que corresponda al tutor de prueba. Comprueba la fecha mostrada, el grupo de cada alumno y su condición de entrada o salida.

## Portal administrativo

1. En **Consulta de alumnos**, filtra por matrícula, grupo o fecha y revisa el detalle de asistencia.
2. En **Registro Alumnos/Grupos**, registra primero el grupo y luego los alumnos asignados. En **Horarios de grupo** selecciona el grupo y guarda entradas y salidas por día y turno. Para **Alta masiva** usa los CSV sintéticos del contrato de importación.
3. En **Autorizaciones**, selecciona el grupo para autorizar entradas. Para salida, elige alumno o grupo y revisa la selección antes de aplicar. **Salida general** afecta a toda la instalación local.
4. En **Suspensiones**, verifica el alumno seleccionado y su periodo. En **Monitoreo**, revisa retardos, faltas por grupo y suspensiones activas.
5. En **Usuarios de Sistema**, prueba alta, edición y baja con cuentas sintéticas.

## Carga masiva con Excel

El libro original incluye las hojas Grupos, Alumnos y Grupos-Horarios y un bloque de Datos Generales. El XLSM distribuible debe reconstruirse. Las [fuentes de macros y herramientas](../../integrations/excel/README.md) describen lo recuperado. La [referencia CSV](../api/legacy/IMPORTACION_CSV.md) permite preparar datos ficticios para la API local.
