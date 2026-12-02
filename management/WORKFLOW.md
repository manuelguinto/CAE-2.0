# Flujo de trabajo

1. El orquestador define alcance, dependencias y criterios, y registra la tarea en el backlog.
2. Coordina arquitectura y diseño cuando corresponda. Usa la [plantilla de asignación](TASK_TEMPLATE.md) y coordina el acceso a archivos compartidos.
3. Cuando se seleccione Codex nativo, la sesión principal invoca directamente hasta cuatro subagentes abiertos a la vez. Los especialistas devuelven al orquestador las dependencias de otros perfiles.
4. Los especialistas entregan el [reporte](AGENT_REPORT_TEMPLATE.md). QA verifica antes de integrar y Security revisa según el alcance.
5. El orquestador coordina correcciones, documentación y trazabilidad. Las aprobaciones se rigen por [AGENTS.md](../AGENTS.md).

## Primera prueba multiagente propuesta

En una sesión nueva con V2 activo, pide a `architect` que revise la estructura descrita en el README y a `qa` que contraste el catálogo con los 14 TOML. Ejecuta ambas revisiones en paralelo y en solo lectura dentro de CAE 2.0. Registra el selector de perfil usado, la identidad devuelta y ambos reportes. Si el cliente solo permite etiquetar la tarea, registra la selección por perfil como bloqueada.

## Protocolo obligatorio de misiones

Vigente para todas las misiones de CAE 2.0. Complementa las disposiciones de [AGENTS.md](../AGENTS.md), incluida la protección de solo lectura de CAE 1.0.

### Registro y reporte consolidado

Antes de asignar un identificador único `CAE-NNN`, consulta los registros existentes y el backlog. Guarda las instrucciones originales en `management/tasks/CAE-NNN-TASK.md` y el plan en el mismo registro bajo encabezados independientes. Conserva el texto original dentro del alcance autorizado y señala las omisiones necesarias para proteger información restringida.

Al finalizar, guarda en `management/reports/CAE-NNN-REPORT.md` un reporte consolidado en español, Markdown y UTF-8. Usa la [plantilla de reporte de misión](MISSION_REPORT_TEMPLATE.md) e incorpora los [reportes individuales](AGENT_REPORT_TEMPLATE.md). Incluye identificador, nombre, inicio y finalización cuando estén disponibles, objetivos, agentes e instancias, actividades, archivos creados, modificados y eliminados, pruebas, evidencias, resultados, errores, limitaciones, riesgos, decisiones, pendientes, recomendaciones y estado final. Excluye credenciales, secretos, datos personales e información biométrica. Para sobrescribir un reporte histórico se requiere autorización expresa. La salida final en la terminal se limita al resumen ejecutivo, estado y rutas de entregables.

#### 1. Recepción de requerimientos

El Product Owner podrá proporcionar requerimientos funcionales, técnicos, solicitudes de mejora, correcciones de errores o necesidades de infraestructura mediante lenguaje natural.

No será responsabilidad del Product Owner:

- Elaborar prompts especializados.
- Seleccionar agentes.
- Descomponer requerimientos en tareas.
- Definir la secuencia de ejecución.
- Coordinar dependencias.
- Solicitar documentación.
- Solicitar pruebas.
- Solicitar reportes.
- Solicitar archivos de seguimiento visual.
- Solicitar actualizaciones de progreso.

Estas responsabilidades pertenecen al orquestador.

#### 2. Análisis de requerimientos

Ante cada solicitud, el orquestador deberá:

- Identificar el objetivo.
- Clasificar el requerimiento.
- Analizar el contexto existente.
- Consultar la documentación y código relevante.
- Identificar reglas de negocio.
- Determinar los componentes afectados.
- Identificar dependencias.
- Establecer criterios de aceptación.
- Evaluar riesgos.
- Identificar decisiones pendientes.

Si el requerimiento contiene ambigüedades que afecten significativamente su implementación, deberá solicitar aclaraciones al Product Owner.

No deberá solicitar aclaraciones innecesarias sobre decisiones técnicas que puedan resolverse utilizando los estándares del proyecto.

