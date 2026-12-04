# CAE-044 · Despliegue de la bitácora y los reportes

Codex directo. Solicitud del Product Owner: publicar el backend REST y React en Cloud. Se usó el código de trabajo de CAE 2.0, con acceso escolar de tutores, confirmación de código, exportaciones XLS y bitácora agrupada por día. La revisión anterior es cae-2-0-services-00007-him. El servicio existente y Firebase Hosting pertenecen al proyecto cae-controlasistenciaescolar. Se conserva la configuración de credenciales de Cloud Run.

Identificador de Cloud Build: 57279b3c-cdbe-4746-8d28-3b6b1d54994d. Las pruebas funcionales de las misiones anteriores usaron datos ficticios. La verificación pública de esta misión no usa códigos reales ni escribe alumnos de prueba. El despliegue no modifica Git.
Compilaciones verificadas: Cloud Build SUCCESS, imagen sha256:ff4f87dc4d924cacead9ea042f02d2c70a48ab5bd03602b22308148034d4a878; Vite generó assets/index-BT5nHDwe.js. Cloud Run creó cae-2-0-services-00009-zoc, al 0 % de tráfico principal durante su verificación.
Cloud Run: cae-2-0-services-00009-zoc al 100 %. Firebase Hosting publicó el sitio y el bundle esperado devolvió HTTP 200. Antes y después del cambio de tráfico, tutor, login, detalle y Excel respondieron HTTP 401 con solicitudes sin credenciales. La revisión funcional con un usuario real queda fuera de las pruebas ejecutadas.
