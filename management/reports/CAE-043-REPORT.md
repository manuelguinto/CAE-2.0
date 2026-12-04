# CAE-043 · Bitácora por día

Codex directo. La vista compartida del alumno se agrupa por fecha escolar en escritorio y móvil. Conserva la primera entrada, la última salida y las etiquetas, motivos y autorizaciones del día. Los contadores se calculan por día. Las entradas y salidas del dispositivo se conservan como eventos separados en la persistencia. La lectura del plantel conserva las autorizaciones individuales y de grupo y la suspensión aunque haya una entrada ese día.

Archivos: SchoolAttendanceTimeline.java, SchoolRepository.java, SchoolDomainService.java, OnboardingService.java, SchoolRestIsolationTest.java, attendanceDays.js, TutorDashboard.jsx y AttendanceTable.jsx. La comprobación JavaScript con datos ficticios agrupó seis eventos del mismo día y verificó la primera entrada y última salida. La prueba de datos de QA usa escuelas ficticias. Sin despliegue en Cloud.
Resultados: Vite compiló. Prueba REST: 1 ejecutada, 0 fallos. Verificó la misma fecha para entrada, salida, autorizaciones y suspensión. React local respondió HTTP 200 y detalle sin sesión HTTP 401.
