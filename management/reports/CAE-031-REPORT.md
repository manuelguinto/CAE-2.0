# CAE-031 · Datos del tutor y demora en la ficha del alumno

Codex, sesión orquestadora. Referencia visual confirmada contra GitHub, `origin/main` en `e1ddc32e57225d977ddbb4e7c1a265d0329b03d0`. Selección registrada en el adaptador, actividad `ficha-tutor`, evento `970f13c435bd4e93b61f5d76023aac41`.

La ficha administrativa escolar vuelve a mostrar los datos de contacto del tutor. El nuevo detalle devuelve los contactos permitidos, bitácora y horarios tras comprobar que la sesión tiene alcance administrativo sobre el plantel. El listado sigue sin devolver los contactos. Para un alumno sin tutor registrado los campos quedan vacíos.

Antes la ficha hacía dos solicitudes en paralelo al backend. Cada una validaba por separado sesión y acceso al ámbito escolar. Ahora hace una sola. La comunicación del backend local con Firestore Cloud agrega latencia de red y la consulta sigue leyendo la bitácora del alumno. No se midió una sesión autenticada en Cloud, así que no hay un tiempo de mejora comprobado ni evidencia de que influyan por sí mismas las subcolecciones.

Archivos de implementación: `TutorDashboard.jsx`, `administrationClient.js`, `SchoolDomainController.java`, `SchoolDomainService.java` y `SchoolRestIsolationTest.java`. Se añadió una ruta de lectura sin cambiar los contratos anteriores.

Pruebas: compilación de Vite correcta. Prueba REST aislada con dos escuelas ficticias: 1 ejecutada, 0 fallos. Comprobó contactos en el detalle autorizado, campos de credencial excluidos, detalle vacío de contactos en el alumno sin tutor, listado sin contactos y rechazo de acceso cruzado. El emulador se utilizó exclusivamente para esa prueba automatizada. El entorno de aplicación local se inició con configuración de Firestore Cloud.

Revisión manual: abrir http://127.0.0.1:5173/, iniciar sesión como administrador de escuela y abrir Consulta de alumnos → seleccionar un alumno con tutor guardado → Información del tutor. La sesión real y su latencia están pendientes de observación.
Tras el arranque, React respondió HTTP 200 y el detalle sin sesión devolvió HTTP 401 por el proxy de Vite.
