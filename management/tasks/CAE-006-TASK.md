# CAE-006 · Operación autónoma y seguimiento visual

Inicio: 2026-11-30T00:39:37-06:00. Estimación inicial de 10 a 20 minutos, con incertidumbre media.

| Hito | Actividad verificable | Responsable | Depende de | Peso |
| --- | --- | --- | --- | --- |
| 20% | Integrar la política y actualizar las plantillas Markdown, preservando las reglas previas | Orquestador | Registro inicial | 20% |
| 40% | Completar las dos plantillas HTML responsivas y locales | UX/UI | Registro inicial | 20% |
| 60% | Integrar la vista individual y el índice | Orquestador | Plantillas HTML | 20% |
| 80% | Verificar cobertura, enlaces y recarga, y corregir hallazgos | QA y orquestador | Política e integración | 20% |
| 100% | Consolidar evidencias, reporte y cierre | Orquestador | Validación | 20% |

Riesgos: divergencia entre políticas y plantillas, y comportamiento de la recarga local.
Alcance: documentación y seguimiento de CAE 2.0. Aplican las restricciones sobre TOML, Git y CAE 1.0.

## Asignaciones y límites de edición

- Orquestador. Política y plantillas Markdown, ficha, panel, registro y reporte. Puede escribir en `AGENTS.md` y los archivos de gestión de CAE-006.
- `ux_ui` · V1. Implementación y pruebas de las dos plantillas HTML en `management/templates/`. Ambas deben funcionar en modo local y compartir el diseño y el contrato de datos.
- `qa` · Q1. Validación independiente en modo de solo lectura después de la integración. Comprueba cobertura, preservación, escape, recarga, enlaces y progreso. Reporta resultados y limitaciones al orquestador.

## Requerimiento original

Actúa como el agente orquestador principal de CAE 2.0.

Actualiza AGENTS.md y management/WORKFLOW.md para incorporar un protocolo obligatorio de operación autónoma del agente orquestador y un sistema de seguimiento visual de misiones mediante archivos HTML.

Conserva todas las reglas, responsabilidades y restricciones existentes.

# Protocolo de operación autónoma del orquestador

## 1. Recepción de requerimientos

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

## 2. Análisis de requerimientos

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

## 3. Planificación automática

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

## 4. Delegación

El orquestador será responsable de:

- Invocar agentes mediante las herramientas nativas de Codex.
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

## 5. Ejecución autónoma

Una vez comprendido el requerimiento, el orquestador deberá continuar con su planificación, delegación, implementación, validación y documentación sin solicitar autorización para cada actividad rutinaria permitida.

No deberá detenerse después de presentar un plan, salvo que exista una decisión pendiente, una restricción de seguridad o una autorización obligatoria.

Cuando el Product Owner solicite exclusivamente análisis, diseño o una propuesta, no deberá iniciar la implementación.

## 6. Control de calidad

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

## 7. Autorizaciones obligatorias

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

## 8. Gestión del conocimiento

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

## 9. Gestión de tareas y reportes

Aplica la política de persistencia existente.

Registra las instrucciones de cada misión en:

management/tasks/CAE-NNN-TASK.md

Genera el reporte consolidado en:

management/reports/CAE-NNN-REPORT.md

Genera el seguimiento visual de la misión en:

management/status/CAE-NNN-STATUS.html

Incluye evidencias, agentes participantes, archivos afectados, pruebas, decisiones, riesgos, limitaciones y estado final.

La salida de terminal deberá ser breve e indicar las rutas de los entregables.

## 10. Principio de interacción con el Product Owner

El Product Owner deberá poder interactuar con el sistema mediante requerimientos sencillos expresados en lenguaje natural.

El orquestador será responsable de convertir esos requerimientos en actividades ejecutables por los agentes especializados.

No deberá exigir que el Product Owner conozca los perfiles TOML, herramientas de delegación, estructura de prompts o mecanismos internos de coordinación.

El orquestador deberá actuar como punto único de comunicación entre el Product Owner y el equipo de agentes.

# Protocolo obligatorio de seguimiento visual de misiones

## 11. Generación inicial del seguimiento HTML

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

## 12. Actualización del progreso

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

## 13. Información de seguimiento

El archivo HTML deberá mostrar permanentemente:

### Información general

- Identificador de la misión.
- Nombre.
- Estado general.
- Porcentaje de avance.
- Barra visual de progreso.
- Fecha y hora de inicio.
- Fecha y hora de última actualización.

### Información de tiempos

- Duración inicial estimada.
- Tiempo transcurrido.
- Tiempo restante estimado.
- Hora estimada de finalización.
- Duración real al finalizar.
- Nivel de incertidumbre de la estimación.

### Actividades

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

### Agentes

Para cada agente participante deberá mostrar:

- Nombre del perfil.
- Especialización.
- Identificador de instancia, cuando esté disponible.
- Actividad asignada.
- Estado actual.
- Resultado resumido.
- Tiempo de ejecución, cuando esté disponible.

### Resumen narrativo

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

## 14. Estimación de tiempos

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

## 15. Estados de seguimiento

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

## 16. Diseño visual del HTML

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

## 17. Actualización automática en el navegador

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

## 18. Panel general de misiones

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

## 19. Historial de eventos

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

## 20. Responsabilidad del orquestador

El orquestador será el único responsable de actualizar los archivos consolidados de seguimiento.

Los agentes especializados deberán devolver sus avances y resultados al orquestador mediante los mecanismos disponibles.

Evita que varios agentes escriban simultáneamente sobre el mismo archivo HTML.

El orquestador deberá organizar puntos de control durante la ejecución para recopilar avances y actualizar los archivos.

Cuando una herramienta de espera lo permita, utiliza intervalos razonables para revisar el estado de los agentes sin generar consultas excesivas.

Si una actividad o herramienta impide actualizar el seguimiento mientras está ejecutándose, registra su inicio antes de invocarla y actualiza el resultado cuando se recupere el control.

No declares que existe monitoreo continuo cuando técnicamente no sea posible.

La generación del seguimiento visual será parte obligatoria de cada misión y no requerirá que el Product Owner la solicite explícitamente.

## 21. Finalización de misiones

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

## 22. Seguridad del seguimiento visual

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

# Actividades adicionales de implementación

- Actualiza AGENTS.md.
- Actualiza management/WORKFLOW.md.
- Actualiza las plantillas de tareas y reportes.
- Crea management/status/.
- Crea management/templates/ si no existe.
- Genera management/templates/MISSION_STATUS_TEMPLATE.html como plantilla reutilizable.
- Genera management/templates/MISSION_DASHBOARD_TEMPLATE.html como plantilla reutilizable.
- Genera management/status/index.html
