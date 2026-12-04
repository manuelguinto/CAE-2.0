# CAE-042 · Bitácora escolar con eventos sin entrada

Codex directo. El detalle administrativo consultaba únicamente los documentos de asistencia. Desde CAE-041, el portal del tutor sí agregaba autorizaciones de entrada y suspensiones, con otra ruta. Se unificó la consulta de eventos para ambas vistas sobre las subcolecciones del plantel autorizado; el detalle conserva la autorización administrativa. Los eventos sin entrada se muestran con fecha, estado, hora límite cuando aplica y motivo disponible. No se consultaron los datos del alumno del Product Owner.

Archivos: SchoolAttendanceTimeline.java, SchoolRepository.java, SchoolDomainService.java, OnboardingService.java y SchoolRestIsolationTest.java.
Resultado: una prueba REST aprobada con dos planteles ficticios. Ambos portales devolvieron la autorización y suspensión sin entrada y excluyeron la suspensión del otro plantel. React HTTP 200 y detalle sin sesión HTTP 401 en 5173. Sin despliegue en Cloud.
