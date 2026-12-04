# CAE-022 · Restauración visual selectiva

Referencia: e1ddc32, coincidente con origin/main y con el menú anterior de la captura. Los commits anteriores disponibles contienen el mismo frontend/src. Se trabajó sobre los cambios locales mediante ediciones selectivas.

Gemini propuso extraer un marco compartido para recuperar la tarjeta superior, el menú horizontal y el diálogo de salida. El primer intento agotó el plazo sin propuesta. El segundo devolvió una propuesta sintética, con una solicitud informada por el proveedor y cero llamadas a herramientas. El resultado se adaptó localmente a la estructura real. No se compartieron capturas ni código fuente.

| Vista | Restaurado | Diferencia pendiente |
| --- | --- | --- |
| Administración escolar | Encabezado, tarjeta de salida general, menú de siete opciones y consulta inicial con tabla anterior | La etiqueta de sesión identifica el plantel activo. |
| Registro | Cabecera, acciones de exportación y submenú de altas y horarios | Las altas y exportaciones conservan el contrato escolar. La carga masiva anterior no se conectó a la API global. |
| Autorizaciones, suspensiones y monitoreo | Navegación de la referencia y paneles enlazados a los manejadores vigentes | Los formularios y resultados siguen limitados a los campos y operaciones de la API escolar. No se reconstruyeron informes globales ni el estado de salida por grupo sin su dato de origen. |
| Usuarios de Sistema | Acceso al módulo desde el menú; alta del superusuario escolar mediante el formulario vigente | El administrador escolar conserva la restricción existente del backend para el alta. |
| Salida general | Acción en la tarjeta y diálogo modal | Se conserva el intervalo requerido por la API actual. |
| Plataforma | Vista, alta escolar y alta de su responsable conservadas | La asignación de roles conserva el comportamiento vigente. |

Archivos de esta misión: frontend/src/components/AdminFrame.jsx, AdminDashboard.jsx, frontend/src/escuelas/SchoolWorkspace.jsx, SchoolPortal.jsx y SchoolOperation.jsx. No se cambiaron las rutas, métodos, cuerpos, credenciales, contexto de sesión ni archivos de backend. Sin acceso a Cloud durante las pruebas, commits, push ni despliegues.

Backend: SchoolRestIsolationTest aprobó 10 pruebas en un Firestore aislado. Incluye el flujo de plataforma y alta de un administrador, consultas con dos escuelas ficticias, rechazo de referencias de otra institución y exportaciones delimitadas. La aplicación local se revisa en http://127.0.0.1:5173/. No se generó una nueva captura comparativa ni se ejecutó una navegación completa por navegador de todos los módulos.

React: compilación de producción correcta. El renderizado local comprobó el menú completo, el foco visual en Consulta de alumnos y la separación de plantel para dos sesiones ficticias. También confirmó que el formulario de alta solo se renderiza en la vista de plataforma. Vite devolvió HTTP 200 al servir el marco restaurado. El renderizado no sustituye una prueba interactiva de los módulos.
