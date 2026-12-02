# Plan de copia y adaptación de CAE 1.0 a CAE 2.0

**CAE-005 · Propuesta para aprobación del Product Owner**

El plan recupera el comportamiento funcional de CAE 1.0 y construye una instalación independiente de CAE 2.0. La base de trabajo es `main` en `19e3fa9a78a762e02184f2d730cc8761f81524fe`. Sigue pendiente confirmar la versión entregada por artefacto. [Fuentes y procedencia](SOURCES.md) · [Inventario CAE-004](INVENTORY.md)

La [arquitectura multiinstitución propuesta](../architecture/MULTI_TENANT.md) orienta la estimación y el orden de trabajo. Su aprobación y la de este plan son decisiones del Product Owner. La autorización vigente cubre esta etapa documental. La copia, el aprovisionamiento, las pruebas físicas, la integración Git y los despliegues se tratarán en sus respectivas autorizaciones futuras.

## Secuencia y cobertura

`F` identifica `fe/cetis117-registro-alumnos-react-v1/`, `B` identifica `services/cetis117-asistencia-v3/` y `A` identifica `arduino/lectorRegistraAlumnos/` en el origen. Las rutas de destino son relativas a CAE 2.0. Las fechas, versiones por ruta, dependencias declaradas, familias ignoradas y ubicaciones sensibles quedan en el inventario. Los lotes L3, L4 y L5 podrán avanzar en paralelo tras estabilizar el contrato de L2. La validación de la descarga web requiere el libro aceptado en L5.

