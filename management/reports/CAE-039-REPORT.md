# CAE-039 · Confirmación de tutor y cinco reportes Excel

Codex directo. El alta pide la confirmación de forma explícita y reutiliza el mensaje existente para mostrar el código guardado. Los consumidores sin esa opción conservan la respuesta 204. El código se devuelve al administrador autorizado únicamente en la confirmación y en el detalle existente.

Monitoreo ofrece Exportar a Excel, con el ícono existente, en Resumen, Faltas, Retardos, Faltas por grupo y Suspensiones. Se respetan los filtros aplicados, la fecha del reporte y los permisos de monitoreo y exportación del plantel. Los archivos son libros binarios Excel 97–2003 escritos por Apache POI. El CSV anterior permanece disponible para clientes que ya lo consumen. Los valores con aspecto de fórmula se escriben como texto.

Archivos: SchoolDomainService.java, SchoolDomainController.java, SchoolExchangeController.java, SchoolMonitoringXls.java, SchoolRestIsolationTest.java, MonitoringModule.jsx, SchoolMonitoring.jsx, catalogClient.js y api.js.

React compiló. QA REST: Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 31.34 s -- in mx.edu.cetis117.asistencia.rest.SchoolRestIsolationTest. Apache POI abrió los cinco libros y se comprobó que el código de confirmación coincide con lo guardado y que la exportación cruzada se rechaza.
Portal local verificado en http://127.0.0.1:5173/ con React HTTP 200 y Excel HTTP 401 sin sesión. Los datos ficticios se usaron en QA. No se publicó esta revisión en Cloud.