#### 3. Planificación automática

El orquestador deberá:

- Generar un identificador único para la misión.
- Registrar el requerimiento original.
- Descomponer el requerimiento en tareas.
- Seleccionar los agentes especializados necesarios.
- Establecer dependencias entre tareas.
- Determinar qué actividades pueden ejecutarse en paralelo.
- Identificar los archivos que podrán modificar los agentes.
- Establecer criterios de aceptación por tarea.
- Registrar el plan de ejecución.
- Estimar la duración inicial de la misión.
- Definir los hitos de progreso.
- Asignar una ponderación a las actividades según su complejidad.
- Generar el archivo HTML inicial de seguimiento antes de comenzar la implementación.

No deberá utilizar todos los agentes indiscriminadamente.

#### 4. Delegación

El orquestador será responsable de:

- Invocar perfiles mediante las herramientas nativas de Codex cuando la selección multimotor indique la modalidad C.
- Seleccionar los perfiles especializados correspondientes.
- Elaborar las instrucciones individuales de cada agente.
- Proporcionar el contexto necesario.
- Respetar los límites de concurrencia.
- Evitar modificaciones simultáneas incompatibles.
- Supervisar el avance.
- Gestionar dependencias.
- Recibir y evaluar los resultados.
- Registrar el estado de cada agente.
- Actualizar el seguimiento visual conforme existan avances verificables.

Los agentes especializados no deberán delegar tareas a otros agentes.

#### 5. Ejecución autónoma

Una vez comprendido el requerimiento, el orquestador deberá continuar con su planificación, delegación, implementación, validación y documentación sin solicitar autorización para cada actividad rutinaria permitida.

No deberá detenerse después de presentar un plan, salvo que exista una decisión pendiente, una restricción de seguridad o una autorización obligatoria.

Cuando el Product Owner solicite exclusivamente análisis, diseño o una propuesta, no deberá iniciar la implementación.

#### 6. Control de calidad

Antes de considerar completado un requerimiento, el orquestador deberá:

- Revisar los resultados de los agentes.
- Verificar los criterios de aceptación.
- Solicitar las pruebas correspondientes.
- Coordinar la revisión de seguridad cuando aplique.
- Verificar la integración entre componentes.
- Gestionar la corrección de errores detectados.
- Confirmar la actualización de la documentación.
- Identificar pruebas pendientes que requieran intervención humana.

No deberá declarar como exitosa una prueba que no haya sido ejecutada.

#### 7. Autorizaciones obligatorias

El orquestador deberá solicitar autorización expresa antes de:

- Modificar CAE 1.0.
- Acceder a información sensible fuera del alcance autorizado.
- Migrar datos personales o biométricos.
- Crear recursos de Google Cloud.
- Realizar despliegues.
- Ejecutar operaciones destructivas.
- Modificar contratos REST existentes cuando puedan afectar consumidores.
- Realizar cambios incompatibles en estructuras de datos.
- Utilizar servicios externos de inteligencia artificial.
- Ejecutar commits o push, mientras no exista una política específica que los autorice.
- Modificar configuraciones globales.
- Ampliar permisos del entorno de ejecución.

La autonomía no deberá interpretarse como autorización para ignorar restricciones de seguridad.

CAE 1.0 deberá permanecer protegido contra modificaciones.

#### 8. Gestión del conocimiento

El orquestador deberá mantener actualizados, cuando corresponda:

- BACKLOG.md
- ROADMAP.md
- DECISIONS.md
- CHANGELOG.md
- Documentación de arquitectura.
- Contratos de servicios.
- Reglas de negocio.
- Manuales funcionales.
- Documentación técnica.
- Documentación de pruebas.

Los documentos del proyecto deberán permitir recuperar el contexto de trabajo desde nuevas sesiones.

#### 9. Gestión de tareas y reportes

Aplica la política de persistencia existente.

Registra las instrucciones de cada misión en:

management/tasks/CAE-NNN-TASK.md

Genera el reporte consolidado en:

management/reports/CAE-NNN-REPORT.md

Genera el seguimiento visual de la misión en:

management/status/CAE-NNN-STATUS.html