| Lote | Dependencia | Rutas y tratamiento | Responsable principal y destino |
| --- | --- | --- | --- |
| [L0. Selección y exclusiones](#l0) | Aprobación del plan y de la fuente | Conciliar árbol y lista permitida. Excluir historial Git, artefactos generados, dependencias instaladas, temporales, perfiles, registros, volcados, respaldos, credenciales y datos. Adaptar reglas de exclusión | Migration y Security · manifiesto en `docs/migration/`, exclusiones en CAE 2.0 |
| [L1. Entorno independiente](#l1) | L0 y decisiones de arquitectura e infraestructura | Reemplazar `.firebaserc`, `firebase.json`, instrucciones de publicación y agenda de Cloud Scheduler. Adaptar `B/Dockerfile` y `B/.gcloudignore`. Crear definiciones propias para los servicios aprobados | DevOps · `infrastructure/`, `docs/deployment/` |
| [L2. API, datos y contratos](#l2) | L0, configuración local de L1, diseño y contratos aprobados | Adaptar `B/pom.xml`, `B/src/` y las ocho pruebas Java. Reemplazar identidad y acceso al almacenamiento. Derivar esquemas del código y crear fixtures independientes de `firestore/` | Backend y API Documentation · `backend/`, `tests/fixtures/`, `docs/api/` |
| [L3. Portal web](#l3) | L1 local y contrato L2 para desarrollo. Libro aceptado en L5 para cerrar la descarga | Adaptar fuentes y manifiestos de `F/`. Copiar utilidades neutras que superen revisión. Reemplazar marca, descarga de plantilla y configuración operativa, regenerar bundle | Frontend y UX/UI · `frontend/`, `tests/` |
| [L4. Lector de asistencia](#l4) | L1 de laboratorio y contrato de dispositivos L2 | Adaptar sketch de `A/`, reemplazar red, destino, identidad y material de confianza, adaptar guía y reconstruir diagrama verificado. Excluir binario instalado y memoria del lector | Arduino y Arduino Documentation · `firmware/`, `docs/arduino/`, `tests/` |
| [L5. Plantilla Excel y cargas](#l5) | L1 de laboratorio y contrato CSV/Excel L2 | Adaptar módulos VBA de texto, utilidades y pruebas revisadas de `scripts/xlsm/`. Reconstruir el XLSM y sustituir descarga. Excluir XLSM originales de `data/` y `F/` así como los cuatro scripts puntuales `.codex_*.vbs` | Excel VBA y Backend · `integrations/excel/`, `tests/excel/`; distribución en L3 |
| [L6. Integración y operación](#l6) | L1–L5 aceptados para laboratorio | Validar integraciones portal/lector/Excel/agenda ↔ API ↔ Firestore. Adaptar una fuente de cada manual y notas útiles de `contexto/`, `data/`, `documentacion/` y guías del servicio. Sustituir salidas publicadas con documentación y capturas sintéticas | Migration, QA, Security y agentes de documentación · `docs/react/`, `docs/arduino/`, `docs/biometric/`, `docs/api/`, `docs/deployment/`, `tests/` |

## Criterios por lote

<a id="l0"></a>

### L0. Selección y exclusiones

- **Trabajo.** Fijar el commit autorizado y registrar ruta, revisión, tratamiento, destino y responsable por entrada o familia homogénea. Copiar únicamente archivos expresamente seleccionados y revisados cuando se autorice la copia. Usar repositorios independientes. Resolver y comprobar las rutas canónicas dentro de la fuente autorizada y del destino CAE 2.0. Excluir enlaces simbólicos, uniones y otras redirecciones. Mantener `.git`, `tmp/`, dependencias instaladas, `dist/`, `target/`, configuraciones productivas, archivos de sesión, exportaciones y respaldos fuera de la transferencia. Para ubicaciones sensibles, registrar solo ruta y categoría. Enmascarar rutas que contengan identificadores personales.
- **Aceptación sintética y evidencia.** Ensayar la selección con un árbol ficticio que combine archivos permitidos, duplicados y categorías prohibidas. Confirmar que el resultado coincide con el manifiesto y que una entrada fuera de lista detiene la transferencia. Revisar localmente fuentes y empaquetados sin imprimir coincidencias, muestras o secretos. Adjuntar manifiesto saneado, totales por familia y resultado de exclusiones.
- **Reversión.** Ante una ruta o referencia inesperada, inmovilizar el conjunto de trabajo de CAE 2.0 y recuperar un conjunto aprobado anterior. Aislar el material dudoso y solicitar autorización si se requiere eliminarlo.

<a id="l1"></a>

### L1. Entorno independiente

- **Trabajo.** Preparar configuración para emuladores y, previa autorización, un nuevo proyecto Google Cloud con Firestore, Cloud Run, Firebase Hosting, cuentas de servicio, identidades de despliegue, configuración de autenticación y acceso a objetos propios según diseño aprobado. Separar ambientes, restringir permisos y reemplazar cualquier alias, variable, identidad, origen permitido o destino heredado. Usar identidades dedicadas para cada función. Configurar agenda y trabajos con autenticación y autorización explícita. El reemplazo del trabajo de limpieza queda sujeto a reglas, horario y retención aprobados. Evitar valores productivos de respaldo ante configuración ausente.
- **Aceptación sintética y evidencia.** Validar configuración local y composición de imagen en un entorno de compilación limpio. Eliminar sesiones y credenciales ambientales heredadas, incluidas las credenciales predeterminadas de aplicación. Cuando se requiera autenticación, usar solo la identidad de compilación autorizada y permitir únicamente orígenes de dependencias aprobados. Reservar para un sandbox aprobado la comprobación de identidades, reglas, índices, permisos y aislamiento entre ambientes. En L1, verificar identidad y audiencia del disparo mediante un receptor sintético y comprobar que se rechaza un emisor sin permiso. En L2 y L6, verificar el efecto del trabajo y su alcance por institución. Registrar inventario saneado de recursos, matriz de identidades y destinos permitidos y resultados de simulación.
- **Reversión.** Detener publicaciones y agenda en el entorno de CAE 2.0 y volver a la configuración o revisión validada de ese entorno. La retirada de recursos requiere autorización expresa.

<a id="l2"></a>

### L2. API, datos y contratos

- **Trabajo.** Conservar reglas funcionales entendidas de alumnos, grupos, horarios, asistencia, retardos, salidas, suspensión, tutoría, monitoreo y cargas. Ajustar dependencias según el build revisado. Sustituir identidad heredada por el proveedor y membresías aprobados. Derivar el contexto institucional en servidor y exigirlo en repositorios, trabajos, activos y descargas. Para la agenda, validar identidad y audiencia y derivar la institución de la configuración autorizada o del registro canónico del trabajo. Probar que un mensaje con un ámbito distinto se rechaza y que un reintento carece de efectos duplicados. Diseñar esquema e índices desde fuentes revisadas y ejemplos escritos desde cero. Documentar representación de errores, permisos, idempotencia y versiones de contrato para portal, lector, Excel y agenda. Revisar cambios que afecten a los consumidores y elevarlos al orquestador para aprobación.
- **Aceptación sintética y evidencia.** Ejecutar las ocho pruebas Java adaptadas y casos nuevos con emulador y dobles. Usar dos instituciones con los mismos identificadores de negocio y reglas horarias distintas. Comprobar CRUD, listados, tutor vinculado, revocación, duplicados, reintentos, concurrencia, exportaciones y trabajo de limpieza acotados. Verificar que las consultas o trabajos sin contexto autorizado se rechazan. Registrar resultados por suite, contratos comprobados y estado de los datos sintéticos por institución.
- **Reversión.** Volver a la versión anterior compatible de API y configuración en CAE 2.0. Si cambia el esquema, ensayar recuperación en un destino aislado y verificar integridad por institución antes de reactivar. Mantener los procesadores detenidos mientras persista una incompatibilidad.

<a id="l3"></a>

### L3. Portal web

- **Trabajo.** Reconstruir instalación y bundle desde manifiestos revisados. Eliminar el origen de API implícito, integrar inicio de sesión, selección institucional, flujos operativos y marca configurada. Sustituir recursos específicos y la descarga por versiones aprobadas de CAE 2.0. Aislar caché y solicitudes pendientes al cambiar de escuela.
- **Aceptación sintética y evidencia.** Verificar alta, consulta, asistencia, exportación e importación a través de API de prueba. Cambiar entre dos instituciones desde una misma cuenta con permisos y temas distintos, comprobar ausencia de datos y marca residuales, y rechazar un rol insuficiente. Validar contraste, logotipo inaccesible y plantilla publicada. Inspeccionar el bundle y el registro de red saneado para confirmar destinos autorizados y ausencia de referencias heredadas. Adjuntar resultados de flujos y build.
- **Reversión.** Volver al bundle validado anterior de CAE 2.0 y suspender la distribución del recurso incompatible hasta corregirlo.

<a id="l4"></a>

### L4. Lector de asistencia

- **Trabajo.** Compilar para la placa y librerías que se confirmen. Sustituir SSID, destino, identidad y confianza TLS con configuración de laboratorio y, después, de CAE 2.0. Resolver escuela por asignación de dispositivo. Mantener revisión eléctrica contra especificaciones antes del banco físico. El binario y la memoria del equipo instalado quedan excluidos.
- **Aceptación sintética y evidencia.** Usar un simulador de la API y eventos ficticios. Comprobar hora, reconexión, reintentos, duplicados, revocación, asignación institucional y rechazo de certificado no válido. Antes de aprobar el banco, comprobar placa, librerías y pines. Tras autorización y con equipo de prueba aislado, comprobar que la red y los destinos están limitados al laboratorio. Adjuntar hoja de compilación, pruebas de simulación y acta del banco si llega a ejecutarse.
- **Reversión.** Retirar o revocar la asignación en CAE 2.0 y, con autorización, recuperar el firmware de laboratorio conocido en el equipo de prueba. El equipo de producción queda fuera de la operación.

<a id="l5"></a>

### L5. Plantilla Excel y cargas

- **Trabajo.** Construir un XLSM vacío a partir de la estructura funcional documentada y módulos VBA en texto revisados, incluyendo altas, grupos y horarios. Contrastar columnas, fórmulas y controles contra un contrato versionado y revisar scripts COM con rutas contenidas en el laboratorio. Excluir libros históricos, hojas o cachés de origen y binarios VBA sin procedencia. Publicar una única plantilla versionada. La escuela se determina por la sesión autorizada de quien importe.
- **Aceptación sintética y evidencia.** Inspeccionar estáticamente el contenido y las macros del nuevo libro antes de habilitarlas. Abrir el artefacto revisado en Excel aislado, con conexiones externas bloqueadas. Verificar fórmulas, controles, hojas visibles y ocultas, enlaces, metadatos y coincidencia de las macros con las fuentes revisadas. Probar ida y vuelta con CSV de alumnos, grupos y horarios, acentos, separadores, duplicados y fallos por fila. Validar en la API que la importación no afecta a una segunda escuela. Registrar versión, digest del libro nuevo y resultados del arnés.
- **Reversión.** Retirar el enlace de distribución del libro fallido y restaurar la última plantilla revisada de CAE 2.0 que sea compatible con la API.

<a id="l6"></a>

### L6. Integración y operación

- **Trabajo.** Ejecutar el recorrido integrado con dos escuelas sintéticas. Confirmar las instrucciones de despliegue y recuperación de CAE 2.0, generar manuales propios y verificar agenda, funciones de supervisión y flujos de soporte. Rebasar dependencias de laboratorio solo con aprobación.
- **Aceptación sintética y evidencia.** Dar de alta usuarios y catálogos, importar horarios, registrar eventos ficticios, comprobar hora local, revocación y ámbito de tutor, exportar, ejecutar limpieza acotada y revisar marca e instrucciones. Repetir con CAE 1.0 inaccesible bajo el control de tráfico descrito abajo. Ensayar restauración de una escuela en un destino de prueba y comprobar que la otra conserva sus datos. Comparar resultados con las expectativas de negocio acordadas, revisar red e identidades y emitir dictamen QA, Security y Migration.
- **Reversión.** Detener los trabajos que escriben y recuperar versiones compatibles de CAE 2.0 de la última combinación aceptada. Si hace falta recuperar datos, probar la restauración institucional en un destino aislado y elevar su ejecución a aprobación. Conservar las evidencias saneadas.

## Comprobación de independencia

1. **Fuente, build y configuraciones.** Confirmar repositorios independientes, dependencias regeneradas, artefactos de compilación inspeccionados y exclusiones cotejadas. Revisar código, variables, manifests, documentación publicada, bundles, imágenes, binarios y libro distribuible. Los resultados se registran por ubicación y categoría, sin copiar valores sensibles a evidencias.
2. **Identidades y recursos.** Verificar que proyectos, bases, cuentas de servicio, autenticación, Cloud Run, Firebase Hosting, agenda, objetos y accesos de cada ambiente pertenecen a CAE 2.0. Las identidades de laboratorio deben tener acceso únicamente al entorno evaluado. Confirmar que una configuración incompleta falla sin acudir a un destino alternativo.
3. **Tráfico permitido y negativo.** Ejecutar el circuito integrado con una política de salida que permite solo los destinos de laboratorio autorizados en el escenario. Representar cualquier destino fuera de lista con un receptor o nombre local de prueba. Confirmar el bloqueo antes de transmitir datos. Probar el flujo completo de CAE 2.0 con antiguos servicios inaccesibles. Correlacionar tráfico del navegador, API, trabajos, entorno Excel y firmware de laboratorio. Criterio de cierre: cero intentos inesperados a destinos externos en ejecuciones normales y cero conexiones a CAE 1.0. Registrar decisiones de salida por categoría.
4. **Aislamiento institucional.** Comparar resultados por actor, escuela y operación para lecturas, escrituras, listados, vínculos, archivos, cachés y trabajos. Las operaciones ajenas se rechazan sin revelar la existencia de datos. Repetir después de revocar membresías o dispositivos y durante fallos parciales.
5. **Evidencia conjunta.** Migration coteja el manifiesto con el inventario, QA registra casos ejecutados y sus resultados, y Security verifica exclusiones, identidades y límites de tráfico. El expediente distingue por ambiente las identidades utilizadas, las versiones o digests de artefactos nuevos y la infraestructura o simuladores evaluados. La evidencia local acredita las condiciones del simulador. La evidencia en sandbox autorizado acredita los recursos y permisos examinados en ese sandbox. Cada ambiente posterior requiere sus propias comprobaciones antes del pase. El orquestador eleva cualquier brecha con impacto en el pase de lote.

## Adaptaciones indispensables y reutilización posterior

| Indispensable para la independencia y el alcance inicial | Mejora posterior de reutilización |
| --- | --- |
| Propiedad y configuración independientes de repositorios, infraestructura, identidades, destinos y confianza TLS | Biblioteca compartida de infraestructura y plantillas de CI/CD para otros productos |
| Contexto institucional verificable en identidad, API, almacenamiento, archivos, roles y trabajos, conforme al diseño aprobado | Desacoplar módulos adicionales para publicación como paquetes, con contratos públicos estables |
| Sustituir marca fija, semántica institucional codificada y configuraciones específicas aplicables a los flujos migrados | Ampliar catálogo de temas, variantes de marca y automatización de incorporación |
| Reconstruir artefactos, fixtures, plantilla y documentación desde fuentes aptas, conservando el comportamiento aprobado | Generadores de plantillas, arneses portables y catálogo de adaptadores para otros formatos, placas o proveedores |
| Contratos, pruebas de regresión por flujo y aislamiento operativo entre CAE 1.0 y CAE 2.0 | Modularización interna adicional y optimización de escalabilidad con métricas de pilotos |

## Puertas de aprobación y faltantes

| Puerta | Decisión o evidencia |
| --- | --- |
| Inicio de copia | Aprobación expresa del plan, del alcance por lote y del commit de partida. Si la entrega sigue sin confirmar, el Product Owner decide si autoriza trabajar sobre el candidato y documentar diferencias, o si difiere los componentes afectados hasta contar con evidencia |
| Cambio de fuente | Si la evidencia apunta a otro SHA o a una combinación de revisiones, identificar el origen por artefacto, comparar rutas y contratos con el candidato, actualizar inventario y lista permitida, reevaluar dependencias y pruebas de los lotes afectados y someter los cambios a aprobación antes de copiar |
| Diseño y contratos | Aprobar propuesta multiinstitución o sus alternativas, identidad, permisos, alcance inicial de marca, flujos y consumidores de los contratos. Aprobar por separado los cambios incompatibles y criterios de retención, recuperación y limpieza |
| Fuentes faltantes | Solicitar acta o manifiesto histórico saneado con fecha, revisiones y digests de web/API/firmware/Excel e integraciones. Pedir manifiestos documentales de configuración efectiva y programación, versiones de placa/librerías y especificación aprobada de plantilla. Cuando falten, distinguir reconstrucción validada con fixtures de equivalencia histórica sin acreditar |
| Laboratorio y recursos | Autorizar recursos e identidades nuevas cuando corresponda, ambientes, dispositivo de prueba y acceso físico. Un resultado de simulación deja pendiente la aceptación física. Definir por separado las acciones Git autorizadas |
| Piloto y publicación | Evidencias de aceptación por lote, dictamen QA y Security, recuperación ensayada y decisión expresa del Product Owner antes de publicación o despliegue. Cualquier solicitud futura de traslado de datos personales o biométricos requiere autorización y alcance propios |

**Punto de parada de CAE-005.** Entregar este documento, inventario y reportes para aprobación. Los casos en el plan son verificaciones propuestas para la etapa de implementación.

