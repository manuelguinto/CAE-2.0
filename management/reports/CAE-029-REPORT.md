# CAE-029 · Estado de salida por grupo en Consulta de alumnos

Referencia confirmada en GitHub: e1ddc32e57225d977ddbb4e7c1a265d0329b03d0. El componente GroupStatusModule de esa revisión volvía al pie de Consulta de alumnos. La adaptación escolar lo ocultaba si el catálogo no incluía estadoSalida. El nuevo GET /api/v2/escuelas/{escuelaId}/grupos/estado-salida calcula la tarjeta sobre grupos activos del plantel autorizado y da prioridad a salida general, autorización de grupo y horario. Comparte la configuración de tolerancia con el registro de salidas. La vista consulta al abrir y se actualiza periódicamente o tras guardar una autorización.

Archivos: SchoolDomainController.java, SchoolDomainService.java, SchoolAttendanceService.java, SchoolRepository.java, SchoolRestIsolationTest.java, SchoolWorkspace.jsx, GroupStatusModule.jsx y SchoolGroupStatus.jsx.

Pruebas: React compiló y el renderizado confirmó la posición de las tarjetas debajo de Consulta y el estado de un grupo ficticio. La prueba REST aprobó para dos escuelas ficticias con un ID de grupo coincidente: autorización de grupo, salida por horario, prioridad de salida general y rechazo cruzado. Vite 5173 y Spring Boot 8383 se reiniciaron en local. El proxy devolvió 200 al cargar React y 401 en la ruta sin sesión. Las comprobaciones no crearon registros en Cloud.
