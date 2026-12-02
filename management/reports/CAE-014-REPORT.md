# CAE-014 · Identidad visual y accesos demo

**Estado final** · Completado al 100 %.

**Portal local** · [Abrir CAE 2.0](http://127.0.0.1:5173/). La vista previa de Vite sirve el build de frontend en loopback. La API local en 8080 conserva su conexión al emulador Firestore demo-cae2 en 8187. Las horas de inicio y cierre constan en la [ficha de misión](../status/CAE-014-STATUS.html).

## Códigos de prueba

Abre el [script local de carga](../../scripts/seed-local-firestore.ps1) y pega en «Código de seguridad» el valor del campo indicado. Son códigos exclusivos de los registros ficticios. Los valores se consultan desde su fuente local.

| Acceso | Registro y código que debes usar | Resultado esperado |
| --- | --- | --- |
| Administrador de sistema | CAEUsuariosSistema/cae010-demo-admin. Usa el valor de **codigoHash** de la línea **124**. | Se abre Administración de asistencia con el perfil SYSADMIN. |
| Padre o tutor | CAEAlumnos/910001. Usa el valor de **$tutorCode** de la línea **32**, que la carga guarda como **codigoTutorHash**. | Se abre la consulta del alumno Alumno Ficticio Demo y se muestra Tutor Ficticio CAE-012. |

Cierra sesión al cambiar de perfil. La carga local fue idempotente. El administrador, el alumno y el vínculo ya existían y se conservaron.

## Actividades y resultados

- **Codex nativo, frontend /root/brand014**. Integró la imagen existente LogoCAE.png en cabecera, pantalla de acceso y favicon. Aplicó blanco y azul marino al tema, preservó los colores de estado y verificó contraste de 13.88:1 para azul marino sobre blanco. El build de Vite compiló 49 módulos con salida 0.
- **Codex directo, orquestador /root**. Ejecutó el script de carga local. La instancia de desarrollo conservaba los tokens anteriores de Tailwind. Se sustituyó por una vista previa del build nuevo en el mismo puerto. JavaScript, CSS y logo respondieron HTTP 200. Edge verificó el logo y el ancho de escritorio, el acceso de administrador y la vista móvil de 390 px del tutor con el alumno vinculado.
- **Codex nativo, QA /root/qa014**. Cuatro consultas API a través del portal local devolvieron HTTP 200. Se verificaron el rol SYSADMIN, el rol TUTOR y que la consulta del tutor devuelve exclusivamente el alumno 910001. La consulta administrativa confirmó el vínculo.

## Archivos

Se modificaron frontend/index.html, frontend/tailwind.config.js, frontend/src/index.css y los componentes AdminDashboard, AdminStudents, AttendanceTable, AuthorizationModule, CatalogRegistration, GeneralExitModal, GroupStatusModule, Header, LoginView, MonitoringModule, RetardosModule, StudentSummary, SuspensionsModule, SystemUsersModule y TutorDashboard. Se generó frontend/dist y se publicaron la tarea, la ficha y este reporte. Se actualizaron el panel y el backlog. Sin archivos fuente eliminados.

## Alcance operativo

Se usó el emulador local y datos ficticios. La vista previa depende de los procesos locales de Vite, API y Firestore. Para recargar el entorno si los documentos desaparecen al reiniciar el emulador, ejecuta de nuevo el script local de carga. Pruebas de esta misión completadas.
