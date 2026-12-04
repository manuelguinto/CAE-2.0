# CAE-035 · Despliegue y verificación Cloud

Responsable: Codex directo. Proyecto cae-controlasistenciaescolar. Servicio cae-2-0-services, us-central1. Sitio Firebase cae-controlasistenciaescolar. Línea base local del Product Owner: 1.89 s en inicio y 1.86 s en detalle.

Compilación Cloud Build 0c49b3ec-d9c5-495e-a7cd-f023a443451e aprobada. Imagen inmutable sha256:c630a48eb3b93b99edef44e0efbb1bc57c734377d0dbd862d4791895c58dbbc7. Revisión previa cae-2-0-services-00006-fjn. Nueva revisión cae-2-0-services-00007-him. React compilado con Vite, activo generado assets/index-Ce4txIbG.js. Firebase Hosting reenvía /api/** al mismo servicio Cloud Run antes de aplicar el fallback de navegación; ambas familias REST del frontend usan rutas relativas.

El Product Owner autorizó habilitar Secret Manager y usar la clave local protegida para el índice de códigos. La versión 1 se entregó por entrada estándar y Cloud Run la referencia desde Secret Manager. El permiso de lectura se asignó a la cuenta de servicio del backend para ese secreto. La configuración de Firestore apunta al proyecto de CAE 2.0 y a la base (default).

Prueba de revisión etiquetada antes del tráfico: POST de inicio con código ficticio rechazado con HTTP 401 (2.42 s de espera, primera toma); catálogo y detalle sin sesión HTTP 401. Ese POST ejercitó la búsqueda de un código inválido y no se compara con el inicio correcto del Product Owner. No se crearon usuarios ni registros de prueba en Cloud.

Archivos de configuración: frontend/firebase.json y frontend/src/api.js. Evidencias de publicación y verificación de Hosting al final del reporte.

Cloud Run: revisión 00007-him al 100 % de tráfico tras pasar las pruebas previas. Firebase Hosting confirmó la publicación en https://cae-controlasistenciaescolar.web.app. El HTML público referencia la compilación esperada y el activo JavaScript devolvió HTTP 200. Desde Hosting, inicio con código ficticio HTTP 401 y 0.498 s de espera; catálogo, detalle y estado de salida sin sesión devolvieron HTTP 401 desde la API. Verificación de extremo a extremo de publicación completada. Para comparar rendimiento funcional queda pendiente una sesión legítima del Product Owner.

## Medición autenticada del Product Owner después de publicar

| Solicitud | Local previo | Firebase Hosting → Cloud Run | Diferencia observada |
|---|---:|---:|---:|
| Inicio por código | 1,89 s | 507 ms | 1,383 s menos (73,2 %) |
| Detalle del alumno | 1,86 s | 584,80 ms | 1,2752 s menos (68,6 %) |

Comparación de las tomas comunicadas por el Product Owner. No se registraron credenciales ni identificadores de alumnos. El resultado no aísla qué proporción se debe a red, entorno o versión.
