# CAE-026 · Monitoreo y horarios por grupo

Responsable: Codex. La regresión se produjo al sustituir el componente de monitoreo por un panel de resumen y al usar un formulario de horarios que solo escribía.

- Se reutilizó MonitoringModule para recuperar Resumen, Faltas, Retardos, Faltas por grupo y Suspensiones. El nuevo GET /api/v2/escuelas/{escuelaId}/monitoreo/detalle combina registros, alumnos, grupos y suspensiones del plantel autorizado. Los datos de asistencia se agrupan por fecha escolar y se proyectan únicamente los campos necesarios.
- Alta de grupo permite agregar un horario de entrada y salida. Horarios de grupo consulta los horarios existentes y permite editar el registro seleccionado o agregar uno nuevo. Alta de alumno recupera la captura separada de apellidos y conserva el contrato escolar de nombre completo.
- Se preservan el aislamiento y los servicios vigentes. La exportación v2 desde Monitoreo continúa disponible para el resumen. Los campos históricos que el servicio escolar no registra, como datos de tutor dentro del reporte de suspensiones, quedan fuera del reporte.
- Archivos: SchoolReports.java, SchoolExchangeController.java, SchoolRestIsolationTest.java, MonitoringModule.jsx, SchoolMonitoring.jsx, GroupScheduleEditor.jsx y SchoolWorkspace.jsx.

## Resultados

React compiló y el renderizado local mostró las cinco pestañas de Monitoreo y la selección de grupo para horarios. La prueba REST aprobada verificó las faltas, retardos, suspensiones y totales de dos escuelas ficticias, rechazó el cruce de plantel y comprobó que un horario existente aparece con su hora modificada después de guardarlo. React 5173 y REST 8383 se reiniciaron en local y el proxy del reporte respondió 401 cuando se consultó sin sesión. No se escribieron datos de producción como parte de la prueba.
