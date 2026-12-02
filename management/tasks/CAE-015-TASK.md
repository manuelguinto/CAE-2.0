# CAE-015 · Aislamiento multiinstitución

## Solicitud y alcance

Diseñar e implementar por etapas el aislamiento de escuelas. En esta ejecución, realizar únicamente el inventario de CAE 2.0 y entregar para aprobación el modelo escuelas/{escuelaId}, el contexto de identidad y permisos de usuarios, dispositivos y Excel, los controles backend/Firestore, las referencias institucionales, el impacto REST/React/Excel/Arduino, la transición, los índices y la estrategia de pruebas con dos escuelas ficticias. Detenerse al entregar el diseño. Las etapas posteriores aprobadas son servicios internos, REST, React, Excel y Arduino, en ese orden y con validación por etapa. Operar exclusivamente en CAE 2.0, con datos ficticios, sin credenciales de producción, commits, push ni despliegues.

## Plan

Estimación 15 minutos. Orquestador integra. Architect revisa inventario y persistencia. Security revisa fronteras. Solo lectura de implementación y escritura de documentación y gestión. Hitos 20 % inventario, 40 % modelo, 60 % controles y consumidores, 80 % revisión de aceptación, 100 % publicación del diseño. La implementación queda pendiente de aprobación expresa.

## Instrucciones originales del Product Owner

Diseña e implementa por etapas la arquitectura multiinstitución de CAE 2.0. El objetivo es que cada escuela pueda consultar y modificar exclusivamente los datos de su propia institución, incluso cuando alguien altere una solicitud o conozca el identificador de un registro de otra escuela.

Sigue AGENTS.md y management/WORKFLOW.md para registrar la misión, mantener su ficha de seguimiento y consolidar los resultados. Trabaja exclusivamente en CAE 2.0. No accedas a CAE 1.0, no uses datos reales ni credenciales de producción y no hagas commits, push ni despliegues sin autorización.

En esta primera ejecución realiza únicamente la etapa 1. Entrégame el diseño y espera mi aprobación expresa antes de modificar código, contratos REST, datos o infraestructura. Cuando apruebe el diseño, ejecuta las etapas 2 a 6 en orden, valida cada una antes de avanzar y solicita las autorizaciones previstas por el proyecto si corresponde.

Etapa 1. Diseñar la arquitectura y presentarla para mi aprobación

- Revisa el código disponible de CAE 2.0 e inventaría las colecciones, los servicios y los consumidores actuales. Identifica qué datos pertenecen a una escuela y qué catálogos o configuraciones podrían ser globales.
- Diseña una colección raíz `escuelas/{escuelaId}`. Propón qué información almacena cada escuela y qué datos quedan en subcolecciones, incluidos usuarios del sistema o sus membresías, grupos, alumnos, autorizaciones y cualquier otro dato institucional que identifiques. Documenta las rutas propuestas con ejemplos ficticios.
- Define cómo el backend determina la escuela autorizada para cada usuario, dispositivo y vía de carga masiva. Si un cliente envía un `escuelaId`, el backend debe comprobarlo contra la identidad autenticada y sus permisos. Documenta cómo tratarías usuarios con acceso autorizado a más de una escuela, si el proyecto lo requiere.
- Define los controles en el backend y en Firestore según las vías de acceso existentes. Si el backend usa un SDK de servidor que omite las reglas de Firestore, explica cómo la lógica y la capa de persistencia garantizan el aislamiento.
- Cubre lecturas, escrituras, listados, búsquedas, exportaciones, cargas masivas y referencias entre documentos. Un alumno solo puede vincularse con un grupo de su escuela. Define también cómo impedir que una autorización apunte a registros de otra institución.
- Entrega el modelo de datos, un diagrama, una matriz de permisos, el impacto en los contratos REST y en cada consumidor, y un plan de transición para los datos existentes de CAE 2.0, si los hay. Incluye índices, dependencias, decisiones pendientes y criterios de aceptación por etapa.
- Incluye una estrategia de pruebas con dos escuelas ficticias. Señala qué puedo revisar para aprobar el diseño. Detén el trabajo al entregar esta etapa.

Etapa 2. Modificar los servicios internos

