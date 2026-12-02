# CAE-011 · Fichas de misión con entregables y pruebas

Inicio registrado 2026-11-30T09:36:07.1974087-06:00. Estimación inicial de 15 minutos.

## Instrucciones originales

Mejora el seguimiento de misiones de CAE 2.0. Quiero que cada ficha HTML sea el punto de entrada para revisar lo que pedí, encontrar lo que se entregó y probarlo. Actualiza AGENTS.md, management/WORKFLOW.md, management/templates/MISSION_STATUS_TEMPLATE.html y, cuando corresponda, la plantilla del panel general. Conserva la trazabilidad, el historial y los reportes existentes.

En la parte superior de cada ficha, antes del detalle de avance, agrega un bloque «Resumen y cómo probar» con estos apartados:
- Qué pedí. Resume en una o dos frases el objetivo original y enlaza el registro de la misión.
- Qué está listo. Muestra los resultados concretos, su estado de verificación y los enlaces directos a los entregables o archivos que debo abrir. Durante la ejecución, indica qué resultados parciales ya puedo usar.
- Cómo probarlo. Da pasos numerados con las URL, comandos copiables, carpeta desde la que se ejecutan, prerrequisitos, datos ficticios que debo usar y el resultado esperado. Si la misión levantó un ambiente, muestra primero el enlace para abrir el portal y cómo comprobar la API. Si cargó datos demo, muestra qué colecciones y documentos sintéticos creó, cómo encontrarlos, qué datos debo introducir en el portal y cómo repetir la carga.
- Decisiones que requieren mi atención. Indica qué debo decidir, qué trabajo depende de esa decisión y qué puede continuar. Si tengo que aprobar algo para avanzar, comunícamelo también directamente en la terminal.
- Pendientes de validación. Indica qué quedó probado, qué puedo comprobar yo y qué sigue pendiente. Para un diseño o análisis, señala qué documento abrir y qué puntos debo revisar.
Haz que el panel general enlace directamente a la ficha y al reporte cuando exista. Usa información verificable y enlaces relativos para los archivos locales. Mantén el funcionamiento por file://, el escape del contenido dinámico y la recarga existente. Excluye credenciales, secretos y datos personales o biométricos. Si un acceso demo requiere un código, indica cómo generarlo u obtenerlo localmente de forma segura.

Aplica el formato a CAE-009 con las URL y verificaciones registradas. Aplícalo también a la misión de datos demo si ya existe, usando solo lo que esté comprobado. Cuando muestres un servicio como activo, indica cuándo se verificó. Conserva los reportes históricos.

Incluye este bloque en los criterios de cierre de futuras misiones. Pide a QA que compruebe que la ficha abre localmente, los enlaces funcionan y una persona puede seguir los pasos sin buscar en la conversación. Al cerrar, dame el enlace directo a la ficha y, si hay una prueba inmediata, dime qué abrir o ejecutar primero

## Plan

Convertir cada ficha en una entrada local al requerimiento, entregables y pasos de validación.

Plantillas, fichas, panel y protocolo de cierre. Conservación de cronología y reportes históricos.

| Actividad | Hito | Responsable | Dependencia | Peso |
| --- | --- | --- | --- | --- |
| CAE-011-1 | Revisar fichas y evidencias | Orquestador | Plantillas y evidencias de CAE-009 y CAE-010 | 20% |
| CAE-011-2 | Actualizar diseño y reglas | UX/UI y orquestador | Revisar fichas y evidencias | 20% |
| CAE-011-3 | Publicar fichas actualizadas | Orquestador | Actualizar diseño y reglas | 20% |
| CAE-011-4 | Validar operación local con QA | QA y orquestador | Publicar fichas actualizadas | 20% |
| CAE-011-5 | Entregar enlaces | Orquestador | Validar operación local con QA | 20% |

## Archivos permitidos

UX/UI mantiene MISSION_STATUS_TEMPLATE.html. Orquestador mantiene reglas, plantilla de panel si corresponde, datos y fichas consolidadas. QA revisa en solo lectura.

## Criterios de aceptación

Resumen antes del avance, entregables verificables, pasos reproducibles, decisiones y validación. Enlaces relativos y recarga local preservados. QA revisa fichas y panel.

## Riesgo principal

Los enlaces dinámicos y las verificaciones históricas requieren validación y fechas explícitas.