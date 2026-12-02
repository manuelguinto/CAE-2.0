# CAE-010 · Convención de colecciones y datos ficticios locales

| Dato | Valor |
| --- | --- |
| Inicio | 2026-11-30T09:17:00.1386511-06:00 |
| Finalización | 2026-11-30T09:23:25.5210437-06:00 |
| Duración | 15 minutos previstos. 6,4 minutos transcurridos |
| Estado final | Completado con observaciones · 100% del alcance documental |
| Registro | [Instrucciones y plan](../tasks/CAE-010-TASK.md) |
| Seguimiento | [Ficha de misión](../status/CAE-010-STATUS.html) |

## Objetivo y resultado

Se centralizaron ocho colecciones Firestore en la raíz. El [mapa completo](../../docs/api/FIRESTORE_COLLECTIONS.md) inventaría las referencias estáticas y dinámicas y registra la grafía histórica de limpieza. No hay subcolecciones en el código migrado. Se preservaron los endpoints, campos, IDs y jerarquía actual.

La inspección inicial del emulador demo-cae2 en 127.0.0.1:8187 devolvió cero colecciones raíz. Si en otra instancia quedan datos en las colecciones anteriores, permanecen en su ubicación y los flujos que usan los nombres nuevos no los verán. La misión solo escribió cinco documentos ficticios en la base local.

## Participantes y resultados individuales

- Orquestador, /root. Inspeccionó el emulador antes de otorgar paso a la carga, reinició exclusivamente la API local, comprobó el módulo Vite servido y consolidó evidencias.
- Backend, /root/collections. Centralizó las constantes, actualizó 17 servicios y seis archivos de pruebas, y documentó el inventario. Maven offline compiló 49 fuentes y ejecutó con éxito 29 pruebas. La regresión de limpieza comprobó destinos centralizados y la clave histórica de respuesta.
- DevOps, /root/seed. Implementó la carga local de solo creación. Primera ejecución creó cinco documentos, otras dos los conservaron. Verificó una unidad por colección, los cinco updateTime inalterados y el rechazo de cuatro parámetros de destino o proyecto no permitidos.

## Archivos

- Creados: backend/src/main/java/mx/edu/cetis117/asistencia/config/FirestoreCollections.java, docs/api/FIRESTORE_COLLECTIONS.md, scripts/seed-local-firestore.ps1, registro, ficha y reporte de CAE-010.
- Modificados: referencias de Firestore en backend/src/main y backend/src/test, y management/status/index.html.
- Eliminados: ninguno.

## Pruebas y evidencias

Maven offline pasó 29 pruebas. La inspección del emulador consultó la metadata local. El script de carga se ejecutó tres veces y conservó los documentos existentes. El cliente JavaScript servido por Vite se ejecutó con solicitudes de origen local a la API reiniciada. Validó acceso como usuario de sistema y devolvió el grupo 910, un registro de asistencia del alumno 910001 para 2026-11-30 y una suspensión de ese alumno. El portal devolvió HTTP 200. La prueba visual quedó bloqueada porque Computer Use no pudo identificar con seguridad la URL en Windows. Se conserva la evidencia funcional del cliente y sus llamadas reales al emulador a través de la API.

## Decisiones, limitaciones y pendientes

La grafía histórica de limpieza se conserva como clave REST con conteo cero y la colección canónica se limpia una sola vez. Repetir la carga conserva la fecha de los registros sembrados. Para consultar en otra fecha se selecciona la fecha original del registro. La comprobación visual en navegador queda pendiente. La jerarquía multiinstitución corresponde a otra misión.

El script es scripts/seed-local-firestore.ps1. Desde PowerShell en la raíz de CAE 2.0 se ejecuta con & .\scripts\seed-local-firestore.ps1. El código ficticio se documenta en el propio script y se facilita al Product Owner para el portal local. CAE 1.0 y la nube quedaron fuera de esta ejecución.