Implementa el contexto de escuela autenticada, la autorización, las reglas de negocio y los repositorios de Firestore conforme al diseño aprobado. Toda operación sobre datos institucionales debe ejecutarse dentro de la escuela autorizada y validar las referencias relacionadas. Verifica el aislamiento de los servicios internos. Reserva la implementación de los contratos REST para la etapa 3.

Etapa 3. Implementar y documentar los servicios REST

Implementa o adapta los endpoints y sus controles de autenticación y autorización. Documenta el contrato REST y los errores esperados. Verifica que solicitudes directas con identificadores ajenos o filtros manipulados no puedan leer, modificar ni exponer la existencia de registros de otra escuela.

Etapa 4. Adaptar React

Actualiza la sesión, las pantallas y las llamadas a la API. Muestra únicamente el contexto autorizado y limpia el estado y la caché al cerrar sesión o cambiar de escuela, cuando ese cambio esté permitido. Valida los flujos por rol y confirma que la autorización se aplica en el backend.

Etapa 5. Adaptar la macro de Excel

Actualiza la plantilla XLSM y el VBA para consumir los servicios REST aprobados. Conserva las macros, fórmulas y formatos existentes salvo los cambios requeridos. Verifica que la carga masiva se aplique a la escuela autorizada y que el backend rechace filas con referencias de otra institución.

Etapa 6. Adaptar Arduino

Actualiza el firmware para que cada dispositivo opere con la escuela a la que está vinculado y consuma los endpoints autorizados de CAE 2.0. Verifica que el backend rechace operaciones de un dispositivo sobre otra escuela. Compila el firmware, documenta la configuración y registra las pruebas físicas que requieran mi intervención.

Para cerrar cada etapa, registra los archivos modificados, las pruebas ejecutadas, sus resultados y los pendientes. El criterio transversal es demostrar con dos escuelas ficticias que cada una puede completar sus operaciones legítimas y que los intentos cruzados de lectura, modificación, exportación, carga masiva o registro desde un dispositivo son rechazados. Si una prueba queda pendiente, indica qué falta para ejecutarla.

## Entrega complementaria de la etapa 1

El Product Owner solicitó un HTML tipo entidad–relación de la estructura propuesta. Se publicó el [diagrama](../../docs/architecture/CAE-015-DIAGRAMA.html) como apoyo para revisar el diseño. La etapa 2 sigue pendiente de aprobación expresa.

## Aprobación expresa y reanudación

El Product Owner autorizó el diseño. La pertenencia institucional se expresa por la ruta escuelas/{escuelaId}, con referencias locales verificadas. Se reanuda en etapa 2. REST, React, Excel y Arduino dependen de validar las etapas anteriores y de las autorizaciones aplicables.

Etapa 2 validada en el repositorio con 41 pruebas, incluidas 12 de aislamiento. La etapa 3 queda pendiente de autorización del contrato REST descrito en la sección de transición del diseño.

## Autorización del contrato REST v2

El Product Owner autorizó implementar el contrato REST v2 para React, Excel y Arduino. Se inicia etapa 3. Las etapas de consumidores siguen en orden después de validar el contrato. Solo CAE 2.0 y datos sintéticos locales.

## Punto de reanudación CAE-015

Etapa 3 recuperada. Las 48 pruebas originales ya pasaron tras corregir la precedencia del manejador REST y unificar el error de referencia.
Validación pendiente de la revisión final de búsqueda y membresías, con la suite del emulador dedicado. Contrato en docs/api/CAE-015-REST-V2.md.
Gemini se usó una vez para una explicación ficticia; propuesta revisada y corregida. Continuar con React solo al cerrar la verificación REST.

Etapa 3 cerrada con 48 pruebas generales y 9 casos REST finales. Contrato y OpenAPI publicados. Se inicia React local con dos escuelas ficticias. Para reanudar, verifica frontend/src/escuelas y la separación del estado en la sesión; faltan navegador, Excel y Arduino.

Punto de reanudación: etapas 1 a 5 cerradas, firmware compilado y API de dos lectores verificada. Evidencia en management/reports/CAE-015-INTEGRACION.md. Para concluir la prueba física, confirma acceso al ESP32/R307S de laboratorio y red HTTPS/NTP aislada. No se grabó hardware.
