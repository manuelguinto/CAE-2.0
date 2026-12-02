# CAE-012 · Plantilla XLSM, guía web y tutor demo

Inicio registrado 2026-11-30T11:04:48.4829107-06:00. Estimación inicial de 15 minutos.

## Instrucciones originales

Abre una misión para corregir tres pendientes del portal local de CAE 2.0. Revisa primero lo entregado en CAE-008 y CAE-010, las fuentes disponibles y el modelo vigente del backend.
1. Descarga de la plantilla Excel con macros. En Registro Alumnos/Grupos, reemplaza «Plantilla Excel pendiente» por una descarga funcional del .xlsm de CAE 2.0. Parte de los módulos VBA, las herramientas y la documentación ya migrados. Si el libro todavía no existe, reconstruye una plantilla limpia que conserve los flujos aplicables de alumnos, grupos y horarios. Verifica que se pueda descargar desde el portal y abrir en Excel, que conserve las macros y que los CSV que genere con datos ficticios sean compatibles con la carga actual. Si falta algún insumo, indica exactamente cuál y qué validación queda pendiente.
2. Documentación web. Habilita «Documentación web» en el menú y enlázala a una guía funcional de CAE 2.0 que se pueda abrir desde el portal local. Reutiliza la documentación migrada y actualiza los pasos que hayan cambiado. Verifica los enlaces y el acceso desde el menú.
3. Tutor en los datos demo. Revisa por qué el alumno ficticio quedó sin información de tutor. Amplía la carga de CAE-010 para crear un tutor ficticio y vincularlo a un alumno demo según el modelo que usa la aplicación. Conserva los datos demo existentes y permite repetir la carga sin duplicar el vínculo. Verifica que la información se muestre al consultar al alumno en el portal. Si el código actual carece de esa vista o de la lectura del vínculo, identifica el cambio mínimo necesario y documenta lo que implementaste.
Trabaja exclusivamente en CAE 2.0 y en el emulador demo-cae2. Usa datos ficticios y conserva CAE 1.0 en solo lectura. Quedan fuera los despliegues, los cambios en nube, los commits y el push.

En la parte superior de la ficha HTML, en «Resumen y cómo probar», deja la URL del portal, la ruta dentro del menú para descargar la plantilla y abrir la documentación, el comando para repetir la carga demo, el nombre o ID del alumno ficticio y el tutor que debo ver. Para cada caso, indica el resultado esperado y si lo verificaste realmente en navegador, Excel o el emulador. Cierra con un enlace directo a esa ficha.

## Plan

Resolver tres pendientes del portal local: descarga XLSM, documentación web y tutor ficticio visible.

Fuentes y portal CAE 2.0, Excel local y emulador demo-cae2. Sin nube, original CAE 1.0, commits ni push.

| Actividad | Hito | Responsable | Dependencia | Peso |
| --- | --- | --- | --- | --- |
| CAE-012-1 | Revisar fuentes y contrato | Orquestador | CAE-008, CAE-009 y CAE-010 | 20% |
| CAE-012-2 | Reconstruir plantilla y actualizar portal | Excel, Frontend y Documentación | Revisar fuentes y contrato | 20% |
| CAE-012-3 | Vincular y verificar tutor ficticio | Backend y orquestador | Reconstruir plantilla y actualizar portal | 20% |
| CAE-012-4 | Validar descarga, Excel y guía | Orquestador y QA | Vincular y verificar tutor ficticio | 20% |
| CAE-012-5 | Publicar ficha y reporte | Orquestador | Validar descarga, Excel y guía | 20% |

## Archivos permitidos

Excel mantiene integrations/excel y frontend/public/plantillas; Frontend mantiene AdminDashboard y CatalogRegistration; Documentación mantiene frontend/public/documentacion; Backend mantiene script seed y, si se requiere, cambios mínimos coordinados en DTO/UI. Orquestador mantiene gestión, evidencia y pruebas.

## Criterios de aceptación

Guía y plantilla servidas con rutas verificables. Tutor demo preserva los datos previos y es visible en una consulta. Evidencia por ambiente y pendientes precisos.

## Riesgo principal

Excel puede bloquear automatización de VBA, y el navegador puede restringir el acceso automatizado.