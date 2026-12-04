# CAE-028 · Componentes administrativos del remoto

Referencia: origin/main e1ddc32, confirmada en CAE-027. Se recuperaron los componentes del menú administrativo anterior en Consulta de alumnos, Autorizaciones, Suspensiones y Salida general. Registro, Monitoreo y Usuarios de Sistema conservan sus componentes del remoto ya integrados. Se mantuvieron las vistas y funciones de plataforma.

El detalle de alumno reutiliza TutorDashboard con datos de asistencia y horarios del plantel. Autorizaciones y Salida general reutilizan sus vistas anteriores y conservan los campos de inicio y fin requeridos por el servicio escolar. Suspensiones reutiliza filtros, formulario, severidad y tabla originales. Su nuevo listado consulta exclusivamente el plantel autenticado y su alta conserva la severidad cuando se elige. Los datos históricos ausentes, como credenciales del tutor y estados de salida no disponibles, no se inventan ni se consultan en servicios globales.

Archivos: SchoolWorkspace.jsx, administrationClient.js, AuthorizationModule.jsx, SuspensionsModule.jsx, GeneralExitModal.jsx, TutorDashboard.jsx, SchoolValidityFields.jsx, SchoolDomainController.java, SchoolDomainService.java y SchoolRestIsolationTest.java. La prueba REST usó escuelas ficticias y verificó la severidad y el rechazo del acceso cruzado.

## Cierre

El renderizado final comprobó los componentes de Autorizaciones, Suspensiones, Salida general y Consultar registro con datos ficticios. La prueba REST de suspensiones aprobó, incluida la denegación de lectura cruzada. React compiló y la aplicación y la ruta escolar se verificaron por el proxy local. CAE-029 recuperó adicionalmente las tarjetas de salida de Consulta de alumnos.
