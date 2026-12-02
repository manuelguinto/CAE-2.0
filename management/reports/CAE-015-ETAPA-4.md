# CAE-015 · Etapa 4 · React

## Alcance

El portal multiinstitución se agregó en /multiinstitucion para pruebas en loopback. React consulta los planteles de la identidad vigente y conserva la credencial temporal únicamente en memoria. Al cambiar de escuela, el componente anterior se desmonta y se cancelan las solicitudes, incluidas aquellas cuyo cuerpo aún está por procesar. Al cerrar sesión se limpia la selección, el token y los datos visibles.

La vista ofrece alumnos, grupos, consulta de asistencia por alumno, altas y exportaciones CSV. El backend decide las operaciones permitidas. El contrato vigente devuelve la lista de planteles y no adelanta capacidades por rol al cliente. El portal demo de un plantel mantiene su punto de entrada anterior.

## Participantes y archivos

Frontend nativo /root/brand014 implementó App.jsx y los tres módulos de frontend/src/escuelas. El orquestador /root conectó el proxy de laboratorio en vite.config.js y añadió las pruebas portal-lab.mjs y portal-browser.mjs a tests/escuelas. El proxy de prueba redirige v2 exclusivamente al puerto loopback configurado.

## Evidencia

El build Vite compiló 52 módulos. El cliente pasó verificaciones deterministas de Bearer, no-store, no persistencia por cookies, y descarte de respuesta o cuerpo tardíos al cancelar.

La prueba reproducible requiere Node 22, Maven, Edge y Firestore Emulator dedicado en 127.0.0.1:8287. Desde la raíz ejecuta node tests/escuelas/portal-browser.mjs. El script abre Spring Boot en 8383 y Vite en 5185, usa cuentas ficticias nuevas con credenciales efímeras, verifica resultados en Edge y cierra esos procesos. Los registros de prueba quedan en el emulador dedicado, separado del demo.

Resultado final: Edge validó ambos perfiles y el cambio A→B sin datos residuales. El tutor recibió la denegación de exportación de la API y la credencial se mantuvo fuera de almacenamiento local y de sesión. El primer arranque del laboratorio agotó el tiempo. También se corrigió la negociación de errores JSON en solicitudes CSV y se repitió el recorrido exitosamente. Etapa 4 validada en laboratorio.
