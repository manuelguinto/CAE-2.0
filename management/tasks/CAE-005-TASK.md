# CAE-005 · Elaborar el plan detallado de migración

Inicio registrado 2026-11-30T01:38:47.8159206-06:00. Estimación inicial de 15 minutos.

## Instrucciones originales

Quiero migrar integralmente CAE 1.0 a CAE 2.0 para poder modificar sus componentes y hacerlos reutilizables más adelante. Para esta etapa, autorizo la consulta de solo lectura del código fuente de CAE 1.0 exclusivamente para el inventario y el plan de migración.

Retoma CAE-004 y CAE-005 en ese orden, conforme a AGENTS.md y management/WORKFLOW.md. Revisa primero las evidencias existentes en docs/migration/. Usa C:\ZONAD\CAE-1.0-REFERENCE como copia de consulta si está disponible. Identifica la rama y el commit que mejor correspondan a la versión entregada al CETis 117 y documenta la evidencia. Consulta C:\ZONAD\zdRegistroAlumnos únicamente si es necesario para resolver faltantes o diferencias. Si la versión entregada queda sin confirmar, registra qué falta para identificarla.

Inventaría todos los componentes, incluidos frontend, API, firmware, plantillas Excel con macros, integraciones, scripts, pruebas, documentación y definiciones de infraestructura que encuentres. Por componente, registra ruta y versión de origen, dependencias, destino propuesto en CAE 2.0, validación prevista y tratamiento: copiar, adaptar, reemplazar o excluir con justificación. Identifica también componentes fuera de Git, configuraciones específicas del CETis 117 y dependencias operativas de producción. Si detectas una referencia sensible, registra solo su ubicación y categoría.

Con ese inventario, prepara el plan de copia y adaptación por lotes. Propón cómo validar cada lote con datos sintéticos y cómo comprobar que CAE 2.0 pueda operar de forma independiente. Usa docs/architecture/MULTI_TENANT.md como referencia de diseño pendiente de aprobación. Separa las adaptaciones indispensables para independizar el sistema de las mejoras posteriores de reutilización.

Trabaja exclusivamente en CAE 2.0 para registrar tareas, seguimiento, inventario, plan y reportes. Conserva el original en solo lectura. Detente al entregar el plan para mi aprobación. Esta etapa no autoriza copiar componentes todavía, acceder a servicios productivos, trasladar datos personales o biométricos, usar credenciales de producción, crear recursos, desplegar, hacer commits ni push.

## Plan

Convertir el inventario CAE-004 en lotes de copia y adaptación verificables y presentarlos para aprobación.

Plan documental. La copia, modificación de componentes, creación de recursos, despliegues y acceso productivo quedan fuera de esta autorización.

| Actividad | Hito | Responsable | Dependencia | Peso |
| --- | --- | --- | --- | --- |
| CAE-005-1 | Revisar inventario y arquitectura propuesta | Orquestador | CAE-004 completada con inventario y fuentes | 20% |
| CAE-005-2 | Definir lotes y dependencias | architect | Revisar inventario y arquitectura propuesta | 20% |
| CAE-005-3 | Revisar validación e independencia | qa y security | Definir lotes y dependencias | 20% |
| CAE-005-4 | Integrar y verificar el plan | Orquestador | Revisar validación e independencia | 20% |
| CAE-005-5 | Entregar para aprobación | Orquestador | Integrar y verificar el plan | 20% |

## Archivos permitidos

Architect modifica únicamente docs/migration/MIGRATION_PLAN.md. QA y Security revisan en solo lectura. Orquestador puede integrar el plan y actualizar registros, reportes, seguimiento y backlog.

## Criterios de aceptación

Plan por lotes trazables al inventario con entradas, dependencias, adaptación indispensable, aceptación sintética, evidencia de independencia y reversión. Mejoras de reutilización posteriores, decisiones pendientes y aprobación previa a la ejecución.

## Riesgo principal

Una revisión candidata puede diferir de los artefactos entregados. El diseño multiinstitución está pendiente de aprobación.