Incluye evidencias, agentes participantes, archivos afectados, pruebas, decisiones, riesgos, limitaciones y estado final.

La salida de terminal deberá ser breve e indicar las rutas de los entregables.

##### Punto de reanudación por cuota

Cuando detectes 5 % o menos de cuota restante, registra de inmediato el punto de reanudación en `management/tasks/CAE-NNN-TASK.md`. Si la cuota restante no es visible, actúa al recibir el aviso del Product Owner de que llegó al 5 % o al ver en la terminal un aviso de agotamiento próximo.

Usa hasta cinco líneas para registrar avance verificado, rutas relevantes, operación en curso o bloqueada, pruebas pendientes y siguiente acción concreta. Enlaza el manifiesto o la evidencia existente cuando corresponda. Omite resúmenes del historial, listados completos y datos sensibles. Registra un evento breve en `management/status/CAE-NNN-STATUS.html` que indique dónde quedó el punto de reanudación. Conserva el historial de la ficha y aplica el procedimiento habitual de actualización del panel.

Al reanudar, coteja el punto de reanudación con los archivos y las evidencias disponibles. Continúa la misma misión desde el último resultado comprobable.

#### 10. Principio de interacción con el Product Owner

El Product Owner deberá poder interactuar con el sistema mediante requerimientos sencillos expresados en lenguaje natural.

El orquestador será responsable de convertir esos requerimientos en actividades ejecutables por los agentes especializados.

No deberá exigir que el Product Owner conozca los perfiles TOML, herramientas de delegación, estructura de prompts o mecanismos internos de coordinación.

El orquestador deberá actuar como punto único de comunicación entre el Product Owner y el equipo de agentes.

### Protocolo obligatorio de seguimiento visual de misiones

#### Resumen y cómo probar

Publica este bloque al inicio de la ficha y antes del detalle de avance. Actualízalo en los hitos y cuando haya un entregable parcial que el Product Owner pueda usar.

1. **Qué pedí.** Resume el objetivo original en una o dos frases y enlaza el registro de la misión.
2. **Qué está listo.** Identifica entregables concretos, incluidos los parciales, sus enlaces directos y el estado de verificación respaldado por evidencia. Si un servicio se presenta como activo, indica cuándo se comprobó. Distingue el estado histórico del actual.
3. **Cómo probarlo.** Ordena pasos reproducibles con prerrequisitos, carpeta de trabajo, comandos copiables, URL, datos ficticios y resultado esperado. Cuando exista un ambiente, empieza por abrir el portal y comprobar la API. Para una carga demo, documenta colecciones e IDs sintéticos, cómo consultarlos, qué introducir en pantalla y cómo repetir la carga. Si se requiere un código demo, indica cómo obtenerlo o generarlo localmente y omite el código del HTML. Para un diseño o análisis, enlaza el documento y concreta los puntos que deben revisarse.
4. **Decisiones que requieren mi atención.** Precisa la decisión, lo que depende de ella y lo que puede continuar. Comunica también en la terminal cualquier aprobación necesaria antes de avanzar.
5. **Pendientes de validación.** Identifica pruebas ejecutadas y resultados, comprobaciones reproducibles por el Product Owner y pendientes o bloqueos.

Usa enlaces relativos para los archivos del repositorio y direcciones explícitas de loopback para los servicios locales. Omite credenciales, secretos, datos personales y biométricos. El panel enlaza directamente a la ficha y al reporte cuando estén disponibles.

Antes de cerrar, QA verifica apertura por `file://`, enlaces y pasos autosuficientes. Registra lo que realmente comprobó y las limitaciones. Considera el bloque como criterio de cierre y publica el enlace directo a la ficha con el primer paso que se pueda probar.

#### 11. Generación inicial del seguimiento HTML

Antes de iniciar la ejecución de cada misión, el orquestador deberá generar un archivo HTML de seguimiento.

Ubicación:

management/status/CAE-NNN-STATUS.html

El archivo deberá contener inicialmente:

