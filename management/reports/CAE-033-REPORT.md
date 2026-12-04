# CAE-033 · Latencia del detalle del alumno

Responsable: Codex directo. Actividad latencia-detalle, evento da57a63b75cf4d698c739bff5977f3ef. Línea base observada por el Product Owner: 2.1 s total y 1.99 s esperando la respuesta de GET /detalle a través de Vite.

Se agruparon las lecturas de escuela y membresía al resolver la sesión canónica. La revalidación escolar agrupó escuela, usuario canónico y membresía. Se conservan las comprobaciones de vigencia, alcance y permiso en cada solicitud. Se reducen viajes a Firestore en el flujo canónico, con los mismos documentos de autorización.

La respuesta exitosa incluye Server-Timing con session, firestore y preparation en milisegundos. La segunda medición incluye revalidación de alcance y lectura del detalle. La última cubre la preparación previa a la serialización HTTP. No se registran códigos, identificadores de alumnos ni datos de tutores en la medición.

Cambios: SchoolAccess.java, OnboardingService.java, SchoolDomainController.java y SchoolRestIsolationTest.java. El emulador se reserva para QA; los servicios de la aplicación local usan Firestore Cloud.

Para medir: abrir el mismo detalle en el portal local, revisar en DevTools → Red → detalle → Encabezados de respuesta → Server-Timing y comparar la espera del servidor en varias aperturas. Medición posterior autenticada contra Cloud pendiente.
Prueba REST focal con dos escuelas: 1 ejecutada, 0 fallos. Verificó Server-Timing, un detalle autorizado y el rechazo cruzado. Verificación local: React HTTP 200 y detalle HTTP 401 sin sesión.
Batería completa SchoolRestIsolationTest: Tests run: 13, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 214.9 s -- in mx.edu.cetis117.asistencia.rest.SchoolRestIsolationTest

## Línea base adicional aportada por el Product Owner

Mediciones del navegador anteriores a CAE-033: inicio por código 2.13 s; GET /api/v2/me/escuelas 1.20 s; GET /grupos/estado-salida 6.73 ms; GET /catalogo 2.08 s. La ruta de inicio declarada y usada por React es POST /api/v2/sesiones/codigo. La ruta transcrita terminaba en codigoa, por lo que corresponde comprobar el nombre y el estado en DevTools. Tampoco se informó el estado de estado-salida ni si se sirvió de caché. Son mediciones individuales previas al cambio y no se suman como tiempo total de entrada sin revisar las dependencias en la cascada de Red.

## Comparación de conectividad local y Cloud Run

Sin sesión, GET /api/v2/me/escuelas respondió 401. Directo a Spring local, espera 5.4 ms; a través de Vite 5173, 49.9 ms en una toma. Directo a Cloud Run, 10.071 s en la primera toma y 0.414 s y 0.409 s en las siguientes. Estas respuestas no ejecutan el flujo completo de consulta con sesión y no permiten atribuir la demora a Firestore ni demostrar un arranque en frío.

Se habilitó un Vite independiente en 127.0.0.1:5174 con proxy HTTPS al Cloud Run existente. Se verificó HTTP 200 para React y 401 sin sesión para la API. El puerto 5173 conserva su backend local. Comparación autenticada pendiente; usar las mismas acciones con un administrador escolar en ambas URL. Los resultados comparan las versiones actualmente en ejecución.
