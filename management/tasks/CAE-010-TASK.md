# CAE-010 · Convención de colecciones y datos ficticios locales

Inicio registrado 2026-11-30T09:17:00.1386511-06:00. Estimación inicial de 15 minutos.

## Instrucciones originales

Abre una misión para aplicar una convención de nombres de colecciones de Firestore en CAE 2.0 y dejar una carga inicial de datos ficticios que me permita probar el portal local.

Inventaría las colecciones y subcolecciones que usa el código migrado, incluidas las referencias que se construyen dinámicamente. Aplica el prefijo CAE con nombres en PascalCase y documenta el mapa completo de nombres anteriores a nuevos. Usa registro → CAERegistros y suspensiones → CAESuspensiones. Centraliza los nombres usados por el backend y actualiza lecturas, escrituras, consultas, referencias y pruebas. Conserva los endpoints, los campos y los IDs, y deja la jerarquía multiinstitución para su propia misión.

Crea un script de carga inicial para demo-cae2 en 127.0.0.1:8187. Haz que rechace cualquier otro proyecto o destino fuera de loopback. Usa IDs deterministas para ejecutar el script varias veces sin duplicar registros ni borrar datos existentes. Carga datos totalmente ficticios, con el mínimo necesario para probar un acceso válido, consultar un grupo y ver registros y suspensiones. Inspecciona primero si ya hay datos locales. Si los hay en las colecciones anteriores, informa el impacto y consérvalos.

Ejecuta las pruebas contra el emulador y verifica desde el portal que se pueda iniciar sesión y consultar los datos cargados. Entrégame el comando exacto de PowerShell para repetir la carga, la ruta del script, el mapa de colecciones y cómo usar la cuenta de prueba. Trabaja solo en CAE 2.0 y en el emulador local. Conserva CAE 1.0 intacto. Quedan fuera los datos reales, los cambios en nube, los commits y el push.

## Plan

Centralizar nombres Firestore y verificar acceso, grupo, asistencia y suspensiones con datos ficticios.

Backend, pruebas, script de carga y documentación de CAE 2.0. Emulador demo-cae2 en 127.0.0.1:8187.

| Actividad | Hito | Responsable | Dependencia | Peso |
| --- | --- | --- | --- | --- |
| CAE-010-1 | Inspeccionar emulador e inventariar rutas | Orquestador y backend | CAE-009 y fuentes migradas | 20% |
| CAE-010-2 | Aplicar convención y preparar carga | Backend y DevOps | Inspeccionar emulador e inventariar rutas | 20% |
| CAE-010-3 | Ejecutar pruebas y carga | Orquestador | Aplicar convención y preparar carga | 20% |
| CAE-010-4 | Verificar desde el portal | Orquestador | Ejecutar pruebas y carga | 20% |
| CAE-010-5 | Publicar mapa y reporte | Orquestador | Verificar desde el portal | 20% |

## Archivos permitidos

Backend mantiene backend/src y el mapa. DevOps mantiene el script de carga. Orquestador mantiene gestión, verifica emulador/portal y aplica correcciones coordinadas.

## Criterios de aceptación

Mapa completo, constantes, pruebas actualizadas, carga repetible sin sobrescrituras, inicio de sesión y consultas de grupo, registros y suspensiones comprobados.

## Riesgo principal

Los datos en nombres anteriores quedan fuera de las consultas nuevas y deben preservarse.