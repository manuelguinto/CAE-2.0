# CAE-004 · Identificar versión e inventariar fuentes autorizadas

Inicio registrado 2026-11-30T01:32:48.7167629-06:00. Estimación inicial de 15 minutos.

## Instrucciones originales

Quiero migrar integralmente CAE 1.0 a CAE 2.0 para poder modificar sus componentes y hacerlos reutilizables más adelante. Para esta etapa, autorizo la consulta de solo lectura del código fuente de CAE 1.0 exclusivamente para el inventario y el plan de migración.

Retoma CAE-004 y CAE-005 en ese orden, conforme a AGENTS.md y management/WORKFLOW.md. Revisa primero las evidencias existentes en docs/migration/. Usa C:\ZONAD\CAE-1.0-REFERENCE como copia de consulta si está disponible. Identifica la rama y el commit que mejor correspondan a la versión entregada al CETis 117 y documenta la evidencia. Consulta C:\ZONAD\zdRegistroAlumnos únicamente si es necesario para resolver faltantes o diferencias. Si la versión entregada queda sin confirmar, registra qué falta para identificarla.

Inventaría todos los componentes, incluidos frontend, API, firmware, plantillas Excel con macros, integraciones, scripts, pruebas, documentación y definiciones de infraestructura que encuentres. Por componente, registra ruta y versión de origen, dependencias, destino propuesto en CAE 2.0, validación prevista y tratamiento: copiar, adaptar, reemplazar o excluir con justificación. Identifica también componentes fuera de Git, configuraciones específicas del CETis 117 y dependencias operativas de producción. Si detectas una referencia sensible, registra solo su ubicación y categoría.

Con ese inventario, prepara el plan de copia y adaptación por lotes. Propón cómo validar cada lote con datos sintéticos y cómo comprobar que CAE 2.0 pueda operar de forma independiente. Usa docs/architecture/MULTI_TENANT.md como referencia de diseño pendiente de aprobación. Separa las adaptaciones indispensables para independizar el sistema de las mejoras posteriores de reutilización.

Trabaja exclusivamente en CAE 2.0 para registrar tareas, seguimiento, inventario, plan y reportes. Conserva el original en solo lectura. Detente al entregar el plan para mi aprobación. Esta etapa no autoriza copiar componentes todavía, acceder a servicios productivos, trasladar datos personales o biométricos, usar credenciales de producción, crear recursos, desplegar, hacer commits ni push.

## Plan

Reconstruir la procedencia de la entrega e inventariar todos los componentes observables de CAE 1.0.

Consulta de código y metadatos de solo lectura. Sin copiar componentes, contactar producción ni acceder a datos personales o biométricos.

| Actividad | Hito | Responsable | Dependencia | Peso |
| --- | --- | --- | --- | --- |
| CAE-004-1 | Revisar evidencias y disponibilidad de fuentes | Orquestador | Autorización y evidencias existentes | 20% |
| CAE-004-2 | Identificar versión y brechas de evidencia | devops | Revisar evidencias y disponibilidad de fuentes | 20% |
| CAE-004-3 | Inventariar componentes y dependencias | migration | Identificar versión y brechas de evidencia | 20% |
| CAE-004-4 | Contrastar cobertura y trazabilidad | Orquestador | Inventariar componentes y dependencias | 20% |
| CAE-004-5 | Publicar inventario y reporte | Orquestador | Contrastar cobertura y trazabilidad | 20% |

## Archivos permitidos

DevOps mantiene docs/migration/SOURCES.md; Migration mantiene docs/migration/INVENTORY.md. El orquestador coordina y mantiene registro, reporte y seguimiento. Original CAE 1.0 en solo lectura.

## Criterios de aceptación

Rama y commit candidatos con evidencia y diferencia entre código versionado y local. Inventario con ruta, versión, dependencia, destino, tratamiento, justificación y validación por componente. Referencias sensibles solo por ubicación y categoría.

## Riesgo principal

La versión desplegada podría carecer de evidencia local verificable.