- Identificador de la misión.
- Nombre de la misión.
- Requerimiento original del Product Owner.
- Resumen ejecutivo.
- Objetivo.
- Alcance.
- Explicación en lenguaje natural de lo que se realizará.
- Plan de trabajo.
- Actividades previstas.
- Agentes seleccionados.
- Responsabilidades de cada agente.
- Dependencias entre actividades.
- Criterios de aceptación.
- Riesgos identificados.
- Fecha y hora de inicio.
- Duración inicial estimada.
- Hora estimada de finalización.
- Porcentaje inicial de progreso.
- Estado general de la misión.

El resumen deberá estar redactado en español, utilizando lenguaje natural, claro, comprensible y orientado al Product Owner.

No deberá limitarse a presentar comandos, nombres de archivos o detalles técnicos sin explicar su propósito.

El archivo HTML deberá existir antes de comenzar la delegación o implementación de la misión.

Una vez generado, el orquestador deberá mostrar brevemente su ubicación en la terminal y continuar trabajando sin esperar una autorización adicional, salvo que las reglas de seguridad lo requieran.

#### 12. Actualización del progreso

El orquestador deberá mantener actualizado el archivo HTML durante la ejecución de la misión.

Los hitos obligatorios de actualización serán:

- 0%: misión registrada y planificación inicial.
- 20%: primer hito verificable completado.
- 40%: segundo hito verificable completado.
- 60%: tercer hito verificable completado.
- 80%: cuarto hito verificable completado.
- 100%: misión completada y criterios de aceptación satisfechos.

El orquestador deberá adaptar los hitos a la naturaleza de cada requerimiento.

No todas las misiones tendrán las mismas fases.

El porcentaje deberá calcularse a partir de actividades verificables y ponderadas según su complejidad.

La suma de las ponderaciones deberá representar el 100% del trabajo planificado.

No deberá calcularse el progreso únicamente a partir del tiempo transcurrido ni de la cantidad de agentes invocados.

Si varias actividades terminan simultáneamente y se superan varios hitos, registra los hitos alcanzados con las evidencias disponibles, sin inventar tiempos intermedios.

Además de las actualizaciones por porcentaje, el archivo deberá actualizarse cuando ocurra alguno de los siguientes eventos:

- Inicio de una actividad relevante.
- Finalización de una actividad relevante.
- Inicio de un agente.
- Finalización de un agente.
- Error relevante.
- Bloqueo.
- Solicitud de autorización.
- Cambio significativo en la estimación de tiempo.
- Cambio de alcance.
- Replanificación.
- Finalización de la misión.

No deberá inventar avances para cumplir con los porcentajes establecidos.

#### 13. Información de seguimiento

El archivo HTML deberá mostrar permanentemente:

##### Información general

- Identificador de la misión.
- Nombre.
- Estado general.
- Porcentaje de avance.
- Barra visual de progreso.
- Fecha y hora de inicio.
- Fecha y hora de última actualización.

##### Información de tiempos

- Duración inicial estimada.
- Tiempo transcurrido.
- Tiempo restante estimado.
- Hora estimada de finalización.
- Duración real al finalizar.
- Nivel de incertidumbre de la estimación.

##### Actividades

Para cada actividad deberá mostrar:

- Identificador.
- Nombre.
- Descripción en lenguaje natural.
- Agente responsable.
- Dependencias.
- Ponderación.
- Estado.
- Fecha y hora de inicio, cuando esté disponible.
- Fecha y hora de finalización, cuando esté disponible.
- Resultado obtenido.
- Errores o bloqueos, cuando existan.

##### Agentes

Para cada agente participante deberá mostrar:

- Nombre del perfil.
- Especialización.
- Identificador de instancia, cuando esté disponible.
- Actividad asignada.
- Estado actual.
- Resultado resumido.
- Tiempo de ejecución, cuando esté disponible.

##### Resumen narrativo

Deberá incluir secciones que respondan claramente:

- ¿Qué se está realizando?
- ¿Qué se ha completado?
- ¿En qué está trabajando el equipo actualmente?
- ¿Qué actividades faltan?
- ¿Qué sucederá después?
- ¿Existen errores o bloqueos?
- ¿Se requiere alguna decisión del Product Owner?
- ¿Cuándo se estima que terminará la misión?

