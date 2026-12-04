# CAE-034 · Carga del portal y estado de salida

Responsable: Codex directo. Mediciones del Product Owner antes de estos cambios: inicio por código 1.55 s, seis solicitudes observadas al entrar, estado de salida de grupos 2 s y detalle del alumno 1.69 s. La última medición se realizó en 5173, con Spring Boot local.

El inicio escolar devuelve el nombre del plantel que el backend ya comprobó cuando existe una membresía activa. React usa ese dato para omitir la solicitud adicional a /me/escuelas. Si el backend anterior no devuelve el campo o falta el resumen validado, conserva el flujo anterior. El resumen se usa para presentar el portal; cada servicio mantiene la autorización escolar.

El desarrollo con React StrictMode repite el montaje de efectos. Se difirió la carga inicial de catálogo y tarjetas hasta que se confirme el montaje, conservando su limpieza y actualización periódica. No se asumió que las seis solicitudes de la captura se debieran exclusivamente a ese comportamiento.

Estado de salida: se agrupan lecturas de horarios en una operación de Firestore cuando se necesita evaluar horarios. Se conserva la precedencia de fecha específica, día de la semana, horario base y horario del grupo. Se omiten horarios para casos ya determinados por una autorización o por la política escolar.

Archivos: App.jsx, SchoolWorkspace.jsx, SchoolGroupStatus.jsx, OnboardingService.java, SchoolRepository.java, SchoolDomainService.java, SchoolAttendanceService.java y SchoolRestIsolationTest.java.

El sitio local 5173 apunta a Spring Boot local con Firestore Cloud. El sitio de comparación 5174 usa un proxy HTTPS al Cloud Run desplegado. El navegador muestra localhost para ambos proxies. El backend desplegado de Cloud Run puede ser una revisión diferente. Queda pendiente comparar tiempos autenticados; no se desplegó a Cloud.
Compilación de React aprobada. QA REST: Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 164.3 s -- in mx.edu.cetis117.asistencia.rest.SchoolRestIsolationTest. Verificación de red: React 200 en 5173 y 5174; 401 sin sesión en la API de cada entorno.

## Compatibilidad del backend desplegado

Con POST JSON vacío y sin credenciales, 5173 devolvió HTTP 401 con identidad_no_valida en /api/v2/sesiones/codigo. El proxy 5174 y Cloud Run directo devolvieron HTTP 500 con No static resource para la misma ruta. Cloud Run devolvió HTTP 500 con el mismo tipo de error en /api/v2/escuelas/demo-pruebas/catalogo mediante 5174 y HTTP 401 en /api/v2/me/escuelas. El proxy alcanza Cloud Run; el backend desplegado no ofrece todas las rutas requeridas por este React. La prueba de rendimiento autenticada equivalente requiere desplegar una revisión compatible. Medición del Product Owner: 2 s para el inicio por código en 5173. El POST sin código omite el flujo real y no permite explicar esos 2 s.
