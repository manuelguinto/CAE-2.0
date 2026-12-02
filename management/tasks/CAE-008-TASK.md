# CAE-008 · Copia segura de fuentes editables de CAE 1.0

Inicio registrado 2026-11-30T01:50:47.5843956-06:00. Estimación inicial de 15 minutos.

## Instrucciones originales

Autorizo iniciar la migración efectiva de los componentes de CAE 1.0 a C:\ZONAD\CAE-2.0. Usa main en el commit 19e3fa9a78a762e02184f2d730cc8761f81524fe como base de trabajo. Acepto que la correspondencia exacta con los artefactos entregados al CETis 117 sigue pendiente.

Abre una nueva misión conforme a AGENTS.md y management/WORKFLOW.md. Reutiliza el inventario de CAE-004 y el plan de CAE-005. Completa el manifiesto de archivos permitidos de L0 y, en esta misma misión, ejecuta la copia segura de las fuentes elegibles. Mi autorización cubre ambos pasos. Entrega archivos editables en sus destinos de CAE 2.0. El objetivo de esta etapa es que yo pueda empezar a modificarlos.

Incluye frontend, backend, firmware, fuentes VBA, integraciones, scripts, pruebas, documentación y definiciones de infraestructura aprovechables. Para cada componente, registra el origen, el destino y el resultado. Si un componente requiere reconstrucción, como el XLSM distribuible, incorpora sus fuentes revisadas cuando sea viable y deja explícito qué falta para reconstruirlo. Continúa con los demás si un componente queda bloqueado.

Mantén CAE 1.0 en solo lectura. Excluye credenciales, datos personales y biométricos, respaldos, dependencias instaladas y compilados. Deja inactivos los destinos productivos y valida la copia localmente con datos sintéticos y conexiones a CAE 1.0 bloqueadas. Conserva el comportamiento y los contratos vigentes. Reserva el rediseño multiinstitución y la generalización de módulos para sus propias misiones.

Al cierre, entrega el manifiesto de origen y destino, las rutas que ya puedo editar, los resultados de compilación o pruebas que realmente ejecutaste y los bloqueos concretos. Esta autorización cubre la copia y los ajustes locales indispensables para independizarla. Los commits, push, despliegues y cambios en nube quedan fuera del alcance.

## Plan

Cerrar L0 y entregar fuentes editables desde el commit aprobado con ajustes mínimos para operación local.

Copia selectiva y validación local. CAE 1.0 de solo lectura. Sin despliegues, recursos en nube, commits o push.

| Actividad | Hito | Responsable | Dependencia | Peso |
| --- | --- | --- | --- | --- |
| CAE-008-1 | Registrar alcance y origen | Orquestador | CAE-004 y CAE-005 | 20% |
| CAE-008-2 | Revisar y cerrar manifiesto L0 | Especialistas y Orquestador | Registrar alcance y origen | 20% |
| CAE-008-3 | Copiar y aislar fuentes | Especialistas y Orquestador | Revisar y cerrar manifiesto L0 | 20% |
| CAE-008-4 | Validar componentes y exclusiones | Especialistas, QA y Orquestador | Copiar y aislar fuentes | 20% |
| CAE-008-5 | Entregar fuentes y reporte | Orquestador | Validar componentes y exclusiones | 20% |

## Archivos permitidos

Especialistas son dueños de sus módulos frontend, backend, firmware e integrations/excel más sus pruebas asignadas. Orquestador mantiene infraestructura, documentación, manifiesto, tarea, reporte y panel.

## Criterios de aceptación

Manifiesto previo a la copia. Fuentes editables por componente, destinos inactivos, evidencia local real, exclusiones y bloqueos. Preservar comportamiento y contratos.

## Riesgo principal

Código y documentación heredados contienen destinos y referencias sensibles; solo se escriben versiones revisadas y neutralizadas.

## Punto de reanudación

- Avance verificado al 60 % con 115 destinos del manifiesto presentes y tres archivos auxiliares.
- Rutas en el [manifiesto L0](../../docs/migration/CAE-008-ALLOWLIST.json) y la [ficha](../status/CAE-008-STATUS.html).
- Las ejecuciones de frontend, backend y firmware quedaron interrumpidas durante la validación.
- Falta comprobar el desenlace de las compilaciones, la suite Java y las exclusiones finales.
- Cotejar salidas temporales con las fuentes actuales y ejecutar únicamente las comprobaciones que sigan pendientes.