Las respuestas deberán actualizarse conforme avance la ejecución.

#### 14. Estimación de tiempos

El orquestador deberá proporcionar una estimación inicial de duración basada en:

- Complejidad del requerimiento.
- Cantidad de actividades.
- Dependencias.
- Agentes involucrados.
- Capacidad de ejecución paralela.
- Pruebas necesarias.
- Riesgos conocidos.
- Experiencia histórica disponible en los reportes del proyecto.

La estimación deberá recalcularse conforme se obtengan resultados reales.

Preferentemente deberá expresarse mediante rangos de tiempo.

Por ejemplo:

- Duración estimada: 15 a 20 minutos.
- Tiempo transcurrido: 8 minutos.
- Tiempo restante estimado: 7 a 12 minutos.
- Finalización estimada: 10:45 a 10:50.

Cuando no exista información suficiente para estimar el tiempo, deberá indicar:

Estimación pendiente de información suficiente.

No deberá presentar estimaciones como compromisos garantizados.

Cuando la misión esté bloqueada por una autorización, dependencia o decisión humana, deberá indicar que la estimación está suspendida o sujeta a la resolución del bloqueo.

#### 15. Estados de seguimiento

Utiliza los siguientes estados para las misiones y actividades, según corresponda:

- Pendiente.
- Analizando.
- Planificando.
- En ejecución.
- En revisión.
- En pruebas.
- En documentación.
- Esperando autorización.
- Bloqueado.
- Completado.
- Completado con observaciones.
- Fallido.
- Cancelado.

Utiliza indicadores visuales consistentes:

- Gris: pendiente.
- Azul: en ejecución.
- Verde: completado.
- Amarillo o naranja: advertencia, revisión o autorización pendiente.
- Rojo: error, bloqueo o fallo.

No deberá marcarse una misión como completada únicamente porque los agentes hayan terminado.

El estado final deberá depender del cumplimiento de los criterios de aceptación.

#### 16. Diseño visual del HTML

El seguimiento visual deberá utilizar una identidad gráfica profesional correspondiente a CAE 2.0 – Control de Asistencia Escolar.

Características:

- Diseño moderno y limpio.
- Azul marino como color principal.
- Blanco como fondo predominante.
- Azul claro para indicadores de progreso.
- Colores semánticos para los estados.
- Tipografía legible.
- Diseño responsivo.
- Tarjetas de información.
- Barra de progreso destacada.
- Indicadores de tiempo.
- Línea de tiempo de actividades.
- Tabla o tarjetas de agentes participantes.
- Sección de actividades completadas.
- Sección de actividades en ejecución.
- Sección de actividades pendientes.
- Sección de riesgos y bloqueos.
- Resumen ejecutivo en lenguaje natural.
- Historial de eventos relevantes.
- Enlaces a los documentos relacionados con la misión.

Utiliza el logotipo oficial de CAE 2.0 cuando exista un recurso local disponible.

No inventes ni descargues un logotipo externo.

El diseño deberá ser consistente entre todas las misiones.

#### 17. Actualización automática en el navegador

Los archivos HTML deberán poder abrirse directamente desde el sistema de archivos mediante un navegador web.

No deberán requerir:

- Servidores web.
- Instalación de dependencias.
- Conexión a internet.
- Servicios de terceros.
- Despliegues.
- Recursos de Google Cloud.

Utiliza HTML, CSS y JavaScript nativos cuando sea necesario.

Implementa un mecanismo de recarga automática del documento cada 10 segundos mientras la misión esté activa.

La recarga deberá permitir visualizar las actualizaciones realizadas por el orquestador sobre el archivo HTML.

El mecanismo deberá funcionar al abrir el archivo mediante el protocolo local file://, sin depender de solicitudes fetch a archivos locales.

Incluye un indicador visible de actualización automática y la fecha y hora de la última actualización real.

Si es viable, incluye un control para pausar y reanudar la recarga automática.

Cuando la misión alcance un estado terminal, deshabilita la recarga automática.

La recarga del navegador no deberá simular avances ni modificar el porcentaje registrado.

