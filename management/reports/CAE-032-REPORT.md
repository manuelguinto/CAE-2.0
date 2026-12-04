# CAE-032 · Código del tutor y rendimiento escolar

Orquestador: Codex directo. Actividad registrada: codigo-tutor. Referencia verificada en GitHub: origin/main e1ddc32e57225d977ddbb4e7c1a265d0329b03d0.

El detalle escolar recupera el rótulo de la referencia y devuelve el código de seis dígitos ya emitido en el documento escolar cuando lo consulta un administrador autorizado del plantel. Se conserva como texto. El detalle tiene Cache-Control: no-store. El catálogo, listados y exportación escolar quedan fuera de la entrega del código. Un alumno sin valor compatible muestra «No disponible». El alta escolar actual guarda el contacto y no necesariamente emite un código. No se agregaron migraciones ni generación de códigos.

El portal agrupa las lecturas de grupos y alumnos en GET /catalogo, en una solicitud y una transacción de repositorio. El catálogo y el detalle usan transacciones de solo lectura. Se mantiene la comprobación de sesión y de permisos vigentes por solicitud. Una siguiente optimización es medir por separado la resolución de sesión, la autorización escolar y la lectura de la bitácora, y combinar lecturas redundantes de sesión y alcance manteniendo la revocación inmediata. No se midió latencia autenticada contra Cloud ni se atribuyó una mejora en segundos.

Archivos: SchoolRepository.java, SchoolDomainService.java, SchoolDomainController.java, SchoolRestIsolationTest.java, TutorDashboard.jsx, administrationClient.js y SchoolWorkspace.jsx.

Validaciones: compilación de React y prueba REST aislada con dos escuelas ficticias. Se verificó el código con cero inicial en el detalle autorizado, la ausencia de código en el catálogo y el rechazo del detalle cruzado. El emulador se usó solo para QA. La aplicación local se configura para Firestore Cloud.

Revisión: http://127.0.0.1:5173/ → Consulta de alumnos → abrir el detalle de un alumno que ya tenga código de tutor.
Verificación local por HTTP: React 200; catálogo y detalle 401 sin sesión mediante el proxy de Vite.
