# CAE-011 · Fichas de misión con entregables y pruebas

| Dato | Valor |
| --- | --- |
| Inicio | 2026-11-30T09:36:07.1974087-06:00 |
| Finalización | 2026-11-30T09:43:35.3649328-06:00 |
| Duración | 15 minutos previstos. 7,5 minutos transcurridos |
| Estado final | Completado · 100% del alcance documental |
| Registro | [Instrucciones y plan](../tasks/CAE-011-TASK.md) |
| Seguimiento | [Ficha de misión](../status/CAE-011-STATUS.html) |

## Objetivo y resultado

Cada ficha disponible comienza con «Resumen y cómo probar». El bloque enlaza el registro, muestra resultados y estado de verificación, ordena las pruebas, identifica decisiones y separa comprobaciones ejecutadas y pendientes. Las ocho fichas conservan sus datos e historial anteriores. El panel ofrece acciones directas para abrir la ficha y el reporte.

CAE-009 incluye los enlaces de portal y API y la hora de la verificación histórica. CAE-010 incluye los cinco IDs ficticios, cómo leer el código del script en el equipo, el comando de carga, la consulta REST de nombres de documento y los pasos de portal. La ficha no publica el código. Las reglas hacen obligatorio el bloque, la comprobación de QA y la comunicación directa de aprobaciones pendientes.

## Participantes y reportes individuales

- Orquestador, /root. Revisó evidencias y requisitos, redactó los bloques de las fichas, preservó la información histórica, actualizó reglas y panel y comprobó el ping y los cinco documentos con una consulta de solo lectura.
- UX/UI, /root/summary_ui. Actualizó la plantilla con cinco apartados, enlaces relativos controlados, fechas y comandos seleccionables. Probó orden, enlaces, texto literal y rechazo de rutas inseguras con Node.js y DOM simulado.
- QA, /root/summary_qa. Abrió CAE-010 en Chrome headless vía file://, verificó que se renderizan el bloque y la lista ordenada y revisó la autosuficiencia de CAE-009 y CAE-010. Usó DOM simulado con URL local para verificar ocho fichas, el panel, 79 instancias de enlaces locales y la recarga. Confirmó que el código ficticio no aparece en HTML. No reejecutó la carga ni inició sesión.

## Archivos

- Creados: management/tasks/CAE-011-TASK.md, management/status/CAE-011-STATUS.html y management/reports/CAE-011-REPORT.md.
- Modificados: AGENTS.md, management/WORKFLOW.md, ambas plantillas HTML, management/status/index.html y las fichas CAE-004 a CAE-010.
- Eliminados: ninguno. Los reportes históricos se conservaron íntegros.

## Pruebas y evidencias

La publicación comprobó igualdad de los datos previos de cada ficha con su versión actual, salvo la incorporación del nuevo bloque. El orquestador verificó de nuevo la representación de textos, enlaces, guardas de rutas, recarga y ausencia del código demo en el HTML usando DOM simulado. Se ejecutó el ping local con respuesta OK y el comando documentado consultó los cinco nombres de Firestore sin escribir datos. Los enlaces locales se verificaron en el sistema de archivos y QA abrió la ficha demo en Chrome headless.

## Errores, limitaciones y riesgos

Las verificaciones de servicio en CAE-009 y CAE-010 se presentan con fecha histórica, ya que los procesos locales pueden detenerse. El inicio de sesión visual de CAE-010 continúa registrado como pendiente. La misión actual validó la ficha, sus instrucciones y las consultas de solo lectura. Las aprobaciones históricas pendientes se muestran en su ficha y no bloquean este cambio.

## Decisiones, pendientes y recomendaciones

Las fichas utilizan enlaces relativos dentro del repositorio y permiten HTTP explícito a loopback. Se conserva el mecanismo de recarga de diez segundos para misiones activas. Para probar de inmediato, abre la ficha CAE-010 y sigue el primer paso, que enlaza al portal y al ping.