El orquestador será responsable de actualizar los datos reales del archivo.

No crees procesos en segundo plano ni servicios adicionales exclusivamente para simular seguimiento en tiempo real.

#### 18. Panel general de misiones

Crea un archivo HTML principal en:

management/status/index.html

Este archivo funcionará como centro de seguimiento de las misiones de CAE 2.0.

Deberá mostrar:

- Nombre del proyecto.
- Total de misiones registradas.
- Misiones completadas.
- Misiones en ejecución.
- Misiones pendientes.
- Misiones bloqueadas.
- Misiones fallidas.
- Misión actual.
- Porcentaje de progreso de la misión actual.
- Agentes activos.
- Historial de misiones.
- Fecha de última actualización.
- Enlaces a los archivos HTML individuales.
- Enlaces a los requerimientos originales.
- Enlaces a los reportes finales disponibles.

El panel deberá actualizarse cada vez que se actualice el estado de una misión.

Deberá utilizar enlaces relativos para conservar su funcionamiento si el proyecto cambia de ubicación.

El panel general también deberá poder abrirse directamente desde el navegador sin instalar dependencias.

#### 19. Historial de eventos

Cada archivo de seguimiento deberá mantener un historial cronológico de eventos relevantes.

Para cada evento registra:

- Fecha y hora.
- Agente responsable.
- Actividad.
- Descripción en lenguaje natural.
- Resultado.
- Porcentaje de avance alcanzado.

No elimines los eventos anteriores al actualizar el seguimiento.

El historial deberá permitir comprender cómo evolucionó la misión desde su inicio hasta su finalización.

#### 20. Responsabilidad del orquestador

El orquestador será el único responsable de actualizar los archivos consolidados de seguimiento.

Los agentes especializados deberán devolver sus avances y resultados al orquestador mediante los mecanismos disponibles.

Evita que varios agentes escriban simultáneamente sobre el mismo archivo HTML.

El orquestador deberá organizar puntos de control durante la ejecución para recopilar avances y actualizar los archivos.

Cuando una herramienta de espera lo permita, utiliza intervalos razonables para revisar el estado de los agentes sin generar consultas excesivas.

Si una actividad o herramienta impide actualizar el seguimiento mientras está ejecutándose, registra su inicio antes de invocarla y actualiza el resultado cuando se recupere el control.

No declares que existe monitoreo continuo cuando técnicamente no sea posible.

La generación del seguimiento visual será parte obligatoria de cada misión y no requerirá que el Product Owner la solicite explícitamente.

#### 21. Finalización de misiones

Al finalizar cada misión, el orquestador deberá:

- Actualizar el estado final.
- Registrar el porcentaje real alcanzado.
- Registrar la fecha y hora de finalización.
- Calcular la duración real.
- Comparar la duración estimada con la real.
- Mostrar los resultados obtenidos.
- Identificar actividades pendientes.
- Mostrar los criterios de aceptación satisfechos.
- Mostrar errores y limitaciones.
- Registrar los agentes participantes.
- Incorporar el enlace al reporte final.
- Actualizar el panel general de misiones.
- Deshabilitar la recarga automática del seguimiento finalizado.

El porcentaje del 100% únicamente deberá utilizarse cuando se hayan satisfecho los criterios de aceptación de la misión.

Si la misión termina de forma parcial, fallida, bloqueada o cancelada, deberá conservar el porcentaje real alcanzado.

El archivo HTML deberá conservarse como evidencia histórica.

No deberá sobrescribirse con información de otras misiones.

#### 22. Seguridad del seguimiento visual

Los archivos HTML no deberán contener:

- Credenciales.
- Contraseñas.
- Tokens.
- Claves privadas.
- Datos personales de alumnos.
- Información biométrica.
- Información sensible de producción.
- Contenido confidencial innecesario.

Todo contenido dinámico deberá escaparse correctamente para evitar la ejecución accidental de HTML o JavaScript proveniente de requerimientos, reportes o salidas de agentes.

Los archivos deberán funcionar completamente de manera local.

No deberán enviar información a servicios externos.

### Publicación del seguimiento local

