# CAE-007 · Arquitectura multiinstitución de CAE 2.0

| Dato | Valor |
| --- | --- |
| Inicio | 2026-11-30T01:10:00.3354080-06:00 |
| Finalización | 2026-11-30T01:14:21.1834602-06:00 |
| Duración prevista y real | 10 minutos estimados. 4,3 minutos transcurridos |
| Estado final | Completada al 100% |
| Requerimiento | [Registro de misión](../tasks/CAE-007-TASK.md) |
| Seguimiento | [Ficha de misión](../status/CAE-007-STATUS.html) |

## Objetivos y resultados

Diseñar una plataforma que varias escuelas puedan usar con administración, datos y marca propios. El [diseño](../../docs/architecture/MULTI_TENANT.md) establece el contexto institucional, modelo de datos, flujos administrativos, permisos, personalización, riesgos y criterios para la validación futura. La [decisión DEC-004](../DECISIONS.md) queda registrada como propuesta para revisión del Product Owner.

## Agentes e instancias

| Agente | Instancia | Responsabilidad |
| --- | --- | --- |
| Orquestador | /root | Coordinación, validación y cierre |
| architect | /root/design | Diseño técnico y documentación |
| security | /root/security | Revisión defensiva de aislamiento |
| qa | /root/qa | Revisión de criterios de aceptación |

## Actividades y reportes individuales consolidados

- **CAE-007-1, CAE-007-4 y CAE-007-5 · Orquestador, completadas.** Registró la solicitud, validó documentación primaria de Firebase y W3C, integró las revisiones, añadió el diagrama y registró la propuesta. Generó el reporte, la ficha y la actualización del panel.
- **CAE-007-2 · Architect, completada.** Creó el documento, evaluó alternativas de despliegue, definió datos y permisos por escuela, administración de marca e integración. Verificó secciones, referencias primarias y codificación. Identificó riesgos de acceso cruzado, revocación desactualizada, contención y restauración selectiva.
- **CAE-007-3 · Security, completada.** Revisó el diseño en solo lectura. Propuso revalidar permisos en escrituras y descargas, autenticar al emisor y resolver trabajos por su registro canónico, y hacer atómicas las invitaciones y el mantenimiento del último administrador. También señaló la vigencia de cachés al retirar marca. Las precisiones fueron incorporadas.
- **CAE-007-3 · QA, completada.** Contrastó el diseño con la solicitud. Propuso explicitar rechazos por permiso, institución y versión, y preservar la marca vigente tras una carga fallida. Se incorporaron los resultados esperados a la matriz de validación futura.

## Archivos

- Creados: docs/architecture/MULTI_TENANT.md, management/tasks/CAE-007-TASK.md, management/status/CAE-007-STATUS.html y management/reports/CAE-007-REPORT.md.
- Modificados: management/DECISIONS.md y management/status/index.html.
- Eliminados: ninguno.

## Verificaciones y evidencias

Las revisiones documentales confirmaron cobertura de componentes, aislamiento, administración escolar, personalización y criterios de verificación. Node.js comprobó UTF-8 en el diseño, presencia de los acuerdos documentados y ejecución de la ficha y el panel con un DOM simulado, enlaces relativos y temporizadores. La matriz del diseño documenta las comprobaciones funcionales futuras. La revisión visual en navegador y las pruebas de aplicación quedaron fuera de esta validación documental.

## Errores, limitaciones y riesgos

Un intento de registro usó llamadas bloqueadas por el modo restringido de PowerShell. Se sustituyeron por cmdlets admitidos. Una primera comprobación de texto falló por la codificación de la tubería a Node.js. Se repitió con escapes Unicode y pasó.

El aislamiento es lógico. Los servicios, cuotas y superficie de impacto son compartidos. Persisten riesgos asociados con revocación, cachés, restauración selectiva y saturación. El diseño contempla controles y criterios de verificación para esos riesgos. La misión se ejecutó únicamente en documentos de CAE 2.0.

## Decisiones, pendientes y recomendaciones

Se propone compartir la aplicación, API y Firestore por ambiente. Los datos y permisos se acotan por institución y se verifican en el servidor. La marca inicia en la sesión autenticada y su publicación previa al inicio de sesión queda sujeta a decisión del Product Owner. Se proponen Firebase Authentication, almacenamiento de logotipos versionados y WCAG 2.2 AA como objetivo de accesibilidad.

Quedan pendientes la aprobación arquitectónica, reglas de soporte excepcional y conservación, objetivos de recuperación, límites concretos de caché y dimensionamiento del piloto. En la implementación futura, validar primero identidad y aislamiento con dos escuelas sintéticas, luego incorporar la personalización y las integraciones.