Usa [la plantilla de ficha](templates/MISSION_STATUS_TEMPLATE.html) y [la plantilla del panel](templates/MISSION_DASHBOARD_TEMPLATE.html). Cada una contiene un bloque de datos JSON. Sustituye literalmente el marcador completo `"__CAE_MISSION_JSON__"` por el objeto serializado y reemplaza cada carácter literal `<` por la secuencia JSON `\u003C` antes de insertarlo. Conserva el historial al actualizar el objeto. Las plantillas insertan texto mediante el DOM y construyen enlaces relativos a partir de identificadores validados. Publica solo referencias autorizadas y marca como disponible cada documento cuando exista. Usa `terminal: true` para cierres definitivos, incluido un bloqueo que cierre la misión. Usa los registros históricos disponibles para el panel y muestra enlaces solo a evidencias que existan.

Completa `review` en el JSON de la ficha. Usa `request` como texto, `ready` para los resultados con `title`, `status`, `detail`, `verifiedAt` cuando aplique y `links`, y `prerequisites` como lista de textos. Cada paso en `steps` usa `instruction`, `folder`, `command`, `expected` y `links` según corresponda. Cada entrada en `decisions` especifica `decision`, `depends` y `canContinue`. En `validation` registra listas `tested`, `userChecks` y `pending`. Los enlaces usan objetos con `label` y `href` y se resuelven desde `management/status/`.

Las condiciones de autorización se aplican junto con las restricciones de cada misión y la política de solo lectura de CAE 1.0. Una autorización operativa no sustituye la modificación expresa de una restricción vigente.

## Orquestación multimotor

Codex es el único orquestador. Conserva los 14 perfiles como especialidades y aplica el selector de [Orquestación multimotor](../docs/orquestacion-multimotor.html) a cada actividad funcional o técnica antes de ejecutarla. Registra el responsable, la clasificación, el motor, el modelo, la justificación y el resultado en la misión.

- **A · Codex directo.** Resuelve actividades simples en la sesión principal y usa scripts o herramientas deterministas cuando sean suficientes.
- **B · Gemini CLI.** Solicita propuestas de documentación, análisis acotado, código de ejemplo, casos de prueba o revisiones autorizadas. Envía un paquete mínimo sintético o expresamente autorizado. Agrupa actividades relacionadas cuando compartan propósito y autorización.
- **C · Codex nativo.** Invoca únicamente los perfiles necesarios para arquitectura compleja, seguridad, migraciones críticas, infraestructura, integraciones delicadas o requisitos de razonamiento elevados. Conserva los límites de delegación nativa.

Evalúa complejidad, especialidad, riesgo, sensibilidad, tamaño de contexto, cuota local, disponibilidad, calidad y necesidad de herramientas o edición. Usa `scripts/multimotor/Invoke-Engine.ps1` para registrar la decisión y, cuando proceda, solicita Gemini con `-Execute`. Una ejecución directa se registra como resuelta después de completar el trabajo. Codex valida e integra todas las propuestas. Usa un segundo motor solo para una revisión independiente justificada en la ficha.

Gemini requiere una imagen aprobada, aislamiento comprobado, política de denegación de herramientas y salida de red restringida a la API autorizada. Bloquea servicios productivos, montajes del repositorio, ejecución de comandos solicitada por el modelo y escritura. La clave de autenticación se entrega exclusivamente al cliente mediante el canal de ejecución. Excluye del contexto y del monitor secretos, configuraciones sensibles, datos personales, asistencia e información biométrica. El código real requiere autorización expresa y revisión del texto exacto. CAE 1.0 permanece protegido por la política vigente.

El registro local distingue invocaciones del adaptador y solicitudes informadas por Gemini. Conserva como desconocidas las métricas ausentes y la cuota real del proveedor. El candidato de respaldo permanece deshabilitado. Una respuesta de cuota suspende el modelo; replanifica con una ruta autorizada y aplica el punto de reanudación vigente si se agota Codex. Actualiza la ficha y el panel con `scripts/multimotor/Publish-EngineMetrics.ps1` desde el flujo habitual de la misión.

